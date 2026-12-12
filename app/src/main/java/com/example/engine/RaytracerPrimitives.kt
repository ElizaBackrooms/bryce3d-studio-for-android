package com.example.engine

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class SurfaceHit(
    val t: Float,
    val point: Vec3,
    val normal: Vec3,
    val localPoint: Vec3,
    val obj: SceneObject,
    val flippedNormal: Boolean = false,
    val materialOverride: MaterialSpec? = null,
    val colorOverride: Vec3? = null
)

/**
 * Closed interval [tEnter, tExit] along a ray for exact CSG Boolean operations.
 */
data class RayInterval(
    val tEnter: Float,
    val enterNormal: Vec3,
    val enterLocal: Vec3,
    val enterObj: SceneObject,
    val enterFlipped: Boolean,
    val tExit: Float,
    val exitNormal: Vec3,
    val exitLocal: Vec3,
    val exitObj: SceneObject,
    val exitFlipped: Boolean
)

/**
 * Precomputed transform wrapper for fast ray-object intersection during a render pass.
 */
class CompiledObject(val obj: SceneObject) {
    val rot: RotMat3 = RotMat3.fromEulerDegrees(obj.rotation.x, obj.rotation.y, obj.rotation.z)
    val scale: Vec3 = obj.safeScale()
    val invScale: Vec3 = Vec3(1f / scale.x, 1f / scale.y, 1f / scale.z)
    val compiledTree: CompiledTree? = if (obj.type == ObjectType.TREE) {
        CompiledTree(obj.treeSpec ?: TreeSpec(), obj.material)
    } else null
    val compiledMesh: CompiledMesh? = if (obj.type == ObjectType.MESH && obj.meshData != null) {
        CompiledMesh(obj.meshData)
    } else null

    fun worldToLocalPoint(p: Vec3): Vec3 {
        val shifted = p - obj.position
        val unrotated = rot.mulTranspose(shifted)
        return Vec3(unrotated.x * invScale.x, unrotated.y * invScale.y, unrotated.z * invScale.z)
    }

    fun worldToLocalDir(d: Vec3): Vec3 {
        val unrotated = rot.mulTranspose(d)
        return Vec3(unrotated.x * invScale.x, unrotated.y * invScale.y, unrotated.z * invScale.z)
    }

    fun localNormalToWorld(n: Vec3): Vec3 {
        // Inverse-transpose normal transformation: R * (n / scale)
        val scaled = Vec3(n.x * invScale.x, n.y * invScale.y, n.z * invScale.z)
        return rot.mul(scaled).normalized()
    }
}

object RaytracerPrimitives {
    private const val EPS = 1e-4f

    fun intersectIntervals(ray: Ray, compiled: CompiledObject): List<RayInterval> {
        val obj = compiled.obj
        return when (obj.type) {
            ObjectType.SPHERE -> intersectSphere(ray, compiled)
            ObjectType.CUBE -> intersectCube(ray, compiled)
            ObjectType.CYLINDER -> intersectCylinder(ray, compiled)
            ObjectType.CONE -> intersectCone(ray, compiled)
            ObjectType.PYRAMID -> intersectPyramid(ray, compiled)
            ObjectType.TORUS -> intersectTorus(ray, compiled)
            else -> emptyList()
        }
    }

    fun intersectSingleHit(ray: Ray, compiled: CompiledObject, tMax: Float): SurfaceHit? {
        return when (compiled.obj.type) {
            ObjectType.GROUND_PLANE, ObjectType.WATER_PLANE -> intersectPlane(ray, compiled.obj, tMax)
            ObjectType.TERRAIN -> intersectTerrain(ray, compiled, tMax)
            ObjectType.LATTICE -> RaytracerAdvancedPrimitives.intersectLattice(ray, compiled, tMax)
            ObjectType.TREE -> RaytracerAdvancedPrimitives.intersectTree(ray, compiled, tMax)
            ObjectType.MESH -> RaytracerAdvancedPrimitives.intersectMesh(ray, compiled, tMax)
            ObjectType.LIGHT, ObjectType.METABALL -> null
            else -> {
                val intervals = intersectIntervals(ray, compiled)
                for (iv in intervals) {
                    if (iv.tEnter > EPS && iv.tEnter < tMax) {
                        val p = ray.at(iv.tEnter)
                        return SurfaceHit(iv.tEnter, p, iv.enterNormal, iv.enterLocal, iv.enterObj, iv.enterFlipped)
                    }
                    if (iv.tExit > EPS && iv.tExit < tMax) {
                        val p = ray.at(iv.tExit)
                        return SurfaceHit(iv.tExit, p, -iv.exitNormal, iv.exitLocal, iv.exitObj, !iv.exitFlipped)
                    }
                }
                null
            }
        }
    }

    private fun intersectPlane(ray: Ray, obj: SceneObject, tMax: Float): SurfaceHit? {
        if (abs(ray.dir.y) < 1e-5f) return null
        val t = (obj.position.y - ray.origin.y) / ray.dir.y
        if (t <= EPS || t >= tMax) return null
        val p = ray.at(t)
        val n = if (ray.dir.y < 0f) Vec3.UP else Vec3(0f, -1f, 0f)
        return SurfaceHit(t, p, n, p - obj.position, obj)
    }

    private fun intersectSphere(ray: Ray, c: CompiledObject): List<RayInterval> {
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)
        val a = ld.dot(ld)
        val b = lo.dot(ld)
        val cc = lo.dot(lo) - 1f
        val disc = b * b - a * cc
        if (disc <= 0f) return emptyList()
        val sq = sqrt(disc)
        val t0 = (-b - sq) / a
        val t1 = (-b + sq) / a
        if (t1 <= EPS) return emptyList()
        val p0 = lo + ld * t0
        val p1 = lo + ld * t1
        return listOf(
            RayInterval(
                tEnter = t0,
                enterNormal = c.localNormalToWorld(p0),
                enterLocal = p0,
                enterObj = c.obj,
                enterFlipped = false,
                tExit = t1,
                exitNormal = c.localNormalToWorld(p1),
                exitLocal = p1,
                exitObj = c.obj,
                exitFlipped = false
            )
        )
    }

    private fun intersectCube(ray: Ray, c: CompiledObject): List<RayInterval> {
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)

        var tMin = -1e9f
        var tMax = 1e9f
        var nEnter = Vec3(1f, 0f, 0f)
        var nExit = Vec3(-1f, 0f, 0f)

        // X slab [-1, 1]
        if (abs(ld.x) < 1e-6f) {
            if (lo.x < -1f || lo.x > 1f) return emptyList()
        } else {
            val inv = 1f / ld.x
            var t1 = (-1f - lo.x) * inv
            var t2 = (1f - lo.x) * inv
            var n1 = Vec3(-1f, 0f, 0f)
            var n2 = Vec3(1f, 0f, 0f)
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
                val tn = n1; n1 = n2; n2 = tn
            }
            if (t1 > tMin) { tMin = t1; nEnter = n1 }
            if (t2 < tMax) { tMax = t2; nExit = n2 }
            if (tMin > tMax) return emptyList()
        }

        // Y slab [-1, 1]
        if (abs(ld.y) < 1e-6f) {
            if (lo.y < -1f || lo.y > 1f) return emptyList()
        } else {
            val inv = 1f / ld.y
            var t1 = (-1f - lo.y) * inv
            var t2 = (1f - lo.y) * inv
            var n1 = Vec3(0f, -1f, 0f)
            var n2 = Vec3(0f, 1f, 0f)
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
                val tn = n1; n1 = n2; n2 = tn
            }
            if (t1 > tMin) { tMin = t1; nEnter = n1 }
            if (t2 < tMax) { tMax = t2; nExit = n2 }
            if (tMin > tMax) return emptyList()
        }

        // Z slab [-1, 1]
        if (abs(ld.z) < 1e-6f) {
            if (lo.z < -1f || lo.z > 1f) return emptyList()
        } else {
            val inv = 1f / ld.z
            var t1 = (-1f - lo.z) * inv
            var t2 = (1f - lo.z) * inv
            var n1 = Vec3(0f, 0f, -1f)
            var n2 = Vec3(0f, 0f, 1f)
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
                val tn = n1; n1 = n2; n2 = tn
            }
            if (t1 > tMin) { tMin = t1; nEnter = n1 }
            if (t2 < tMax) { tMax = t2; nExit = n2 }
            if (tMin > tMax) return emptyList()
        }

        if (tMax <= EPS) return emptyList()
        return listOf(
            RayInterval(
                tEnter = tMin,
                enterNormal = c.localNormalToWorld(nEnter),
                enterLocal = lo + ld * tMin,
                enterObj = c.obj,
                enterFlipped = false,
                tExit = tMax,
                exitNormal = c.localNormalToWorld(nExit),
                exitLocal = lo + ld * tMax,
                exitObj = c.obj,
                exitFlipped = false
            )
        )
    }

    private fun intersectCylinder(ray: Ray, c: CompiledObject): List<RayInterval> {
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)

        // Infinite cylinder x^2 + z^2 <= 1 intersected with y in [-1, 1]
        val a = ld.x * ld.x + ld.z * ld.z
        val b = lo.x * ld.x + lo.z * ld.z
        val cc = lo.x * lo.x + lo.z * lo.z - 1f

        var t0 = -1e9f
        var t1 = 1e9f
        var n0 = Vec3(1f, 0f, 0f)
        var n1 = Vec3(1f, 0f, 0f)

        if (a < 1e-7f) {
            if (cc > 0f) return emptyList()
        } else {
            val disc = b * b - a * cc
            if (disc <= 0f) return emptyList()
            val sq = sqrt(disc)
            t0 = (-b - sq) / a
            t1 = (-b + sq) / a
            val p0 = lo + ld * t0
            val p1 = lo + ld * t1
            n0 = Vec3(p0.x, 0f, p0.z)
            n1 = Vec3(p1.x, 0f, p1.z)
        }

        // Clip with y in [-1, 1]
        if (abs(ld.y) < 1e-6f) {
            if (lo.y < -1f || lo.y > 1f) return emptyList()
        } else {
            var ty0 = (-1f - lo.y) / ld.y
            var ty1 = (1f - lo.y) / ld.y
            var ny0 = Vec3(0f, -1f, 0f)
            var ny1 = Vec3(0f, 1f, 0f)
            if (ty0 > ty1) {
                val tmp = ty0; ty0 = ty1; ty1 = tmp
                val tn = ny0; ny0 = ny1; ny1 = tn
            }
            if (ty0 > t0) { t0 = ty0; n0 = ny0 }
            if (ty1 < t1) { t1 = ty1; n1 = ny1 }
        }

        if (t0 >= t1 || t1 <= EPS) return emptyList()
        return listOf(
            RayInterval(
                tEnter = t0,
                enterNormal = c.localNormalToWorld(n0),
                enterLocal = lo + ld * t0,
                enterObj = c.obj,
                enterFlipped = false,
                tExit = t1,
                exitNormal = c.localNormalToWorld(n1),
                exitLocal = lo + ld * t1,
                exitObj = c.obj,
                exitFlipped = false
            )
        )
    }

    /**
     * Cone: apex at y = +1, base radius 1 at y = -1. Radius r(y) = 0.5 * (1 - y).
     */
    private fun intersectCone(ray: Ray, c: CompiledObject): List<RayInterval> {
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)
        val k = 0.5f
        val k2 = k * k
        val oy = 1f - lo.y
        val dy = -ld.y

        val a = ld.x * ld.x + ld.z * ld.z - k2 * dy * dy
        val b = lo.x * ld.x + lo.z * ld.z - k2 * oy * dy
        val cc = lo.x * lo.x + lo.z * lo.z - k2 * oy * oy

        val hits = ArrayList<Pair<Float, Vec3>>(4)

        if (abs(a) > 1e-6f) {
            val disc = b * b - a * cc
            if (disc >= 0f) {
                val sq = sqrt(disc)
                val roots = floatArrayOf((-b - sq) / a, (-b + sq) / a)
                for (t in roots) {
                    val p = lo + ld * t
                    if (p.y in -1f..1f) {
                        val r = hypot(p.x, p.z).coerceAtLeast(1e-5f)
                        val n = Vec3(p.x / r, k, p.z / r)
                        hits.add(t to n)
                    }
                }
            }
        } else if (abs(b) > 1e-6f) {
            // Ray is parallel to a cone generator: solve linear equation 2*b*t + cc = 0
            val t = -cc / (2f * b)
            val p = lo + ld * t
            if (p.y in -1f..1f) {
                val r = hypot(p.x, p.z).coerceAtLeast(1e-5f)
                val n = Vec3(p.x / r, k, p.z / r)
                hits.add(t to n)
            }
        }

        // Base cap at y = -1
        if (abs(ld.y) > 1e-6f) {
            val tb = (-1f - lo.y) / ld.y
            val pb = lo + ld * tb
            if (pb.x * pb.x + pb.z * pb.z <= 1f) {
                hits.add(tb to Vec3(0f, -1f, 0f))
            }
        }

        if (hits.size < 2) return emptyList()
        hits.sortBy { it.first }
        val enter = hits.first()
        val exit = hits.last()
        if (exit.first <= EPS || exit.first - enter.first < 1e-5f) return emptyList()
        return listOf(
            RayInterval(
                tEnter = enter.first,
                enterNormal = c.localNormalToWorld(enter.second),
                enterLocal = lo + ld * enter.first,
                enterObj = c.obj,
                enterFlipped = false,
                tExit = exit.first,
                exitNormal = c.localNormalToWorld(exit.second),
                exitLocal = lo + ld * exit.first,
                exitObj = c.obj,
                exitFlipped = false
            )
        )
    }

    /**
     * 4-sided Pyramid as convex intersection of 5 half-spaces:
     * base y >= -1, and 4 sloped faces |x| + 0.5*(y+1) <= 1, |z| + 0.5*(y+1) <= 1.
     */
    private fun intersectPyramid(ray: Ray, c: CompiledObject): List<RayInterval> {
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)

        // Half-space planes n.p <= d
        val planes = arrayOf(
            Pair(Vec3(0f, -1f, 0f), 1f),
            Pair(Vec3(1f, 0.5f, 0f), 0.5f),
            Pair(Vec3(-1f, 0.5f, 0f), 0.5f),
            Pair(Vec3(0f, 0.5f, 1f), 0.5f),
            Pair(Vec3(0f, 0.5f, -1f), 0.5f)
        )

        var tEnter = -1e9f
        var tExit = 1e9f
        var nEnter = Vec3.UP
        var nExit = Vec3.UP

        for ((n, d) in planes) {
            val denom = n.dot(ld)
            val dist = d - n.dot(lo)
            if (abs(denom) < 1e-6f) {
                if (dist < 0f) return emptyList()
            } else {
                val t = dist / denom
                if (denom < 0f) {
                    if (t > tEnter) { tEnter = t; nEnter = n }
                } else {
                    if (t < tExit) { tExit = t; nExit = n }
                }
                if (tEnter > tExit) return emptyList()
            }
        }

        if (tExit <= EPS) return emptyList()
        return listOf(
            RayInterval(
                tEnter = tEnter,
                enterNormal = c.localNormalToWorld(nEnter),
                enterLocal = lo + ld * tEnter,
                enterObj = c.obj,
                enterFlipped = false,
                tExit = tExit,
                exitNormal = c.localNormalToWorld(nExit),
                exitLocal = lo + ld * tExit,
                exitObj = c.obj,
                exitFlipped = false
            )
        )
    }

    /**
     * Torus in XZ plane: major radius R = 0.72, minor radius r = 0.28.
     * Accelerated with bounding sphere test + accurate SDF sphere tracing for entry & exit!
     */
    private fun intersectTorus(ray: Ray, c: CompiledObject): List<RayInterval> {
        val lo = c.worldToLocalPoint(ray.origin)
        val ldRaw = c.worldToLocalDir(ray.dir)
        val ldLen = ldRaw.length()
        if (ldLen < 1e-6f) return emptyList()
        val ld = ldRaw / ldLen

        // Bounding sphere radius = R + r = 1.02
        val b = lo.dot(ld)
        val cc = lo.dot(lo) - 1.05f
        val disc = b * b - cc
        if (disc <= 0f) return emptyList()
        val sq = sqrt(disc)
        val tBound0 = max(0f, -b - sq)
        val tBound1 = -b + sq
        if (tBound1 <= 0f) return emptyList()

        val majorR = 0.72f
        val minorR = 0.28f

        fun sdf(p: Vec3): Float {
            val qx = hypot(p.x, p.z) - majorR
            return hypot(qx, p.y) - minorR
        }

        fun grad(p: Vec3): Vec3 {
            val e = 0.002f
            return Vec3(
                sdf(Vec3(p.x + e, p.y, p.z)) - sdf(Vec3(p.x - e, p.y, p.z)),
                sdf(Vec3(p.x, p.y + e, p.z)) - sdf(Vec3(p.x, p.y - e, p.z)),
                sdf(Vec3(p.x, p.y, p.z + e)) - sdf(Vec3(p.x, p.y, p.z - e))
            ).normalized()
        }

        // March forward to find entry
        var t = tBound0
        var hitEnter = -1f
        for (i in 0 until 44) {
            val p = lo + ld * t
            val d = sdf(p)
            if (d < 0.0025f) {
                hitEnter = t
                break
            }
            t += d.coerceAtLeast(0.004f)
            if (t > tBound1) break
        }
        if (hitEnter < 0f) return emptyList()

        // March backward from tBound1 to find exit for CSG interval closure
        var tb = tBound1
        var hitExit = hitEnter + 0.05f
        for (i in 0 until 36) {
            val p = lo + ld * tb
            val d = sdf(p)
            if (d < 0.003f) {
                hitExit = tb
                break
            }
            tb -= d.coerceAtLeast(0.005f)
            if (tb <= hitEnter) break
        }

        val pEnter = lo + ld * hitEnter
        val pExit = lo + ld * hitExit
        return listOf(
            RayInterval(
                tEnter = hitEnter / ldLen,
                enterNormal = c.localNormalToWorld(grad(pEnter)),
                enterLocal = pEnter,
                enterObj = c.obj,
                enterFlipped = false,
                tExit = hitExit / ldLen,
                exitNormal = c.localNormalToWorld(grad(pExit)),
                exitLocal = pExit,
                exitObj = c.obj,
                exitFlipped = false
            )
        )
    }

    /**
     * Terrain Heightfield Intersection:
     * Local space box x in [-0.5, 0.5], z in [-0.5, 0.5], y in [0, 1].
     * Uses fast AABB clipping + coarse raymarching + 5-step binary refinement!
     */
    private fun intersectTerrain(ray: Ray, c: CompiledObject, tMaxWorld: Float): SurfaceHit? {
        val td = c.obj.terrainData ?: return null
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)

        // Intersect local AABB: x in [-0.5, 0.5], y in [0, 1.02], z in [-0.5, 0.5]
        var tNear = EPS
        var tFar = tMaxWorld

        fun clipAxis(o: Float, d: Float, mn: Float, mx: Float): Boolean {
            if (abs(d) < 1e-6f) {
                return o in mn..mx
            }
            var t1 = (mn - o) / d
            var t2 = (mx - o) / d
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tNear) tNear = t1
            if (t2 < tFar) tFar = t2
            return tNear <= tFar
        }

        if (!clipAxis(lo.x, ld.x, -0.5f, 0.5f)) return null
        if (!clipAxis(lo.y, ld.y, -0.01f, 1.02f)) return null
        if (!clipAxis(lo.z, ld.z, -0.5f, 0.5f)) return null
        if (tFar <= EPS) return null

        val steps = 56
        val dt = (tFar - tNear) / steps
        if (dt <= 1e-6f) return null
        var prevT = tNear
        var prevDiff = (lo.y + ld.y * prevT) - td.sampleBilinear(lo.x + ld.x * prevT + 0.5f, lo.z + ld.z * prevT + 0.5f)
        if (prevDiff <= 0f) {
            val pLocal = lo + ld * prevT
            val nLocal = terrainNormal(td, pLocal.x + 0.5f, pLocal.z + 0.5f)
            // Ignore tiny surface-start self-intersection when shadow/reflection ray heads outward
            val exitingFromSurface = tNear <= EPS * 2f && ld.dot(nLocal) > 0f
            if (!exitingFromSurface) {
                return SurfaceHit(prevT, ray.at(prevT), c.localNormalToWorld(nLocal), pLocal, c.obj)
            }
        }

        var t = tNear + dt
        for (i in 1..steps) {
            val curT = if (i == steps) tFar else t
            val px = lo.x + ld.x * curT
            val py = lo.y + ld.y * curT
            val pz = lo.z + ld.z * curT
            val h = td.sampleBilinear(px + 0.5f, pz + 0.5f)
            val diff = py - h
            if (diff <= 0f && prevDiff > 0f) {
                // 7-step binary search refinement for crisp terrain silhouette & shadow accuracy
                var loT = prevT
                var hiT = curT
                for (b in 0 until 7) {
                    val mid = 0.5f * (loT + hiT)
                    val mp = lo + ld * mid
                    val mh = td.sampleBilinear(mp.x + 0.5f, mp.z + 0.5f)
                    if (mp.y - mh <= 0f) hiT = mid else loT = mid
                }
                val finalT = 0.5f * (loT + hiT)
                val finalLocal = lo + ld * finalT
                val nLocal = terrainNormal(td, finalLocal.x + 0.5f, finalLocal.z + 0.5f)
                return SurfaceHit(finalT, ray.at(finalT), c.localNormalToWorld(nLocal), finalLocal, c.obj)
            }
            prevT = curT
            prevDiff = diff
            t += dt
        }
        return null
    }

    private fun terrainNormal(td: TerrainData, u: Float, v: Float): Vec3 {
        val eps = 1f / (td.resolution - 1)
        val hL = td.sampleBilinear(u - eps, v)
        val hR = td.sampleBilinear(u + eps, v)
        val hD = td.sampleBilinear(u, v - eps)
        val hU = td.sampleBilinear(u, v + eps)
        return Vec3(hL - hR, 2f * eps, hD - hU).normalized()
    }
}
