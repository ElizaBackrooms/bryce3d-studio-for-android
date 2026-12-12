package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.MeshData
import com.example.engine.ObjMeshParser
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceDraftingBgMid
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MeshImportModal(
    onPickObjFile: () -> Unit,
    onSelectBuiltInMesh: (MeshData) -> Unit,
    onDismiss: () -> Unit
) {
    val builtIns = remember { ObjMeshParser.builtInMeshes() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 540.dp)
                .testTag("mesh_import_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(
                    text = "IMPORT .OBJ 3D MESH",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Text(
                    text = "Wavefront .OBJ importer · Auto-centered · Triangulated · BVH Raytraced",
                    style = MaterialTheme.typography.labelSmall,
                    color = BryceEngravedSubtle
                )

                Spacer(Modifier.height(12.dp))

                BryceToolPill(
                    label = "Import .OBJ File from Device",
                    icon = Icons.Filled.FileOpen,
                    accent = BryceCyan,
                    selected = true,
                    testTag = "import_obj_file_button",
                    onClick = onPickObjFile,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Uses Android Document Picker (zero storage permission needed). Supports vertices (v) and triangle/quad/n-gon faces (f), up to ${ObjMeshParser.MAX_TRIANGLES} raytraced triangles.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BryceEngravedSubtle
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "BUILT-IN CLASSIC .OBJ MESH LIBRARY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(8.dp))

                // 2x2 Grid of Starter OBJ Meshes with live 3D wireframe previews
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    builtIns.chunked(2).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { (title, mesh) ->
                                MeshPresetCard(
                                    title = title,
                                    mesh = mesh,
                                    onClick = { onSelectBuiltInMesh(mesh) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                BryceLabCheckFooter(
                    hintText = "Apply Chrome, Glass, or Marble in Material Lab [M]",
                    confirmTag = "mesh_import_close_button",
                    onConfirm = onDismiss
                )
            }
        }
    }
}

@Composable
private fun MeshPresetCard(
    title: String,
    mesh: MeshData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MetallicPanel(
        cornerRadius = 5.dp,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("mesh_preset_${title.lowercase().replace(" ", "_")}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            RecessedWell(
                cornerRadius = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(BryceDraftingBgMid)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.52f
                    val sc = size.minDimension * 0.36f
                    val cosY = cos(0.55f); val sinY = sin(0.55f)
                    val cosP = cos(0.32f); val sinP = sin(0.32f)

                    fun proj(vi: Int): Offset {
                        val x = mesh.vertices[vi * 3]
                        val y = mesh.vertices[vi * 3 + 1]
                        val z = mesh.vertices[vi * 3 + 2]
                        val rx = x * cosY - z * sinY
                        val rz = x * sinY + z * cosY
                        val ry = y * cosP - rz * sinP
                        return Offset(cx + rx * sc, cy - ry * sc)
                    }

                    val wireCol = Color(0xFF1A2A3B)
                    val triCount = mesh.triangleCount
                    val stride = if (triCount > 110) (triCount / 110).coerceAtLeast(1) else 1
                    var t = 0
                    while (t < triCount) {
                        val a = proj(mesh.indices[t * 3])
                        val b = proj(mesh.indices[t * 3 + 1])
                        val c = proj(mesh.indices[t * 3 + 2])
                        drawLine(wireCol, a, b, 1.1f)
                        drawLine(wireCol, b, c, 1.1f)
                        drawLine(wireCol, c, a, 1.1f)
                        t += stride
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = BryceEngravedInk,
                maxLines = 1
            )
            Text(
                text = "${mesh.vertexCount} verts · ${mesh.triangleCount} tris",
                style = MaterialTheme.typography.labelSmall,
                color = BryceEngravedSubtle
            )
        }
    }
}
