package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.annotation.Keep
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
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class CloudSceneDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Untitled Scene",
    val objectCount: Long = 0L,
    val camera: Map<String, Any> = emptyMap(),
    val sky: Map<String, Any> = emptyMap(),
    val objects: List<Map<String, Any>> = emptyList(),
    val thumbnailBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudSceneEntry(
    val id: String,
    val name: String,
    val objectCount: Int,
    val thumbnail: Bitmap?,
    val updatedAt: Timestamp?,
    val createdAt: Timestamp?,
    val scene: BryceScene
)

object SceneFirestoreMapper {
    const val MAX_OBJECTS = 64
    const val MAX_NAME_LEN = 80
    const val MAX_THUMB_LEN = 75000

    fun encodeThumbnail(bitmap: Bitmap?): String? {
        if (bitmap == null) return null
        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 76, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= MAX_THUMB_LEN) b64 else null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeThumbnail(b64: String?): Bitmap? {
        if (b64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun toCreateMap(userId: String, scene: BryceScene, thumbnailBitmap: Bitmap?): Map<String, Any> {
        val cleanName = scene.name.trim().ifBlank { "Untitled Scene" }.take(MAX_NAME_LEN)
        val boundedObjects = scene.objects.take(MAX_OBJECTS)
        val encodedObjects = boundedObjects.map { objectToMap(it) }
        val thumb = encodeThumbnail(thumbnailBitmap)

        val raw: Map<String, Any?> = mapOf(
            "userId" to userId,
            "name" to cleanName,
            "objectCount" to encodedObjects.size.toLong(),
            "camera" to cameraToMap(scene.camera, scene.animation),
            "sky" to skyToMap(scene.sky),
            "objects" to encodedObjects,
            "thumbnailBase64" to thumb,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(scene: BryceScene, thumbnailBitmap: Bitmap?): Map<String, Any> {
        val cleanName = scene.name.trim().ifBlank { "Untitled Scene" }.take(MAX_NAME_LEN)
        val boundedObjects = scene.objects.take(MAX_OBJECTS)
        val encodedObjects = boundedObjects.map { objectToMap(it) }
        val thumb = encodeThumbnail(thumbnailBitmap)

        val raw: Map<String, Any?> = mapOf(
            "name" to cleanName,
            "objectCount" to encodedObjects.size.toLong(),
            "camera" to cameraToMap(scene.camera, scene.animation),
            "sky" to skyToMap(scene.sky),
            "objects" to encodedObjects,
            "thumbnailBase64" to thumb,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun fromSnapshot(doc: DocumentSnapshot): CloudSceneEntry? {
        val data = doc.data ?: return null
        val id = doc.id
        val name = (data["name"] as? String)?.ifBlank { "Untitled Scene" } ?: "Untitled Scene"
        val objectCount = (data["objectCount"] as? Number)?.toInt() ?: 0
        val createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val thumbB64 = data["thumbnailBase64"] as? String

        @Suppress("UNCHECKED_CAST")
        val cameraMap = data["camera"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val skyMap = data["sky"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val rawObjects = data["objects"] as? List<Map<String, Any?>> ?: emptyList()

        val objects = rawObjects.map { mapToObject(it) }
        val scene = BryceScene(
            cloudId = id,
            name = name,
            camera = mapToCamera(cameraMap),
            sky = mapToSky(skyMap),
            objects = objects,
            animation = mapToAnimation(cameraMap)
        )
        return CloudSceneEntry(
            id = id,
            name = name,
            objectCount = if (objects.isNotEmpty()) objects.size else objectCount,
            thumbnail = decodeThumbnail(thumbB64),
            updatedAt = updatedAt,
            createdAt = createdAt,
            scene = scene
        )
    }

    private fun cameraToMap(cam: CameraState, anim: AnimationTrack = AnimationTrack()): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "tx" to cam.target.x.toDouble(),
            "ty" to cam.target.y.toDouble(),
            "tz" to cam.target.z.toDouble(),
            "yaw" to cam.yawDeg.toDouble(),
            "pitch" to cam.pitchDeg.toDouble(),
            "distance" to cam.distance.toDouble(),
            "fov" to cam.fovDeg.toDouble(),
            "viewMode" to cam.viewMode.name,
            "animDuration" to anim.durationSec.toDouble()
        )
        if (anim.keyframes.isNotEmpty()) {
            map["animKeyframes"] = anim.keyframes.take(24).map { kf ->
                val trMap = kf.objectTransforms.entries.take(MAX_OBJECTS).associate { (objId, tr) ->
                    objId to listOf(
                        tr.position.x.toDouble(), tr.position.y.toDouble(), tr.position.z.toDouble(),
                        tr.scale.x.toDouble(), tr.scale.y.toDouble(), tr.scale.z.toDouble(),
                        tr.rotation.x.toDouble(), tr.rotation.y.toDouble(), tr.rotation.z.toDouble()
                    )
                }
                mapOf(
                    "t" to kf.timeSec.toDouble(),
                    "tx" to kf.camera.target.x.toDouble(),
                    "ty" to kf.camera.target.y.toDouble(),
                    "tz" to kf.camera.target.z.toDouble(),
                    "yaw" to kf.camera.yawDeg.toDouble(),
                    "pitch" to kf.camera.pitchDeg.toDouble(),
                    "dist" to kf.camera.distance.toDouble(),
                    "fov" to kf.camera.fovDeg.toDouble(),
                    "sunAz" to kf.sunAzimuthDeg.toDouble(),
                    "sunEl" to kf.sunElevationDeg.toDouble(),
                    "objs" to trMap
                )
            }
        }
        return map
    }

    private fun mapToCamera(m: Map<String, Any?>): CameraState = CameraState(
        target = Vec3(m.float("tx", 0f), m.float("ty", 1.1f), m.float("tz", 0f)),
        yawDeg = m.float("yaw", -24f),
        pitchDeg = m.float("pitch", 16f),
        distance = m.float("distance", 10.5f).coerceIn(2f, 40f),
        fovDeg = m.float("fov", 46f).coerceIn(24f, 85f),
        viewMode = enumValues<CameraViewMode>().firstOrNull { it.name == (m["viewMode"] as? String) } ?: CameraViewMode.DIRECTOR
    )

    private fun mapToAnimation(cameraMap: Map<String, Any?>): AnimationTrack {
        val duration = cameraMap.float("animDuration", 4.0f).coerceIn(1f, 30f)
        @Suppress("UNCHECKED_CAST")
        val rawKfs = cameraMap["animKeyframes"] as? List<Map<String, Any?>> ?: return AnimationTrack(durationSec = duration)
        val keyframes = rawKfs.mapNotNull { km ->
            val t = km.float("t", -1f)
            if (t < 0f) return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val rawObjs = km["objs"] as? Map<String, List<Any?>> ?: emptyMap()
            val transforms = rawObjs.mapNotNull { (oid, arr) ->
                if (arr.size < 9) return@mapNotNull null
                fun n(idx: Int, def: Float): Float = (arr[idx] as? Number)?.toFloat() ?: def
                oid to TransformSnapshot(
                    position = Vec3(n(0, 0f), n(1, 1f), n(2, 0f)),
                    scale = Vec3(n(3, 1f), n(4, 1f), n(5, 1f)),
                    rotation = Vec3(n(6, 0f), n(7, 0f), n(8, 0f))
                )
            }.toMap()
            SceneKeyframe(
                timeSec = t.coerceIn(0f, duration),
                camera = CameraState(
                    target = Vec3(km.float("tx", 0f), km.float("ty", 1.1f), km.float("tz", 0f)),
                    yawDeg = km.float("yaw", -24f),
                    pitchDeg = km.float("pitch", 16f),
                    distance = km.float("dist", 10.5f).coerceIn(2f, 40f),
                    fovDeg = km.float("fov", 46f).coerceIn(24f, 85f)
                ),
                sunAzimuthDeg = km.float("sunAz", -32f),
                sunElevationDeg = km.float("sunEl", 16f),
                objectTransforms = transforms
            )
        }.sortedBy { it.timeSec }
        return AnimationTrack(durationSec = duration, keyframes = keyframes)
    }

    private fun skyToMap(sky: SkySettings): Map<String, Any> = mapOf(
        "name" to sky.name.take(40),
        "sunAzimuth" to sky.sunAzimuthDeg.toDouble(),
        "sunElevation" to sky.sunElevationDeg.toDouble(),
        "zenithColor" to sky.zenithColor,
        "horizonColor" to sky.horizonColor,
        "hazeDensity" to sky.hazeDensity.toDouble(),
        "fogDensity" to sky.fogDensity.toDouble(),
        "fogColor" to sky.fogColor,
        "cloudCover" to sky.cloudCover.toDouble(),
        "cloudAltitude" to sky.cloudAltitude.toDouble(),
        "sunGlow" to sky.sunGlow.toDouble(),
        "starsEnabled" to sky.starsEnabled
    )

    private fun mapToSky(m: Map<String, Any?>): SkySettings = SkySettings(
        name = (m["name"] as? String)?.ifBlank { "Custom Sky" } ?: "Golden Sunset",
        sunAzimuthDeg = m.float("sunAzimuth", -32f),
        sunElevationDeg = m.float("sunElevation", 16f),
        zenithColor = m.long("zenithColor", 0xFF0D2847),
        horizonColor = m.long("horizonColor", 0xFFF2994A),
        hazeDensity = m.float("hazeDensity", 0.36f),
        fogDensity = m.float("fogDensity", 0.016f),
        fogColor = m.long("fogColor", 0xFFD8885C),
        cloudCover = m.float("cloudCover", 0.48f),
        cloudAltitude = m.float("cloudAltitude", 1.0f),
        sunGlow = m.float("sunGlow", 1.25f),
        starsEnabled = (m["starsEnabled"] as? Boolean) ?: false
    )

    private fun objectToMap(o: SceneObject): Map<String, Any> {
        val raw = mutableMapOf<String, Any>(
            "objId" to o.id.take(40),
            "name" to o.name.take(48),
            "type" to o.type.name,
            "px" to o.position.x.toDouble(),
            "py" to o.position.y.toDouble(),
            "pz" to o.position.z.toDouble(),
            "sx" to o.scale.x.toDouble(),
            "sy" to o.scale.y.toDouble(),
            "sz" to o.scale.z.toDouble(),
            "rx" to o.rotation.x.toDouble(),
            "ry" to o.rotation.y.toDouble(),
            "rz" to o.rotation.z.toDouble(),
            "booleanRole" to o.booleanRole.name,
            "booleanGroupId" to o.booleanGroupId.toLong(),
            "metaballGroupId" to o.metaballGroupId.toLong(),
            "metaballInfluence" to o.metaballInfluence.toDouble(),
            "lightIntensity" to o.lightIntensity.toDouble(),
            "material" to materialToMap(o.material)
        )
        o.terrainData?.let { td ->
            raw["terrainPreset"] = td.presetType.name
            raw["terrainSeed"] = td.seed.toLong()
            raw["terrainHeightmap"] = TerrainGenerator.encodeToBase64(td.heights)
        }
        o.treeSpec?.let { ts ->
            raw["treeSpec"] = mapOf(
                "species" to ts.species.name,
                "seed" to ts.seed.toLong(),
                "trunkThickness" to ts.trunkThickness.toDouble(),
                "branchiness" to ts.branchiness.toDouble(),
                "gravity" to ts.gravity.toDouble(),
                "foliageDensity" to ts.foliageDensity.toDouble(),
                "foliageScale" to ts.foliageScale.toDouble(),
                "trunkColor" to ts.trunkColor,
                "foliageColor" to ts.foliageColor
            )
        }
        o.meshData?.let { md ->
            val b64 = ObjMeshParser.encodeToBase64(md)
            if (b64.length <= 32000) {
                raw["meshName"] = md.sourceName.take(36)
                raw["meshB64"] = b64
            }
        }
        return raw
    }

    private fun mapToObject(m: Map<String, Any?>): SceneObject {
        val type = enumValues<ObjectType>().firstOrNull { it.name == (m["type"] as? String) } ?: ObjectType.SPHERE
        val role = enumValues<BooleanRole>().firstOrNull { it.name == (m["booleanRole"] as? String) } ?: BooleanRole.NEUTRAL
        @Suppress("UNCHECKED_CAST")
        val matMap = m["material"] as? Map<String, Any?> ?: emptyMap()

        val terrainData = if (type.isHeightfield()) {
            val preset = enumValues<TerrainPresetType>().firstOrNull { it.name == (m["terrainPreset"] as? String) }
                ?: TerrainPresetType.RIDGED_ALPINE
            val seed = m.int("terrainSeed", 42)
            val b64 = m["terrainHeightmap"] as? String
            val heights = b64?.let { TerrainGenerator.decodeFromBase64(it) }
                ?: TerrainGenerator.generate(preset, seed)
            TerrainData(resolution = TerrainGenerator.RESOLUTION, heights = heights, presetType = preset, seed = seed)
        } else null

        val treeSpec = if (type == ObjectType.TREE) {
            @Suppress("UNCHECKED_CAST")
            val tm = m["treeSpec"] as? Map<String, Any?> ?: emptyMap()
            TreeSpec(
                species = enumValues<TreeSpecies>().firstOrNull { it.name == (tm["species"] as? String) } ?: TreeSpecies.ALPINE_PINE,
                seed = tm.int("seed", 101),
                trunkThickness = tm.float("trunkThickness", 0.22f),
                branchiness = tm.float("branchiness", 0.65f),
                gravity = tm.float("gravity", 0.15f),
                foliageDensity = tm.float("foliageDensity", 0.72f),
                foliageScale = tm.float("foliageScale", 0.52f),
                trunkColor = tm.long("trunkColor", 0xFF5C4033),
                foliageColor = tm.long("foliageColor", 0xFF2E6F40)
            )
        } else null

        val meshData = if (type == ObjectType.MESH) {
            val meshName = (m["meshName"] as? String)?.ifBlank { "OBJ Mesh" } ?: "OBJ Mesh"
            val b64 = m["meshB64"] as? String
            b64?.let { ObjMeshParser.decodeFromBase64(it, meshName) } ?: ObjMeshParser.createIcosahedronMesh()
        } else null

        return SceneObject(
            id = (m["objId"] as? String)?.ifBlank { null } ?: "obj_${UUID.randomUUID().toString().take(8)}",
            name = (m["name"] as? String)?.ifBlank { type.label } ?: type.label,
            type = type,
            position = Vec3(m.float("px", 0f), m.float("py", 1f), m.float("pz", 0f)),
            scale = Vec3(m.float("sx", 1f), m.float("sy", 1f), m.float("sz", 1f)),
            rotation = Vec3(m.float("rx", 0f), m.float("ry", 0f), m.float("rz", 0f)),
            booleanRole = role,
            booleanGroupId = m.int("booleanGroupId", 0),
            material = mapToMaterial(matMap),
            terrainData = terrainData,
            treeSpec = treeSpec,
            meshData = meshData,
            metaballGroupId = m.int("metaballGroupId", 1).coerceIn(1, 4),
            metaballInfluence = m.float("metaballInfluence", 1.15f).coerceIn(0.4f, 2.5f),
            lightIntensity = m.float("lightIntensity", 1.5f)
        )
    }

    private fun materialToMap(mat: MaterialSpec): Map<String, Any> = mapOf(
        "name" to mat.name.take(40),
        "diffuseColor" to mat.diffuseColor,
        "secondaryColor" to mat.secondaryColor,
        "ambient" to mat.ambient.toDouble(),
        "specular" to mat.specular.toDouble(),
        "shininess" to mat.shininess.toDouble(),
        "reflectivity" to mat.reflectivity.toDouble(),
        "transparency" to mat.transparency.toDouble(),
        "ior" to mat.ior.toDouble(),
        "textureType" to mat.textureType.name,
        "textureScale" to mat.textureScale.toDouble(),
        "bumpStrength" to mat.bumpStrength.toDouble()
    )

    private fun mapToMaterial(m: Map<String, Any?>): MaterialSpec = MaterialSpec(
        name = (m["name"] as? String)?.ifBlank { "Custom" } ?: "Custom",
        diffuseColor = m.long("diffuseColor", 0xFF8EA8C3),
        secondaryColor = m.long("secondaryColor", 0xFF1F2A38),
        ambient = m.float("ambient", 0.16f),
        specular = m.float("specular", 0.65f),
        shininess = m.float("shininess", 48f),
        reflectivity = m.float("reflectivity", 0.25f),
        transparency = m.float("transparency", 0f),
        ior = m.float("ior", 1.45f),
        textureType = enumValues<TextureType>().firstOrNull { it.name == (m["textureType"] as? String) } ?: TextureType.SOLID,
        textureScale = m.float("textureScale", 1.5f),
        bumpStrength = m.float("bumpStrength", 0f)
    )

    private fun Map<String, Any?>.float(key: String, default: Float): Float =
        (this[key] as? Number)?.toFloat() ?: default

    private fun Map<String, Any?>.int(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.long(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default
}
