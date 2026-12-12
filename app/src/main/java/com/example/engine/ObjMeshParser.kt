package com.example.engine

import android.util.Base64
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Wavefront .OBJ Parser, Auto-Normalizer, Compact Binary Serializer,
 * and Built-in Classic 3D Mesh Library for Bryce 3D Studio.
 */
object ObjMeshParser {
    const val MAX_TRIANGLES = 640
    const val MAX_VERTICES = 1920
    private const val MAX_INPUT_LINES = 120_000

    fun parseStream(inputStream: InputStream, sourceName: String): Result<MeshData> {
        return try {
            val rawVerts = ArrayList<Float>(512)
            val rawIndices = ArrayList<Int>(1024)
            BufferedReader(InputStreamReader(inputStream)).useLines { lines ->
                var lineCount = 0
                for (rawLine in lines) {
                    if (++lineCount > MAX_INPUT_LINES) break
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("#")) continue
                    if (line.startsWith("v ")) {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            val x = parts[1].toFloatOrNull() ?: continue
                            val y = parts[2].toFloatOrNull() ?: continue
                            val z = parts[3].toFloatOrNull() ?: continue
                            rawVerts.add(x); rawVerts.add(y); rawVerts.add(z)
                        }
                    } else if (line.startsWith("f ")) {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size < 4) continue
                        val vertCount = rawVerts.size / 3
                        val faceIdx = IntArray(parts.size - 1)
                        var valid = true
                        for (i in 1 until parts.size) {
                            val token = parts[i].substringBefore('/')
                            val parsed = token.toIntOrNull()
                            if (parsed == null || parsed == 0) {
                                valid = false
                                break
                            }
                            val resolved = if (parsed > 0) parsed - 1 else vertCount + parsed
                            if (resolved !in 0 until vertCount) {
                                valid = false
                                break
                            }
                            faceIdx[i - 1] = resolved
                        }
                        if (!valid) continue
                        // Fan triangulation for triangles, quads, and convex n-gons
                        for (k in 1 until faceIdx.size - 1) {
                            rawIndices.add(faceIdx[0])
                            rawIndices.add(faceIdx[k])
                            rawIndices.add(faceIdx[k + 1])
                        }
                    }
                }
            }

            if (rawVerts.size < 9 || rawIndices.size < 3) {
                return Result.failure(IllegalArgumentException("No valid 3D triangles found in .OBJ file."))
            }

            // Uniform stride decimation if OBJ exceeds mobile CPU raytracer triangle budget
            val triCount = rawIndices.size / 3
            val sampledIndices = if (triCount > MAX_TRIANGLES) {
                val stride = triCount.toFloat() / MAX_TRIANGLES
                val out = ArrayList<Int>(MAX_TRIANGLES * 3)
                for (i in 0 until MAX_TRIANGLES) {
                    val srcTri = (i * stride).toInt().coerceIn(0, triCount - 1)
                    out.add(rawIndices[srcTri * 3])
                    out.add(rawIndices[srcTri * 3 + 1])
                    out.add(rawIndices[srcTri * 3 + 2])
                }
                out
            } else {
                rawIndices
            }

            // Compact used vertices & normalize bounding box to [-1, 1]
            val remap = HashMap<Int, Int>()
            val compactVerts = ArrayList<Float>()
            val compactIndices = IntArray(sampledIndices.size)
            for (i in sampledIndices.indices) {
                val oldIdx = sampledIndices[i]
                val newIdx = remap.getOrPut(oldIdx) {
                    val id = compactVerts.size / 3
                    compactVerts.add(rawVerts[oldIdx * 3])
                    compactVerts.add(rawVerts[oldIdx * 3 + 1])
                    compactVerts.add(rawVerts[oldIdx * 3 + 2])
                    id
                }
                compactIndices[i] = newIdx
            }

            val normalizedVerts = normalizeVertices(compactVerts.toFloatArray())
            Result.success(
                MeshData(
                    sourceName = sourceName.substringBeforeLast('.').ifBlank { "OBJ Mesh" }.take(36),
                    vertices = normalizedVerts,
                    indices = compactIndices
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeVertices(verts: FloatArray): FloatArray {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        var i = 0
        while (i < verts.size) {
            val x = verts[i]; val y = verts[i + 1]; val z = verts[i + 2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
            i += 3
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val maxSpan = max(maxX - minX, max(maxY - minY, maxZ - minZ)).coerceAtLeast(1e-4f)
        val scale = 2.0f / maxSpan

        val out = FloatArray(verts.size)
        i = 0
        while (i < verts.size) {
            out[i] = (verts[i] - cx) * scale
            out[i + 1] = (verts[i + 1] - cy) * scale
            out[i + 2] = (verts[i + 2] - cz) * scale
            i += 3
        }
        return out
    }

    /**
     * Compact quantized Base64 encoding for Cloud Firestore & Offline Local persistence.
     * Header: [u16 vertCount][u16 triCount][i16*3 verts quantized -32000..32000][u16*3 indices]
     */
    fun encodeToBase64(mesh: MeshData): String {
        val vCount = min(mesh.vertexCount, MAX_VERTICES)
        val tCount = min(mesh.triangleCount, MAX_TRIANGLES)
        val buf = ByteBuffer.allocate(4 + vCount * 6 + tCount * 6).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(vCount.toShort())
        buf.putShort(tCount.toShort())
        for (i in 0 until vCount * 3) {
            val q = (mesh.vertices[i].coerceIn(-1.2f, 1.2f) * 26000f).toInt().coerceIn(-32767, 32767).toShort()
            buf.putShort(q)
        }
        for (i in 0 until tCount * 3) {
            buf.putShort(mesh.indices[i].coerceIn(0, max(0, vCount - 1)).toShort())
        }
        return Base64.encodeToString(buf.array(), Base64.NO_WRAP)
    }

    fun decodeFromBase64(encoded: String, sourceName: String): MeshData? {
        return try {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            if (bytes.size < 4) return null
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val vCount = buf.short.toInt() and 0xFFFF
            val tCount = buf.short.toInt() and 0xFFFF
            if (vCount <= 0 || tCount <= 0 || bytes.size < 4 + vCount * 6 + tCount * 6) return null
            val verts = FloatArray(vCount * 3) { (buf.short.toInt() / 26000f) }
            val indices = IntArray(tCount * 3) { (buf.short.toInt() and 0xFFFF).coerceIn(0, vCount - 1) }
            MeshData(sourceName = sourceName.ifBlank { "OBJ Mesh" }, vertices = verts, indices = indices)
        } catch (_: Exception) {
            null
        }
    }

    // --- BUILT-IN CLASSIC .OBJ STARTER MESHES ---

    fun builtInMeshes(): List<Pair<String, MeshData>> = listOf(
        "Icosa Crystal" to createIcosahedronMesh(),
        "Classic Chalice" to createLatheVesselMesh(),
        "Sci-Fi Lander" to createSpaceLanderMesh(),
        "Diamond Gem" to createDiamondGemMesh()
    )

    fun createIcosahedronMesh(): MeshData {
        val phi = ((1.0 + kotlin.math.sqrt(5.0)) / 2.0).toFloat()
        val raw = floatArrayOf(
            -1f, phi, 0f, 1f, phi, 0f, -1f, -phi, 0f, 1f, -phi, 0f,
            0f, -1f, phi, 0f, 1f, phi, 0f, -1f, -phi, 0f, 1f, -phi,
            phi, 0f, -1f, phi, 0f, 1f, -phi, 0f, -1f, -phi, 0f, 1f
        )
        val idx = intArrayOf(
            0, 11, 5, 0, 5, 1, 0, 1, 7, 0, 7, 10, 0, 10, 11,
            1, 5, 9, 5, 11, 4, 11, 10, 2, 10, 7, 6, 7, 1, 8,
            3, 9, 4, 3, 4, 2, 3, 2, 6, 3, 6, 8, 3, 8, 9,
            4, 9, 5, 2, 4, 11, 6, 2, 10, 8, 6, 7, 9, 8, 1
        )
        return MeshData("Icosa Crystal", normalizeVertices(raw), idx)
    }

    fun createDiamondGemMesh(): MeshData {
        val segs = 10
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        // Top table center (0), bottom point (1)
        verts.add(0f); verts.add(0.65f); verts.add(0f)
        verts.add(0f); verts.add(-1.0f); verts.add(0f)
        // Upper crown ring (2..segs+1)
        for (i in 0 until segs) {
            val a = (i * 2.0 * PI / segs).toFloat()
            verts.add(cos(a) * 0.58f); verts.add(0.65f); verts.add(sin(a) * 0.58f)
        }
        // Girdle ring (segs+2..2*segs+1)
        for (i in 0 until segs) {
            val a = ((i + 0.5f) * 2.0 * PI / segs).toFloat()
            verts.add(cos(a) * 1.0f); verts.add(0.22f); verts.add(sin(a) * 1.0f)
        }
        for (i in 0 until segs) {
            val ni = (i + 1) % segs
            val c0 = 2 + i; val c1 = 2 + ni
            val g0 = 2 + segs + i; val g1 = 2 + segs + ni
            idx.add(0); idx.add(c1); idx.add(c0)
            idx.add(c0); idx.add(c1); idx.add(g0)
            idx.add(c1); idx.add(g1); idx.add(g0)
            idx.add(g0); idx.add(g1); idx.add(1)
        }
        return MeshData("Diamond Gem", normalizeVertices(verts.toFloatArray()), idx.toIntArray())
    }

    fun createLatheVesselMesh(): MeshData {
        val profile = arrayOf(
            0.02f to -1.0f, 0.52f to -1.0f, 0.45f to -0.82f, 0.14f to -0.60f,
            0.16f to -0.15f, 0.62f to 0.20f, 0.72f to 0.65f, 0.56f to 1.0f, 0.48f to 0.96f
        )
        val segs = 14
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        for ((r, y) in profile) {
            for (s in 0 until segs) {
                val a = (s * 2.0 * PI / segs).toFloat()
                verts.add(cos(a) * r); verts.add(y); verts.add(sin(a) * r)
            }
        }
        for (p in 0 until profile.size - 1) {
            for (s in 0 until segs) {
                val ns = (s + 1) % segs
                val a = p * segs + s
                val b = p * segs + ns
                val c = (p + 1) * segs + s
                val d = (p + 1) * segs + ns
                idx.add(a); idx.add(b); idx.add(d)
                idx.add(a); idx.add(d); idx.add(c)
            }
        }
        return MeshData("Classic Chalice", normalizeVertices(verts.toFloatArray()), idx.toIntArray())
    }

    fun createSpaceLanderMesh(): MeshData {
        // Classic retro-Bryce faceted sci-fi saucer / polyhedral spacecraft
        val profile = arrayOf(
            0.01f to 0.52f, 0.36f to 0.44f, 0.52f to 0.18f, 1.0f to 0.04f,
            1.0f to -0.06f, 0.55f to -0.24f, 0.25f to -0.42f, 0.01f to -0.45f
        )
        val segs = 12
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        for ((r, y) in profile) {
            for (s in 0 until segs) {
                val a = (s * 2.0 * PI / segs).toFloat()
                verts.add(cos(a) * r); verts.add(y); verts.add(sin(a) * r)
            }
        }
        for (p in 0 until profile.size - 1) {
            for (s in 0 until segs) {
                val ns = (s + 1) % segs
                val a = p * segs + s; val b = p * segs + ns
                val c = (p + 1) * segs + s; val d = (p + 1) * segs + ns
                idx.add(a); idx.add(b); idx.add(d)
                idx.add(a); idx.add(d); idx.add(c)
            }
        }
        return MeshData("Sci-Fi Lander", normalizeVertices(verts.toFloatArray()), idx.toIntArray())
    }
}
