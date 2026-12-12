package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Tapered woody branch segment in tree local space (base y = 0, crown up to y ~ 2.0).
 */
data class TreeBranch(
    val start: Vec3,
    val end: Vec3,
    val radiusStart: Float,
    val radiusEnd: Float
)

/**
 * Foliage crown lobe cluster (ellipsoid/sphere) in tree local space.
 */
data class TreeLeafCluster(
    val center: Vec3,
    val radiusX: Float,
    val radiusY: Float,
    val radiusZ: Float
)

data class TreeGeometry(
    val branches: List<TreeBranch>,
    val leaves: List<TreeLeafCluster>,
    val boundMin: Vec3,
    val boundMax: Vec3
)

/**
 * Classic Bryce 5 Procedural Tree Lab Generator!
 * Deterministically builds branching trunks, limbs, and foliage clusters for 5 distinct species.
 */
object TreeGenerator {

    fun generate(spec: TreeSpec): TreeGeometry {
        val rng = Random(spec.seed * 7919 + spec.species.ordinal * 31)
        val branches = mutableListOf<TreeBranch>()
        val leaves = mutableListOf<TreeLeafCluster>()

        val baseRadius = spec.trunkThickness.coerceIn(0.08f, 0.42f) * 0.55f
        val branchFactor = spec.branchiness.coerceIn(0.2f, 1.0f)
        val gravity = spec.gravity.coerceIn(-0.4f, 0.8f)
        val leafDensity = spec.foliageDensity.coerceIn(0f, 1.0f)
        val leafSize = spec.foliageScale.coerceIn(0.2f, 1.0f)

        when (spec.species) {
            TreeSpecies.ALPINE_PINE -> {
                // Tall straight trunk + tiered downward-sloping evergreen boughs
                val trunkTop = Vec3(0f, 2.05f, 0f)
                branches.add(TreeBranch(Vec3(0f, 0f, 0f), Vec3(0f, 1.0f, 0f), baseRadius * 1.15f, baseRadius * 0.68f))
                branches.add(TreeBranch(Vec3(0f, 1.0f, 0f), trunkTop, baseRadius * 0.68f, baseRadius * 0.14f))

                val tiers = (4 + (branchFactor * 4).toInt()).coerceIn(4, 8)
                for (t in 0 until tiers) {
                    val frac = t.toFloat() / tiers
                    val y = 0.48f + frac * 1.45f
                    val tierRadius = (1.05f - frac * 0.78f) * (0.65f + 0.5f * branchFactor)
                    val boughs = if (t == tiers - 1) 3 else 5
                    for (b in 0 until boughs) {
                        val angle = (b * 2.0 * PI / boughs + t * 0.7 + rng.nextFloat() * 0.35).toFloat()
                        val end = Vec3(
                            cos(angle) * tierRadius,
                            y - gravity * 0.35f * tierRadius + (1f - frac) * 0.04f,
                            sin(angle) * tierRadius
                        )
                        val start = Vec3(0f, y, 0f)
                        branches.add(TreeBranch(start, end, baseRadius * (0.42f - frac * 0.25f), baseRadius * 0.08f))

                        if (leafDensity > 0.08f) {
                            val mid = start.lerp(end, 0.68f)
                            val lr = (0.34f - frac * 0.16f) * leafSize * (0.7f + 0.5f * leafDensity)
                            leaves.add(TreeLeafCluster(mid, lr * 1.25f, lr * 0.58f, lr * 1.25f))
                            leaves.add(TreeLeafCluster(end, lr * 0.95f, lr * 0.48f, lr * 0.95f))
                        }
                    }
                }
                if (leafDensity > 0.08f) {
                    val capR = 0.26f * leafSize
                    leaves.add(TreeLeafCluster(trunkTop + Vec3(0f, 0.06f, 0f), capR * 0.9f, capR * 1.3f, capR * 0.9f))
                }
            }

            TreeSpecies.ANCIENT_OAK -> {
                // Sturdy gnarled trunk splitting into recursive canopy limbs
                val splitPt = Vec3((rng.nextFloat() - 0.5f) * 0.08f, 0.76f, (rng.nextFloat() - 0.5f) * 0.08f)
                branches.add(TreeBranch(Vec3(0f, 0f, 0f), splitPt, baseRadius * 1.35f, baseRadius * 0.85f))

                val mainLimbs = (4 + (branchFactor * 3).toInt()).coerceIn(4, 7)
                for (i in 0 until mainLimbs) {
                    val yaw = (i * 2.0 * PI / mainLimbs + rng.nextFloat() * 0.45).toFloat()
                    val spread = 0.52f + rng.nextFloat() * 0.36f
                    val limbEnd = splitPt + Vec3(
                        cos(yaw) * spread,
                        0.68f + rng.nextFloat() * 0.34f - gravity * 0.32f,
                        sin(yaw) * spread
                    )
                    branches.add(TreeBranch(splitPt, limbEnd, baseRadius * 0.65f, baseRadius * 0.28f))

                    // Secondary sub-branches
                    val twigs = if (branchFactor > 0.5f) 3 else 2
                    for (j in 0 until twigs) {
                        val tyaw = yaw + (j - 1) * 0.85f + (rng.nextFloat() - 0.5f) * 0.3f
                        val tsp = 0.32f + rng.nextFloat() * 0.24f
                        val twigEnd = limbEnd + Vec3(
                            cos(tyaw) * tsp,
                            0.28f + rng.nextFloat() * 0.26f - gravity * 0.38f,
                            sin(tyaw) * tsp
                        )
                        branches.add(TreeBranch(limbEnd, twigEnd, baseRadius * 0.26f, baseRadius * 0.10f))
                        if (leafDensity > 0.08f) {
                            val r = (0.34f + rng.nextFloat() * 0.16f) * leafSize * (0.65f + 0.55f * leafDensity)
                            leaves.add(TreeLeafCluster(twigEnd, r * 1.15f, r * 0.85f, r * 1.15f))
                        }
                    }
                    if (leafDensity > 0.25f) {
                        val r = 0.38f * leafSize * (0.7f + 0.45f * leafDensity)
                        leaves.add(TreeLeafCluster(limbEnd + Vec3(0f, 0.12f, 0f), r * 1.15f, r * 0.88f, r * 1.15f))
                    }
                }
            }

            TreeSpecies.TROPICAL_PALM -> {
                // Graceful curved segmented palm trunk + arching top frond rosette
                var cur = Vec3(0f, 0f, 0f)
                val curveDir = (rng.nextFloat() * 2f * PI).toFloat()
                val segs = 5
                for (s in 1..segs) {
                    val f = s.toFloat() / segs
                    val bend = f * f * 0.48f
                    val next = Vec3(cos(curveDir) * bend, f * 2.05f, sin(curveDir) * bend)
                    branches.add(TreeBranch(cur, next, baseRadius * (1.05f - f * 0.45f), baseRadius * (0.95f - f * 0.48f)))
                    cur = next
                }
                val fronds = (6 + (branchFactor * 4).toInt()).coerceIn(6, 10)
                for (f in 0 until fronds) {
                    val yaw = (f * 2.0 * PI / fronds + rng.nextFloat() * 0.2f).toFloat()
                    val mid = cur + Vec3(cos(yaw) * 0.48f, 0.24f - gravity * 0.15f, sin(yaw) * 0.48f)
                    val tip = cur + Vec3(cos(yaw) * 0.96f, -0.05f - gravity * 0.45f, sin(yaw) * 0.96f)
                    branches.add(TreeBranch(cur, mid, baseRadius * 0.24f, baseRadius * 0.12f))
                    branches.add(TreeBranch(mid, tip, baseRadius * 0.12f, baseRadius * 0.05f))
                    if (leafDensity > 0.08f) {
                        val lr = 0.25f * leafSize * (0.7f + 0.45f * leafDensity)
                        leaves.add(TreeLeafCluster(mid, lr * 1.3f, lr * 0.42f, lr * 1.3f))
                        leaves.add(TreeLeafCluster(tip, lr * 1.0f, lr * 0.35f, lr * 1.0f))
                    }
                }
            }

            TreeSpecies.WEEPING_WILLOW -> {
                // Wide arching crown with drooping trailing foliage curtains
                val split = Vec3(0f, 0.85f, 0f)
                branches.add(TreeBranch(Vec3(0f, 0f, 0f), split, baseRadius * 1.25f, baseRadius * 0.75f))
                val limbs = (5 + (branchFactor * 3).toInt()).coerceIn(5, 8)
                for (i in 0 until limbs) {
                    val yaw = (i * 2.0 * PI / limbs + rng.nextFloat() * 0.3f).toFloat()
                    val arch = split + Vec3(cos(yaw) * 0.58f, 0.62f, sin(yaw) * 0.58f)
                    val droop = arch + Vec3(cos(yaw) * 0.36f, -0.45f - gravity * 0.45f, sin(yaw) * 0.36f)
                    branches.add(TreeBranch(split, arch, baseRadius * 0.52f, baseRadius * 0.24f))
                    branches.add(TreeBranch(arch, droop, baseRadius * 0.24f, baseRadius * 0.09f))
                    if (leafDensity > 0.08f) {
                        val lr = 0.28f * leafSize * (0.7f + 0.5f * leafDensity)
                        leaves.add(TreeLeafCluster(arch, lr * 1.05f, lr * 1.15f, lr * 1.05f))
                        leaves.add(TreeLeafCluster(droop, lr * 0.72f, lr * 1.65f, lr * 0.72f))
                    }
                }
            }

            TreeSpecies.ALIEN_CORAL -> {
                // Surreal Bryce sci-fi spiraling fractal coral tree with glowing orb tips
                val trunk = Vec3(0f, 0.65f, 0f)
                branches.add(TreeBranch(Vec3(0f, 0f, 0f), trunk, baseRadius * 1.1f, baseRadius * 0.62f))
                val arms = (5 + (branchFactor * 4).toInt()).coerceIn(5, 9)
                for (i in 0 until arms) {
                    val yaw = (i * 2.0 * PI / arms).toFloat()
                    val elbow = trunk + Vec3(cos(yaw) * 0.48f, 0.52f + (i % 2) * 0.22f, sin(yaw) * 0.48f)
                    val tip = elbow + Vec3(cos(yaw + 0.65f) * 0.42f, 0.55f - gravity * 0.3f, sin(yaw + 0.65f) * 0.42f)
                    branches.add(TreeBranch(trunk, elbow, baseRadius * 0.48f, baseRadius * 0.28f))
                    branches.add(TreeBranch(elbow, tip, baseRadius * 0.28f, baseRadius * 0.16f))
                    if (leafDensity > 0.05f) {
                        val r = 0.24f * leafSize * (0.65f + 0.5f * leafDensity)
                        leaves.add(TreeLeafCluster(tip, r, r, r))
                        if (branchFactor > 0.55f) {
                            leaves.add(TreeLeafCluster(elbow, r * 0.75f, r * 0.75f, r * 0.75f))
                        }
                    }
                }
            }
        }

        // Compute tight local bounding box
        var minX = -0.25f; var minY = 0f; var minZ = -0.25f
        var maxX = 0.25f; var maxY = 1.0f; var maxZ = 0.25f
        for (b in branches) {
            val r = maxOf(b.radiusStart, b.radiusEnd)
            minX = minOf(minX, b.start.x - r, b.end.x - r)
            minY = minOf(minY, b.start.y - r, b.end.y - r)
            minZ = minOf(minZ, b.start.z - r, b.end.z - r)
            maxX = maxOf(maxX, b.start.x + r, b.end.x + r)
            maxY = maxOf(maxY, b.start.y + r, b.end.y + r)
            maxZ = maxOf(maxZ, b.start.z + r, b.end.z + r)
        }
        for (l in leaves) {
            minX = minOf(minX, l.center.x - l.radiusX)
            minY = minOf(minY, l.center.y - l.radiusY)
            minZ = minOf(minZ, l.center.z - l.radiusZ)
            maxX = maxOf(maxX, l.center.x + l.radiusX)
            maxY = maxOf(maxY, l.center.y + l.radiusY)
            maxZ = maxOf(maxZ, l.center.z + l.radiusZ)
        }

        return TreeGeometry(
            branches = branches,
            leaves = leaves,
            boundMin = Vec3(minX, minY, minZ),
            boundMax = Vec3(maxX, maxY, maxZ)
        )
    }
}
