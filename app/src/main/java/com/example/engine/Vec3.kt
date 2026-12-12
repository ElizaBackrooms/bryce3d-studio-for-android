package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun times(o: Vec3) = Vec3(x * o.x, y * o.y, z * o.z)
    operator fun div(s: Float) = Vec3(x / s, y / s, z / s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun lengthSquared(): Float = x * x + y * y + z * z

    fun length(): Float = sqrt(lengthSquared())

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    fun reflect(n: Vec3): Vec3 = this - n * (2f * this.dot(n))

    fun clamp01(): Vec3 = Vec3(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f), z.coerceIn(0f, 1f))

    fun lerp(target: Vec3, t: Float): Vec3 {
        val k = t.coerceIn(0f, 1f)
        return Vec3(
            x + (target.x - x) * k,
            y + (target.y - y) * k,
            z + (target.z - z) * k
        )
    }

    fun toArgbInt(): Int {
        // Filmic-ish soft shoulder tone mapping to prevent harsh clipping on chrome/sun
        val r = (reinhard(x) * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (reinhard(y) * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (reinhard(z) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
        val ONE = Vec3(1f, 1f, 1f)
        val UP = Vec3(0f, 1f, 0f)

        fun fromArgb(argb: Long): Vec3 {
            val r = ((argb shr 16) and 0xFFL) / 255f
            val g = ((argb shr 8) and 0xFFL) / 255f
            val b = (argb and 0xFFL) / 255f
            return Vec3(r, g, b)
        }

        private fun reinhard(v: Float): Float {
            val c = max(0f, v)
            return c / (1f + c * 0.28f)
        }
    }
}

data class Ray(val origin: Vec3, val dir: Vec3) {
    fun at(t: Float): Vec3 = origin + dir * t
}

/**
 * 3x3 Rotation Matrix built from Pitch (X), Yaw (Y), Roll (Z) in degrees.
 * Orthogonal: transpose equals inverse.
 */
class RotMat3(
    val m00: Float, val m01: Float, val m02: Float,
    val m10: Float, val m11: Float, val m12: Float,
    val m20: Float, val m21: Float, val m22: Float
) {
    fun mul(v: Vec3): Vec3 = Vec3(
        m00 * v.x + m01 * v.y + m02 * v.z,
        m10 * v.x + m11 * v.y + m12 * v.z,
        m20 * v.x + m21 * v.y + m22 * v.z
    )

    fun mulTranspose(v: Vec3): Vec3 = Vec3(
        m00 * v.x + m10 * v.y + m20 * v.z,
        m01 * v.x + m11 * v.y + m21 * v.z,
        m02 * v.x + m12 * v.y + m22 * v.z
    )

    companion object {
        fun fromEulerDegrees(pitchDeg: Float, yawDeg: Float, rollDeg: Float): RotMat3 {
            val deg2rad = (PI / 180.0).toFloat()
            val rx = pitchDeg * deg2rad
            val ry = yawDeg * deg2rad
            val rz = rollDeg * deg2rad

            val cx = cos(rx); val sx = sin(rx)
            val cy = cos(ry); val sy = sin(ry)
            val cz = cos(rz); val sz = sin(rz)

            // R = Ry * Rx * Rz
            val m00 = cy * cz + sy * sx * sz
            val m01 = -cy * sz + sy * sx * cz
            val m02 = sy * cx

            val m10 = cx * sz
            val m11 = cx * cz
            val m12 = -sx

            val m20 = -sy * cz + cy * sx * sz
            val m21 = sy * sz + cy * sx * cz
            val m22 = cy * cx

            return RotMat3(m00, m01, m02, m10, m11, m12, m20, m21, m22)
        }
    }
}

object ProceduralNoise {
    private fun hash(ix: Int, iy: Int, iz: Int): Float {
        var n = ix * 374761393 + iy * 668265263 + iz * 2147483647
        n = (n xor (n shr 13)) * 1274126177
        n = n xor (n shr 16)
        return (n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat()
    }

    private fun hash2(ix: Int, iz: Int, seed: Int): Float {
        var n = ix * 374761393 + iz * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        n = n xor (n shr 16)
        return (n and 0x7fffffff).toFloat() / 0x7fffffff.toFloat()
    }

    private fun fade(t: Float): Float = t * t * (3f - 2f * t)

    fun noise2D(x: Float, z: Float, seed: Int = 42): Float {
        val ix = floor(x).toInt()
        val iz = floor(z).toInt()
        val fx = fade(x - ix)
        val fz = fade(z - iz)

        val v00 = hash2(ix, iz, seed)
        val v10 = hash2(ix + 1, iz, seed)
        val v01 = hash2(ix, iz + 1, seed)
        val v11 = hash2(ix + 1, iz + 1, seed)

        val nx0 = v00 + (v10 - v00) * fx
        val nx1 = v01 + (v11 - v01) * fx
        return nx0 + (nx1 - nx0) * fz
    }

    fun fbm2D(x: Float, z: Float, octaves: Int = 5, seed: Int = 42): Float {
        var value = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            value += amp * noise2D(x * freq, z * freq, seed + i * 17)
            norm += amp
            freq *= 2.04f
            amp *= 0.5f
        }
        return if (norm > 0f) value / norm else 0f
    }

    fun ridged2D(x: Float, z: Float, octaves: Int = 5, seed: Int = 42): Float {
        var value = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            val n = 1f - abs(noise2D(x * freq, z * freq, seed + i * 31) * 2f - 1f)
            value += amp * (n * n)
            norm += amp
            freq *= 2.1f
            amp *= 0.48f
        }
        return if (norm > 0f) value / norm else 0f
    }

    fun noise3D(x: Float, y: Float, z: Float): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val iz = floor(z).toInt()
        val fx = fade(x - ix)
        val fy = fade(y - iy)
        val fz = fade(z - iz)

        fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

        val c000 = hash(ix, iy, iz)
        val c100 = hash(ix + 1, iy, iz)
        val c010 = hash(ix, iy + 1, iz)
        val c110 = hash(ix + 1, iy + 1, iz)
        val c001 = hash(ix, iy, iz + 1)
        val c101 = hash(ix + 1, iy, iz + 1)
        val c011 = hash(ix, iy + 1, iz + 1)
        val c111 = hash(ix + 1, iy + 1, iz + 1)

        val x00 = lerp(c000, c100, fx)
        val x10 = lerp(c010, c110, fx)
        val x01 = lerp(c001, c101, fx)
        val x11 = lerp(c011, c111, fx)

        val y0 = lerp(x00, x10, fy)
        val y1 = lerp(x01, x11, fy)

        return lerp(y0, y1, fz)
    }

    fun fbm3D(x: Float, y: Float, z: Float, octaves: Int = 3): Float {
        var value = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            value += amp * noise3D(x * freq, y * freq, z * freq)
            norm += amp
            freq *= 2.02f
            amp *= 0.5f
        }
        return if (norm > 0f) value / norm else 0f
    }
}

fun clampFloat(v: Float, lo: Float, hi: Float): Float = min(hi, max(lo, v))
