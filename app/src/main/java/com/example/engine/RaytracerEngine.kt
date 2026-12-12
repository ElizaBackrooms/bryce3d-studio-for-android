package com.example.engine

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class ProgressiveFrame(
    val bitmap: Bitmap,
    val passIndex: Int,
    val totalPasses: Int,
    val progress: Float,
    val isComplete: Boolean
)

class CompiledScene(val scene: BryceScene) {
    val regularObjects: List<CompiledObject>
    val booleanGroups: Map<Int, List<CompiledObject>>
    val metaballGroups: List<CompiledMetaballGroup>
    val lights: List<SceneObject>
    val sunDir: Vec3 = scene.sky.sunDirection()
    val zenithCol: Vec3 = Vec3.fromArgb(scene.sky.zenithColor)
    val horizonCol: Vec3 = Vec3.fromArgb(scene.sky.horizonColor)
    val fogCol: Vec3 = Vec3.fromArgb(scene.sky.fogColor)

    init {
        val regular = mutableListOf<CompiledObject>()
        val groups = mutableMapOf<Int, MutableList<CompiledObject>>()
        val metaMap = mutableMapOf<Int, MutableList<SceneObject>>()
        val lightList = mutableListOf<SceneObject>()
        for (o in scene.objects) {
            if (o.type == ObjectType.LIGHT) {
                lightList.add(o)
            } else if (o.type == ObjectType.METABALL) {
                metaMap.getOrPut(o.metaballGroupId.coerceIn(1, 4)) { mutableListOf() }.add(o)
            } else if (o.type.supportsBoolean() && o.booleanRole != BooleanRole.NEUTRAL && o.booleanGroupId > 0) {
                groups.getOrPut(o.booleanGroupId) { mutableListOf() }.add(CompiledObject(o))
            } else {
                regular.add(CompiledObject(o))
            }
        }
        regularObjects = regular
        booleanGroups = groups
        metaballGroups = metaMap.values.filter { it.isNotEmpty() }.map { CompiledMetaballGroup(it) }
        lights = lightList
    }
}

object RaytracerEngine {
    private const val MAX_DIST = 180f
    private const val EPS = 1e-3f

    /**
     * Multi-pass progressive Bryce-style raytracer (step 8 -> 4 -> 2 -> 1).
     */
    suspend fun renderProgressive(
        scene: BryceScene,
        width: Int,
        height: Int,
        maxDepth: Int = 3,
        onFrame: (ProgressiveFrame) -> Unit
    ) = withContext(Dispatchers.Default) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val safeDepth = maxDepth.coerceAtLeast(0)
        val compiled = CompiledScene(scene)
        val basis = scene.camera.computeBasis()
        val pixels = IntArray(safeW * safeH)
        val computed = BooleanArray(safeW * safeH)
        val passes = intArrayOf(8, 4, 2, 1)
        val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)

        val aspect = safeW.toFloat() / safeH.toFloat()
        val fovScale = tan((basis.fovDeg * PI / 360.0)).toFloat()
        val orthoScale = (basis.distance * 0.45f).coerceAtLeast(1.5f)

        for (passIdx in passes.indices) {
            ensureActive()
            val step = passes[passIdx]
            val ySteps = (0 until safeH step step).toList()
            val chunkSize = ((ySteps.size + cores - 1) / cores).coerceAtLeast(1)

            coroutineScope {
                ySteps.chunked(chunkSize).map { rows ->
                    async(Dispatchers.Default) {
                        for (y in rows) {
                            ensureActive()
                            val ndcY = 1f - 2f * ((y + 0.5f) / safeH)
                            var x = 0
                            while (x < safeW) {
                                val idx = y * safeW + x
                                val argb = if (computed[idx]) {
                                    pixels[idx]
                                } else {
                                    val ndcX = (2f * ((x + 0.5f) / safeW) - 1f) * aspect
                                    val ray = buildPrimaryRay(basis, ndcX, ndcY, fovScale, orthoScale)
                                    val color = traceRay(ray, compiled, 0, safeDepth)
                                    val c = color.toArgbInt()
                                    pixels[idx] = c
                                    computed[idx] = true
                                    c
                                }
                                // Fill coarse block for immediate Bryce progressive reveal
                                if (step > 1) {
                                    val maxY = min(safeH, y + step)
                                    val maxX = min(safeW, x + step)
                                    for (by in y until maxY) {
                                        val rowOff = by * safeW
                                        for (bx in x until maxX) {
                                            if (!computed[rowOff + bx]) {
                                                pixels[rowOff + bx] = argb
                                            }
                                        }
                                    }
                                }
                                x += step
                            }
                        }
                    }
                }.awaitAll()
            }

            val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, safeW, 0, 0, safeW, safeH)
            val progress = when (passIdx) {
                0 -> 0.14f
                1 -> 0.34f
                2 -> 0.65f
                else -> 1.0f
            }
            onFrame(
                ProgressiveFrame(
                    bitmap = bmp,
                    passIndex = passIdx + 1,
                    totalPasses = passes.size,
                    progress = progress,
                    isComplete = passIdx == passes.lastIndex
                )
            )
        }
    }

    /**
     * Fast single-pass Nano-Preview raytrace (e.g., 112x84) for live studio feedback.
     */
    suspend fun renderNanoPreview(
        scene: BryceScene,
        width: Int = 112,
        height: Int = 84
    ): Bitmap = withContext(Dispatchers.Default) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val compiled = CompiledScene(scene)
        val basis = scene.camera.computeBasis()
        val pixels = IntArray(safeW * safeH)
        val aspect = safeW.toFloat() / safeH.toFloat()
        val fovScale = tan((basis.fovDeg * PI / 360.0)).toFloat()
        val orthoScale = (basis.distance * 0.45f).coerceAtLeast(1.5f)

        for (y in 0 until safeH) {
            ensureActive()
            val ndcY = 1f - 2f * ((y + 0.5f) / safeH)
            val rowOff = y * safeW
            for (x in 0 until safeW) {
                val ndcX = (2f * ((x + 0.5f) / safeW) - 1f) * aspect
                val ray = buildPrimaryRay(basis, ndcX, ndcY, fovScale, orthoScale)
                pixels[rowOff + x] = traceRay(ray, compiled, 0, 2).toArgbInt()
            }
        }
        Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, safeW, 0, 0, safeW, safeH)
        }
    }

    /**
     * Dedicated live raytraced sphere inside the Material Lab!
     */
    suspend fun renderMaterialPreview(
        material: MaterialSpec,
        sky: SkySettings,
        size: Int = 124
    ): Bitmap {
        val previewScene = BryceScene(
            name = "Material Preview",
            camera = CameraState(
                target = Vec3(0f, 1.0f, 0f),
                yawDeg = -22f,
                pitchDeg = 18f,
                distance = 3.65f,
                fovDeg = 42f
            ),
            sky = sky,
            objects = listOf(
                SceneObject(
                    id = "mat_floor",
                    name = "Studio Floor",
                    type = ObjectType.GROUND_PLANE,
                    position = Vec3(0f, -0.05f, 0f),
                    material = ScenePresets.materialPresets[2].copy(reflectivity = 0.2f, textureScale = 1.4f)
                ),
                SceneObject(
                    id = "mat_orb",
                    name = "Preview Orb",
                    type = ObjectType.SPHERE,
                    position = Vec3(0f, 1.05f, 0f),
                    scale = Vec3(1.05f, 1.05f, 1.05f),
                    material = material
                )
            )
        )
        return renderNanoPreview(previewScene, size, size)
    }

    private fun buildPrimaryRay(
        basis: CameraBasis,
        ndcX: Float,
        ndcY: Float,
        fovScale: Float,
        orthoScale: Float
    ): Ray {
        return if (basis.isOrtho) {
            val origin = basis.eye + basis.right * (ndcX * orthoScale) + basis.up * (ndcY * orthoScale)
            Ray(origin, basis.forward)
        } else {
            val dir = (basis.forward + basis.right * (ndcX * fovScale) + basis.up * (ndcY * fovScale)).normalized()
            Ray(basis.eye, dir)
        }
    }

    private fun traceRay(ray: Ray, scene: CompiledScene, depth: Int, maxDepth: Int): Vec3 {
        val hit = intersectScene(ray, scene, MAX_DIST) ?: return sampleSky(ray.dir, scene)

        val mat = hit.materialOverride ?: hit.obj.material
        val baseColor = hit.colorOverride ?: evaluateProceduralColor(hit, mat)
        // Determine dielectric entry/exit from unbumped geometric normal so bump perturbation
        // never flips eta at grazing silhouette angles.
        val entering = ray.dir.dot(hit.normal) < 0f
        val geomShadingNormal = if (entering) hit.normal else -hit.normal
        var shadingNormal = geomShadingNormal
        if (mat.bumpStrength > 0.005f) {
            val bumped = applyProceduralBump(hit, mat, geomShadingNormal, mat.bumpStrength)
            // Keep bumped normal in the same hemisphere as the incoming ray to prevent dark grazing rings
            shadingNormal = if (ray.dir.dot(bumped) < -1e-3f) bumped else geomShadingNormal
        }

        // Sun lighting + shadows
        val sunDir = scene.sunDir
        val sunElevationFactor = ((sunDir.y + 0.15f) / 0.55f).coerceIn(0.15f, 1f)
        val sunWarmth = Vec3(1.0f, 0.72f + 0.25f * sunElevationFactor, 0.52f + 0.45f * sunElevationFactor)
        val sunIntensity = if (scene.scene.sky.starsEnabled) 0.55f else 1.25f

        var litColor = baseColor * (mat.ambient * (0.65f + 0.35f * sunElevationFactor))
        // Hemisphere sky ambient bounce
        val skyBounce = scene.horizonCol.lerp(scene.zenithCol, (shadingNormal.y * 0.5f + 0.5f))
        litColor += baseColor * skyBounce * (mat.ambient * 0.55f)

        val ndotlSun = shadingNormal.dot(sunDir)
        if (ndotlSun > 0f && sunDir.y > -0.1f) {
            val shadowOrigin = hit.point + shadingNormal * EPS
            val inShadow = isShadowed(Ray(shadowOrigin, sunDir), scene, MAX_DIST)
            if (!inShadow) {
                val diff = baseColor * sunWarmth * (ndotlSun * sunIntensity)
                val halfVec = (sunDir - ray.dir).normalized()
                val spec = max(0f, shadingNormal.dot(halfVec)).pow(mat.shininess) * mat.specular * sunIntensity
                litColor += diff + sunWarmth * spec
            }
        }

        // Point / Radial Lights
        for (light in scene.lights) {
            val toLight = light.position - hit.point
            val dist = toLight.length()
            if (dist < 1e-4f) continue
            val lDir = toLight / dist
            val ndotl = shadingNormal.dot(lDir)
            if (ndotl > 0f) {
                val shadowOrigin = hit.point + shadingNormal * EPS
                if (!isShadowed(Ray(shadowOrigin, lDir), scene, dist - EPS)) {
                    val atten = light.lightIntensity / (1f + 0.045f * dist * dist)
                    val lCol = Vec3.fromArgb(light.material.diffuseColor)
                    litColor += baseColor * lCol * (ndotl * atten)
                    val halfVec = (lDir - ray.dir).normalized()
                    val spec = max(0f, shadingNormal.dot(halfVec)).pow(mat.shininess) * mat.specular * atten
                    litColor += lCol * spec
                }
            }
        }

        var finalColor = litColor

        // Reflections & Refractions
        if (depth < maxDepth && (mat.reflectivity > 0.01f || mat.transparency > 0.01f)) {
            val cosTheta = min(1f, max(0f, -ray.dir.dot(shadingNormal)))
            val fresnel = (0.06f + 0.94f * (1f - cosTheta).pow(4f))

            if (mat.transparency > 0.01f) {
                val eta = if (entering) (1f / mat.ior.coerceIn(1.02f, 2.4f)) else mat.ior.coerceIn(1.02f, 2.4f)
                val k = 1f - eta * eta * (1f - cosTheta * cosTheta)
                val reflDir = ray.dir.reflect(shadingNormal).normalized()
                val reflColor = traceRay(Ray(hit.point + shadingNormal * EPS, reflDir), scene, depth + 1, maxDepth)

                val refrColor = if (k < 0f) {
                    reflColor // Total internal reflection
                } else {
                    val refrDir = (ray.dir * eta + shadingNormal * (eta * cosTheta - sqrt(k))).normalized()
                    val tinted = traceRay(Ray(hit.point - shadingNormal * EPS, refrDir), scene, depth + 1, maxDepth)
                    tinted * (Vec3.ONE.lerp(baseColor, 0.35f))
                }

                val reflWeight = clampFloat(mat.reflectivity + fresnel * 0.45f, 0f, 0.92f)
                val transBlend = refrColor.lerp(reflColor, reflWeight)
                finalColor = finalColor.lerp(transBlend, mat.transparency)
            } else if (mat.reflectivity > 0.01f) {
                val reflDir = ray.dir.reflect(shadingNormal).normalized()
                val reflColor = traceRay(Ray(hit.point + shadingNormal * EPS, reflDir), scene, depth + 1, maxDepth)
                val effectiveRefl = clampFloat(mat.reflectivity * (0.68f + 0.32f * fresnel), 0f, 0.96f)
                // Metallic tint for high-reflectivity colored metals (like Golden Brass)
                val metalTinted = reflColor * Vec3.ONE.lerp(baseColor, if (mat.reflectivity > 0.55f) 0.42f else 0.15f)
                finalColor = finalColor.lerp(metalTinted, effectiveRefl)
            }
        }

        // Distance Fog & Atmospheric Haze Attenuation
        val sky = scene.scene.sky
        if (sky.fogDensity > 0.0005f || sky.hazeDensity > 0.01f) {
            val fogFactor = 1f - exp(-hit.t * (sky.fogDensity + sky.hazeDensity * 0.012f))
            val fogTint = scene.fogCol.lerp(scene.horizonCol, 0.4f)
            finalColor = finalColor.lerp(fogTint, fogFactor.coerceIn(0f, 0.92f))
        }

        return finalColor
    }

    private fun intersectScene(ray: Ray, scene: CompiledScene, maxT: Float): SurfaceHit? {
        var best: SurfaceHit? = null
        var bestT = maxT

        // 1. Standard non-CSG objects
        for (co in scene.regularObjects) {
            val hit = RaytracerPrimitives.intersectSingleHit(ray, co, bestT)
            if (hit != null && hit.t < bestT) {
                bestT = hit.t
                best = hit
            }
        }

        // 2. Boolean CSG Groups (Positive Union, Negative Subtraction, Intersect)
        for ((_, group) in scene.booleanGroups) {
            val csgHit = resolveBooleanGroup(ray, group, bestT)
            if (csgHit != null && csgHit.t < bestT) {
                bestT = csgHit.t
                best = csgHit
            }
        }

        // 3. Organic Bryce 5 Metaball Field Groups
        for (mg in scene.metaballGroups) {
            val mHit = mg.intersect(ray, bestT)
            if (mHit != null && mHit.t < bestT) {
                bestT = mHit.t
                best = mHit
            }
        }

        return best
    }

    private fun isShadowed(ray: Ray, scene: CompiledScene, maxT: Float): Boolean {
        for (co in scene.regularObjects) {
            if (co.obj.material.transparency > 0.65f) continue
            val hit = RaytracerPrimitives.intersectSingleHit(ray, co, maxT)
            if (hit != null) return true
        }
        for ((_, group) in scene.booleanGroups) {
            val hit = resolveBooleanGroup(ray, group, maxT)
            if (hit != null && hit.obj.material.transparency <= 0.65f) return true
        }
        for (mg in scene.metaballGroups) {
            val hit = mg.intersect(ray, maxT)
            if (hit != null && hit.obj.material.transparency <= 0.65f) return true
        }
        return false
    }

    /**
     * Exact 1D Ray-Interval CSG Engine:
     * Combines Positive (union), Intersect (intersection), and Negative (difference).
     */
    private fun resolveBooleanGroup(ray: Ray, group: List<CompiledObject>, maxT: Float): SurfaceHit? {
        val positives = group.filter { it.obj.booleanRole == BooleanRole.POSITIVE }
        val intersects = group.filter { it.obj.booleanRole == BooleanRole.INTERSECT }
        val negatives = group.filter { it.obj.booleanRole == BooleanRole.NEGATIVE }

        var result = mutableListOf<RayInterval>()
        if (positives.isNotEmpty()) {
            for (p in positives) {
                result = unionIntervals(result, RaytracerPrimitives.intersectIntervals(ray, p))
            }
        } else if (intersects.isNotEmpty()) {
            result = RaytracerPrimitives.intersectIntervals(ray, intersects.first()).toMutableList()
        } else {
            return null
        }

        for (inter in intersects) {
            if (result.isEmpty()) break
            result = intersectIntervals(result, RaytracerPrimitives.intersectIntervals(ray, inter))
        }

        for (neg in negatives) {
            if (result.isEmpty()) break
            result = subtractIntervals(result, RaytracerPrimitives.intersectIntervals(ray, neg))
        }

        for (iv in result) {
            if (iv.tEnter > EPS && iv.tEnter < maxT) {
                return SurfaceHit(
                    t = iv.tEnter,
                    point = ray.at(iv.tEnter),
                    normal = iv.enterNormal,
                    localPoint = iv.enterLocal,
                    obj = iv.enterObj,
                    flippedNormal = iv.enterFlipped
                )
            }
            if (iv.tExit > EPS && iv.tExit < maxT) {
                return SurfaceHit(
                    t = iv.tExit,
                    point = ray.at(iv.tExit),
                    normal = -iv.exitNormal,
                    localPoint = iv.exitLocal,
                    obj = iv.exitObj,
                    flippedNormal = !iv.exitFlipped
                )
            }
        }
        return null
    }

    private fun unionIntervals(a: List<RayInterval>, b: List<RayInterval>): MutableList<RayInterval> {
        if (a.isEmpty()) return b.toMutableList()
        if (b.isEmpty()) return a.toMutableList()
        val combined = (a + b).sortedBy { it.tEnter }
        val merged = mutableListOf<RayInterval>()
        var cur = combined[0]
        for (i in 1 until combined.size) {
            val nxt = combined[i]
            if (nxt.tEnter <= cur.tExit + 1e-4f) {
                if (nxt.tExit > cur.tExit) {
                    cur = cur.copy(
                        tExit = nxt.tExit,
                        exitNormal = nxt.exitNormal,
                        exitLocal = nxt.exitLocal,
                        exitObj = nxt.exitObj,
                        exitFlipped = nxt.exitFlipped
                    )
                }
            } else {
                merged.add(cur)
                cur = nxt
            }
        }
        merged.add(cur)
        return merged
    }

    private fun intersectIntervals(a: List<RayInterval>, b: List<RayInterval>): MutableList<RayInterval> {
        val out = mutableListOf<RayInterval>()
        for (ia in a) {
            for (ib in b) {
                val enterFromA = ia.tEnter >= ib.tEnter
                val tEnter = if (enterFromA) ia.tEnter else ib.tEnter
                val exitFromA = ia.tExit <= ib.tExit
                val tExit = if (exitFromA) ia.tExit else ib.tExit
                if (tEnter < tExit - 1e-4f) {
                    out.add(
                        RayInterval(
                            tEnter = tEnter,
                            enterNormal = if (enterFromA) ia.enterNormal else ib.enterNormal,
                            enterLocal = if (enterFromA) ia.enterLocal else ib.enterLocal,
                            enterObj = if (enterFromA) ia.enterObj else ib.enterObj,
                            enterFlipped = if (enterFromA) ia.enterFlipped else ib.enterFlipped,
                            tExit = tExit,
                            exitNormal = if (exitFromA) ia.exitNormal else ib.exitNormal,
                            exitLocal = if (exitFromA) ia.exitLocal else ib.exitLocal,
                            exitObj = if (exitFromA) ia.exitObj else ib.exitObj,
                            exitFlipped = if (exitFromA) ia.exitFlipped else ib.exitFlipped
                        )
                    )
                }
            }
        }
        out.sortBy { it.tEnter }
        return out
    }

    private fun subtractIntervals(a: List<RayInterval>, b: List<RayInterval>): MutableList<RayInterval> {
        var current = a.toMutableList()
        for (cut in b) {
            val next = mutableListOf<RayInterval>()
            for (iv in current) {
                if (cut.tExit <= iv.tEnter || cut.tEnter >= iv.tExit) {
                    next.add(iv)
                } else {
                    // Left surviving piece: [iv.tEnter, cut.tEnter]
                    if (cut.tEnter > iv.tEnter + 1e-4f) {
                        next.add(
                            iv.copy(
                                tExit = cut.tEnter,
                                exitNormal = -cut.enterNormal,
                                exitLocal = cut.enterLocal,
                                exitObj = cut.enterObj,
                                exitFlipped = !cut.enterFlipped
                            )
                        )
                    }
                    // Right surviving piece: [cut.tExit, iv.tExit] — carved cavity shows inverted cut exit normal!
                    if (cut.tExit < iv.tExit - 1e-4f) {
                        next.add(
                            iv.copy(
                                tEnter = cut.tExit,
                                enterNormal = -cut.exitNormal,
                                enterLocal = cut.exitLocal,
                                enterObj = cut.exitObj,
                                enterFlipped = !cut.exitFlipped
                            )
                        )
                    }
                }
            }
            current = next
        }
        return current
    }

    private fun evaluateProceduralColor(hit: SurfaceHit, mat: MaterialSpec): Vec3 {
        val c1 = Vec3.fromArgb(mat.diffuseColor)
        val c2 = Vec3.fromArgb(mat.secondaryColor)
        val s = mat.textureScale.coerceAtLeast(0.1f)
        val p = hit.point * s

        return when (mat.textureType) {
            TextureType.SOLID -> c1
            TextureType.CHECKER -> {
                val ix = floor(p.x).toInt()
                val iy = floor(p.y + 0.01f).toInt()
                val iz = floor(p.z).toInt()
                val parity = if (hit.obj.type.isInfinitePlane()) (ix + iz) and 1 else (ix + iy + iz) and 1
                if (parity == 0) c1 else c2
            }
            TextureType.MARBLE -> {
                val turb = ProceduralNoise.fbm3D(p.x, p.y, p.z, 3)
                val wave = (sin((p.x * 2.2f + p.z * 1.4f + turb * 6.5f)) * 0.5f + 0.5f).pow(1.4f)
                c2.lerp(c1, wave)
            }
            TextureType.GRANITE -> {
                val n = ProceduralNoise.fbm3D(p.x * 2.1f, p.y * 2.1f, p.z * 2.1f, 3)
                c2.lerp(c1, n.coerceIn(0f, 1f))
            }
            TextureType.ALPINE -> {
                // Classic Bryce altitude + slope snow blending!
                val h = if (hit.obj.type.isHeightfield()) abs(hit.localPoint.y).coerceIn(0f, 1f) else ((hit.localPoint.y + 1f) * 0.5f).coerceIn(0f, 1f)
                val slope = abs(hit.normal.y).coerceIn(0f, 1f)
                val noise = (ProceduralNoise.noise2D(p.x * 1.8f, p.z * 1.8f, 17) - 0.5f) * 0.18f
                val snowMask = ((h + noise - 0.52f) * 4.2f + (slope - 0.62f) * 1.8f).coerceIn(0f, 1f)
                val rockColor = c1.lerp(Vec3(0.36f, 0.34f, 0.33f), (1f - slope).coerceIn(0f, 1f))
                rockColor.lerp(c2, snowMask)
            }
            TextureType.WATER -> {
                val wave = ProceduralNoise.noise2D(p.x * 1.4f, p.z * 1.4f, 7)
                c1.lerp(c2, wave * 0.45f)
            }
            TextureType.WOOD -> {
                val r = sqrt(p.x * p.x + p.z * p.z) + ProceduralNoise.noise3D(p.x, p.y, p.z) * 0.35f
                val rings = (sin(r * 9.0f) * 0.5f + 0.5f)
                c2.lerp(c1, rings)
            }
            TextureType.BRUSHED_METAL -> {
                val streak = ProceduralNoise.noise2D(p.x * 0.6f, p.y * 8.0f + p.z * 0.6f, 23)
                c2.lerp(c1, 0.55f + 0.45f * streak)
            }
            TextureType.BRICK -> {
                val row = floor(p.y * 2.4f).toInt()
                val stagger = if ((row and 1) == 0) 0f else 0.5f
                val u = (p.x + p.z * 0.75f) * 1.15f + stagger
                val v = p.y * 2.4f
                val fu = u - floor(u)
                val fv = v - floor(v)
                val mortar = fu < 0.07f || fu > 0.93f || fv < 0.11f || fv > 0.89f
                if (mortar) {
                    c2
                } else {
                    val brickVar = (ProceduralNoise.noise2D(floor(u), row.toFloat(), 41) - 0.5f) * 0.22f
                    val grain = (ProceduralNoise.noise3D(p.x * 3.5f, p.y * 3.5f, p.z * 3.5f) - 0.5f) * 0.12f
                    (c1 + Vec3(brickVar + grain, brickVar * 0.7f + grain, brickVar * 0.5f + grain)).clamp01()
                }
            }
            TextureType.HEX_TILES -> {
                val px = (p.x + p.y * 0.45f) * 1.4f
                val pz = (p.z + p.y * 0.45f) * 1.4f
                val q = px * 0.57735f * 2f
                val r = (-px * 0.33333f + pz * 0.57735f) * 2f
                val fq = q - floor(q + 0.5f)
                val fr = r - floor(r + 0.5f)
                val fs = -(fq + fr)
                val distEdge = max(abs(fq), max(abs(fr), abs(fs)))
                val isGrout = distEdge > 0.43f
                val cellTone = ProceduralNoise.noise2D(floor(q + 0.5f), floor(r + 0.5f), 63)
                if (isGrout) c2 else c1.lerp(c2, cellTone * 0.22f)
            }
            TextureType.LAVA_CRUST -> {
                val turb = ProceduralNoise.fbm3D(p.x * 1.3f, p.y * 1.3f, p.z * 1.3f, 3)
                val crack = abs(sin((p.x * 1.8f + p.z * 1.5f + turb * 5.2f)))
                val lavaGlow = (1f - (crack * 3.6f).coerceIn(0f, 1f)).pow(2.2f)
                val hotCore = Vec3(1.0f, 0.85f, 0.25f)
                val crust = c2.lerp(c1, lavaGlow)
                crust.lerp(hotCore, (lavaGlow * lavaGlow * 0.75f).coerceIn(0f, 1f))
            }
            TextureType.CAMO_MOSS -> {
                val n1 = ProceduralNoise.fbm3D(p.x * 1.2f, p.y * 1.2f, p.z * 1.2f, 3)
                val n2 = ProceduralNoise.noise3D(p.x * 3.4f, p.y * 3.4f, p.z * 3.4f)
                val patch = ((n1 - 0.45f) * 3.2f + (n2 - 0.5f) * 0.6f).coerceIn(0f, 1f)
                val mossHighlight = c1.lerp(Vec3(0.65f, 0.78f, 0.28f), 0.35f)
                c2.lerp(c1, patch).lerp(mossHighlight, (n2 * patch * 0.45f).coerceIn(0f, 1f))
            }
            TextureType.SAND_DUNES -> {
                val warp = ProceduralNoise.noise2D(p.x * 0.6f, p.z * 0.6f, 29) * 2.4f
                val ripple = sin((p.x * 3.2f + p.z * 1.6f + warp) * 1.6f) * 0.5f + 0.5f
                val micro = (ProceduralNoise.noise3D(p.x * 9f, p.y * 9f, p.z * 9f) - 0.5f) * 0.08f
                (c2.lerp(c1, ripple) + Vec3(micro, micro, micro)).clamp01()
            }
            TextureType.CIRCUIT_GRID -> {
                val gx = abs((p.x * 1.8f) - floor(p.x * 1.8f + 0.5f))
                val gy = abs((p.y * 1.8f) - floor(p.y * 1.8f + 0.5f))
                val gz = abs((p.z * 1.8f) - floor(p.z * 1.8f + 0.5f))
                val onLine = if (hit.obj.type.isInfinitePlane()) {
                    gx < 0.055f || gz < 0.055f
                } else {
                    gx < 0.055f || gy < 0.055f || gz < 0.055f
                }
                val cellHash = ProceduralNoise.noise2D(floor(p.x * 1.8f), floor(p.z * 1.8f), 71)
                if (onLine) c1 else c2.lerp(c1, if (cellHash > 0.84f) 0.24f else 0.04f)
            }
            TextureType.VORONOI_CELLS -> {
                val cellX = floor(p.x * 1.5f).toInt()
                val cellY = floor(p.y * 1.5f).toInt()
                val cellZ = floor(p.z * 1.5f).toInt()
                val fx = p.x * 1.5f - cellX
                val fy = p.y * 1.5f - cellY
                val fz = p.z * 1.5f - cellZ
                var minD1 = 9f
                var minD2 = 9f
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        for (dz in -1..1) {
                            val cx = cellX + dx; val cy = cellY + dy; val cz = cellZ + dz
                            var h = cx * 374761393 + cy * 668265263 + cz * 2147483647
                            h = (h xor (h shr 13)) * 1274126177
                            val jx = dx + ((h and 0xFF) / 255f) * 0.85f
                            val jy = dy + (((h shr 8) and 0xFF) / 255f) * 0.85f
                            val jz = dz + (((h shr 16) and 0xFF) / 255f) * 0.85f
                            val d = sqrt((jx - fx) * (jx - fx) + (jy - fy) * (jy - fy) + (jz - fz) * (jz - fz))
                            if (d < minD1) {
                                minD2 = minD1
                                minD1 = d
                            } else if (d < minD2) {
                                minD2 = d
                            }
                        }
                    }
                }
                val edge = ((minD2 - minD1) * 4.5f).coerceIn(0f, 1f)
                c2.lerp(c1, edge)
            }
            TextureType.RUST_PATINA -> {
                val n = ProceduralNoise.fbm3D(p.x * 1.7f, p.y * 0.9f, p.z * 1.7f, 3)
                val streaks = ProceduralNoise.noise2D(p.x * 3.0f, p.y * 0.6f + p.z * 3.0f, 37)
                val rustMask = ((n * 0.72f + streaks * 0.35f - 0.44f) * 3.8f).coerceIn(0f, 1f)
                c1.lerp(c2, rustMask)
            }
            TextureType.STRIPES -> {
                val band = sin((p.x * 2.5f + p.y * 2.5f + p.z * 1.2f) * 2.0f) * 0.5f + 0.5f
                c2.lerp(c1, if (band > 0.5f) 1f else 0f)
            }
            TextureType.PLASMA_NEBULA -> {
                val n1 = ProceduralNoise.fbm3D(p.x * 1.1f, p.y * 1.1f, p.z * 1.1f, 3)
                val n2 = ProceduralNoise.fbm3D(p.x * 1.4f + n1 * 2.2f, p.y * 1.4f - n1 * 1.8f, p.z * 1.4f, 3)
                val swirl = (sin((n1 * 5.0f + n2 * 4.0f) * 2.0f) * 0.5f + 0.5f)
                val accent = Vec3(0.95f, 0.35f, 0.85f)
                c2.lerp(c1, swirl).lerp(accent, (n2 * 0.45f).coerceIn(0f, 0.6f))
            }
        }
    }

    private fun applyProceduralBump(hit: SurfaceHit, mat: MaterialSpec, normal: Vec3, strength: Float): Vec3 {
        val s = mat.textureScale.coerceAtLeast(0.2f) * 2.2f
        val p = hit.point * s
        return when {
            mat.textureType == TextureType.WATER || hit.obj.type == ObjectType.WATER_PLANE -> {
                val w1 = sin(p.x * 2.1f + p.z * 1.3f) * cos(p.z * 1.8f - p.x * 0.7f)
                val w2 = ProceduralNoise.noise2D(p.x * 1.9f, p.z * 1.9f, 55) - 0.5f
                val dx = (w1 * 0.35f + w2 * 0.65f) * strength
                val dz = (cos(p.z * 2.4f + p.x * 0.9f) * 0.35f + (ProceduralNoise.noise2D(p.x * 1.9f + 4f, p.z * 1.9f, 55) - 0.5f) * 0.65f) * strength
                (normal + Vec3(dx, 0f, dz)).normalized()
            }
            mat.textureType == TextureType.SAND_DUNES -> {
                val wave = cos((p.x * 1.6f + p.z * 0.8f) * 2.4f) * strength * 0.75f
                (normal + Vec3(wave, 0f, wave * 0.5f)).normalized()
            }
            else -> {
                val e = 0.06f
                val n0 = ProceduralNoise.noise3D(p.x, p.y, p.z)
                val nx = ProceduralNoise.noise3D(p.x + e, p.y, p.z) - n0
                val ny = ProceduralNoise.noise3D(p.x, p.y + e, p.z) - n0
                val nz = ProceduralNoise.noise3D(p.x, p.y, p.z + e) - n0
                (normal + Vec3(nx, ny, nz) * (strength * 2.8f)).normalized()
            }
        }
    }

    private fun sampleSky(dir: Vec3, scene: CompiledScene): Vec3 {
        val sky = scene.scene.sky
        val y = dir.y.coerceIn(-1f, 1f)
        val horizonFactor = (1f - abs(y)).pow(2.4f)
        var col = if (y >= 0f) {
            scene.horizonCol.lerp(scene.zenithCol, y.pow(0.58f))
        } else {
            scene.horizonCol.lerp(scene.zenithCol * 0.25f, (-y).pow(0.45f))
        }

        // Atmospheric Haze near horizon
        col = col.lerp(scene.fogCol.lerp(scene.horizonCol, 0.5f), (horizonFactor * sky.hazeDensity).coerceIn(0f, 0.9f))

        // Procedural Cloud Plane for rays looking upward
        if (y > 0.03f && sky.cloudCover > 0.02f) {
            val cloudT = (sky.cloudAltitude.coerceIn(0.4f, 2.5f) * 1.8f) / y
            val cx = dir.x * cloudT * 0.65f
            val cz = dir.z * cloudT * 0.65f
            val n = ProceduralNoise.fbm2D(cx + 3.2f, cz - 1.7f, 4, 91)
            val threshold = 1f - sky.cloudCover * 0.78f
            val density = ((n - threshold) / (1f - threshold).coerceAtLeast(0.08f)).coerceIn(0f, 1f)
            val horizonFade = ((y - 0.03f) / 0.22f).coerceIn(0f, 1f)
            val cloudLit = scene.horizonCol.lerp(Vec3(1f, 0.96f, 0.92f), 0.55f)
            val cloudShade = scene.zenithCol.lerp(scene.horizonCol, 0.45f)
            val sunAlignment = (dir.dot(scene.sunDir) * 0.5f + 0.5f).coerceIn(0f, 1f)
            val cloudColor = cloudShade.lerp(cloudLit, 0.4f + 0.6f * sunAlignment)
            col = col.lerp(cloudColor, density * horizonFade * 0.82f)
        }

        // Night Starfield
        if (sky.starsEnabled && y > 0.05f) {
            val sx = floor(dir.x * 160f).toInt()
            val sy = floor(dir.y * 160f).toInt()
            val sz = floor(dir.z * 160f).toInt()
            var h = sx * 374761393 + sy * 668265263 + sz * 2147483647
            h = (h xor (h shr 13)) * 1274126177
            val v = (h and 0x7fffffff).toFloat() / 0x7fffffff.toFloat()
            if (v > 0.994f) {
                val brightness = ((v - 0.994f) / 0.006f) * y.coerceIn(0f, 1f) * 1.4f
                col += Vec3(brightness, brightness * 0.96f, brightness * 1.05f)
            }
        }

        // Sun / Moon Disk & Halo Glow
        val sunDot = max(0f, dir.dot(scene.sunDir))
        val halo = sunDot.pow(14f) * 0.42f * sky.sunGlow
        val core = sunDot.pow(360f) * 2.4f * sky.sunGlow
        val sunTint = if (sky.starsEnabled) Vec3(0.78f, 0.88f, 1.0f) else Vec3(1.0f, 0.86f, 0.62f)
        col += sunTint * (halo + core)

        return col
    }
}
