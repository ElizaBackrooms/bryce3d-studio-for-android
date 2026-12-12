package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ObjectType(val label: String) {
    SPHERE("Sphere"),
    CUBE("Cube"),
    CYLINDER("Cylinder"),
    CONE("Cone"),
    TORUS("Torus"),
    PYRAMID("Pyramid"),
    TERRAIN("Terrain"),
    LATTICE("Lattice"),
    METABALL("Metaball"),
    TREE("Tree"),
    MESH("OBJ Mesh"),
    GROUND_PLANE("Ground"),
    WATER_PLANE("Water"),
    LIGHT("Light");

    fun isInfinitePlane(): Boolean = this == GROUND_PLANE || this == WATER_PLANE
    fun isHeightfield(): Boolean = this == TERRAIN || this == LATTICE
    fun supportsBoolean(): Boolean = this == SPHERE || this == CUBE || this == CYLINDER || this == CONE || this == PYRAMID || this == TORUS
}

enum class BooleanRole(val badge: String, val label: String) {
    NEUTRAL("N", "Neutral"),
    POSITIVE("+", "Positive"),
    NEGATIVE("-", "Negative"),
    INTERSECT("∩", "Intersect")
}

enum class TextureType(val label: String) {
    SOLID("Solid"),
    CHECKER("Checker"),
    MARBLE("Perlin Marble"),
    GRANITE("Granite"),
    ALPINE("Alpine Snow"),
    WATER("Ocean Ripples"),
    WOOD("Wood Rings"),
    BRUSHED_METAL("Brushed Metal"),
    BRICK("Masonry Brick"),
    HEX_TILES("Hex Tiles"),
    LAVA_CRUST("Magma Crust"),
    CAMO_MOSS("Forest Moss"),
    SAND_DUNES("Sand Ripples"),
    CIRCUIT_GRID("Cyber Grid"),
    VORONOI_CELLS("Voronoi Cells"),
    RUST_PATINA("Rust & Patina"),
    STRIPES("Bands"),
    PLASMA_NEBULA("Cosmic Plasma")
}

enum class CameraViewMode(val label: String) {
    DIRECTOR("Director"),
    CAMERA("Camera"),
    TOP("Top"),
    FRONT("Front"),
    RIGHT("Right")
}

enum class TerrainPresetType(val label: String) {
    FRACTAL_MOUNTAIN("Fractal"),
    RIDGED_ALPINE("Ridged"),
    VOLCANIC_CRATER("Crater"),
    CANYON_TERRACES("Canyon"),
    ARCHIPELAGO_ISLAND("Island")
}

enum class TreeSpecies(val label: String) {
    ALPINE_PINE("Alpine Pine"),
    ANCIENT_OAK("Ancient Oak"),
    TROPICAL_PALM("Palm"),
    WEEPING_WILLOW("Willow"),
    ALIEN_CORAL("Alien Coral")
}

data class TreeSpec(
    val species: TreeSpecies = TreeSpecies.ALPINE_PINE,
    val seed: Int = 101,
    val trunkThickness: Float = 0.22f,
    val branchiness: Float = 0.65f,
    val gravity: Float = 0.15f,
    val foliageDensity: Float = 0.72f,
    val foliageScale: Float = 0.52f,
    val trunkColor: Long = 0xFF5C4033,
    val foliageColor: Long = 0xFF2E6F40
)

/**
 * Compact normalized triangle mesh imported from Wavefront .OBJ (or built-in mesh templates).
 * vertices: flat [x0, y0, z0, x1, y1, z1, ...] normalized within [-1, 1]
 * indices: flat [i0, i1, i2, ...] triangle vertex indices
 */
data class MeshData(
    val sourceName: String = "Imported Mesh",
    val vertices: FloatArray = FloatArray(0),
    val indices: IntArray = IntArray(0)
) {
    val vertexCount: Int get() = vertices.size / 3
    val triangleCount: Int get() = indices.size / 3

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MeshData) return false
        return sourceName == other.sourceName &&
            vertices.contentEquals(other.vertices) &&
            indices.contentEquals(other.indices)
    }

    override fun hashCode(): Int {
        var result = sourceName.hashCode()
        result = 31 * result + vertices.contentHashCode()
        result = 31 * result + indices.contentHashCode()
        return result
    }
}

data class MaterialSpec(
    val name: String = "Default Pewter",
    val diffuseColor: Long = 0xFF8EA8C3,
    val secondaryColor: Long = 0xFF1F2A38,
    val ambient: Float = 0.16f,
    val specular: Float = 0.65f,
    val shininess: Float = 48f,
    val reflectivity: Float = 0.25f,
    val transparency: Float = 0.0f,
    val ior: Float = 1.45f,
    val textureType: TextureType = TextureType.SOLID,
    val textureScale: Float = 1.5f,
    val bumpStrength: Float = 0.0f
)

data class TerrainData(
    val resolution: Int = TerrainGenerator.RESOLUTION,
    val heights: FloatArray = TerrainGenerator.generate(TerrainPresetType.RIDGED_ALPINE, 42),
    val presetType: TerrainPresetType = TerrainPresetType.RIDGED_ALPINE,
    val seed: Int = 42
) {
    fun sampleBilinear(u: Float, v: Float): Float {
        val maxIdx = resolution - 1
        val fx = (u.coerceIn(0f, 1f)) * maxIdx
        val fz = (v.coerceIn(0f, 1f)) * maxIdx
        val x0 = fx.toInt().coerceIn(0, maxIdx)
        val z0 = fz.toInt().coerceIn(0, maxIdx)
        val x1 = (x0 + 1).coerceAtMost(maxIdx)
        val z1 = (z0 + 1).coerceAtMost(maxIdx)
        val tx = fx - x0
        val tz = fz - z0
        val h00 = heights[z0 * resolution + x0]
        val h10 = heights[z0 * resolution + x1]
        val h01 = heights[z1 * resolution + x0]
        val h11 = heights[z1 * resolution + x1]
        val hx0 = h00 + (h10 - h00) * tx
        val hx1 = h01 + (h11 - h01) * tx
        return hx0 + (hx1 - hx0) * tz
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TerrainData) return false
        return resolution == other.resolution &&
            presetType == other.presetType &&
            seed == other.seed &&
            heights.contentEquals(other.heights)
    }

    override fun hashCode(): Int {
        var result = resolution
        result = 31 * result + heights.contentHashCode()
        result = 31 * result + presetType.hashCode()
        result = 31 * result + seed
        return result
    }
}

data class SceneObject(
    val id: String,
    val name: String,
    val type: ObjectType,
    val position: Vec3 = Vec3(0f, 1f, 0f),
    val scale: Vec3 = Vec3(1f, 1f, 1f),
    val rotation: Vec3 = Vec3(0f, 0f, 0f),
    val booleanRole: BooleanRole = BooleanRole.NEUTRAL,
    val booleanGroupId: Int = 0,
    val material: MaterialSpec = MaterialSpec(),
    val terrainData: TerrainData? = null,
    val treeSpec: TreeSpec? = null,
    val meshData: MeshData? = null,
    val metaballGroupId: Int = 1,
    val metaballInfluence: Float = 1.15f,
    val lightIntensity: Float = 1.6f
) {
    fun safeScale(): Vec3 = Vec3(
        if (scale.x >= 0f) scale.x.coerceAtLeast(0.08f) else scale.x.coerceAtMost(-0.08f),
        if (scale.y >= 0f) scale.y.coerceAtLeast(0.08f) else scale.y.coerceAtMost(-0.08f),
        if (scale.z >= 0f) scale.z.coerceAtLeast(0.08f) else scale.z.coerceAtMost(-0.08f)
    )
}

data class CameraState(
    val target: Vec3 = Vec3(0f, 1.1f, 0f),
    val yawDeg: Float = -24f,
    val pitchDeg: Float = 16f,
    val distance: Float = 10.5f,
    val fovDeg: Float = 46f,
    val viewMode: CameraViewMode = CameraViewMode.DIRECTOR
) {
    fun computeBasis(): CameraBasis {
        val eye: Vec3
        val upHint: Vec3
        val isOrtho: Boolean
        when (viewMode) {
            CameraViewMode.TOP -> {
                eye = target + Vec3(0f, distance.coerceAtLeast(3f), 0.001f)
                upHint = Vec3(0f, 0f, -1f)
                isOrtho = true
            }
            CameraViewMode.FRONT -> {
                eye = target + Vec3(0f, 0f, distance.coerceAtLeast(3f))
                upHint = Vec3.UP
                isOrtho = true
            }
            CameraViewMode.RIGHT -> {
                eye = target + Vec3(distance.coerceAtLeast(3f), 0f, 0f)
                upHint = Vec3.UP
                isOrtho = true
            }
            CameraViewMode.CAMERA, CameraViewMode.DIRECTOR -> {
                val deg2rad = (PI / 180.0).toFloat()
                val yaw = yawDeg * deg2rad
                val pitch = pitchDeg.coerceIn(-82f, 82f) * deg2rad
                val cosP = cos(pitch)
                val offset = Vec3(
                    sin(yaw) * cosP * distance,
                    sin(pitch) * distance,
                    cos(yaw) * cosP * distance
                )
                eye = target + offset
                upHint = Vec3.UP
                isOrtho = false
            }
        }
        val forward = (target - eye).normalized()
        val right = forward.cross(upHint).normalized()
        val up = right.cross(forward).normalized()
        return CameraBasis(eye, target, forward, right, up, fovDeg, distance, isOrtho)
    }
}

data class CameraBasis(
    val eye: Vec3,
    val target: Vec3,
    val forward: Vec3,
    val right: Vec3,
    val up: Vec3,
    val fovDeg: Float,
    val distance: Float,
    val isOrtho: Boolean
)

data class SkySettings(
    val name: String = "Golden Sunset",
    val sunAzimuthDeg: Float = -34f,
    val sunElevationDeg: Float = 18f,
    val zenithColor: Long = 0xFF0E294B,
    val horizonColor: Long = 0xFFF2994A,
    val hazeDensity: Float = 0.34f,
    val fogDensity: Float = 0.018f,
    val fogColor: Long = 0xFFD98A5F,
    val cloudCover: Float = 0.45f,
    val cloudAltitude: Float = 1.0f,
    val sunGlow: Float = 1.15f,
    val starsEnabled: Boolean = false
) {
    fun sunDirection(): Vec3 {
        val deg2rad = (PI / 180.0).toFloat()
        val az = sunAzimuthDeg * deg2rad
        val el = sunElevationDeg.coerceIn(-12f, 88f) * deg2rad
        val cosE = cos(el)
        return Vec3(
            sin(az) * cosE,
            sin(el),
            -cos(az) * cosE
        ).normalized()
    }
}

data class TransformSnapshot(
    val position: Vec3,
    val scale: Vec3,
    val rotation: Vec3
)

data class SceneKeyframe(
    val timeSec: Float,
    val camera: CameraState,
    val sunAzimuthDeg: Float,
    val sunElevationDeg: Float,
    val objectTransforms: Map<String, TransformSnapshot> = emptyMap()
)

data class AnimationTrack(
    val durationSec: Float = 4.0f,
    val keyframes: List<SceneKeyframe> = emptyList()
)

data class BryceScene(
    val cloudId: String? = null,
    val name: String = "Sunset Chrome Lake",
    val camera: CameraState = CameraState(),
    val sky: SkySettings = SkySettings(),
    val objects: List<SceneObject> = emptyList(),
    val animation: AnimationTrack = AnimationTrack()
)
