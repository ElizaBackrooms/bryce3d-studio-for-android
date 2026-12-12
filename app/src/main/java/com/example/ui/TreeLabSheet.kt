package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.SceneObject
import com.example.engine.TreeGenerator
import com.example.engine.TreeSpec
import com.example.engine.TreeSpecies
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceDraftingBgMid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BarkSwatches = listOf(
    0xFF5C4033L,
    0xFF3E2A1EL,
    0xFF7A5B47L,
    0xFF8C7B6BL,
    0xFF473742L,
    0xFFD4C5B3L
)

private val FoliageSwatches = listOf(
    0xFF2E6F40L,
    0xFF4F8A3BL,
    0xFF1D4E3AL,
    0xFFC97A2BL,
    0xFFB83A2DL,
    0xFFD9649BL,
    0xFF36C2B4L
)

@Composable
fun TreeLabModal(
    treeObject: SceneObject,
    onUpdateTree: ((TreeSpec) -> TreeSpec) -> Unit,
    onRandomizeSeed: () -> Unit,
    onDismiss: () -> Unit
) {
    val spec = treeObject.treeSpec ?: TreeSpec()
    val geometry = remember(spec) { TreeGenerator.generate(spec) }
    var previewYaw by remember { mutableFloatStateOf(24f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .testTag("tree_lab_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TREE LAB  [E]",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BryceEngravedInk
                        )
                        Text(
                            text = "${treeObject.name} · ${spec.species.label} · Seed #${spec.seed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BryceEngravedSubtle
                        )
                    }
                    BryceToolPill(
                        label = "Seed",
                        icon = Icons.Filled.Casino,
                        accent = BryceAmber,
                        testTag = "tree_seed_button",
                        onClick = onRandomizeSeed
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Interactive 3D Rotating Bryce 5 Tree Wireframe/Shaded Preview Well
                RecessedWell(
                    cornerRadius = 5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .testTag("tree_preview_canvas")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    previewYaw = (previewYaw + drag.x * 0.7f) % 360f
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(BryceDraftingBgMid)
                            val w = size.width
                            val h = size.height
                            val cx = w * 0.5f
                            val baseY = h * 0.88f
                            val scale = h * 0.34f
                            val rad = (previewYaw * PI / 180.0).toFloat()
                            val cosY = cos(rad)
                            val sinY = sin(rad)

                            fun proj(x: Float, y: Float, z: Float): Offset {
                                val rx = x * cosY - z * sinY
                                val rz = x * sinY + z * cosY
                                return Offset(cx + rx * scale, baseY - y * scale + rz * scale * 0.14f)
                            }

                            // Ground drafting crosshair
                            val gridColor = Color(0xFF4C5B6E).copy(alpha = 0.4f)
                            for (i in -2..2) {
                                val g = i * 0.5f
                                drawLine(gridColor, proj(g, 0f, -1f), proj(g, 0f, 1f), 1f)
                                drawLine(gridColor, proj(-1f, 0f, g), proj(1f, 0f, g), 1f)
                            }

                            val barkCol = Color(spec.trunkColor)
                            val foliageCol = Color(spec.foliageColor)

                            // Draw branches
                            for (b in geometry.branches) {
                                val p0 = proj(b.start.x, b.start.y, b.start.z)
                                val p1 = proj(b.end.x, b.end.y, b.end.z)
                                val strokeW = ((b.radiusStart + b.radiusEnd) * scale * 0.75f).coerceIn(1.5f, 12f)
                                drawLine(
                                    color = barkCol,
                                    start = p0,
                                    end = p1,
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Draw foliage clusters sorted back-to-front
                            val sortedLeaves = geometry.leaves.sortedBy { it.center.x * sinY + it.center.z * cosY }
                            for (leaf in sortedLeaves) {
                                val c = proj(leaf.center.x, leaf.center.y, leaf.center.z)
                                val rx = (leaf.radiusX * scale).coerceAtLeast(4f)
                                val ry = (leaf.radiusY * scale).coerceAtLeast(3f)
                                drawOval(
                                    color = foliageCol.copy(alpha = 0.72f),
                                    topLeft = Offset(c.x - rx, c.y - ry),
                                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f)
                                )
                                drawOval(
                                    color = Color(0xFF14261B).copy(alpha = 0.45f),
                                    topLeft = Offset(c.x - rx, c.y - ry),
                                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                                    style = Stroke(1f)
                                )
                            }
                        }

                        Text(
                            text = "DRAG TO SPIN · ${geometry.branches.size} limbs · ${geometry.leaves.size} clusters",
                            style = MaterialTheme.typography.labelSmall,
                            color = BryceEngravedInk.copy(alpha = 0.75f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "SPECIES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    TreeSpecies.entries.forEach { species ->
                        BryceToolPill(
                            label = species.label,
                            selected = spec.species == species,
                            accent = BryceEmerald,
                            testTag = "tree_species_${species.name.lowercase()}",
                            onClick = { onUpdateTree { it.copy(species = species) } }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                StudioSlider(
                    label = "Trunk Thickness",
                    value = spec.trunkThickness,
                    valueRange = 0.10f..0.40f,
                    accent = BryceAmber,
                    onValueChange = { v -> onUpdateTree { it.copy(trunkThickness = v) } }
                )
                StudioSlider(
                    label = "Branchiness",
                    value = spec.branchiness,
                    valueRange = 0.20f..1.0f,
                    accent = BryceCyan,
                    onValueChange = { v -> onUpdateTree { it.copy(branchiness = v) } }
                )
                StudioSlider(
                    label = "Gravity / Droop",
                    value = spec.gravity,
                    valueRange = -0.35f..0.75f,
                    accent = BryceAmber,
                    onValueChange = { v -> onUpdateTree { it.copy(gravity = v) } }
                )
                StudioSlider(
                    label = "Foliage Density",
                    value = spec.foliageDensity,
                    valueRange = 0.0f..1.0f,
                    accent = BryceEmerald,
                    onValueChange = { v -> onUpdateTree { it.copy(foliageDensity = v) } }
                )
                StudioSlider(
                    label = "Leaf Cluster Scale",
                    value = spec.foliageScale,
                    valueRange = 0.25f..0.95f,
                    accent = BryceEmerald,
                    onValueChange = { v -> onUpdateTree { it.copy(foliageScale = v) } }
                )

                Spacer(Modifier.height(6.dp))
                ColorSwatchRow(
                    label = "Bark Color",
                    selectedArgb = spec.trunkColor,
                    swatches = BarkSwatches,
                    onSelect = { argb -> onUpdateTree { it.copy(trunkColor = argb) } }
                )
                Spacer(Modifier.height(8.dp))
                ColorSwatchRow(
                    label = "Foliage Color",
                    selectedArgb = spec.foliageColor,
                    swatches = FoliageSwatches,
                    onSelect = { argb -> onUpdateTree { it.copy(foliageColor = argb) } }
                )

                BryceLabCheckFooter(
                    hintText = "Procedural branches & canopy raytraced with shadows",
                    confirmTag = "tree_lab_done_button",
                    onConfirm = onDismiss
                )
            }
        }
    }
}
