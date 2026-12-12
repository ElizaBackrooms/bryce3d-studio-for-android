package com.example.engine

import android.util.Base64
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class TerrainBrushMode(val label: String) {
    RAISE("Raise"),
    LOWER("Lower"),
    FLATTEN("Flatten"),
    SMOOTH("Smooth")
}

object TerrainGenerator {
    const val RESOLUTION = 64

    fun generate(preset: TerrainPresetType, seed: Int = 42, resolution: Int = RESOLUTION): FloatArray {
        val data = FloatArray(resolution * resolution)
        val half = (resolution - 1) / 2f
        for (z in 0 until resolution) {
            for (x in 0 until resolution) {
                val nx = (x - half) / half // -1..1
                val nz = (z - half) / half // -1..1
                val dist = hypot(nx, nz)
                val edgeFalloff = (1f - (dist * 0.92f).pow(2.4f)).coerceIn(0f, 1f)

                val h = when (preset) {
                    TerrainPresetType.FRACTAL_MOUNTAIN -> {
                        val f = ProceduralNoise.fbm2D(nx * 2.4f + 4f, nz * 2.4f + 4f, 5, seed)
                        (f.pow(1.25f) * 1.15f * edgeFalloff).coerceIn(0f, 1f)
                    }
                    TerrainPresetType.RIDGED_ALPINE -> {
                        val r = ProceduralNoise.ridged2D(nx * 2.1f + 2f, nz * 2.1f + 2f, 5, seed)
                        val detail = ProceduralNoise.fbm2D(nx * 4.5f, nz * 4.5f, 3, seed + 99) * 0.16f
                        ((r * 0.95f + detail) * edgeFalloff).coerceIn(0f, 1f)
                    }
                    TerrainPresetType.VOLCANIC_CRATER -> {
                        val cone = exp(-(dist * 1.75f).pow(2f))
                        val crater = exp(-(dist * 4.2f).pow(2f)) * 0.62f
                        val rim = exp(-((dist - 0.34f) * 6.5f).pow(2f)) * 0.25f
                        val noise = (ProceduralNoise.fbm2D(nx * 3.5f, nz * 3.5f, 4, seed) - 0.4f) * 0.24f
                        ((cone - crater + rim + noise) * edgeFalloff).coerceIn(0f, 1f)
                    }
                    TerrainPresetType.CANYON_TERRACES -> {
                        val raw = ProceduralNoise.fbm2D(nx * 2.2f + 1.5f, nz * 2.2f + 1.5f, 4, seed)
                        val stepped = floor(raw * 6f) / 6f
                        val blended = raw * 0.35f + stepped * 0.65f
                        val gorge = 1f - exp(-abs(nx + (ProceduralNoise.noise2D(nx, nz * 2f, seed) - 0.5f) * 0.45f) * 7f) * 0.72f
                        (blended * gorge * edgeFalloff * 1.1f).coerceIn(0f, 1f)
                    }
                    TerrainPresetType.ARCHIPELAGO_ISLAND -> {
                        val r = ProceduralNoise.fbm2D(nx * 2.8f + 7f, nz * 2.8f + 7f, 5, seed)
                        val island = ((r - 0.26f) * 1.45f * edgeFalloff).coerceIn(0f, 1f)
                        island.pow(1.1f)
                    }
                }
                data[z * resolution + x] = h
            }
        }
        return data
    }

    fun smooth(heights: FloatArray, resolution: Int = RESOLUTION): FloatArray {
        val out = FloatArray(heights.size)
        for (z in 0 until resolution) {
            for (x in 0 until resolution) {
                var sum = 0f
                var count = 0f
                for (dz in -1..1) {
                    val nz = z + dz
                    if (nz < 0 || nz >= resolution) continue
                    for (dx in -1..1) {
                        val nx = x + dx
                        if (nx < 0 || nx >= resolution) continue
                        val weight = if (dx == 0 && dz == 0) 4f else if (dx == 0 || dz == 0) 2f else 1f
                        sum += heights[nz * resolution + nx] * weight
                        count += weight
                    }
                }
                out[z * resolution + x] = (sum / count).coerceIn(0f, 1f)
            }
        }
        return out
    }

    fun sharpen(heights: FloatArray, resolution: Int = RESOLUTION): FloatArray {
        val blurred = smooth(heights, resolution)
        return FloatArray(heights.size) { i ->
            (heights[i] + (heights[i] - blurred[i]) * 0.75f).coerceIn(0f, 1f)
        }
    }

    fun invert(heights: FloatArray): FloatArray = FloatArray(heights.size) { i ->
        (1f - heights[i]).coerceIn(0f, 1f)
    }

    /**
     * Classic Bryce Thermal / Talus Erosion: transfers material down steep slopes.
     */
    fun erode(heights: FloatArray, resolution: Int = RESOLUTION, iterations: Int = 5): FloatArray {
        var current = heights.copyOf()
        val talus = 0.032f
        val rate = 0.35f
        repeat(iterations) {
            val next = current.copyOf()
            for (z in 1 until resolution - 1) {
                for (x in 1 until resolution - 1) {
                    val idx = z * resolution + x
                    val h = current[idx]
                    val neighbors = intArrayOf(
                        (z - 1) * resolution + x,
                        (z + 1) * resolution + x,
                        z * resolution + (x - 1),
                        z * resolution + (x + 1)
                    )
                    var maxDiff = 0f
                    var totalExcess = 0f
                    for (nIdx in neighbors) {
                        val diff = h - current[nIdx]
                        if (diff > talus) {
                            totalExcess += diff
                            if (diff > maxDiff) maxDiff = diff
                        }
                    }
                    if (totalExcess > 0f) {
                        val moved = rate * (maxDiff - talus)
                        next[idx] = (next[idx] - moved).coerceIn(0f, 1f)
                        for (nIdx in neighbors) {
                            val diff = h - current[nIdx]
                            if (diff > talus) {
                                next[nIdx] = (next[nIdx] + moved * (diff / totalExcess)).coerceIn(0f, 1f)
                            }
                        }
                    }
                }
            }
            current = next
        }
        return current
    }

    /**
     * Classic Bryce Subplateaux: carves stepped geological mesas & strata bands.
     */
    fun subplateaux(heights: FloatArray, levels: Int = 7): FloatArray {
        val step = levels.coerceAtLeast(3).toFloat()
        return FloatArray(heights.size) { i ->
            val h = heights[i].coerceIn(0f, 1f)
            val quantized = floor(h * step) / step
            val smoothStep = (h * 0.25f + quantized * 0.75f)
            smoothStep.coerceIn(0f, 1f)
        }
    }

    /**
     * Classic Bryce Spikes: sharpens peaks exponentially into dramatic craggy alpine needles.
     */
    fun spikes(heights: FloatArray): FloatArray = FloatArray(heights.size) { i ->
        val h = heights[i].coerceIn(0f, 1f)
        (h.pow(1.65f) * 1.18f).coerceIn(0f, 1f)
    }

    /**
     * Classic Bryce Mounds: inflates valleys into smooth rolling hills.
     */
    fun mounds(heights: FloatArray, resolution: Int = RESOLUTION): FloatArray {
        val smoothed = smooth(heights, resolution)
        return FloatArray(heights.size) { i ->
            val h = smoothed[i].coerceIn(0f, 1f)
            h.pow(0.72f).coerceIn(0f, 1f)
        }
    }

    /**
     * Classic Bryce Round Edges: feathers perimeter seamlessly to zero elevation.
     */
    fun roundEdges(heights: FloatArray, resolution: Int = RESOLUTION): FloatArray {
        val out = FloatArray(heights.size)
        val half = (resolution - 1) / 2f
        for (z in 0 until resolution) {
            for (x in 0 until resolution) {
                val nx = (x - half) / half
                val nz = (z - half) / half
                val d = hypot(nx, nz)
                val mask = (1f - ((d - 0.55f) / 0.45f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) })
                out[z * resolution + x] = (heights[z * resolution + x] * mask).coerceIn(0f, 1f)
            }
        }
        return out
    }

    /**
     * Classic Bryce Clip Base: drops lowest 12% elevation to clean floor & renormalizes peaks.
     */
    fun clipBase(heights: FloatArray, clipFloor: Float = 0.12f): FloatArray {
        val span = (1f - clipFloor).coerceAtLeast(0.1f)
        return FloatArray(heights.size) { i ->
            ((heights[i] - clipFloor) / span).coerceIn(0f, 1f)
        }
    }

    fun applyBrush(
        heights: FloatArray,
        u: Float,
        v: Float,
        mode: TerrainBrushMode,
        radiusNormalized: Float,
        strength: Float,
        resolution: Int = RESOLUTION
    ): FloatArray {
        val out = heights.copyOf()
        val cx = u.coerceIn(0f, 1f) * (resolution - 1)
        val cz = v.coerceIn(0f, 1f) * (resolution - 1)
        val radiusPx = (radiusNormalized.coerceIn(0.04f, 0.35f) * resolution).coerceAtLeast(1.5f)

        val minX = max(0, (cx - radiusPx).toInt())
        val maxX = min(resolution - 1, (cx + radiusPx).toInt() + 1)
        val minZ = max(0, (cz - radiusPx).toInt())
        val maxZ = min(resolution - 1, (cz + radiusPx).toInt() + 1)

        val centerIdx = cz.toInt().coerceIn(0, resolution - 1) * resolution + cx.toInt().coerceIn(0, resolution - 1)
        val centerHeight = heights[centerIdx]

        for (z in minZ..maxZ) {
            for (x in minX..maxX) {
                val d = hypot(x - cx, z - cz)
                if (d >= radiusPx) continue
                val falloff = (1f - d / radiusPx).let { it * it * (3f - 2f * it) }
                val idx = z * resolution + x
                val current = heights[idx]
                out[idx] = when (mode) {
                    TerrainBrushMode.RAISE -> (current + falloff * strength * 0.16f).coerceIn(0f, 1f)
                    TerrainBrushMode.LOWER -> (current - falloff * strength * 0.16f).coerceIn(0f, 1f)
                    TerrainBrushMode.FLATTEN -> (current + (centerHeight - current) * falloff * strength * 0.55f).coerceIn(0f, 1f)
                    TerrainBrushMode.SMOOTH -> {
                        var sum = 0f
                        var cnt = 0
                        for (dz in -1..1) {
                            for (dx in -1..1) {
                                val nx = (x + dx).coerceIn(0, resolution - 1)
                                val nz = (z + dz).coerceIn(0, resolution - 1)
                                sum += heights[nz * resolution + nx]
                                cnt++
                            }
                        }
                        val avg = sum / cnt
                        (current + (avg - current) * falloff * strength * 0.65f).coerceIn(0f, 1f)
                    }
                }
            }
        }
        return out
    }

    fun encodeToBase64(heights: FloatArray): String {
        val bytes = ByteArray(heights.size) { i ->
            (heights[i].coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
        }
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decodeFromBase64(encoded: String, expectedSize: Int = RESOLUTION * RESOLUTION): FloatArray? {
        return try {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            if (bytes.size != expectedSize) return null
            FloatArray(expectedSize) { i -> (bytes[i].toInt() and 0xFF) / 255f }
        } catch (_: Exception) {
            null
        }
    }
}
