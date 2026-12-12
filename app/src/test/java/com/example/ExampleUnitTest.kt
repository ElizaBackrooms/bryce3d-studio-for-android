package com.example

import com.example.engine.AnimationEvaluator
import com.example.engine.CompiledMetaballGroup
import com.example.engine.CompiledObject
import com.example.engine.MaterialCategory
import com.example.engine.ObjMeshParser
import com.example.engine.ObjectType
import com.example.engine.Ray
import com.example.engine.RaytracerPrimitives
import com.example.engine.SceneObject
import com.example.engine.ScenePresets
import com.example.engine.TerrainData
import com.example.engine.TerrainGenerator
import com.example.engine.TerrainPresetType
import com.example.engine.TextureType
import com.example.engine.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ExampleUnitTest {

    @Test
    fun preloadedMaterialsAndShadersAreComplete() {
        assertEquals(36, ScenePresets.materialPresets.size)
        assertEquals(36, ScenePresets.categorizedMaterials.size)
        assertEquals(18, TextureType.entries.size)
        // Ensure every non-ALL material category has presets
        MaterialCategory.entries
            .filter { it != MaterialCategory.ALL }
            .forEach { category ->
                val count = ScenePresets.categorizedMaterials.count { it.category == category }
                assertTrue("Category ${category.label} should not be empty", count >= 5)
            }
    }

    @Test
    fun objParserParsesAndTriangulatesQuads() {
        val objText = """
            # Simple quad
            v -1.0 0.0 -1.0
            v  1.0 0.0 -1.0
            v  1.0 0.0  1.0
            v -1.0 0.0  1.0
            f 1 2 3 4
        """.trimIndent()
        val parsed = ObjMeshParser.parseStream(ByteArrayInputStream(objText.toByteArray()), "QuadTest.obj")
        assertTrue(parsed.isSuccess)
        val mesh = parsed.getOrThrow()
        assertEquals("QuadTest", mesh.sourceName)
        assertEquals(4, mesh.vertexCount)
        assertEquals(2, mesh.triangleCount)
    }

    @Test
    fun terrainGeneratorAndFiltersStayInUnitRange() {
        val base = TerrainGenerator.generate(TerrainPresetType.RIDGED_ALPINE, 42)
        assertEquals(TerrainGenerator.RESOLUTION * TerrainGenerator.RESOLUTION, base.size)
        val eroded = TerrainGenerator.erode(base, TerrainGenerator.RESOLUTION)
        val smoothed = TerrainGenerator.smooth(eroded, TerrainGenerator.RESOLUTION)
        assertTrue(smoothed.all { it in 0f..1f })
    }

    @Test
    fun animationEvaluatorInterpolatesDemoTrack() {
        val scene = ScenePresets.createSunsetAlpineLake()
        val track = AnimationEvaluator.createTurntableDemoTrack(scene, scene.objects.first().id)
        assertEquals(3, track.keyframes.size)
        val animated = scene.copy(animation = track)
        val mid = AnimationEvaluator.evaluateSceneAtTime(animated, track.durationSec * 0.5f)
        assertEquals(scene.objects.size, mid.objects.size)
    }

    @Test
    fun coneIntersectsGeneratorParallelRay() {
        val cone = SceneObject(
            id = "test_cone",
            name = "Cone",
            type = ObjectType.CONE,
            position = Vec3.ZERO,
            scale = Vec3.ONE
        )
        val compiled = CompiledObject(cone)
        // Cone slope has k = 0.5, so dir = (1, -2, 0).normalized() makes quadratic coefficient a == 0
        val dir = Vec3(1f, -2f, 0f).normalized()
        val ray = Ray(Vec3(-1.5f, 2.0f, 0f), dir)
        val hit = RaytracerPrimitives.intersectSingleHit(ray, compiled, 100f)
        assertNotNull("Ray parallel to cone generator should still hit cone", hit)
    }

    @Test
    fun terrainAndLatticeAvoidOutwardShadowSelfIntersection() {
        val flatHeights = FloatArray(TerrainGenerator.RESOLUTION * TerrainGenerator.RESOLUTION) { 0.5f }
        val terrain = SceneObject(
            id = "test_terrain",
            name = "Flat Terrain",
            type = ObjectType.TERRAIN,
            position = Vec3.ZERO,
            scale = Vec3(4f, 2f, 4f),
            terrainData = TerrainData(heights = flatHeights)
        )
        val compiledTerrain = CompiledObject(terrain)
        // Primary ray straight down onto flat plateau at y = 1.0
        val downHit = RaytracerPrimitives.intersectSingleHit(Ray(Vec3(0f, 3f, 0f), Vec3(0f, -1f, 0f)), compiledTerrain, 50f)
        assertNotNull(downHit)
        // Outward shadow ray straight up from exact surface hit should not self-intersect
        val shadowHit = RaytracerPrimitives.intersectSingleHit(
            Ray(downHit!!.point, Vec3(0f, 1f, 0f)),
            compiledTerrain,
            50f
        )
        assertNull("Outward ray from terrain surface should not self-intersect", shadowHit)

        val lattice = terrain.copy(id = "test_lattice", type = ObjectType.LATTICE)
        val compiledLattice = CompiledObject(lattice)
        val latDownHit = RaytracerPrimitives.intersectSingleHit(Ray(Vec3(0f, 3f, 0f), Vec3(0f, -1f, 0f)), compiledLattice, 50f)
        assertNotNull(latDownHit)
        val latShadowHit = RaytracerPrimitives.intersectSingleHit(
            Ray(latDownHit!!.point, Vec3(0f, 1f, 0f)),
            compiledLattice,
            50f
        )
        assertNull("Outward ray from lattice surface should not self-intersect", latShadowHit)
    }

    @Test
    fun metaballGroupAvoidsOutwardShadowSelfIntersection() {
        val ball = SceneObject(
            id = "meta_1",
            name = "Metaball",
            type = ObjectType.METABALL,
            position = Vec3(0f, 1f, 0f),
            scale = Vec3.ONE,
            metaballGroupId = 1,
            metaballInfluence = 1.25f
        )
        val group = CompiledMetaballGroup(listOf(ball))
        val primaryHit = group.intersect(Ray(Vec3(0f, 1f, 4f), Vec3(0f, 0f, -1f)), 50f)
        assertNotNull(primaryHit)
        val outwardShadow = group.intersect(Ray(primaryHit!!.point, primaryHit.normal), 50f)
        assertNull("Outward shadow ray from metaball surface should not self-intersect", outwardShadow)
    }
}

