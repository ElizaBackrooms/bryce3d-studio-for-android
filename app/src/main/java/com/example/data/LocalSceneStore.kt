package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.engine.AnimationTrack
import com.example.engine.BooleanRole
import com.example.engine.BryceScene
import com.example.engine.CameraState
import com.example.engine.CameraViewMode
import com.example.engine.MaterialSpec
import com.example.engine.ObjMeshParser
import com.example.engine.ObjectType
import com.example.engine.SceneKeyframe
import com.example.engine.SceneObject
import com.example.engine.SkySettings
import com.example.engine.TerrainData
import com.example.engine.TerrainGenerator
import com.example.engine.TerrainPresetType
import com.example.engine.TextureType
import com.example.engine.TransformSnapshot
import com.example.engine.TreeSpec
import com.example.engine.TreeSpecies
import com.example.engine.Vec3
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

interface SceneStore {
    val isCloudBacked: Boolean
    fun observeScenes(): Flow<List<CloudSceneEntry>>
    suspend fun saveScene(scene: BryceScene, thumbnail: Bitmap?, asNewCopy: Boolean = false): Result<String>
    suspend fun renameScene(sceneId: String, newName: String): Result<Unit>
    suspend fun deleteScene(sceneId: String): Result<Unit>
}

/**
 * Authenticated Cloud Firestore implementation bound to a verified Firebase UID.
 */
class CloudSceneStore(
    private val repository: SceneRepository,
    private val userId: String
) : SceneStore {
    override val isCloudBacked: Boolean = true

    override fun observeScenes(): Flow<List<CloudSceneEntry>> = repository.observeScenes(userId)

    override suspend fun saveScene(scene: BryceScene, thumbnail: Bitmap?, asNewCopy: Boolean): Result<String> =
        repository.saveScene(userId, scene, thumbnail, asNewCopy)

    override suspend fun renameScene(sceneId: String, newName: String): Result<Unit> =
        repository.renameScene(userId, sceneId, newName)

    override suspend fun deleteScene(sceneId: String): Result<Unit> =
        repository.deleteScene(userId, sceneId)
}

/**
 * 100% Offline, zero-permission on-device scene store persisted inside app-private filesDir.
 * Makes zero network or Firestore calls.
 */
class LocalSceneStore(context: Context) : SceneStore {
    override val isCloudBacked: Boolean = false

    private val scenesDir = File(context.applicationContext.filesDir, "offline_scenes").apply { mkdirs() }
    private val _scenes = MutableStateFlow<List<CloudSceneEntry>>(loadAllSync())

    override fun observeScenes(): Flow<List<CloudSceneEntry>> = _scenes.asStateFlow()

    override suspend fun saveScene(scene: BryceScene, thumbnail: Bitmap?, asNewCopy: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val cleanName = scene.name.trim()
                require(cleanName.isNotEmpty() && cleanName.length <= SceneFirestoreMapper.MAX_NAME_LEN) {
                    "Scene name must be 1 to ${SceneFirestoreMapper.MAX_NAME_LEN} characters."
                }
                val id = if (!asNewCopy && !scene.cloudId.isNullOrBlank()) {
                    sanitizeId(scene.cloudId)
                } else {
                    "local_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                }
                val nowMs = System.currentTimeMillis()
                val existingFile = File(scenesDir, "$id.json")
                val createdMs = if (existingFile.exists()) {
                    try {
                        JSONObject(existingFile.readText()).optLong("createdAtMs", nowMs)
                    } catch (_: Exception) {
                        nowMs
                    }
                } else {
                    nowMs
                }

                val json = encodeSceneJson(
                    id = id,
                    scene = scene.copy(cloudId = id, name = cleanName),
                    thumbnail = thumbnail,
                    createdAtMs = createdMs,
                    updatedAtMs = nowMs
                )
                existingFile.writeText(json.toString())
                _scenes.value = loadAllSync()
                Result.success(id)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun renameScene(sceneId: String, newName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val cleanId = sanitizeId(sceneId)
                val trimmed = newName.trim()
                require(trimmed.isNotEmpty() && trimmed.length <= SceneFirestoreMapper.MAX_NAME_LEN) {
                    "Scene name must be 1 to ${SceneFirestoreMapper.MAX_NAME_LEN} characters."
                }
                val file = File(scenesDir, "$cleanId.json")
                if (!file.exists()) {
                    return@withContext Result.failure(IllegalArgumentException("Local scene not found"))
                }
                val obj = JSONObject(file.readText())
                obj.put("name", trimmed)
                obj.put("updatedAtMs", System.currentTimeMillis())
                file.writeText(obj.toString())
                _scenes.value = loadAllSync()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun deleteScene(sceneId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val cleanId = sanitizeId(sceneId)
                val file = File(scenesDir, "$cleanId.json")
                if (file.exists()) {
                    file.delete()
                }
                _scenes.value = loadAllSync()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "local_scene" }

    private fun loadAllSync(): List<CloudSceneEntry> {
        val files = scenesDir.listFiles { f -> f.isFile && f.extension == "json" } ?: return emptyList()
        return files.mapNotNull { file ->
            try {
                decodeSceneJson(JSONObject(file.readText()))
            } catch (_: Exception) {
                null
            }
        }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
    }

    private fun encodeSceneJson(
        id: String,
        scene: BryceScene,
        thumbnail: Bitmap?,
        createdAtMs: Long,
        updatedAtMs: Long
    ): JSONObject {
        val root = JSONObject()
        root.put("id", id)
        root.put("name", scene.name)
        root.put("createdAtMs", createdAtMs)
        root.put("updatedAtMs", updatedAtMs)
        SceneFirestoreMapper.encodeThumbnail(thumbnail)?.let { root.put("thumbnailBase64", it) }

        val cam = JSONObject().apply {
            put("tx", scene.camera.target.x.toDouble())
            put("ty", scene.camera.target.y.toDouble())
            put("tz", scene.camera.target.z.toDouble())
            put("yaw", scene.camera.yawDeg.toDouble())
            put("pitch", scene.camera.pitchDeg.toDouble())
            put("distance", scene.camera.distance.toDouble())
            put("fov", scene.camera.fovDeg.toDouble())
            put("viewMode", scene.camera.viewMode.name)
        }
        root.put("camera", cam)

        val sky = JSONObject().apply {
            put("name", scene.sky.name)
            put("sunAzimuth", scene.sky.sunAzimuthDeg.toDouble())
            put("sunElevation", scene.sky.sunElevationDeg.toDouble())
            put("zenithColor", scene.sky.zenithColor)
            put("horizonColor", scene.sky.horizonColor)
            put("hazeDensity", scene.sky.hazeDensity.toDouble())
            put("fogDensity", scene.sky.fogDensity.toDouble())
            put("fogColor", scene.sky.fogColor)
            put("cloudCover", scene.sky.cloudCover.toDouble())
            put("cloudAltitude", scene.sky.cloudAltitude.toDouble())
            put("sunGlow", scene.sky.sunGlow.toDouble())
            put("starsEnabled", scene.sky.starsEnabled)
        }
        root.put("sky", sky)

        val objs = JSONArray()
        for (o in scene.objects.take(SceneFirestoreMapper.MAX_OBJECTS)) {
            val mat = JSONObject().apply {
                put("name", o.material.name)
                put("diffuseColor", o.material.diffuseColor)
                put("secondaryColor", o.material.secondaryColor)
                put("ambient", o.material.ambient.toDouble())
                put("specular", o.material.specular.toDouble())
                put("shininess", o.material.shininess.toDouble())
                put("reflectivity", o.material.reflectivity.toDouble())
                put("transparency", o.material.transparency.toDouble())
                put("ior", o.material.ior.toDouble())
                put("textureType", o.material.textureType.name)
                put("textureScale", o.material.textureScale.toDouble())
                put("bumpStrength", o.material.bumpStrength.toDouble())
            }
            val jo = JSONObject().apply {
                put("objId", o.id)
                put("name", o.name)
                put("type", o.type.name)
                put("px", o.position.x.toDouble())
                put("py", o.position.y.toDouble())
                put("pz", o.position.z.toDouble())
                put("sx", o.scale.x.toDouble())
                put("sy", o.scale.y.toDouble())
                put("sz", o.scale.z.toDouble())
                put("rx", o.rotation.x.toDouble())
                put("ry", o.rotation.y.toDouble())
                put("rz", o.rotation.z.toDouble())
                put("booleanRole", o.booleanRole.name)
                put("booleanGroupId", o.booleanGroupId)
                put("metaballGroupId", o.metaballGroupId)
                put("metaballInfluence", o.metaballInfluence.toDouble())
                put("lightIntensity", o.lightIntensity.toDouble())
                put("material", mat)
                o.terrainData?.let { td ->
                    put("terrainPreset", td.presetType.name)
                    put("terrainSeed", td.seed)
                    put("terrainHeightmap", TerrainGenerator.encodeToBase64(td.heights))
                }
                o.treeSpec?.let { ts ->
                    put("treeSpec", JSONObject().apply {
                        put("species", ts.species.name)
                        put("seed", ts.seed)
                        put("trunkThickness", ts.trunkThickness.toDouble())
                        put("branchiness", ts.branchiness.toDouble())
                        put("gravity", ts.gravity.toDouble())
                        put("foliageDensity", ts.foliageDensity.toDouble())
                        put("foliageScale", ts.foliageScale.toDouble())
                        put("trunkColor", ts.trunkColor)
                        put("foliageColor", ts.foliageColor)
                    })
                }
                o.meshData?.let { md ->
                    put("meshName", md.sourceName)
                    put("meshB64", ObjMeshParser.encodeToBase64(md))
                }
            }
            objs.put(jo)
        }
        root.put("objects", objs)

        val animJson = JSONObject().apply {
            put("durationSec", scene.animation.durationSec.toDouble())
            val kfsArr = JSONArray()
            for (kf in scene.animation.keyframes.take(32)) {
                val kfObj = JSONObject().apply {
                    put("t", kf.timeSec.toDouble())
                    put("tx", kf.camera.target.x.toDouble())
                    put("ty", kf.camera.target.y.toDouble())
                    put("tz", kf.camera.target.z.toDouble())
                    put("yaw", kf.camera.yawDeg.toDouble())
                    put("pitch", kf.camera.pitchDeg.toDouble())
                    put("dist", kf.camera.distance.toDouble())
                    put("fov", kf.camera.fovDeg.toDouble())
                    put("sunAz", kf.sunAzimuthDeg.toDouble())
                    put("sunEl", kf.sunElevationDeg.toDouble())
                    val objsMap = JSONObject()
                    for ((oid, tr) in kf.objectTransforms) {
                        objsMap.put(oid, JSONArray().apply {
                            put(tr.position.x.toDouble()); put(tr.position.y.toDouble()); put(tr.position.z.toDouble())
                            put(tr.scale.x.toDouble()); put(tr.scale.y.toDouble()); put(tr.scale.z.toDouble())
                            put(tr.rotation.x.toDouble()); put(tr.rotation.y.toDouble()); put(tr.rotation.z.toDouble())
                        })
                    }
                    put("objs", objsMap)
                }
                kfsArr.put(kfObj)
            }
            put("keyframes", kfsArr)
        }
        root.put("animation", animJson)
        return root
    }

    private fun decodeSceneJson(root: JSONObject): CloudSceneEntry {
        val id = root.optString("id", "local_scene")
        val name = root.optString("name", "Untitled Scene").ifBlank { "Untitled Scene" }
        val createdAtMs = root.optLong("createdAtMs", System.currentTimeMillis())
        val updatedAtMs = root.optLong("updatedAtMs", createdAtMs)
        val thumbB64 = root.optString("thumbnailBase64", "").ifBlank { null }

        val camObj = root.optJSONObject("camera") ?: JSONObject()
        val camera = CameraState(
            target = Vec3(
                camObj.optDouble("tx", 0.0).toFloat(),
                camObj.optDouble("ty", 1.1).toFloat(),
                camObj.optDouble("tz", 0.0).toFloat()
            ),
            yawDeg = camObj.optDouble("yaw", -24.0).toFloat(),
            pitchDeg = camObj.optDouble("pitch", 16.0).toFloat(),
            distance = camObj.optDouble("distance", 10.5).toFloat().coerceIn(2f, 40f),
            fovDeg = camObj.optDouble("fov", 46.0).toFloat().coerceIn(24f, 85f),
            viewMode = enumValues<CameraViewMode>().firstOrNull { it.name == camObj.optString("viewMode") }
                ?: CameraViewMode.DIRECTOR
        )

        val skyObj = root.optJSONObject("sky") ?: JSONObject()
        val sky = SkySettings(
            name = skyObj.optString("name", "Golden Sunset").ifBlank { "Custom Sky" },
            sunAzimuthDeg = skyObj.optDouble("sunAzimuth", -32.0).toFloat(),
            sunElevationDeg = skyObj.optDouble("sunElevation", 16.0).toFloat(),
            zenithColor = skyObj.optLong("zenithColor", 0xFF0D2847),
            horizonColor = skyObj.optLong("horizonColor", 0xFFF2994A),
            hazeDensity = skyObj.optDouble("hazeDensity", 0.36).toFloat(),
            fogDensity = skyObj.optDouble("fogDensity", 0.016).toFloat(),
            fogColor = skyObj.optLong("fogColor", 0xFFD8885C),
            cloudCover = skyObj.optDouble("cloudCover", 0.48).toFloat(),
            cloudAltitude = skyObj.optDouble("cloudAltitude", 1.0).toFloat(),
            sunGlow = skyObj.optDouble("sunGlow", 1.25).toFloat(),
            starsEnabled = skyObj.optBoolean("starsEnabled", false)
        )

        val objsArr = root.optJSONArray("objects") ?: JSONArray()
        val objects = mutableListOf<SceneObject>()
        for (i in 0 until objsArr.length()) {
            val jo = objsArr.optJSONObject(i) ?: continue
            val type = enumValues<ObjectType>().firstOrNull { it.name == jo.optString("type") } ?: ObjectType.SPHERE
            val role = enumValues<BooleanRole>().firstOrNull { it.name == jo.optString("booleanRole") } ?: BooleanRole.NEUTRAL
            val matObj = jo.optJSONObject("material") ?: JSONObject()
            val mat = MaterialSpec(
                name = matObj.optString("name", "Custom").ifBlank { "Custom" },
                diffuseColor = matObj.optLong("diffuseColor", 0xFF8EA8C3),
                secondaryColor = matObj.optLong("secondaryColor", 0xFF1F2A38),
                ambient = matObj.optDouble("ambient", 0.16).toFloat(),
                specular = matObj.optDouble("specular", 0.65).toFloat(),
                shininess = matObj.optDouble("shininess", 48.0).toFloat(),
                reflectivity = matObj.optDouble("reflectivity", 0.25).toFloat(),
                transparency = matObj.optDouble("transparency", 0.0).toFloat(),
                ior = matObj.optDouble("ior", 1.45).toFloat(),
                textureType = enumValues<TextureType>().firstOrNull { it.name == matObj.optString("textureType") }
                    ?: TextureType.SOLID,
                textureScale = matObj.optDouble("textureScale", 1.5).toFloat(),
                bumpStrength = matObj.optDouble("bumpStrength", 0.0).toFloat()
            )
            val terrainData = if (type.isHeightfield()) {
                val preset = enumValues<TerrainPresetType>().firstOrNull { it.name == jo.optString("terrainPreset") }
                    ?: TerrainPresetType.RIDGED_ALPINE
                val seed = jo.optInt("terrainSeed", 42)
                val b64 = jo.optString("terrainHeightmap", "").ifBlank { null }
                val heights = b64?.let { TerrainGenerator.decodeFromBase64(it) } ?: TerrainGenerator.generate(preset, seed)
                TerrainData(TerrainGenerator.RESOLUTION, heights, preset, seed)
            } else null

            val treeSpec = if (type == ObjectType.TREE) {
                val ts = jo.optJSONObject("treeSpec") ?: JSONObject()
                TreeSpec(
                    species = enumValues<TreeSpecies>().firstOrNull { it.name == ts.optString("species") }
                        ?: TreeSpecies.ALPINE_PINE,
                    seed = ts.optInt("seed", 101),
                    trunkThickness = ts.optDouble("trunkThickness", 0.22).toFloat(),
                    branchiness = ts.optDouble("branchiness", 0.65).toFloat(),
                    gravity = ts.optDouble("gravity", 0.15).toFloat(),
                    foliageDensity = ts.optDouble("foliageDensity", 0.72).toFloat(),
                    foliageScale = ts.optDouble("foliageScale", 0.52).toFloat(),
                    trunkColor = ts.optLong("trunkColor", 0xFF5C4033),
                    foliageColor = ts.optLong("foliageColor", 0xFF2E6F40)
                )
            } else null

            val meshData = if (type == ObjectType.MESH) {
                val meshName = jo.optString("meshName", "OBJ Mesh").ifBlank { "OBJ Mesh" }
                val b64 = jo.optString("meshB64", "").ifBlank { null }
                b64?.let { ObjMeshParser.decodeFromBase64(it, meshName) } ?: ObjMeshParser.createIcosahedronMesh()
            } else null

            objects.add(
                SceneObject(
                    id = jo.optString("objId").ifBlank { "obj_${UUID.randomUUID().toString().take(8)}" },
                    name = jo.optString("name").ifBlank { type.label },
                    type = type,
                    position = Vec3(
                        jo.optDouble("px", 0.0).toFloat(),
                        jo.optDouble("py", 1.0).toFloat(),
                        jo.optDouble("pz", 0.0).toFloat()
                    ),
                    scale = Vec3(
                        jo.optDouble("sx", 1.0).toFloat(),
                        jo.optDouble("sy", 1.0).toFloat(),
                        jo.optDouble("sz", 1.0).toFloat()
                    ),
                    rotation = Vec3(
                        jo.optDouble("rx", 0.0).toFloat(),
                        jo.optDouble("ry", 0.0).toFloat(),
                        jo.optDouble("rz", 0.0).toFloat()
                    ),
                    booleanRole = role,
                    booleanGroupId = jo.optInt("booleanGroupId", 0),
                    material = mat,
                    terrainData = terrainData,
                    treeSpec = treeSpec,
                    meshData = meshData,
                    metaballGroupId = jo.optInt("metaballGroupId", 1).coerceIn(1, 4),
                    metaballInfluence = jo.optDouble("metaballInfluence", 1.15).toFloat().coerceIn(0.4f, 2.5f),
                    lightIntensity = jo.optDouble("lightIntensity", 1.5).toFloat()
                )
            )
        }

        val animObj = root.optJSONObject("animation")
        val animation = if (animObj != null) {
            val dur = animObj.optDouble("durationSec", 4.0).toFloat().coerceIn(1f, 30f)
            val kfsArr = animObj.optJSONArray("keyframes") ?: JSONArray()
            val kfs = mutableListOf<SceneKeyframe>()
            for (k in 0 until kfsArr.length()) {
                val ko = kfsArr.optJSONObject(k) ?: continue
                val objsMap = ko.optJSONObject("objs")
                val trMap = mutableMapOf<String, TransformSnapshot>()
                if (objsMap != null) {
                    val keys = objsMap.keys()
                    while (keys.hasNext()) {
                        val oid = keys.next()
                        val arr = objsMap.optJSONArray(oid) ?: continue
                        if (arr.length() >= 9) {
                            trMap[oid] = TransformSnapshot(
                                position = Vec3(arr.optDouble(0).toFloat(), arr.optDouble(1).toFloat(), arr.optDouble(2).toFloat()),
                                scale = Vec3(arr.optDouble(3, 1.0).toFloat(), arr.optDouble(4, 1.0).toFloat(), arr.optDouble(5, 1.0).toFloat()),
                                rotation = Vec3(arr.optDouble(6).toFloat(), arr.optDouble(7).toFloat(), arr.optDouble(8).toFloat())
                            )
                        }
                    }
                }
                kfs.add(
                    SceneKeyframe(
                        timeSec = ko.optDouble("t", 0.0).toFloat().coerceIn(0f, dur),
                        camera = CameraState(
                            target = Vec3(ko.optDouble("tx", 0.0).toFloat(), ko.optDouble("ty", 1.1).toFloat(), ko.optDouble("tz", 0.0).toFloat()),
                            yawDeg = ko.optDouble("yaw", -24.0).toFloat(),
                            pitchDeg = ko.optDouble("pitch", 16.0).toFloat(),
                            distance = ko.optDouble("dist", 10.5).toFloat().coerceIn(2f, 40f),
                            fovDeg = ko.optDouble("fov", 46.0).toFloat().coerceIn(24f, 85f)
                        ),
                        sunAzimuthDeg = ko.optDouble("sunAz", -32.0).toFloat(),
                        sunElevationDeg = ko.optDouble("sunEl", 16.0).toFloat(),
                        objectTransforms = trMap
                    )
                )
            }
            AnimationTrack(durationSec = dur, keyframes = kfs.sortedBy { it.timeSec })
        } else AnimationTrack()

        val scene = BryceScene(
            cloudId = id,
            name = name,
            camera = camera,
            sky = sky,
            objects = objects,
            animation = animation
        )
        return CloudSceneEntry(
            id = id,
            name = name,
            objectCount = objects.size,
            thumbnail = SceneFirestoreMapper.decodeThumbnail(thumbB64),
            updatedAt = Timestamp(Date(updatedAtMs)),
            createdAt = Timestamp(Date(createdAtMs)),
            scene = scene
        )
    }
}
