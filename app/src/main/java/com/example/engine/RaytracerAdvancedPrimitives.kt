package com.example.engine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Fast AABB helper for BVH, Trees, and Metaball Field bounds.
 */
data class Aabb(val min: Vec3, val max: Vec3) {
    fun intersect(ray: Ray, tMaxWorld: Float): Pair<Float, Float>? {
        var tNear = 1e-4f
        var tFar = tMaxWorld
        // X
        if (abs(ray.dir.x) < 1e-6f) {
            if (ray.origin.x < min.x || ray.origin.x > max.x) return null
        } else {
            val inv = 1f / ray.dir.x
            var t1 = (min.x - ray.origin.x) * inv
            var t2 = (max.x - ray.origin.x) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tNear) tNear = t1
            if (t2 < tFar) tFar = t2
            if (tNear > tFar) return null
        }
        // Y
        if (abs(ray.dir.y) < 1e-6f) {
            if (ray.origin.y < min.y || ray.origin.y > max.y) return null
        } else {
            val inv = 1f / ray.dir.y
            var t1 = (min.y - ray.origin.y) * inv
            var t2 = (max.y - ray.origin.y) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tNear) tNear = t1
            if (t2 < tFar) tFar = t2
            if (tNear > tFar) return null
        }
        // Z
        if (abs(ray.dir.z) < 1e-6f) {
            if (ray.origin.z < min.z || ray.origin.z > max.z) return null
        } else {
            val inv = 1f / ray.dir.z
            var t1 = (min.z - ray.origin.z) * inv
            var t2 = (max.z - ray.origin.z) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tNear) tNear = t1
            if (t2 < tFar) tFar = t2
            if (tNear > tFar) return null
        }
        if (tFar <= 1e-4f) return null
        return tNear to tFar
    }
}

/**
 * Compiled BVH-accelerated Triangle Mesh for imported Wavefront .OBJ models.
 */
class CompiledMesh(mesh: MeshData) {
    val v: FloatArray = mesh.vertices
    val idx: IntArray = mesh.indices
    val triCount: Int = mesh.triangleCount
    val triNormals: Array<Vec3>
    val root: BvhNode?

    class BvhNode(
        val box: Aabb,
        val left: BvhNode? = null,
        val right: BvhNode? = null,
        val triIndices: IntArray? = null
    )

    init {
        triNormals = Array(triCount) { t ->
            val i0 = idx[t * 3] * 3
            val i1 = idx[t * 3 + 1] * 3
            val i2 = idx[t * 3 + 2] * 3
            val p0 = Vec3(v[i0], v[i0 + 1], v[i0 + 2])
            val p1 = Vec3(v[i1], v[i1 + 1], v[i1 + 2])
            val p2 = Vec3(v[i2], v[i2 + 1], v[i2 + 2])
            (p1 - p0).cross(p2 - p0).normalized()
        }
        root = if (triCount > 0) buildNode((0 until triCount).toList(), 0) else null
    }

    private fun triBounds(t: Int): Aabb {
        val i0 = idx[t * 3] * 3
        val i1 = idx[t * 3 + 1] * 3
        val i2 = idx[t * 3 + 2] * 3
        val minX = min(v[i0], min(v[i1], v[i2])) - 1e-4f
        val minY = min(v[i0 + 1], min(v[i1 + 1], v[i2 + 1])) - 1e-4f
        val minZ = min(v[i0 + 2], min(v[i1 + 2], v[i2 + 2])) - 1e-4f
        val maxX = max(v[i0], max(v[i1], v[i2])) + 1e-4f
        val maxY = max(v[i0 + 1], max(v[i1 + 1], v[i2 + 1])) + 1e-4f
        val maxZ = max(v[i0 + 2], max(v[i1 + 2], v[i2 + 2])) + 1e-4f
        return Aabb(Vec3(minX, minY, minZ), Vec3(maxX, maxY, maxZ))
    }

    private fun buildNode(tris: List<Int>, depth: Int): BvhNode {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (t in tris) {
            val b = triBounds(t)
            if (b.min.x < minX) minX = b.min.x; if (b.min.y < minY) minY = b.min.y; if (b.min.z < minZ) minZ = b.min.z
            if (b.max.x > maxX) maxX = b.max.x; if (b.max.y > maxY) maxY = b.max.y; if (b.max.z > maxZ) maxZ = b.max.z
        }
        val box = Aabb(Vec3(minX, minY, minZ), Vec3(maxX, maxY, maxZ))
        if (tris.size <= 6 || depth >= 10) {
            return BvhNode(box = box, triIndices = tris.toIntArray())
        }
        val dx = maxX - minX; val dy = maxY - minY; val dz = maxZ - minZ
        val axis = if (dx >= dy && dx >= dz) 0 else if (dy >= dz) 1 else 2
        val sorted = tris.sortedBy { t ->
            val i0 = idx[t * 3] * 3 + axis
            val i1 = idx[t * 3 + 1] * 3 + axis
            val i2 = idx[t * 3 + 2] * 3 + axis
            (v[i0] + v[i1] + v[i2]) * 0.3333f
        }
        val mid = sorted.size / 2
        return BvhNode(
            box = box,
            left = buildNode(sorted.subList(0, mid), depth + 1),
            right = buildNode(sorted.subList(mid, sorted.size), depth + 1)
        )
    }

    fun intersectLocal(localRay: Ray, maxT: Float): Pair<Float, Vec3>? {
        val r = root ?: return null
        var bestT = maxT
        var bestNormal: Vec3? = null

        fun traverse(node: BvhNode) {
            val hitBox = node.box.intersect(localRay, bestT) ?: return
            if (hitBox.first >= bestT) return
            val leaf = node.triIndices
            if (leaf != null) {
                for (t in leaf) {
                    val i0 = idx[t * 3] * 3
                    val i1 = idx[t * 3 + 1] * 3
                    val i2 = idx[t * 3 + 2] * 3
                    val v0 = Vec3(v[i0], v[i0 + 1], v[i0 + 2])
                    val v1 = Vec3(v[i1], v[i1 + 1], v[i1 + 2])
                    val v2 = Vec3(v[i2], v[i2 + 1], v[i2 + 2])
                    val hitT = mollerTrumbore(localRay, v0, v1, v2, bestT)
                    if (hitT != null && hitT < bestT) {
                        bestT = hitT
                        bestNormal = triNormals[t]
                    }
                }
            } else {
                node.left?.let { traverse(it) }
                node.right?.let { traverse(it) }
            }
        }

        traverse(r)
        val n = bestNormal ?: return null
        return bestT to n
    }

    private fun mollerTrumbore(ray: Ray, v0: Vec3, v1: Vec3, v2: Vec3, maxT: Float): Float? {
        val e1 = v1 - v0
        val e2 = v2 - v0
        val h = ray.dir.cross(e2)
        val a = e1.dot(h)
        if (abs(a) < 1e-6f) return null
        val f = 1f / a
        val s = ray.origin - v0
        val u = f * s.dot(h)
        if (u < 0f || u > 1f) return null
        val q = s.cross(e1)
        val vParam = f * ray.dir.dot(q)
        if (vParam < 0f || u + vParam > 1f) return null
        val t = f * e2.dot(q)
        return if (t > 1e-4f && t < maxT) t else null
    }
}

/**
 * Compiled Bryce 5 Tree with tight local AABB and pre-built bark & foliage materials.
 */
class CompiledTree(spec: TreeSpec, baseMaterial: MaterialSpec) {
    val geometry: TreeGeometry = TreeGenerator.generate(spec)
    val aabb: Aabb = Aabb(geometry.boundMin, geometry.boundMax)
    val barkMaterial: MaterialSpec = baseMaterial.copy(
        name = "Tree Bark",
        diffuseColor = spec.trunkColor,
        secondaryColor = 0xFF2B1D16,
        specular = 0.14f,
        shininess = 14f,
        reflectivity = 0.02f,
        transparency = 0f,
        textureType = TextureType.WOOD,
        textureScale = 3.2f,
        bumpStrength = 0.35f
    )
    val leafMaterial: MaterialSpec = baseMaterial.copy(
        name = "Tree Foliage",
        diffuseColor = spec.foliageColor,
        secondaryColor = 0xFF1A3A24,
        specular = 0.24f,
        shininess = 22f,
        reflectivity = if (spec.species == TreeSpecies.ALIEN_CORAL) 0.45f else 0.04f,
        transparency = 0f,
        textureType = TextureType.GRANITE,
        textureScale = 4.2f,
        bumpStrength = 0.42f
    )
}

/**
 * Compiled Bryce 5 Organic Metaball Field Group!
 * Uses smooth Wyvill polynomial falloff f(r) = (1 - r²/R²)³ so multiple metaballs melt
 * seamlessly together with blended surface colors & glossy liquid-chrome reflections.
 */
class CompiledMetaballGroup(val balls: List<SceneObject>) {
    val worldBounds: Aabb
    private val centers: Array<Vec3> = balls.map { it.position }.toTypedArray()
    private val radiiSq: FloatArray = balls.map { b ->
        val r = (max(b.scale.x, max(b.scale.y, b.scale.z)).coerceAtLeast(0.25f) * 1.65f * b.metaballInfluence.coerceIn(0.4f, 2.5f))
        r * r
    }.toFloatArray()
    private val signs: FloatArray = balls.map { b ->
        val mag = b.metaballInfluence.coerceIn(0.35f, 2.5f)
        if (b.booleanRole == BooleanRole.NEGATIVE) -mag else mag
    }.toFloatArray()
    private val colors: Array<Vec3> = balls.map { Vec3.fromArgb(it.material.diffuseColor) }.toTypedArray()

    init {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (i in balls.indices) {
            val c = centers[i]
            val r = sqrt(radiiSq[i])
            if (c.x - r < minX) minX = c.x - r
            if (c.y - r < minY) minY = c.y - r
            if (c.z - r < minZ) minZ = c.z - r
            if (c.x + r > maxX) maxX = c.x + r
            if (c.y + r > maxY) maxY = c.y + r
            if (c.z + r > maxZ) maxZ = c.z + r
        }
        worldBounds = Aabb(Vec3(minX, minY, minZ), Vec3(maxX, maxY, maxZ))
    }

    private fun evaluateField(p: Vec3): Float {
        var sum = 0f
        for (i in centers.indices) {
            val d = p - centers[i]
            val d2 = d.dot(d)
            val r2 = radiiSq[i]
            if (d2 < r2) {
                val u = 1f - d2 / r2
                sum += signs[i] * u * u * u
            }
        }
        return sum - ISO_THRESHOLD
    }

    private fun evaluateNormalAndBlend(p: Vec3): Pair<Vec3, Pair<SceneObject, Vec3>> {
        var gx = 0f; var gy = 0f; var gz = 0f
        var bestWeight = -1f
        var dominantObj = balls[0]
        var blendedColor = Vec3.ZERO
        var totalWeight = 0f

        for (i in centers.indices) {
            val d = p - centers[i]
            val d2 = d.dot(d)
            val r2 = radiiSq[i]
            if (d2 < r2) {
                val u = 1f - d2 / r2
                val w = u * u * u * abs(signs[i])
                if (signs[i] > 0f) {
                    blendedColor += colors[i] * w
                    totalWeight += w
                    if (w > bestWeight) {
                        bestWeight = w
                        dominantObj = balls[i]
                    }
                }
                // Analytical outward normal = -grad(f) = 6 * sign * u^2 * (p - c) / R^2
                val k = 6f * signs[i] * u * u / r2
                gx += d.x * k
                gy += d.y * k
                gz += d.z * k
            }
        }
        val normal = Vec3(gx, gy, gz).normalized()
        val finalColor = if (totalWeight > 1e-4f) blendedColor / totalWeight else colors[0]
        return normal to (dominantObj to finalColor)
    }

    fun intersect(ray: Ray, maxT: Float): SurfaceHit? {
        val span = worldBounds.intersect(ray, maxT) ?: return null
        val tStart = span.first
        val tEnd = min(span.second, maxT)
        if (tEnd <= tStart + 1e-6f) return null
        val steps = 46
        val dt = ((tEnd - tStart) / steps).coerceAtLeast(0.016f)

        var prevT = tStart
        var prevF = evaluateField(ray.at(prevT))
        if (prevF >= 0f) {
            val p = ray.at(prevT)
            val (n, dom) = evaluateNormalAndBlend(p)
            // Ignore surface-origin self-intersection for outward shadow/reflection rays
            val exitingFromSurface = tStart <= 2e-4f && ray.dir.dot(n) > 0f
            if (!exitingFromSurface) {
                return SurfaceHit(prevT, p, n, p - dom.first.position, dom.first, colorOverride = dom.second)
            }
        }

        var t = tStart
        while (t < tEnd) {
            val curT = min(t + dt, tEnd)
            val f = evaluateField(ray.at(curT))
            if (f >= 0f && prevF < 0f) {
                var lo = prevT
                var hi = curT
                for (b in 0 until 7) {
                    val mid = 0.5f * (lo + hi)
                    if (evaluateField(ray.at(mid)) >= 0f) hi = mid else lo = mid
                }
                val finalT = 0.5f * (lo + hi)
                val p = ray.at(finalT)
                val (n, dom) = evaluateNormalAndBlend(p)
                return SurfaceHit(finalT, p, n, p - dom.first.position, dom.first, colorOverride = dom.second)
            }
            prevT = curT
            prevF = f
            t = curT
        }
        return null
    }

    companion object {
        private const val ISO_THRESHOLD = 0.36f
    }
}

object RaytracerAdvancedPrimitives {
    private const val EPS = 1e-4f

    /**
     * Classic Bryce Symmetrical Lattice:
     * Mirrored dual-sided heightmap where solid region is |y| <= h(u, v) in [-0.5, 0.5] x [-1, 1] x [-0.5, 0.5].
     */
    fun intersectLattice(ray: Ray, c: CompiledObject, tMaxWorld: Float): SurfaceHit? {
        val td = c.obj.terrainData ?: return null
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)

        val localBox = Aabb(Vec3(-0.5f, -1.02f, -0.5f), Vec3(0.5f, 1.02f, 0.5f))
        val span = localBox.intersect(Ray(lo, ld), tMaxWorld) ?: return null
        val tNear = span.first
        val tFar = span.second

        fun sdf(p: Vec3): Float {
            val h = td.sampleBilinear(p.x + 0.5f, p.z + 0.5f)
            return abs(p.y) - h
        }

        fun latticeNormal(p: Vec3): Vec3 {
            val eps = 1f / (td.resolution - 1)
            val u = p.x + 0.5f
            val v = p.z + 0.5f
            val hL = td.sampleBilinear(u - eps, v)
            val hR = td.sampleBilinear(u + eps, v)
            val hD = td.sampleBilinear(u, v - eps)
            val hU = td.sampleBilinear(u, v + eps)
            val ySign = if (p.y >= 0f) 1f else -1f
            return Vec3(hL - hR, 2f * eps * ySign, hD - hU).normalized()
        }

        val steps = 56
        val dt = (tFar - tNear) / steps
        if (dt <= 1e-6f) return null
        var prevT = tNear
        var prevSdf = sdf(lo + ld * prevT)
        if (prevSdf <= 0f) {
            val pLocal = lo + ld * prevT
            val nLocal = latticeNormal(pLocal)
            val exitingFromSurface = tNear <= EPS * 2f && ld.dot(nLocal) > 0f
            if (!exitingFromSurface) {
                return SurfaceHit(prevT, ray.at(prevT), c.localNormalToWorld(nLocal), pLocal, c.obj)
            }
        }

        var t = tNear + dt
        for (i in 1..steps) {
            val curT = if (i == steps) tFar else t
            val p = lo + ld * curT
            val curSdf = sdf(p)
            if (curSdf <= 0f && prevSdf > 0f) {
                var loT = prevT
                var hiT = curT
                for (b in 0 until 7) {
                    val mid = 0.5f * (loT + hiT)
                    if (sdf(lo + ld * mid) <= 0f) hiT = mid else loT = mid
                }
                val finalT = 0.5f * (loT + hiT)
                val finalLocal = lo + ld * finalT
                return SurfaceHit(finalT, ray.at(finalT), c.localNormalToWorld(latticeNormal(finalLocal)), finalLocal, c.obj)
            }
            prevT = curT
            prevSdf = curSdf
            t += dt
        }
        return null
    }

    /**
     * Bryce 5 Procedural Tree Raytracer:
     * Intersects tapered woody branch capsules (bark material) & foliage ellipsoids (leaf material).
     */
    fun intersectTree(ray: Ray, c: CompiledObject, tMaxWorld: Float): SurfaceHit? {
        val tree = c.compiledTree ?: return null
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)
        val localRay = Ray(lo, ld)

        tree.aabb.intersect(localRay, tMaxWorld) ?: return null

        var bestT = tMaxWorld
        var bestNormal: Vec3? = null
        var bestLocal: Vec3? = null
        var bestMat: MaterialSpec? = null

        // 1. Intersect branches (capsules approximated tightly by tapered segment cylinder)
        for (b in tree.geometry.branches) {
            val hit = intersectBranchSegment(localRay, b, bestT)
            if (hit != null && hit.first < bestT) {
                bestT = hit.first
                bestNormal = hit.second
                bestLocal = lo + ld * bestT
                bestMat = tree.barkMaterial
            }
        }

        // 2. Intersect foliage crown ellipsoids
        for (leaf in tree.geometry.leaves) {
            val hit = intersectEllipsoid(localRay, leaf.center, leaf.radiusX, leaf.radiusY, leaf.radiusZ, bestT)
            if (hit != null && hit.first < bestT) {
                bestT = hit.first
                bestNormal = hit.second
                bestLocal = lo + ld * bestT
                bestMat = tree.leafMaterial
            }
        }

        val nLocal = bestNormal ?: return null
        val pLocal = bestLocal ?: return null
        return SurfaceHit(
            t = bestT,
            point = ray.at(bestT),
            normal = c.localNormalToWorld(nLocal),
            localPoint = pLocal,
            obj = c.obj,
            materialOverride = bestMat
        )
    }

    private fun intersectBranchSegment(ray: Ray, b: TreeBranch, maxT: Float): Pair<Float, Vec3>? {
        val ba = b.end - b.start
        val baLenSq = ba.dot(ba)
        if (baLenSq < 1e-6f) return null
        val r = (b.radiusStart + b.radiusEnd) * 0.5f

        val oa = ray.origin - b.start
        val baba = baLenSq
        val bard = ba.dot(ray.dir)
        val baoa = ba.dot(oa)
        val rdoa = ray.dir.dot(oa)
        val oaoa = oa.dot(oa)

        val a = baba * ray.dir.dot(ray.dir) - bard * bard
        val bb = baba * rdoa - baoa * bard
        val cc = baba * oaoa - baoa * baoa - r * r * baba
        val h = bb * bb - a * cc
        if (h < 0f || abs(a) < 1e-6f) return null

        val t = (-bb - sqrt(h)) / a
        if (t <= EPS || t >= maxT) return null
        val y = baoa + t * bard
        if (y in 0f..baba) {
            val p = ray.origin + ray.dir * t
            val proj = b.start + ba * (y / baba)
            return t to (p - proj).normalized()
        }
        return null
    }

    private fun intersectEllipsoid(
        ray: Ray,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        maxT: Float
    ): Pair<Float, Vec3>? {
        val invX = 1f / rx.coerceAtLeast(0.02f)
        val invY = 1f / ry.coerceAtLeast(0.02f)
        val invZ = 1f / rz.coerceAtLeast(0.02f)
        val oc = ray.origin - center
        val so = Vec3(oc.x * invX, oc.y * invY, oc.z * invZ)
        val sd = Vec3(ray.dir.x * invX, ray.dir.y * invY, ray.dir.z * invZ)
        val a = sd.dot(sd)
        val b = so.dot(sd)
        val cc = so.dot(so) - 1f
        val disc = b * b - a * cc
        if (disc <= 0f) return null
        val t = (-b - sqrt(disc)) / a
        if (t <= EPS || t >= maxT) return null
        val p = so + sd * t
        val n = Vec3(p.x * invX, p.y * invY, p.z * invZ).normalized()
        return t to n
    }

    /**
     * Imported Wavefront .OBJ Mesh BVH Ray-Triangle Intersector.
     */
    fun intersectMesh(ray: Ray, c: CompiledObject, tMaxWorld: Float): SurfaceHit? {
        val mesh = c.compiledMesh ?: return null
        val lo = c.worldToLocalPoint(ray.origin)
        val ld = c.worldToLocalDir(ray.dir)
        val hit = mesh.intersectLocal(Ray(lo, ld), tMaxWorld) ?: return null
        val finalT = hit.first
        val pLocal = lo + ld * finalT
        return SurfaceHit(
            t = finalT,
            point = ray.at(finalT),
            normal = c.localNormalToWorld(hit.second),
            localPoint = pLocal,
            obj = c.obj
        )
    }
}
