package com.example.engine

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

data class ProjectedPoint(val offset: Offset, val depth: Float)

data class WireframeSegment(val a: Offset, val b: Offset)

object WireframeProjector {

    fun project(
        worldPoint: Vec3,
        basis: CameraBasis,
        viewportWidth: Float,
        viewportHeight: Float
    ): ProjectedPoint? {
        val rel = worldPoint - basis.eye
        val z = rel.dot(basis.forward)
        if (!basis.isOrtho && z <= 0.15f) return null
        val x = rel.dot(basis.right)
        val y = rel.dot(basis.up)

        val aspect = viewportWidth / viewportHeight.coerceAtLeast(1f)
        val ndcX: Float
        val ndcY: Float
        if (basis.isOrtho) {
            val orthoScale = (basis.distance * 0.45f).coerceAtLeast(1.5f)
            ndcX = x / (orthoScale * aspect)
            ndcY = y / orthoScale
        } else {
            val fovScale = tan((basis.fovDeg * PI / 360.0)).toFloat()
            ndcX = x / (z * fovScale * aspect)
            ndcY = y / (z * fovScale)
        }

        val sx = (ndcX * 0.5f + 0.5f) * viewportWidth
        val sy = (0.5f - ndcY * 0.5f) * viewportHeight
        return ProjectedPoint(Offset(sx, sy), z)
    }

    fun buildObjectSegments(
        obj: SceneObject,
        basis: CameraBasis,
        w: Float,
        h: Float
    ): List<WireframeSegment> {
        val rot = RotMat3.fromEulerDegrees(obj.rotation.x, obj.rotation.y, obj.rotation.z)
        val sc = obj.safeScale()

        fun toWorld(lx: Float, ly: Float, lz: Float): Vec3 {
            val scaled = Vec3(lx * sc.x, ly * sc.y, lz * sc.z)
            return rot.mul(scaled) + obj.position
        }

        val segments = mutableListOf<WireframeSegment>()

        fun addEdge(p1: Vec3, p2: Vec3) {
            val a = project(p1, basis, w, h) ?: return
            val b = project(p2, basis, w, h) ?: return
            segments.add(WireframeSegment(a.offset, b.offset))
        }

        when (obj.type) {
            ObjectType.GROUND_PLANE, ObjectType.WATER_PLANE -> {
                val y = obj.position.y
                val extent = 14
                val step = 2f
                for (i in -extent..extent step 2) {
                    val v = i.toFloat()
                    addEdge(Vec3(-extent.toFloat(), y, v), Vec3(extent.toFloat(), y, v))
                    addEdge(Vec3(v, y, -extent.toFloat()), Vec3(v, y, extent.toFloat()))
                }
            }
            ObjectType.SPHERE -> {
                val rings = 3
                val segs = 20
                for (r in 0 until rings) {
                    val phi = ((r + 1) * PI / (rings + 1)).toFloat()
                    val y = cos(phi)
                    val rad = sin(phi)
                    for (i in 0 until segs) {
                        val a0 = (i * 2.0 * PI / segs).toFloat()
                        val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
                        addEdge(toWorld(cos(a0) * rad, y, sin(a0) * rad), toWorld(cos(a1) * rad, y, sin(a1) * rad))
                    }
                }
                for (m in 0 until 4) {
                    val theta = (m * PI / 4.0).toFloat()
                    val ct = cos(theta); val st = sin(theta)
                    for (i in 0 until segs) {
                        val a0 = (i * 2.0 * PI / segs).toFloat()
                        val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
                        addEdge(toWorld(sin(a0) * ct, cos(a0), sin(a0) * st), toWorld(sin(a1) * ct, cos(a1), sin(a1) * st))
                    }
                }
            }
            ObjectType.CUBE -> {
                val pts = arrayOf(
                    toWorld(-1f, -1f, -1f), toWorld(1f, -1f, -1f),
                    toWorld(1f, 1f, -1f), toWorld(-1f, 1f, -1f),
                    toWorld(-1f, -1f, 1f), toWorld(1f, -1f, 1f),
                    toWorld(1f, 1f, 1f), toWorld(-1f, 1f, 1f)
                )
                val edges = arrayOf(
                    0 to 1, 1 to 2, 2 to 3, 3 to 0,
                    4 to 5, 5 to 6, 6 to 7, 7 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7
                )
                for ((i, j) in edges) addEdge(pts[i], pts[j])
            }
            ObjectType.CYLINDER -> {
                val segs = 16
                for (i in 0 until segs) {
                    val a0 = (i * 2.0 * PI / segs).toFloat()
                    val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
                    val c0 = cos(a0); val s0 = sin(a0)
                    val c1 = cos(a1); val s1 = sin(a1)
                    addEdge(toWorld(c0, -1f, s0), toWorld(c1, -1f, s1))
                    addEdge(toWorld(c0, 1f, s0), toWorld(c1, 1f, s1))
                    if (i % 2 == 0) addEdge(toWorld(c0, -1f, s0), toWorld(c0, 1f, s0))
                }
            }
            ObjectType.CONE -> {
                val segs = 16
                val apex = toWorld(0f, 1f, 0f)
                for (i in 0 until segs) {
                    val a0 = (i * 2.0 * PI / segs).toFloat()
                    val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
                    val p0 = toWorld(cos(a0), -1f, sin(a0))
                    val p1 = toWorld(cos(a1), -1f, sin(a1))
                    addEdge(p0, p1)
                    if (i % 2 == 0) addEdge(p0, apex)
                }
            }
            ObjectType.PYRAMID -> {
                val apex = toWorld(0f, 1f, 0f)
                val b0 = toWorld(-1f, -1f, -1f)
                val b1 = toWorld(1f, -1f, -1f)
                val b2 = toWorld(1f, -1f, 1f)
                val b3 = toWorld(-1f, -1f, 1f)
                addEdge(b0, b1); addEdge(b1, b2); addEdge(b2, b3); addEdge(b3, b0)
                addEdge(b0, apex); addEdge(b1, apex); addEdge(b2, apex); addEdge(b3, apex)
            }
            ObjectType.TORUS -> {
                val majorR = 0.72f
                val minorR = 0.28f
                val uSteps = 18
                val vSteps = 8
                for (i in 0 until uSteps) {
                    val u0 = (i * 2.0 * PI / uSteps).toFloat()
                    val u1 = ((i + 1) * 2.0 * PI / uSteps).toFloat()
                    for (j in 0 until vSteps) {
                        val v0 = (j * 2.0 * PI / vSteps).toFloat()
                        val v1 = ((j + 1) * 2.0 * PI / vSteps).toFloat()
                        val r0 = majorR + minorR * cos(v0)
                        val r1 = majorR + minorR * cos(v1)
                        val p00 = toWorld(r0 * cos(u0), minorR * sin(v0), r0 * sin(u0))
                        val p10 = toWorld(r0 * cos(u1), minorR * sin(v0), r0 * sin(u1))
                        addEdge(p00, p10)
                        if (i % 3 == 0) {
                            val p01 = toWorld(r1 * cos(u0), minorR * sin(v1), r1 * sin(u0))
                            addEdge(p00, p01)
                        }
                    }
                }
            }
            ObjectType.TERRAIN -> {
                val td = obj.terrainData ?: TerrainData()
                val grid = 16
                val pts = Array(grid + 1) { gz ->
                    Array(grid + 1) { gx ->
                        val u = gx.toFloat() / grid
                        val v = gz.toFloat() / grid
                        val y = td.sampleBilinear(u, v)
                        toWorld(u - 0.5f, y, v - 0.5f)
                    }
                }
                for (gz in 0..grid) {
                    for (gx in 0..grid) {
                        if (gx < grid) addEdge(pts[gz][gx], pts[gz][gx + 1])
                        if (gz < grid) addEdge(pts[gz][gx], pts[gz + 1][gx])
                    }
                }
            }
            ObjectType.LATTICE -> {
                val td = obj.terrainData ?: TerrainData()
                val grid = 12
                val top = Array(grid + 1) { gz ->
                    Array(grid + 1) { gx ->
                        val u = gx.toFloat() / grid
                        val v = gz.toFloat() / grid
                        toWorld(u - 0.5f, td.sampleBilinear(u, v), v - 0.5f)
                    }
                }
                val bot = Array(grid + 1) { gz ->
                    Array(grid + 1) { gx ->
                        val u = gx.toFloat() / grid
                        val v = gz.toFloat() / grid
                        toWorld(u - 0.5f, -td.sampleBilinear(u, v), v - 0.5f)
                    }
                }
                for (gz in 0..grid) {
                    for (gx in 0..grid) {
                        if (gx < grid) {
                            addEdge(top[gz][gx], top[gz][gx + 1])
                            addEdge(bot[gz][gx], bot[gz][gx + 1])
                        }
                        if (gz < grid) {
                            addEdge(top[gz][gx], top[gz + 1][gx])
                            addEdge(bot[gz][gx], bot[gz + 1][gx])
                        }
                    }
                }
            }
            ObjectType.METABALL -> {
                // Core sphere + outer organic influence field halo rings
                val segs = 18
                for (scaleMult in floatArrayOf(0.85f, 1.35f * obj.metaballInfluence.coerceIn(0.4f, 2.0f))) {
                    for (i in 0 until segs) {
                        val a0 = (i * 2.0 * PI / segs).toFloat()
                        val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
                        addEdge(toWorld(cos(a0) * scaleMult, 0f, sin(a0) * scaleMult), toWorld(cos(a1) * scaleMult, 0f, sin(a1) * scaleMult))
                        addEdge(toWorld(cos(a0) * scaleMult, sin(a0) * scaleMult, 0f), toWorld(cos(a1) * scaleMult, sin(a1) * scaleMult, 0f))
                        addEdge(toWorld(0f, cos(a0) * scaleMult, sin(a0) * scaleMult), toWorld(0f, cos(a1) * scaleMult, sin(a1) * scaleMult))
                    }
                }
            }
            ObjectType.TREE -> {
                val geom = TreeGenerator.generate(obj.treeSpec ?: TreeSpec())
                for (b in geom.branches) {
                    addEdge(toWorld(b.start.x, b.start.y, b.start.z), toWorld(b.end.x, b.end.y, b.end.z))
                }
                val segs = 10
                for (leaf in geom.leaves) {
                    for (i in 0 until segs) {
                        val a0 = (i * 2.0 * PI / segs).toFloat()
                        val a1 = ((i + 1) * 2.0 * PI / segs).toFloat()
                        addEdge(
                            toWorld(leaf.center.x + cos(a0) * leaf.radiusX, leaf.center.y, leaf.center.z + sin(a0) * leaf.radiusZ),
                            toWorld(leaf.center.x + cos(a1) * leaf.radiusX, leaf.center.y, leaf.center.z + sin(a1) * leaf.radiusZ)
                        )
                    }
                }
            }
            ObjectType.MESH -> {
                val mesh = obj.meshData ?: ObjMeshParser.createIcosahedronMesh()
                val v = mesh.vertices
                val idx = mesh.indices
                // Cap wireframe edges cleanly for 60fps mobile drafting
                val maxTris = minOf(mesh.triangleCount, 320)
                val stride = if (mesh.triangleCount > maxTris) mesh.triangleCount.toFloat() / maxTris else 1f
                for (k in 0 until maxTris) {
                    val t = (k * stride).toInt().coerceIn(0, mesh.triangleCount - 1)
                    val i0 = idx[t * 3] * 3
                    val i1 = idx[t * 3 + 1] * 3
                    val i2 = idx[t * 3 + 2] * 3
                    val p0 = toWorld(v[i0], v[i0 + 1], v[i0 + 2])
                    val p1 = toWorld(v[i1], v[i1 + 1], v[i1 + 2])
                    val p2 = toWorld(v[i2], v[i2 + 1], v[i2 + 2])
                    addEdge(p0, p1)
                    addEdge(p1, p2)
                    addEdge(p2, p0)
                }
            }
            ObjectType.LIGHT -> {
                val r = 0.55f
                addEdge(toWorld(-r, 0f, 0f), toWorld(r, 0f, 0f))
                addEdge(toWorld(0f, -r, 0f), toWorld(0f, r, 0f))
                addEdge(toWorld(0f, 0f, -r), toWorld(0f, 0f, r))
                val d = r * 0.65f
                addEdge(toWorld(-d, -d, -d), toWorld(d, d, d))
                addEdge(toWorld(-d, d, -d), toWorld(d, -d, d))
                addEdge(toWorld(d, -d, -d), toWorld(-d, d, d))
            }
        }

        return segments
    }

    /**
     * Picks the closest non-plane object near tap coordinates in screen space.
     */
    fun hitTestObject(
        tap: Offset,
        scene: BryceScene,
        viewportWidth: Float,
        viewportHeight: Float
    ): String? {
        val basis = scene.camera.computeBasis()
        var bestId: String? = null
        var bestScore = Float.MAX_VALUE

        for (obj in scene.objects) {
            if (obj.type.isInfinitePlane()) continue
            val center = when (obj.type) {
                ObjectType.TERRAIN -> obj.position + Vec3(0f, obj.scale.y * 0.35f, 0f)
                ObjectType.TREE -> obj.position + Vec3(0f, obj.scale.y * 0.95f, 0f)
                else -> obj.position
            }
            val proj = project(center, basis, viewportWidth, viewportHeight) ?: continue
            val distPx = hypot(tap.x - proj.offset.x, tap.y - proj.offset.y)
            val radiusHint = if (obj.type.isHeightfield() || obj.type == ObjectType.TREE) 115f else 78f
            if (distPx <= radiusHint && distPx < bestScore) {
                bestScore = distPx
                bestId = obj.id
            }
        }
        return bestId
    }
}
