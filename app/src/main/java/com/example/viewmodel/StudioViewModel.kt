package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudSceneEntry
import com.example.data.SceneFirestoreMapper
import com.example.data.SceneStore
import com.example.engine.AnimationEvaluator
import com.example.engine.BooleanRole
import com.example.engine.BryceScene
import com.example.engine.CameraState
import com.example.engine.CameraViewMode
import com.example.engine.MaterialSpec
import com.example.engine.MeshData
import com.example.engine.ObjectType
import com.example.engine.RaytracerEngine
import com.example.engine.RotMat3
import com.example.engine.SceneObject
import com.example.engine.ScenePresets
import com.example.engine.SkySettings
import com.example.engine.TerrainBrushMode
import com.example.engine.TerrainData
import com.example.engine.TerrainGenerator
import com.example.engine.TerrainPresetType
import com.example.engine.TreeSpec
import com.example.engine.Vec3
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StudioPalette(val label: String) {
    CREATE("Create"),
    EDIT("Edit"),
    SKY_FOG("Sky & Fog")
}

enum class ActiveLab {
    NONE,
    NEW_SCENE,
    ATTRIBUTES,
    TERRAIN_LAB,
    TREE_LAB,
    MESH_IMPORT,
    MATERIAL_LAB,
    SKY_LAB,
    SCENE_LIBRARY,
    OBJECTS_SHEET,
    HELP
}

enum class ViewportDragMode(val label: String) {
    ORBIT("Orbit"),
    MOVE_OBJECT("Move")
}

enum class RenderQuality(val label: String, val width: Int, val height: Int, val maxDepth: Int) {
    FAST("Fast", 360, 270, 2),
    STANDARD("Normal", 520, 390, 3),
    FINE("Fine", 680, 510, 4)
}

data class StudioUiState(
    val scene: BryceScene = ScenePresets.createSunsetAlpineLake(),
    val selectedObjectId: String? = "chrome_orb",
    val activePalette: StudioPalette = StudioPalette.CREATE,
    val activeLab: ActiveLab = ActiveLab.NONE,
    val helpTabIndex: Int = 0,
    val dragMode: ViewportDragMode = ViewportDragMode.ORBIT,
    val uniformScaleLock: Boolean = true,
    val classicSilverViewport: Boolean = true,
    val renderQuality: RenderQuality = RenderQuality.STANDARD,
    val cameraMemories: List<CameraState?> = listOf(
        ScenePresets.createSunsetAlpineLake().camera,
        null,
        null,
        null,
        null
    ),
    val activeCameraSlot: Int? = 0,
    val isTimelineOpen: Boolean = false,
    val currentTimeSec: Float = 0f,
    val isPlayingAnimation: Boolean = false,
    val loopAnimation: Boolean = true,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showRenderOverlay: Boolean = false,
    val isRendering: Boolean = false,
    val renderProgress: Float = 0f,
    val renderPassLabel: String = "",
    val renderElapsedMs: Long = 0L,
    val renderedBitmap: Bitmap? = null,
    val nanoPreviewBitmap: Bitmap? = null,
    val materialPreviewBitmap: Bitmap? = null,
    val isSavingCloud: Boolean = false,
    val statusMessage: String? = null
) {
    val selectedObject: SceneObject?
        get() = scene.objects.firstOrNull { it.id == selectedObjectId }
}

class StudioViewModel(
    private val sceneStore: SceneStore
) : ViewModel() {

    val isOfflineMode: Boolean = !sceneStore.isCloudBacked

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val cloudScenes: StateFlow<UiState<List<CloudSceneEntry>>> = sceneStore.observeScenes()
        .map<List<CloudSceneEntry>, UiState<List<CloudSceneEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing scenes", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load saved scenes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val undoStack = ArrayDeque<BryceScene>()
    private val redoStack = ArrayDeque<BryceScene>()
    private var lastUndoPushMs = 0L

    private var nanoJob: Job? = null
    private var renderJob: Job? = null
    private var materialPreviewJob: Job? = null
    private var animationJob: Job? = null

    init {
        scheduleNanoPreview(immediate = true)
    }

    private fun pushUndoSnapshot(coalesce: Boolean = false) {
        val now = System.currentTimeMillis()
        if (coalesce && (now - lastUndoPushMs) < 650L && undoStack.isNotEmpty()) {
            return
        }
        lastUndoPushMs = now
        val current = _uiState.value.scene
        undoStack.addLast(current)
        if (undoStack.size > MAX_UNDO_HISTORY) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    private fun resolveCompatibleLab(lab: ActiveLab, selectedObj: SceneObject?): ActiveLab {
        return when (lab) {
            ActiveLab.ATTRIBUTES, ActiveLab.MATERIAL_LAB -> if (selectedObj != null) lab else ActiveLab.NONE
            ActiveLab.TERRAIN_LAB -> if (selectedObj != null && selectedObj.type.isHeightfield()) lab else ActiveLab.NONE
            ActiveLab.TREE_LAB -> if (selectedObj != null && selectedObj.type == ObjectType.TREE) lab else ActiveLab.NONE
            else -> lab
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        stopRender()
        stopAnimationPlayback()
        redoStack.addLast(_uiState.value.scene)
        _uiState.update { state ->
            val keepSel = prev.objects.any { it.id == state.selectedObjectId }
            val nextSelId = if (keepSel) state.selectedObjectId else prev.objects.lastOrNull()?.id
            val nextSelObj = prev.objects.firstOrNull { it.id == nextSelId }
            state.copy(
                scene = prev,
                selectedObjectId = nextSelId,
                activeLab = resolveCompatibleLab(state.activeLab, nextSelObj),
                currentTimeSec = state.currentTimeSec.coerceIn(0f, prev.animation.durationSec),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                showRenderOverlay = false,
                statusMessage = "Undo"
            )
        }
        if (_uiState.value.activeLab == ActiveLab.MATERIAL_LAB) {
            refreshMaterialPreview()
        }
        scheduleNanoPreview(immediate = true)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        stopRender()
        stopAnimationPlayback()
        undoStack.addLast(_uiState.value.scene)
        _uiState.update { state ->
            val keepSel = next.objects.any { it.id == state.selectedObjectId }
            val nextSelId = if (keepSel) state.selectedObjectId else next.objects.lastOrNull()?.id
            val nextSelObj = next.objects.firstOrNull { it.id == nextSelId }
            state.copy(
                scene = next,
                selectedObjectId = nextSelId,
                activeLab = resolveCompatibleLab(state.activeLab, nextSelObj),
                currentTimeSec = state.currentTimeSec.coerceIn(0f, next.animation.durationSec),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                showRenderOverlay = false,
                statusMessage = "Redo"
            )
        }
        if (_uiState.value.activeLab == ActiveLab.MATERIAL_LAB) {
            refreshMaterialPreview()
        }
        scheduleNanoPreview(immediate = true)
    }

    fun selectPalette(palette: StudioPalette) {
        _uiState.update { it.copy(activePalette = palette) }
    }

    fun openLab(lab: ActiveLab) {
        val sel = _uiState.value.selectedObject
        val validated = resolveCompatibleLab(lab, sel)
        if (validated != lab) {
            val hint = when (lab) {
                ActiveLab.TERRAIN_LAB -> "Select a Terrain or Symmetrical Lattice first"
                ActiveLab.TREE_LAB -> "Select a Tree object first"
                else -> "Select an object first"
            }
            postMessage(hint)
            return
        }
        _uiState.update { it.copy(activeLab = validated) }
        if (validated == ActiveLab.MATERIAL_LAB) {
            refreshMaterialPreview()
        }
    }

    fun openHelp(tabIndex: Int = 0) {
        _uiState.update { it.copy(activeLab = ActiveLab.HELP, helpTabIndex = tabIndex.coerceIn(0, 2)) }
    }

    fun closeLab() {
        _uiState.update { it.copy(activeLab = ActiveLab.NONE) }
    }

    fun toggleDragMode() {
        _uiState.update {
            val next = if (it.dragMode == ViewportDragMode.ORBIT) ViewportDragMode.MOVE_OBJECT else ViewportDragMode.ORBIT
            it.copy(dragMode = next)
        }
    }

    fun toggleUniformScaleLock() {
        _uiState.update { it.copy(uniformScaleLock = !it.uniformScaleLock) }
    }

    fun toggleViewportStyle() {
        _uiState.update {
            val next = !it.classicSilverViewport
            it.copy(
                classicSilverViewport = next,
                statusMessage = if (next) "Classic Silver Drafting Viewport" else "Dark Blueprint Viewport"
            )
        }
    }

    fun cycleRenderQuality() {
        _uiState.update { state ->
            val entries = RenderQuality.entries
            val next = entries[(state.renderQuality.ordinal + 1) % entries.size]
            state.copy(
                renderQuality = next,
                statusMessage = "Render Quality: ${next.label} (${next.width}×${next.height})"
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun postMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun selectObject(objectId: String?) {
        _uiState.update { state ->
            val nextSel = state.scene.objects.firstOrNull { it.id == objectId }
            state.copy(
                selectedObjectId = objectId,
                activeLab = resolveCompatibleLab(state.activeLab, nextSel)
            )
        }
        if (_uiState.value.activeLab == ActiveLab.MATERIAL_LAB) {
            refreshMaterialPreview()
        }
    }

    fun updateSceneName(name: String) {
        val clean = name.take(SceneFirestoreMapper.MAX_NAME_LEN)
        _uiState.update { it.copy(scene = it.scene.copy(name = clean)) }
    }

    // --- CREATE PALETTE ---

    fun addObject(type: ObjectType) {
        val currentCount = _uiState.value.scene.objects.size
        if (currentCount >= SceneFirestoreMapper.MAX_OBJECTS) {
            postMessage("Scene object limit (${SceneFirestoreMapper.MAX_OBJECTS}) reached")
            return
        }
        pushUndoSnapshot()
        val obj = ScenePresets.newObject(type, currentCount)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(objects = state.scene.objects + obj),
                selectedObjectId = obj.id,
                showRenderOverlay = false,
                statusMessage = "Created ${obj.name}"
            )
        }
        scheduleNanoPreview()
    }

    fun addMeshObject(mesh: MeshData) {
        val currentCount = _uiState.value.scene.objects.size
        if (currentCount >= SceneFirestoreMapper.MAX_OBJECTS) {
            postMessage("Scene object limit (${SceneFirestoreMapper.MAX_OBJECTS}) reached")
            return
        }
        pushUndoSnapshot()
        val spreadX = ((currentCount % 5) - 2) * 0.7f
        val obj = SceneObject(
            id = "obj_${UUID.randomUUID().toString().take(8)}",
            name = mesh.sourceName.take(36),
            type = ObjectType.MESH,
            position = Vec3(spreadX, 1.4f, 0f),
            scale = Vec3(1.1f, 1.1f, 1.1f),
            material = ScenePresets.materialPresets[0],
            meshData = mesh
        )
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(objects = state.scene.objects + obj),
                selectedObjectId = obj.id,
                activeLab = ActiveLab.NONE,
                showRenderOverlay = false,
                statusMessage = "Imported ${mesh.sourceName} (${mesh.triangleCount} tris)"
            )
        }
        scheduleNanoPreview(immediate = true)
    }

    fun createNewScene(starter: BryceScene) {
        stopRender()
        stopAnimationPlayback()
        pushUndoSnapshot()
        val defaultSelection = starter.objects.firstOrNull { !it.type.isInfinitePlane() && it.type != ObjectType.LIGHT }?.id
            ?: starter.objects.firstOrNull()?.id
        _uiState.update {
            it.copy(
                scene = starter.copy(cloudId = null),
                selectedObjectId = defaultSelection,
                cameraMemories = listOf(starter.camera, null, null, null, null),
                activeCameraSlot = 0,
                currentTimeSec = 0f,
                isTimelineOpen = starter.animation.keyframes.isNotEmpty(),
                showRenderOverlay = false,
                renderedBitmap = null,
                activeLab = ActiveLab.NONE,
                statusMessage = "New scene: ${starter.name}"
            )
        }
        scheduleNanoPreview(immediate = true)
    }

    fun clearSceneObjects() {
        if (_uiState.value.scene.objects.isEmpty()) {
            postMessage("Scene is already empty")
            return
        }
        stopRender()
        stopAnimationPlayback()
        pushUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(objects = emptyList()),
                selectedObjectId = null,
                showRenderOverlay = false,
                renderedBitmap = null,
                activeLab = ActiveLab.NONE,
                statusMessage = "Cleared all objects (tap Undo to restore)"
            )
        }
        scheduleNanoPreview(immediate = true)
    }

    fun duplicateCurrentSceneAsNew() {
        stopRender()
        pushUndoSnapshot()
        _uiState.update { state ->
            val baseName = state.scene.name.removeSuffix(" Copy").trim().ifBlank { "Untitled Scene" }
            val nextName = "$baseName Copy".take(SceneFirestoreMapper.MAX_NAME_LEN)
            state.copy(
                scene = state.scene.copy(cloudId = null, name = nextName),
                activeLab = ActiveLab.NONE,
                statusMessage = "Cloned as unsaved scene \"$nextName\""
            )
        }
    }

    fun loadTemplate(template: BryceScene) {
        stopRender()
        stopAnimationPlayback()
        pushUndoSnapshot()
        val defaultSelection = template.objects.firstOrNull { !it.type.isInfinitePlane() && it.type != ObjectType.LIGHT }?.id
            ?: template.objects.firstOrNull()?.id
        _uiState.update {
            it.copy(
                scene = template.copy(cloudId = null),
                selectedObjectId = defaultSelection,
                cameraMemories = listOf(template.camera, null, null, null, null),
                activeCameraSlot = 0,
                currentTimeSec = 0f,
                isTimelineOpen = template.animation.keyframes.isNotEmpty() || it.isTimelineOpen,
                showRenderOverlay = false,
                renderedBitmap = null,
                activeLab = ActiveLab.NONE,
                statusMessage = "Loaded template: ${template.name}"
            )
        }
        scheduleNanoPreview(immediate = true)
    }

    // --- EDIT PALETTE, OBJECT ATTRIBUTES & BOOLEAN CSG ---

    fun updateSelectedObject(coalesceUndo: Boolean = true, transform: (SceneObject) -> SceneObject) {
        val selId = _uiState.value.selectedObjectId ?: return
        pushUndoSnapshot(coalesce = coalesceUndo)
        _uiState.update { state ->
            val updated = state.scene.objects.map { if (it.id == selId) transform(it) else it }
            state.copy(
                scene = state.scene.copy(objects = updated),
                showRenderOverlay = false
            )
        }
        scheduleNanoPreview()
    }

    fun renameSelectedObject(newName: String) {
        val clean = newName.take(42)
        updateSelectedObject(coalesceUndo = true) { it.copy(name = clean) }
    }

    fun setSelectedLightIntensity(intensity: Float) {
        updateSelectedObject(coalesceUndo = true) { it.copy(lightIntensity = intensity.coerceIn(0.1f, 5.0f)) }
    }

    fun setSelectedPosition(x: Float? = null, y: Float? = null, z: Float? = null) {
        updateSelectedObject(coalesceUndo = true) { obj ->
            obj.copy(
                position = Vec3(
                    x ?: obj.position.x,
                    y ?: obj.position.y,
                    z ?: obj.position.z
                )
            )
        }
    }

    fun nudgeSelectedPositionByScreenDrag(dx: Float, dy: Float) {
        val sel = _uiState.value.selectedObject ?: return
        if (sel.type.isInfinitePlane()) return
        val basis = _uiState.value.scene.camera.computeBasis()
        val factor = (_uiState.value.scene.camera.distance * 0.0022f).coerceIn(0.005f, 0.045f)
        val delta = basis.right * (dx * factor) - basis.up * (dy * factor)
        updateSelectedObject(coalesceUndo = true) { obj ->
            val np = obj.position + delta
            obj.copy(
                position = Vec3(
                    np.x.coerceIn(-18f, 18f),
                    np.y.coerceIn(-4f, 16f),
                    np.z.coerceIn(-18f, 18f)
                )
            )
        }
    }

    fun setSelectedScale(x: Float? = null, y: Float? = null, z: Float? = null) {
        val locked = _uiState.value.uniformScaleLock
        updateSelectedObject(coalesceUndo = true) { obj ->
            if (locked) {
                val (target, base) = when {
                    x != null -> x.coerceIn(0.15f, 16f) to obj.scale.x.coerceAtLeast(0.15f)
                    y != null -> y.coerceIn(0.15f, 16f) to obj.scale.y.coerceAtLeast(0.15f)
                    z != null -> z.coerceIn(0.15f, 16f) to obj.scale.z.coerceAtLeast(0.15f)
                    else -> obj.scale.x to obj.scale.x.coerceAtLeast(0.15f)
                }
                val ratio = target / base
                obj.copy(
                    scale = Vec3(
                        (obj.scale.x * ratio).coerceIn(0.15f, 16f),
                        (obj.scale.y * ratio).coerceIn(0.15f, 16f),
                        (obj.scale.z * ratio).coerceIn(0.15f, 16f)
                    )
                )
            } else {
                obj.copy(
                    scale = Vec3(
                        (x ?: obj.scale.x).coerceIn(0.15f, 16f),
                        (y ?: obj.scale.y).coerceIn(0.15f, 16f),
                        (z ?: obj.scale.z).coerceIn(0.15f, 16f)
                    )
                )
            }
        }
    }

    fun setSelectedRotation(pitch: Float? = null, yaw: Float? = null, roll: Float? = null) {
        updateSelectedObject(coalesceUndo = true) { obj ->
            obj.copy(
                rotation = Vec3(
                    pitch ?: obj.rotation.x,
                    yaw ?: obj.rotation.y,
                    roll ?: obj.rotation.z
                )
            )
        }
    }

    /**
     * Classic Bryce "Land Object" (↓) button: drops the selected object flush onto the highest
     * underlying ground plane, water plane, or terrain elevation directly beneath it!
     */
    fun landSelectedObject() {
        val state = _uiState.value
        val sel = state.selectedObject ?: return
        if (sel.type.isInfinitePlane()) return

        var floorY = 0f
        for (o in state.scene.objects) {
            if (o.id == sel.id) continue
            if (o.type.isInfinitePlane()) {
                floorY = maxOf(floorY, o.position.y)
            } else if (o.type == ObjectType.TERRAIN && o.terrainData != null) {
                val rot = RotMat3.fromEulerDegrees(o.rotation.x, o.rotation.y, o.rotation.z)
                val localOffset = rot.mulTranspose(sel.position - o.position)
                val u = localOffset.x / o.scale.x.coerceAtLeast(0.1f) + 0.5f
                val v = localOffset.z / o.scale.z.coerceAtLeast(0.1f) + 0.5f
                if (u in 0f..1f && v in 0f..1f) {
                    val terrainY = o.position.y + o.terrainData.sampleBilinear(u, v) * o.scale.y
                    floorY = maxOf(floorY, terrainY)
                }
            }
        }

        val halfHeight = when (sel.type) {
            ObjectType.TERRAIN, ObjectType.TREE -> 0f
            ObjectType.TORUS -> sel.scale.y * 0.32f
            ObjectType.LATTICE -> sel.scale.y * 0.55f
            else -> sel.scale.y
        }
        val targetY = floorY + halfHeight
        updateSelectedObject(coalesceUndo = false) { it.copy(position = it.position.copy(y = targetY)) }
        postMessage("Landed ${sel.name} at Y=${"%.2f".format(targetY)}")
    }

    /**
     * Classic Bryce Randomize Tool: randomizes placement & yaw within the stage.
     */
    fun randomizeSelectedObject() {
        val sel = _uiState.value.selectedObject ?: return
        if (sel.type.isInfinitePlane()) return
        val rx = (Random.nextFloat() * 6f - 3f)
        val rz = (Random.nextFloat() * 6f - 3f)
        val ryaw = (Random.nextFloat() * 360f - 180f)
        updateSelectedObject(coalesceUndo = false) {
            it.copy(
                position = it.position.copy(x = rx, z = rz),
                rotation = it.rotation.copy(y = ryaw)
            )
        }
        postMessage("Randomized ${sel.name}")
    }

    fun resetSelectedTransform() {
        val sel = _uiState.value.selectedObject ?: return
        updateSelectedObject(coalesceUndo = false) {
            it.copy(
                position = when {
                    it.type.isInfinitePlane() -> Vec3(0f, 0f, 0f)
                    it.type == ObjectType.TREE -> Vec3(0f, 0f, 0f)
                    else -> Vec3(0f, 1.2f, 0f)
                },
                rotation = Vec3(0f, 0f, 0f),
                scale = when (it.type) {
                    ObjectType.TERRAIN -> Vec3(8.5f, 3.6f, 8.5f)
                    ObjectType.LATTICE -> Vec3(3.4f, 1.4f, 3.4f)
                    ObjectType.TREE -> Vec3(1.1f, 1.3f, 1.1f)
                    else -> Vec3(1f, 1f, 1f)
                }
            )
        }
        postMessage("Reset transform for ${sel.name}")
    }

    fun setSelectedBoolean(role: BooleanRole, groupId: Int? = null) {
        updateSelectedObject(coalesceUndo = false) { obj ->
            val resolvedGroup = when {
                role == BooleanRole.NEUTRAL -> 0
                groupId != null -> groupId.coerceIn(1, 8)
                obj.booleanGroupId > 0 -> obj.booleanGroupId
                else -> 1
            }
            obj.copy(booleanRole = role, booleanGroupId = resolvedGroup)
        }
    }

    fun setSelectedMetaball(groupId: Int? = null, influence: Float? = null, negative: Boolean? = null) {
        updateSelectedObject(coalesceUndo = true) { obj ->
            if (obj.type != ObjectType.METABALL) obj
            else obj.copy(
                metaballGroupId = (groupId ?: obj.metaballGroupId).coerceIn(1, 4),
                metaballInfluence = (influence ?: obj.metaballInfluence).coerceIn(0.45f, 2.4f),
                booleanRole = when (negative) {
                    true -> BooleanRole.NEGATIVE
                    false -> BooleanRole.POSITIVE
                    null -> obj.booleanRole
                }
            )
        }
    }

    fun duplicateSelectedObject() {
        val sel = _uiState.value.selectedObject ?: return
        if (_uiState.value.scene.objects.size >= SceneFirestoreMapper.MAX_OBJECTS) {
            postMessage("Scene object limit reached")
            return
        }
        pushUndoSnapshot()
        val copy = sel.copy(
            id = "obj_${UUID.randomUUID().toString().take(8)}",
            name = "${sel.name} Copy".take(42),
            position = sel.position + Vec3(0.9f, 0.25f, 0.5f),
            terrainData = sel.terrainData?.copy(heights = sel.terrainData.heights.copyOf())
        )
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(objects = state.scene.objects + copy),
                selectedObjectId = copy.id,
                showRenderOverlay = false,
                statusMessage = "Duplicated ${sel.name}"
            )
        }
        scheduleNanoPreview()
    }

    fun deleteSelectedObject() {
        val selId = _uiState.value.selectedObjectId ?: return
        pushUndoSnapshot()
        _uiState.update { state ->
            val remaining = state.scene.objects.filterNot { it.id == selId }
            state.copy(
                scene = state.scene.copy(objects = remaining),
                selectedObjectId = remaining.lastOrNull()?.id,
                activeLab = if (
                    state.activeLab == ActiveLab.ATTRIBUTES ||
                    state.activeLab == ActiveLab.MATERIAL_LAB ||
                    state.activeLab == ActiveLab.TERRAIN_LAB ||
                    state.activeLab == ActiveLab.TREE_LAB
                ) ActiveLab.NONE else state.activeLab,
                showRenderOverlay = false,
                statusMessage = "Deleted object"
            )
        }
        scheduleNanoPreview()
    }

    fun focusCameraOnSelected() {
        val sel = _uiState.value.selectedObject ?: return
        if (sel.type.isInfinitePlane()) return
        updateCamera { cam -> cam.copy(target = sel.position) }
        postMessage("Focused camera on ${sel.name}")
    }

    // --- MATERIAL LAB ---

    fun updateSelectedMaterial(transform: (MaterialSpec) -> MaterialSpec) {
        updateSelectedObject(coalesceUndo = true) { obj -> obj.copy(material = transform(obj.material)) }
        refreshMaterialPreview()
    }

    fun applyMaterialPreset(preset: MaterialSpec) {
        updateSelectedObject(coalesceUndo = false) { obj -> obj.copy(material = preset) }
        refreshMaterialPreview()
    }

    private fun refreshMaterialPreview() {
        val mat = _uiState.value.selectedObject?.material ?: return
        val sky = _uiState.value.scene.sky
        materialPreviewJob?.cancel()
        materialPreviewJob = viewModelScope.launch {
            delay(45L)
            val bmp = RaytracerEngine.renderMaterialPreview(mat, sky, 128)
            _uiState.update { it.copy(materialPreviewBitmap = bmp) }
        }
    }

    // --- TERRAIN & SYMMETRICAL LATTICE LAB ---

    fun generateTerrainForSelected(preset: TerrainPresetType, randomSeed: Boolean = false) {
        val sel = _uiState.value.selectedObject ?: return
        if (!sel.type.isHeightfield()) return
        val nextSeed = if (randomSeed) ((sel.terrainData?.seed ?: 42) * 31 + 17) and 0x7FFF else (sel.terrainData?.seed ?: 42)
        val rawHeights = TerrainGenerator.generate(preset, nextSeed)
        val heights = if (sel.type == ObjectType.LATTICE) {
            TerrainGenerator.roundEdges(rawHeights, TerrainGenerator.RESOLUTION)
        } else rawHeights
        updateSelectedObject(coalesceUndo = false) { obj ->
            obj.copy(
                terrainData = TerrainData(
                    resolution = TerrainGenerator.RESOLUTION,
                    heights = heights,
                    presetType = preset,
                    seed = nextSeed
                )
            )
        }
    }

    fun applyTerrainFilter(filter: String) {
        val sel = _uiState.value.selectedObject ?: return
        if (!sel.type.isHeightfield()) return
        val td = sel.terrainData ?: return
        val nextHeights = when (filter) {
            "SMOOTH" -> TerrainGenerator.smooth(td.heights, td.resolution)
            "SHARPEN" -> TerrainGenerator.sharpen(td.heights, td.resolution)
            "INVERT" -> TerrainGenerator.invert(td.heights)
            "ERODE" -> TerrainGenerator.erode(td.heights, td.resolution)
            "SUBPLATEAUX" -> TerrainGenerator.subplateaux(td.heights)
            "SPIKES" -> TerrainGenerator.spikes(td.heights)
            "MOUNDS" -> TerrainGenerator.mounds(td.heights, td.resolution)
            "ROUND_EDGES" -> TerrainGenerator.roundEdges(td.heights, td.resolution)
            "CLIP_BASE" -> TerrainGenerator.clipBase(td.heights)
            else -> td.heights
        }
        updateSelectedObject(coalesceUndo = false) { obj -> obj.copy(terrainData = td.copy(heights = nextHeights)) }
    }

    fun paintTerrainBrush(u: Float, v: Float, mode: TerrainBrushMode, radius: Float, strength: Float) {
        val sel = _uiState.value.selectedObject ?: return
        if (!sel.type.isHeightfield()) return
        val td = sel.terrainData ?: return
        val painted = TerrainGenerator.applyBrush(td.heights, u, v, mode, radius, strength, td.resolution)
        updateSelectedObject(coalesceUndo = true) { obj -> obj.copy(terrainData = td.copy(heights = painted)) }
    }

    // --- BRYCE 5 TREE LAB ---

    fun updateSelectedTree(transform: (TreeSpec) -> TreeSpec) {
        val sel = _uiState.value.selectedObject ?: return
        if (sel.type != ObjectType.TREE) return
        updateSelectedObject(coalesceUndo = true) { obj ->
            val nextSpec = transform(obj.treeSpec ?: TreeSpec())
            obj.copy(
                treeSpec = nextSpec,
                material = obj.material.copy(diffuseColor = nextSpec.foliageColor)
            )
        }
    }

    fun randomizeSelectedTreeSeed() {
        updateSelectedTree { spec ->
            spec.copy(seed = ((spec.seed * 73 + 41) and 0x7FFF).coerceAtLeast(1))
        }
        postMessage("Generated new tree seed")
    }

    // --- KEYFRAME TIMELINE ANIMATION ---

    fun toggleTimeline() {
        _uiState.update { it.copy(isTimelineOpen = !it.isTimelineOpen) }
    }

    fun toggleLoopAnimation() {
        _uiState.update { it.copy(loopAnimation = !it.loopAnimation) }
    }

    fun setAnimationDuration(durationSec: Float) {
        val clamped = durationSec.coerceIn(2f, 16f)
        _uiState.update { state ->
            val oldDur = state.scene.animation.durationSec.coerceAtLeast(1f)
            val ratio = clamped / oldDur
            val rescaledKeyframes = state.scene.animation.keyframes.map { kf ->
                kf.copy(timeSec = (kf.timeSec * ratio).coerceIn(0f, clamped))
            }
            state.copy(
                scene = state.scene.copy(
                    animation = state.scene.animation.copy(
                        durationSec = clamped,
                        keyframes = rescaledKeyframes
                    )
                ),
                currentTimeSec = (state.currentTimeSec * ratio).coerceIn(0f, clamped),
                statusMessage = "Timeline Duration: ${clamped.toInt()}s"
            )
        }
    }

    fun scrubTimeline(timeSec: Float) {
        stopAnimationPlayback()
        val state = _uiState.value
        val dur = state.scene.animation.durationSec
        val t = timeSec.coerceIn(0f, dur)
        val evaluated = if (state.scene.animation.keyframes.isNotEmpty()) {
            AnimationEvaluator.evaluateSceneAtTime(state.scene, t)
        } else state.scene
        _uiState.update {
            it.copy(
                currentTimeSec = t,
                scene = evaluated,
                showRenderOverlay = false
            )
        }
        scheduleNanoPreview()
    }

    fun addKeyframeAtCurrentTime() {
        stopAnimationPlayback()
        pushUndoSnapshot()
        val state = _uiState.value
        val kf = AnimationEvaluator.captureKeyframe(state.scene, state.currentTimeSec)
        val filtered = state.scene.animation.keyframes.filterNot { kotlin.math.abs(it.timeSec - kf.timeSec) < 0.08f }
        val updated = (filtered + kf).sortedBy { it.timeSec }
        _uiState.update {
            it.copy(
                scene = it.scene.copy(animation = it.scene.animation.copy(keyframes = updated)),
                statusMessage = "Added Keyframe @ ${"%.1f".format(kf.timeSec)}s (${updated.size} total)"
            )
        }
    }

    fun deleteNearestKeyframe() {
        stopAnimationPlayback()
        val state = _uiState.value
        val kfs = state.scene.animation.keyframes
        if (kfs.isEmpty()) {
            postMessage("No keyframes to remove")
            return
        }
        val nearest = kfs.minByOrNull { kotlin.math.abs(it.timeSec - state.currentTimeSec) } ?: return
        pushUndoSnapshot()
        val remaining = kfs.filterNot { it === nearest }
        _uiState.update {
            it.copy(
                scene = it.scene.copy(animation = it.scene.animation.copy(keyframes = remaining)),
                statusMessage = "Removed Keyframe @ ${"%.1f".format(nearest.timeSec)}s"
            )
        }
    }

    fun clearAllKeyframes() {
        stopAnimationPlayback()
        pushUndoSnapshot()
        _uiState.update {
            it.copy(
                scene = it.scene.copy(animation = it.scene.animation.copy(keyframes = emptyList())),
                currentTimeSec = 0f,
                statusMessage = "Cleared Animation Timeline"
            )
        }
    }

    fun loadTurntableDemoAnimation() {
        stopAnimationPlayback()
        pushUndoSnapshot()
        val state = _uiState.value
        val demoTrack = AnimationEvaluator.createTurntableDemoTrack(state.scene, state.selectedObjectId)
        _uiState.update {
            it.copy(
                scene = it.scene.copy(animation = demoTrack),
                currentTimeSec = 0f,
                isTimelineOpen = true,
                statusMessage = "Created 3-Key Turntable & Sunset Animation"
            )
        }
    }

    fun togglePlayAnimation() {
        if (_uiState.value.isPlayingAnimation) {
            stopAnimationPlayback()
            scheduleNanoPreview(immediate = true)
            return
        }
        val state = _uiState.value
        if (state.scene.animation.keyframes.size < 2) {
            postMessage("Add at least 2 keyframes (or tap Demo) to animate")
            return
        }
        stopRender()
        _uiState.update { it.copy(isPlayingAnimation = true, showRenderOverlay = false) }
        animationJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (true) {
                delay(40L) // ~25fps smooth wireframe preview
                val now = System.currentTimeMillis()
                val dt = ((now - lastTick) / 1000f).coerceIn(0.01f, 0.12f)
                lastTick = now
                val cur = _uiState.value
                val dur = cur.scene.animation.durationSec.coerceAtLeast(1f)
                var nextT = cur.currentTimeSec + dt
                if (nextT >= dur) {
                    if (cur.loopAnimation) {
                        nextT %= dur
                    } else {
                        val finalScene = AnimationEvaluator.evaluateSceneAtTime(cur.scene, dur)
                        _uiState.update {
                            it.copy(
                                currentTimeSec = dur,
                                scene = finalScene,
                                isPlayingAnimation = false
                            )
                        }
                        scheduleNanoPreview(immediate = true)
                        break
                    }
                }
                val evalScene = AnimationEvaluator.evaluateSceneAtTime(cur.scene, nextT)
                _uiState.update {
                    it.copy(
                        currentTimeSec = nextT,
                        scene = evalScene
                    )
                }
            }
        }
    }

    fun stopAnimationPlayback() {
        animationJob?.cancel()
        animationJob = null
        if (_uiState.value.isPlayingAnimation) {
            _uiState.update { it.copy(isPlayingAnimation = false) }
        }
    }

    // --- SKY & FOG LAB ---

    fun updateSky(transform: (SkySettings) -> SkySettings) {
        pushUndoSnapshot(coalesce = true)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(sky = transform(state.scene.sky)),
                showRenderOverlay = false
            )
        }
        scheduleNanoPreview()
    }

    fun applySkyPreset(preset: SkySettings) {
        pushUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(sky = preset),
                showRenderOverlay = false,
                statusMessage = "Sky: ${preset.name}"
            )
        }
        scheduleNanoPreview(immediate = true)
    }

    // --- CAMERA CONTROLS & CLASSIC BRYCE MEMORY DOTS ---

    fun updateCamera(transform: (CameraState) -> CameraState) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(camera = transform(state.scene.camera)),
                activeCameraSlot = null,
                showRenderOverlay = false
            )
        }
        scheduleNanoPreview()
    }

    fun orbitCamera(deltaYaw: Float, deltaPitch: Float) {
        updateCamera { cam ->
            val mode = if (cam.viewMode != CameraViewMode.DIRECTOR && cam.viewMode != CameraViewMode.CAMERA) {
                CameraViewMode.DIRECTOR
            } else cam.viewMode
            cam.copy(
                yawDeg = (cam.yawDeg + deltaYaw) % 360f,
                pitchDeg = (cam.pitchDeg + deltaPitch).coerceIn(-78f, 82f),
                viewMode = mode
            )
        }
    }

    fun dollyCamera(scaleFactor: Float) {
        updateCamera { cam ->
            cam.copy(distance = (cam.distance / scaleFactor).coerceIn(2.6f, 28f))
        }
    }

    fun setCameraViewMode(mode: CameraViewMode) {
        updateCamera { cam -> cam.copy(viewMode = mode) }
    }

    fun cycleCameraViewMode() {
        val entries = CameraViewMode.entries
        val cur = _uiState.value.scene.camera.viewMode
        val next = entries[(cur.ordinal + 1) % entries.size]
        setCameraViewMode(next)
    }

    fun resetCamera() {
        val defaultCam = CameraState(
            target = Vec3(0f, 1.2f, -0.8f),
            yawDeg = -20f,
            pitchDeg = 14f,
            distance = 10.2f
        )
        updateCamera { defaultCam }
        postMessage("Camera Reset")
    }

    /**
     * Classic Bryce Camera Memory Dots (1..5):
     * Tap empty dot -> saves current camera angle.
     * Tap stored dot -> recalls that camera angle.
     */
    fun tapCameraMemory(slotIndex: Int) {
        if (slotIndex !in 0..4) return
        val state = _uiState.value
        val existing = state.cameraMemories[slotIndex]
        if (existing == null) {
            val updated = state.cameraMemories.toMutableList()
            updated[slotIndex] = state.scene.camera
            _uiState.update {
                it.copy(
                    cameraMemories = updated,
                    activeCameraSlot = slotIndex,
                    statusMessage = "Saved Camera Memory #${slotIndex + 1}"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    scene = it.scene.copy(camera = existing),
                    activeCameraSlot = slotIndex,
                    showRenderOverlay = false,
                    statusMessage = "Recalled Camera #${slotIndex + 1}"
                )
            }
            scheduleNanoPreview(immediate = true)
        }
    }

    fun overwriteOrClearCameraMemory(slotIndex: Int) {
        if (slotIndex !in 0..4) return
        val state = _uiState.value
        val updated = state.cameraMemories.toMutableList()
        if (updated[slotIndex] != null) {
            updated[slotIndex] = null
            _uiState.update {
                it.copy(
                    cameraMemories = updated,
                    activeCameraSlot = if (it.activeCameraSlot == slotIndex) null else it.activeCameraSlot,
                    statusMessage = "Cleared Camera Memory #${slotIndex + 1}"
                )
            }
        } else {
            updated[slotIndex] = state.scene.camera
            _uiState.update {
                it.copy(
                    cameraMemories = updated,
                    activeCameraSlot = slotIndex,
                    statusMessage = "Saved Camera Memory #${slotIndex + 1}"
                )
            }
        }
    }

    // --- PROGRESSIVE RAYTRACER & NANO-PREVIEW ---

    private fun scheduleNanoPreview(immediate: Boolean = false) {
        nanoJob?.cancel()
        nanoJob = viewModelScope.launch {
            if (!immediate) delay(120L)
            val snapshot = _uiState.value.scene
            val bmp = RaytracerEngine.renderNanoPreview(snapshot, 112, 84)
            _uiState.update { it.copy(nanoPreviewBitmap = bmp) }
        }
    }

    fun startProgressiveRender(targetWidth: Int? = null, targetHeight: Int? = null) {
        renderJob?.cancel()
        val state = _uiState.value
        val quality = state.renderQuality
        val w = targetWidth ?: quality.width
        val h = targetHeight ?: quality.height
        val snapshot = state.scene
        val startMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                showRenderOverlay = true,
                isRendering = true,
                renderProgress = 0.04f,
                renderPassLabel = "Pass 1/4 · ${quality.label}",
                renderElapsedMs = 0L
            )
        }
        renderJob = viewModelScope.launch {
            try {
                RaytracerEngine.renderProgressive(snapshot, w, h, maxDepth = quality.maxDepth) { frame ->
                    val label = when (frame.passIndex) {
                        1 -> "Pass 1/4 · Coarse"
                        2 -> "Pass 2/4 · Draft"
                        3 -> "Pass 3/4 · Detail"
                        else -> "Pass 4/4 · Final"
                    }
                    _uiState.update {
                        it.copy(
                            renderedBitmap = frame.bitmap,
                            renderProgress = frame.progress,
                            renderPassLabel = if (frame.isComplete) "Done (${w}×${h})" else label,
                            renderElapsedMs = System.currentTimeMillis() - startMs,
                            isRendering = !frame.isComplete
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Raytrace failed", e)
                _uiState.update {
                    it.copy(
                        isRendering = false,
                        statusMessage = "Render interrupted: ${e.localizedMessage ?: "Error"}"
                    )
                }
            }
        }
    }

    fun stopRender() {
        renderJob?.cancel()
        renderJob = null
        _uiState.update {
            it.copy(
                isRendering = false,
                renderPassLabel = if (it.renderedBitmap != null) "Paused" else ""
            )
        }
    }

    fun toggleWireframeRenderOverlay() {
        val current = _uiState.value
        if (current.showRenderOverlay) {
            stopRender()
            _uiState.update { it.copy(showRenderOverlay = false) }
        } else if (current.renderedBitmap != null) {
            _uiState.update { it.copy(showRenderOverlay = true) }
        } else {
            startProgressiveRender()
        }
    }

    // --- CLOUD / LOCAL PERSISTENCE ---

    fun saveSceneToCloud(asNewCopy: Boolean = false) {
        val state = _uiState.value
        if (state.isSavingCloud) return
        val sceneName = state.scene.name.trim()
        if (sceneName.isEmpty()) {
            postMessage("Enter a scene name before saving")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingCloud = true) }
            val thumb = state.nanoPreviewBitmap ?: RaytracerEngine.renderNanoPreview(state.scene, 112, 84)
            val result = sceneStore.saveScene(
                scene = state.scene.copy(name = sceneName),
                thumbnail = thumb,
                asNewCopy = asNewCopy
            )
            result.fold(
                onSuccess = { docId ->
                    val targetLabel = if (isOfflineMode) "locally" else "to Cloud"
                    _uiState.update {
                        val updatedScene = if (it.scene.name.trim() == sceneName) {
                            it.scene.copy(cloudId = docId)
                        } else it.scene
                        it.copy(
                            isSavingCloud = false,
                            scene = updatedScene,
                            statusMessage = if (asNewCopy) "Saved copy $targetLabel" else "Scene saved $targetLabel"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingCloud = false,
                            statusMessage = err.localizedMessage ?: "Save failed"
                        )
                    }
                }
            )
        }
    }

    fun loadCloudScene(entry: CloudSceneEntry) {
        stopRender()
        stopAnimationPlayback()
        pushUndoSnapshot()
        val firstObj = entry.scene.objects.firstOrNull { !it.type.isInfinitePlane() && it.type != ObjectType.LIGHT }?.id
            ?: entry.scene.objects.firstOrNull()?.id
        _uiState.update {
            it.copy(
                scene = entry.scene,
                selectedObjectId = firstObj,
                cameraMemories = listOf(entry.scene.camera, null, null, null, null),
                activeCameraSlot = 0,
                currentTimeSec = 0f,
                isTimelineOpen = entry.scene.animation.keyframes.isNotEmpty() || it.isTimelineOpen,
                showRenderOverlay = false,
                renderedBitmap = null,
                activeLab = ActiveLab.NONE,
                statusMessage = "Loaded \"${entry.name}\""
            )
        }
        scheduleNanoPreview(immediate = true)
    }

    fun renameCloudScene(sceneId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed.length > SceneFirestoreMapper.MAX_NAME_LEN) {
            postMessage("Scene name must be 1–80 characters")
            return
        }
        viewModelScope.launch {
            sceneStore.renameScene(sceneId, trimmed).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val updatedScene = if (state.scene.cloudId == sceneId) {
                            state.scene.copy(name = trimmed)
                        } else state.scene
                        state.copy(scene = updatedScene, statusMessage = "Renamed to \"$trimmed\"")
                    }
                },
                onFailure = { err ->
                    postMessage(err.localizedMessage ?: "Rename failed")
                }
            )
        }
    }

    fun deleteCloudScene(sceneId: String) {
        viewModelScope.launch {
            sceneStore.deleteScene(sceneId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val detached = if (state.scene.cloudId == sceneId) {
                            state.scene.copy(cloudId = null)
                        } else state.scene
                        state.copy(
                            scene = detached,
                            statusMessage = if (isOfflineMode) "Deleted local scene" else "Deleted cloud scene"
                        )
                    }
                },
                onFailure = { err ->
                    postMessage(err.localizedMessage ?: "Delete failed")
                }
            )
        }
    }

    private companion object {
        const val TAG = "StudioViewModel"
        const val MAX_UNDO_HISTORY = 30
    }
}
