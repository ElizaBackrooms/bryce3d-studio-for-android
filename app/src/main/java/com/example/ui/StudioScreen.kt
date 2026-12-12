package com.example.ui

import android.graphics.Bitmap
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PngExporter
import com.example.data.signOutFromStudio
import com.example.engine.CameraViewMode
import com.example.engine.ObjMeshParser
import com.example.engine.ObjectType
import com.example.engine.TerrainData
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeBase
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite
import com.example.viewmodel.ActiveLab
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    userEmail: String?,
    onSwitchToSignIn: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cloudScenes by viewModel.cloudScenes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = state.renderedBitmap ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                PngExporter.writeToUri(context, uri, bmp).fold(
                    onSuccess = { viewModel.postMessage("Exported PNG render") },
                    onFailure = { viewModel.postMessage("PNG export failed: ${it.localizedMessage}") }
                )
            }
        }
    }

    // Zero-permission Android Storage Access Framework picker for Wavefront .OBJ 3D meshes
    val objImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    val displayName = try {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) c.getString(0) else null
                        }
                    } catch (_: Exception) {
                        null
                    } ?: "Imported.obj"
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ObjMeshParser.parseStream(stream, displayName)
                    } ?: Result.failure(IllegalStateException("Unable to read selected file"))
                }
                parsed.fold(
                    onSuccess = { mesh -> viewModel.addMeshObject(mesh) },
                    onFailure = { err -> viewModel.postMessage(err.localizedMessage ?: "Invalid .OBJ file") }
                )
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val handleExportPng: () -> Unit = {
        val bmp = state.renderedBitmap
        if (bmp == null) {
            viewModel.postMessage("Render the scene first to export PNG")
        } else {
            scope.launch {
                PngExporter.saveToGalleryIfSupported(context, bmp, state.scene.name).fold(
                    onSuccess = { savedDirectly ->
                        if (savedDirectly) {
                            viewModel.postMessage("Saved PNG to Pictures/Bryce3DStudio")
                        } else {
                            val safe = state.scene.name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "bryce_render" }
                            safExportLauncher.launch("$safe.png")
                        }
                    },
                    onFailure = { err ->
                        viewModel.postMessage(err.localizedMessage ?: "Export failed")
                    }
                )
            }
        }
    }

    val handleSharePng: () -> Unit = {
        val bmp = state.renderedBitmap
        if (bmp == null) {
            viewModel.postMessage("Render the scene first to share PNG")
        } else {
            scope.launch {
                PngExporter.createShareIntent(context, bmp, state.scene.name).fold(
                    onSuccess = { intent ->
                        runCatching { context.startActivity(intent) }.onFailure {
                            viewModel.postMessage("No app available to share PNG")
                        }
                    },
                    onFailure = { err -> viewModel.postMessage(err.localizedMessage ?: "Share failed") }
                )
            }
        }
    }

    Scaffold(
        containerColor = BryceChromeBase,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BryceChromeBase)
                .padding(innerPadding)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 4.dp)
            ) {
                val isWide = maxWidth >= 640.dp

                // Authentic Classic Bryce 3D Workspace Architecture:
                // Top Sculpted Arch Shelf (Create / Edit / Sky & Fog)
                // Below: Iconic Left Vertical Control Column + Wide Drafting Viewport
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    PaletteDeck(
                        state = state,
                        isOfflineMode = viewModel.isOfflineMode,
                        onSelectPalette = viewModel::selectPalette,
                        onAddObject = viewModel::addObject,
                        onOpenLab = viewModel::openLab,
                        onSaveCloud = { viewModel.saveSceneToCloud(false) },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onLandObject = viewModel::landSelectedObject,
                        onRandomizeObject = viewModel::randomizeSelectedObject,
                        onSetPosition = viewModel::setSelectedPosition,
                        onSetScale = viewModel::setSelectedScale,
                        onSetRotation = viewModel::setSelectedRotation,
                        onToggleScaleLock = viewModel::toggleUniformScaleLock,
                        onSetBoolean = viewModel::setSelectedBoolean,
                        onSetMetaball = viewModel::setSelectedMetaball,
                        onApplySkyPreset = viewModel::applySkyPreset,
                        onUpdateSky = viewModel::updateSky
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        ClassicBryceLeftColumn(
                            state = state,
                            isWide = isWide,
                            onRenderClick = {
                                if (state.isRendering) viewModel.stopRender() else viewModel.startProgressiveRender()
                            },
                            onCycleQuality = viewModel::cycleRenderQuality,
                            onToggleOverlay = viewModel::toggleWireframeRenderOverlay,
                            onOrbit = { dx, dy -> viewModel.orbitCamera(dx * 0.7f, dy * 0.55f) },
                            onDolly = viewModel::dollyCamera,
                            onFocusSelected = viewModel::focusCameraOnSelected,
                            onResetCamera = viewModel::resetCamera,
                            onSelectView = viewModel::setCameraViewMode,
                            onCycleView = viewModel::cycleCameraViewMode,
                            onTapMemoryDot = viewModel::tapCameraMemory,
                            onLongPressMemoryDot = viewModel::overwriteOrClearCameraMemory,
                            modifier = Modifier
                                .width(if (isWide) 144.dp else 88.dp)
                                .fillMaxHeight()
                        )

                        ViewportCanvas(
                            state = state,
                            onTapSelect = viewModel::selectObject,
                            onOrbitDrag = viewModel::orbitCamera,
                            onMoveObjectDrag = viewModel::nudgeSelectedPositionByScreenDrag,
                            onPinchZoom = viewModel::dollyCamera,
                            onToggleDragMode = viewModel::toggleDragMode,
                            onToggleViewportStyle = viewModel::toggleViewportStyle,
                            onCycleViewMode = viewModel::cycleCameraViewMode,
                            onOpenAttributesLab = { viewModel.openLab(ActiveLab.ATTRIBUTES) },
                            onOpenMaterialLab = { viewModel.openLab(ActiveLab.MATERIAL_LAB) },
                            onOpenTerrainLab = { viewModel.openLab(ActiveLab.TERRAIN_LAB) },
                            onOpenTreeLab = { viewModel.openLab(ActiveLab.TREE_LAB) },
                            onLandSelected = viewModel::landSelectedObject,
                            onDuplicateSelected = viewModel::duplicateSelectedObject,
                            onDeleteSelected = viewModel::deleteSelectedObject,
                            onToggleRenderOverlay = viewModel::toggleWireframeRenderOverlay,
                            onExportPng = handleExportPng,
                            onSharePng = handleSharePng,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    // Classic Bryce Bottom Collapsible Keyframe Timeline Scrubber
                    AnimationTimelineBar(
                        animation = state.scene.animation,
                        currentTimeSec = state.currentTimeSec,
                        isExpanded = state.isTimelineOpen,
                        isPlaying = state.isPlayingAnimation,
                        loopEnabled = state.loopAnimation,
                        onToggleExpanded = viewModel::toggleTimeline,
                        onTogglePlay = viewModel::togglePlayAnimation,
                        onToggleLoop = viewModel::toggleLoopAnimation,
                        onScrub = viewModel::scrubTimeline,
                        onAddKeyframe = viewModel::addKeyframeAtCurrentTime,
                        onRemoveKeyframe = viewModel::deleteNearestKeyframe,
                        onClearKeyframes = viewModel::clearAllKeyframes,
                        onCycleDuration = {
                            val next = when {
                                state.scene.animation.durationSec < 5f -> 8f
                                state.scene.animation.durationSec < 10f -> 12f
                                else -> 4f
                            }
                            viewModel.setAnimationDuration(next)
                        },
                        onLoadDemoAnimation = viewModel::loadTurntableDemoAnimation
                    )
                }
            }

            // Classic Bryce Full-Screen Sculpted Lab Modals
            when (state.activeLab) {
                ActiveLab.NEW_SCENE -> {
                    NewSceneModal(
                        currentSceneName = state.scene.name,
                        objectCount = state.scene.objects.size,
                        hasRenderedImage = state.renderedBitmap != null,
                        isOfflineMode = viewModel.isOfflineMode,
                        onSceneNameChange = viewModel::updateSceneName,
                        onCreateBlankScene = viewModel::createNewScene,
                        onLoadTemplate = viewModel::loadTemplate,
                        onSaveScene = { viewModel.saveSceneToCloud(false) },
                        onSaveAsCopy = { viewModel.saveSceneToCloud(true) },
                        onCloneAsUnsaved = viewModel::duplicateCurrentSceneAsNew,
                        onOpenSceneLibrary = { viewModel.openLab(ActiveLab.SCENE_LIBRARY) },
                        onOpenObjImport = { viewModel.openLab(ActiveLab.MESH_IMPORT) },
                        onExportPng = {
                            if (state.renderedBitmap != null) handleExportPng()
                            else viewModel.startProgressiveRender()
                        },
                        onClearObjects = viewModel::clearSceneObjects,
                        onOpenHelp = { viewModel.openHelp(1) },
                        onDismiss = viewModel::closeLab
                    )
                }
                ActiveLab.ATTRIBUTES -> {
                    val sel = state.selectedObject
                    if (sel != null) {
                        AttributesLabModal(
                            obj = sel,
                            uniformScaleLock = state.uniformScaleLock,
                            onRename = viewModel::renameSelectedObject,
                            onSetPosition = viewModel::setSelectedPosition,
                            onSetScale = viewModel::setSelectedScale,
                            onSetRotation = viewModel::setSelectedRotation,
                            onToggleScaleLock = viewModel::toggleUniformScaleLock,
                            onSetBoolean = viewModel::setSelectedBoolean,
                            onSetMetaball = viewModel::setSelectedMetaball,
                            onSetLightIntensity = viewModel::setSelectedLightIntensity,
                            onSetLightColor = { col -> viewModel.updateSelectedMaterial { it.copy(diffuseColor = col) } },
                            onLandObject = viewModel::landSelectedObject,
                            onRandomize = viewModel::randomizeSelectedObject,
                            onResetTransform = viewModel::resetSelectedTransform,
                            onDuplicate = viewModel::duplicateSelectedObject,
                            onDelete = viewModel::deleteSelectedObject,
                            onDismiss = viewModel::closeLab
                        )
                    }
                }
                ActiveLab.TERRAIN_LAB -> {
                    val sel = state.selectedObject
                    if (sel != null && sel.type.isHeightfield()) {
                        TerrainLabModal(
                            terrainName = sel.name,
                            terrainData = sel.terrainData ?: TerrainData(),
                            isSymmetricalLattice = sel.type == ObjectType.LATTICE,
                            onGeneratePreset = viewModel::generateTerrainForSelected,
                            onApplyFilter = viewModel::applyTerrainFilter,
                            onPaintBrush = viewModel::paintTerrainBrush,
                            onDismiss = viewModel::closeLab
                        )
                    }
                }
                ActiveLab.TREE_LAB -> {
                    val sel = state.selectedObject
                    if (sel != null && sel.type == ObjectType.TREE) {
                        TreeLabModal(
                            treeObject = sel,
                            onUpdateTree = viewModel::updateSelectedTree,
                            onRandomizeSeed = viewModel::randomizeSelectedTreeSeed,
                            onDismiss = viewModel::closeLab
                        )
                    }
                }
                ActiveLab.MESH_IMPORT -> {
                    MeshImportModal(
                        onPickObjFile = { objImportLauncher.launch(arrayOf("*/*")) },
                        onSelectBuiltInMesh = viewModel::addMeshObject,
                        onDismiss = viewModel::closeLab
                    )
                }
                ActiveLab.MATERIAL_LAB -> {
                    val sel = state.selectedObject
                    if (sel != null) {
                        MaterialLabModal(
                            objectName = sel.name,
                            material = sel.material,
                            previewBitmap = state.materialPreviewBitmap,
                            onUpdateMaterial = viewModel::updateSelectedMaterial,
                            onApplyPreset = viewModel::applyMaterialPreset,
                            onOpenMoreTextures = { viewModel.openHelp(0) },
                            onDismiss = viewModel::closeLab
                        )
                    }
                }
                ActiveLab.SKY_LAB -> {
                    SkyLabModal(
                        sky = state.scene.sky,
                        onUpdateSky = viewModel::updateSky,
                        onApplyPreset = viewModel::applySkyPreset,
                        onDismiss = viewModel::closeLab
                    )
                }
                ActiveLab.SCENE_LIBRARY -> {
                    CloudSceneLibraryModal(
                        currentSceneName = state.scene.name,
                        hasCloudId = state.scene.cloudId != null,
                        isSaving = state.isSavingCloud,
                        isOfflineMode = viewModel.isOfflineMode,
                        userEmail = userEmail,
                        scenesState = cloudScenes,
                        onSceneNameChange = viewModel::updateSceneName,
                        onSaveCurrent = viewModel::saveSceneToCloud,
                        onLoadScene = viewModel::loadCloudScene,
                        onRenameScene = viewModel::renameCloudScene,
                        onDeleteScene = viewModel::deleteCloudScene,
                        onLoadTemplate = viewModel::loadTemplate,
                        onNewScene = { viewModel.openLab(ActiveLab.NEW_SCENE) },
                        onSignOut = {
                            viewModel.stopRender()
                            signOutFromStudio(credentialManager, scope)
                        },
                        onSwitchToSignIn = {
                            viewModel.stopRender()
                            viewModel.closeLab()
                            onSwitchToSignIn()
                        },
                        onDismiss = viewModel::closeLab
                    )
                }
                ActiveLab.OBJECTS_SHEET -> {
                    SceneObjectsModal(
                        objects = state.scene.objects,
                        selectedObjectId = state.selectedObjectId,
                        onSelect = viewModel::selectObject,
                        onDismiss = viewModel::closeLab
                    )
                }
                ActiveLab.HELP -> {
                    val tab = HelpTab.entries.getOrElse(state.helpTabIndex) { HelpTab.TEXTURES }
                    HelpResourcesModal(
                        initialTab = tab,
                        onMessage = viewModel::postMessage,
                        onDismiss = viewModel::closeLab
                    )
                }
                ActiveLab.NONE -> Unit
            }
        }
    }
}

/**
 * The Legendary Left-Side Vertical Bryce 3D Control Column!
 * Houses (top to bottom):
 * 1. Live Nano-Preview Window
 * 2. 5 Camera Memory Dots (tap to save/recall, long-press to clear)
 * 3. Sculpted Brushed-Chrome Camera Trackball
 * 4. Camera Dolly / Focus / Reset Tripod
 * 5. Giant Pearl/Crystal Render Sphere + Render Quality selector
 * 6. Camera View Mode selector
 */
@Composable
private fun ClassicBryceLeftColumn(
    state: StudioUiState,
    isWide: Boolean,
    onRenderClick: () -> Unit,
    onCycleQuality: () -> Unit,
    onToggleOverlay: () -> Unit,
    onOrbit: (Float, Float) -> Unit,
    onDolly: (Float) -> Unit,
    onFocusSelected: () -> Unit,
    onResetCamera: () -> Unit,
    onSelectView: (CameraViewMode) -> Unit,
    onCycleView: () -> Unit,
    onTapMemoryDot: (Int) -> Unit,
    onLongPressMemoryDot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    MetallicPanel(cornerRadius = 6.dp, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 6.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWide) 8.dp else 5.dp, vertical = 6.dp)
        ) {
            // 1. Live Nano-Preview Thumbnail
            NanoPreviewBox(
                bitmap = state.nanoPreviewBitmap,
                showRenderOverlay = state.showRenderOverlay,
                onClick = onToggleOverlay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWide) 86.dp else 60.dp)
            )

            // 2. Classic Bryce 5 Camera Memory Dots!
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "MEM",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = BryceEngravedSubtle
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isWide) 5.dp else 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.cameraMemories.forEachIndexed { idx, cam ->
                        BryceMemoryDot(
                            slotNumber = idx + 1,
                            isSaved = cam != null,
                            isActive = state.activeCameraSlot == idx,
                            onTap = { onTapMemoryDot(idx) },
                            onLongPress = { onLongPressMemoryDot(idx) }
                        )
                    }
                }
            }

            // 3. Classic Brushed-Chrome Camera Trackball
            BryceTrackball(
                label = "TRACKBALL",
                accentColor = BryceCyan,
                indicatorYawDeg = state.scene.camera.yawDeg,
                indicatorPitchDeg = state.scene.camera.pitchDeg,
                size = if (isWide) 74.dp else 58.dp,
                testTag = "camera_trackball",
                onDragDelta = onOrbit
            )

            // 4. Classic Bryce Camera Tripod (Dolly + / -, Focus, Reset)
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BryceToolPill(
                    label = "",
                    icon = Icons.Filled.Add,
                    accent = BryceCyan,
                    testTag = "camera_zoom_in",
                    onClick = { onDolly(1.18f) },
                    modifier = Modifier.weight(1f)
                )
                BryceToolPill(
                    label = "",
                    icon = Icons.Filled.Remove,
                    accent = BryceCyan,
                    testTag = "camera_zoom_out",
                    onClick = { onDolly(0.84f) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BryceToolPill(
                    label = "",
                    icon = Icons.Filled.CenterFocusStrong,
                    accent = BryceEmerald,
                    testTag = "camera_focus_selected",
                    onClick = onFocusSelected,
                    modifier = Modifier.weight(1f)
                )
                BryceToolPill(
                    label = "",
                    icon = Icons.Filled.RestartAlt,
                    accent = BryceAmber,
                    testTag = "camera_reset_button",
                    onClick = onResetCamera,
                    modifier = Modifier.weight(1f)
                )
            }

            // 5. The Iconic Giant Bryce Render Sphere + Quality Cycler
            BryceRenderOrb(
                isRendering = state.isRendering,
                progress = state.renderProgress,
                size = if (isWide) 74.dp else 60.dp,
                onClick = onRenderClick
            )
            BryceToolPill(
                label = state.renderQuality.label,
                accent = BryceAmber,
                selected = false,
                testTag = "render_quality_cycle",
                onClick = onCycleQuality,
                modifier = Modifier.fillMaxWidth()
            )

            // 6. Camera View Selector (Full List on Wide, Compact Cycler on Phone)
            if (isWide) {
                Text(
                    text = "CAMERA VIEW",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                CameraViewMode.entries.forEach { mode ->
                    BryceToolPill(
                        label = mode.label,
                        accent = BryceCyan,
                        selected = state.scene.camera.viewMode == mode,
                        testTag = "cam_view_${mode.name.lowercase()}",
                        onClick = { onSelectView(mode) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                BryceToolPill(
                    label = state.scene.camera.viewMode.label,
                    accent = BryceCyan,
                    selected = true,
                    testTag = "cam_view_cycle",
                    onClick = onCycleView,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun NanoPreviewBox(
    bitmap: Bitmap?,
    showRenderOverlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RecessedWell(
        cornerRadius = 4.dp,
        accentBorder = if (showRenderOverlay) BryceAmber else BryceBevelShadow,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("nano_preview_box")
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Live Nano-Preview raytraced thumbnail. Tap to toggle render view.",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("NANO", style = MaterialTheme.typography.labelSmall, color = TitaniumWhite)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(GunmetalVoid.copy(alpha = 0.78f))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Icon(
                imageVector = if (showRenderOverlay) Icons.Filled.GridOn else Icons.Filled.Visibility,
                contentDescription = null,
                tint = BryceEmerald,
                modifier = Modifier.size(10.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = "NANO",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = TitaniumWhite
            )
        }
    }
}
