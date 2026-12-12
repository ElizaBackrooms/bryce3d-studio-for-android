package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalSceneStore
import com.example.engine.ObjMeshParser
import com.example.engine.RaytracerEngine
import com.example.engine.ScenePresets
import com.example.engine.TextureType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Bryce 3D Studio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Bryce 3D Studio", context.getString(R.string.app_name))
    }

    @Test
    fun `raytracer renders all 18 procedural texture types without error`() = runTest {
        val sky = ScenePresets.skyPresets.first()
        for (tex in TextureType.entries) {
            val mat = ScenePresets.materialPresets.first().copy(textureType = tex)
            val bmp = RaytracerEngine.renderMaterialPreview(mat, sky, 24)
            assertEquals(24, bmp.width)
            assertEquals(24, bmp.height)
        }
    }

    @Test
    fun `local scene store persists and reloads scenes with new textures and obj meshes`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalSceneStore(context)
        val baseScene = ScenePresets.createMetaballTreeOasis()
        val withNewTex = baseScene.copy(
            name = "Test Lava & Circuit World",
            objects = baseScene.objects.mapIndexed { idx, obj ->
                if (idx == 0) obj.copy(material = ScenePresets.materialPresets.last()) else obj
            }
        )

        val saveRes = store.saveScene(withNewTex, null, asNewCopy = true)
        assertTrue(saveRes.isSuccess)
        val savedId = saveRes.getOrThrow()

        val loaded = store.observeScenes().first().firstOrNull { it.id == savedId }
        assertNotNull(loaded)
        assertEquals("Test Lava & Circuit World", loaded!!.name)
        assertEquals(ScenePresets.materialPresets.last().textureType, loaded.scene.objects.first().material.textureType)

        // Verify built-in OBJ encode/decode round-trip
        val mesh = ObjMeshParser.createDiamondGemMesh()
        val decoded = ObjMeshParser.decodeFromBase64(ObjMeshParser.encodeToBase64(mesh), mesh.sourceName)
        assertNotNull(decoded)
        assertEquals(mesh.triangleCount, decoded!!.triangleCount)

        // Cleanup
        assertTrue(store.deleteScene(savedId).isSuccess)
    }
}
