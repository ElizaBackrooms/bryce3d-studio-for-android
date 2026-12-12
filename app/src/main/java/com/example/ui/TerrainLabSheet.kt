package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TerrainBrushMode
import com.example.engine.TerrainData
import com.example.engine.TerrainPresetType
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceViolet
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite

@Composable
fun TerrainLabModal(
    terrainName: String,
    terrainData: TerrainData,
    isSymmetricalLattice: Boolean = false,
    onGeneratePreset: (TerrainPresetType, Boolean) -> Unit,
    onApplyFilter: (String) -> Unit,
    onPaintBrush: (u: Float, v: Float, mode: TerrainBrushMode, radius: Float, strength: Float) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var brushMode by remember { mutableStateOf(TerrainBrushMode.RAISE) }
    var brushRadius by remember { mutableFloatStateOf(0.14f) }
    var brushStrength by remember { mutableFloatStateOf(0.55f) }
    var classicGrayscale by remember { mutableStateOf(true) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val latestBrushMode by rememberUpdatedState(brushMode)
    val latestBrushRadius by rememberUpdatedState(brushRadius)
    val latestBrushStrength by rememberUpdatedState(brushStrength)
    val latestCanvasSize by rememberUpdatedState(canvasSize)
    val latestOnPaintBrush by rememberUpdatedState(onPaintBrush)

    val elevationBitmap = remember(terrainData, classicGrayscale) {
        buildElevationBitmap(terrainData, classicGrayscale)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.72f))
            .padding(12.dp)
            .testTag("terrain_lab_modal")
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Terrain, contentDescription = null, tint = BryceEngravedInk)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                if (isSymmetricalLattice) "SYMMETRICAL LATTICE EDITOR [E]" else "TERRAIN EDITOR [E]",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                "$terrainName · ${terrainData.resolution}×${terrainData.resolution} ${if (isSymmetricalLattice) "Mirrored" else "Grid"} · Seed #${terrainData.seed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BryceToolPill(
                            label = if (classicGrayscale) "Gray" else "Topo",
                            accent = BryceCyan,
                            selected = classicGrayscale,
                            testTag = "terrain_toggle_palette",
                            onClick = { classicGrayscale = !classicGrayscale }
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_terrain_lab")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Terrain Lab", tint = BryceEngravedInk)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Classic Bryce Dual View: Left 2D Painting Canvas + Right Live 3D Mesh Relief Preview
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RecessedWell(
                        cornerRadius = 4.dp,
                        accentBorder = BryceBevelShadow,
                        modifier = Modifier
                            .weight(1.3f)
                            .aspectRatio(1.05f)
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val sz = latestCanvasSize
                                    if (sz.width > 0 && sz.height > 0) {
                                        latestOnPaintBrush(
                                            offset.x / sz.width,
                                            offset.y / sz.height,
                                            latestBrushMode,
                                            latestBrushRadius,
                                            latestBrushStrength
                                        )
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val sz = latestCanvasSize
                                    if (sz.width > 0 && sz.height > 0) {
                                        latestOnPaintBrush(
                                            change.position.x / sz.width,
                                            change.position.y / sz.height,
                                            latestBrushMode,
                                            latestBrushRadius,
                                            latestBrushStrength
                                        )
                                    }
                                }
                            }
                            .testTag("terrain_elevation_canvas")
                    ) {
                        Image(
                            bitmap = elevationBitmap.asImageBitmap(),
                            contentDescription = "Interactive heightmap canvas. Drag to sculpt elevation.",
                            contentScale = ContentScale.FillBounds,
                            filterQuality = FilterQuality.Medium,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = "PAINT · ${brushMode.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TitaniumWhite,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(GunmetalVoid.copy(alpha = 0.78f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    // Live Classic Bryce 3D Shaded Wireframe Relief Mini-Preview
                    RecessedWell(
                        cornerRadius = 4.dp,
                        accentBorder = BryceBevelShadow,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.81f)
                    ) {
                        TerrainMini3DRelief(
                            data = terrainData,
                            isSymmetricalLattice = isSymmetricalLattice,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = if (isSymmetricalLattice) "3D LATTICE" else "3D PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = BryceCyan,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(GunmetalVoid.copy(alpha = 0.75f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Elevation Brush Tools
                Text("ELEVATION BRUSH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BryceEngravedInk)
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    TerrainBrushMode.entries.forEach { mode ->
                        BryceToolPill(
                            label = mode.label,
                            icon = Icons.Filled.Brush,
                            accent = BryceEmerald,
                            selected = brushMode == mode,
                            testTag = "brush_${mode.name.lowercase()}",
                            onClick = { brushMode = mode }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Brush Size", brushRadius, 0.05f..0.32f, "%.2f", BryceEmerald, { brushRadius = it }, Modifier.weight(1f))
                    StudioSlider("Flow", brushStrength, 0.1f..1.0f, "%.2f", BryceEmerald, { brushStrength = it }, Modifier.weight(1f))
                }

                Spacer(Modifier.height(8.dp))
                Text("FRACTAL GENERATORS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BryceEngravedInk)
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    TerrainPresetType.entries.forEach { preset ->
                        BryceToolPill(
                            label = preset.label,
                            accent = BryceCyan,
                            selected = terrainData.presetType == preset,
                            testTag = "terrain_gen_${preset.name.lowercase()}",
                            onClick = { onGeneratePreset(preset, false) }
                        )
                    }
                    BryceToolPill(
                        label = "New Seed",
                        icon = Icons.Filled.Casino,
                        accent = BryceAmber,
                        testTag = "terrain_random_seed",
                        onClick = { onGeneratePreset(terrainData.presetType, true) }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("CLASSIC BRYCE EDITING FILTERS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BryceEngravedInk)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill("Erode", accent = BryceCyan, testTag = "terrain_erode", onClick = { onApplyFilter("ERODE") }, modifier = Modifier.weight(1f))
                    BryceToolPill("Subplateaux", accent = BryceAmber, testTag = "terrain_subplateaux", onClick = { onApplyFilter("SUBPLATEAUX") }, modifier = Modifier.weight(1f))
                    BryceToolPill("Spikes", accent = BryceViolet, testTag = "terrain_spikes", onClick = { onApplyFilter("SPIKES") }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill("Mounds", accent = BryceEmerald, testTag = "terrain_mounds", onClick = { onApplyFilter("MOUNDS") }, modifier = Modifier.weight(1f))
                    BryceToolPill("Round Edge", accent = BryceCyan, testTag = "terrain_round_edges", onClick = { onApplyFilter("ROUND_EDGES") }, modifier = Modifier.weight(1f))
                    BryceToolPill("Clip Base", accent = BryceAmber, testTag = "terrain_clip_base", onClick = { onApplyFilter("CLIP_BASE") }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill("Smooth", accent = BryceCyan, testTag = "terrain_smooth", onClick = { onApplyFilter("SMOOTH") }, modifier = Modifier.weight(1f))
                    BryceToolPill("Sharpen", accent = BryceAmber, testTag = "terrain_sharpen", onClick = { onApplyFilter("SHARPEN") }, modifier = Modifier.weight(1f))
                    BryceToolPill("Invert", accent = BryceViolet, testTag = "terrain_invert", onClick = { onApplyFilter("INVERT") }, modifier = Modifier.weight(1f))
                }

                BryceLabCheckFooter(
                    hintText = "Drag elevation map to sculpt in real time",
                    confirmTag = "accept_terrain_lab",
                    onConfirm = onDismiss
                )
            }
        }
    }
}

@Composable
private fun TerrainMini3DRelief(
    data: TerrainData,
    isSymmetricalLattice: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(Color(0xFF141A24))) {
        val grid = 16
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val baseY = if (isSymmetricalLattice) h * 0.52f else h * 0.72f
        val scaleX = w * 0.44f
        val scaleY = h * 0.22f
        val elevScale = if (isSymmetricalLattice) h * 0.26f else h * 0.40f

        fun drawSurface(sign: Float, alphaMult: Float) {
            val pts = Array(grid + 1) { gz ->
                Array(grid + 1) { gx ->
                    val u = gx.toFloat() / grid - 0.5f
                    val v = gz.toFloat() / grid - 0.5f
                    val elev = data.sampleBilinear(gx.toFloat() / grid, gz.toFloat() / grid)
                    val px = cx + (u - v) * scaleX
                    val py = baseY + (u + v) * scaleY - sign * elev * elevScale
                    Pair(Offset(px, py), elev)
                }
            }
            for (gz in 0..grid) {
                for (gx in 0..grid) {
                    val (p0, e0) = pts[gz][gx]
                    val lineColor = Color(
                        red = (0.18f + e0 * 0.78f).coerceIn(0f, 1f),
                        green = (0.55f + e0 * 0.42f).coerceIn(0f, 1f),
                        blue = (0.48f + e0 * 0.48f).coerceIn(0f, 1f),
                        alpha = 0.85f * alphaMult
                    )
                    if (gx < grid) {
                        drawLine(lineColor, p0, pts[gz][gx + 1].first, 1.dp.toPx())
                    }
                    if (gz < grid) {
                        drawLine(lineColor, p0, pts[gz + 1][gx].first, 1.dp.toPx())
                    }
                }
            }
        }

        if (isSymmetricalLattice) {
            drawSurface(-1f, 0.55f)
        }
        drawSurface(1f, 1f)
    }
}

private fun buildElevationBitmap(data: TerrainData, classicGrayscale: Boolean): Bitmap {
    val res = data.resolution
    val pixels = IntArray(res * res)
    for (i in pixels.indices) {
        val h = data.heights[i].coerceIn(0f, 1f)
        val (r, g, b) = if (classicGrayscale) {
            // Classic Bryce 3D monochrome altitude elevation map (black valleys -> bright white peaks)
            val v = (h * 255f).toInt().coerceIn(0, 255)
            Triple(v, v, (v * 1.03f).toInt().coerceAtMost(255))
        } else {
            when {
                h < 0.25f -> {
                    val t = h / 0.25f
                    Triple(14 + (16 * t).toInt(), 24 + (68 * t).toInt(), 56 + (40 * t).toInt())
                }
                h < 0.55f -> {
                    val t = (h - 0.25f) / 0.30f
                    Triple(30 + (115 * t).toInt(), 92 + (78 * t).toInt(), 96 - (40 * t).toInt())
                }
                h < 0.80f -> {
                    val t = (h - 0.55f) / 0.25f
                    Triple(145 + (75 * t).toInt(), 170 + (32 * t).toInt(), 56 + (82 * t).toInt())
                }
                else -> {
                    val t = (h - 0.80f) / 0.20f
                    Triple(220 + (35 * t).toInt(), 202 + (50 * t).toInt(), 138 + (117 * t).toInt())
                }
            }
        }
        pixels[i] = (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
    }
    return Bitmap.createBitmap(res, res, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, res, 0, 0, res, res)
    }
}
