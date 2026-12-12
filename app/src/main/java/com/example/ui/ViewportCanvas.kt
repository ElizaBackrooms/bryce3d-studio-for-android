package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BooleanRole
import com.example.engine.ObjectType
import com.example.engine.RotMat3
import com.example.engine.Vec3
import com.example.engine.WireframeProjector
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeDark
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceDraftingBgBot
import com.example.ui.theme.BryceDraftingBgMid
import com.example.ui.theme.BryceDraftingBgTop
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceRecessInner
import com.example.ui.theme.BryceViolet
import com.example.ui.theme.BryceWireGrid
import com.example.ui.theme.BryceWireInk
import com.example.ui.theme.BryceWireSelected
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.ViewportDragMode

@Composable
fun ViewportCanvas(
    state: StudioUiState,
    onTapSelect: (String?) -> Unit,
    onOrbitDrag: (dx: Float, dy: Float) -> Unit,
    onMoveObjectDrag: (dx: Float, dy: Float) -> Unit,
    onPinchZoom: (scale: Float) -> Unit,
    onToggleDragMode: () -> Unit,
    onToggleViewportStyle: () -> Unit,
    onCycleViewMode: () -> Unit = {},
    onOpenAttributesLab: () -> Unit,
    onOpenMaterialLab: () -> Unit,
    onOpenTerrainLab: () -> Unit,
    onOpenTreeLab: () -> Unit,
    onLandSelected: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleRenderOverlay: () -> Unit,
    onExportPng: () -> Unit,
    onSharePng: () -> Unit,
    modifier: Modifier = Modifier
) {
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val selected = state.selectedObject
    val isClassicSilver = state.classicSilverViewport
    val latestScene by rememberUpdatedState(state.scene)
    val latestViewportSize by rememberUpdatedState(viewportSize)
    val latestOnTapSelect by rememberUpdatedState(onTapSelect)
    val latestOnOrbitDrag by rememberUpdatedState(onOrbitDrag)
    val latestOnMoveObjectDrag by rememberUpdatedState(onMoveObjectDrag)
    val latestOnPinchZoom by rememberUpdatedState(onPinchZoom)
    val latestDragMode by rememberUpdatedState(state.dragMode)

    RecessedWell(
        cornerRadius = 5.dp,
        accentBorder = if (state.isRendering) BryceAmber else if (state.showRenderOverlay) BryceCyan else BryceBevelShadow,
        modifier = modifier.testTag("studio_viewport")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewportSize = it }
        ) {
            if (state.showRenderOverlay && state.renderedBitmap != null) {
                // Progressive Raytraced Image Output
                Image(
                    bitmap = state.renderedBitmap.asImageBitmap(),
                    contentDescription = "Raytraced 3D scene output",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Authentic Classic Bryce 3D Drafting Wireframe Viewport (Silver-Gray or Dark Blueprint)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isClassicSilver) {
                                Brush.verticalGradient(
                                    colors = listOf(BryceDraftingBgTop, BryceDraftingBgMid, BryceDraftingBgBot)
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF0A0F18), Color(0xFF101826), Color(0xFF0B111B))
                                )
                            }
                        )
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val sz = latestViewportSize
                                if (sz.width > 0 && sz.height > 0) {
                                    val hitId = WireframeProjector.hitTestObject(
                                        offset,
                                        latestScene,
                                        sz.width.toFloat(),
                                        sz.height.toFloat()
                                    )
                                    latestOnTapSelect(hitId)
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                if (zoom != 1f) {
                                    latestOnPinchZoom(zoom)
                                }
                                if (pan != Offset.Zero) {
                                    if (latestDragMode == ViewportDragMode.MOVE_OBJECT) {
                                        latestOnMoveObjectDrag(pan.x, pan.y)
                                    } else {
                                        latestOnOrbitDrag(pan.x * 0.35f, pan.y * 0.30f)
                                    }
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val basis = state.scene.camera.computeBasis()

                    // Classic Bryce Horizon Guide Line
                    drawLine(
                        color = if (isClassicSilver) BryceWireGrid.copy(alpha = 0.55f) else BryceCyan.copy(alpha = 0.16f),
                        start = Offset(0f, h * 0.5f),
                        end = Offset(w, h * 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )

                    val dashedNegative = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                    val dashedBbox = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)

                    val ordered = state.scene.objects.sortedBy { if (it.type.isInfinitePlane()) 0 else 1 }
                    for (obj in ordered) {
                        val isSelected = obj.id == state.selectedObjectId
                        val color = if (isClassicSilver) {
                            when {
                                isSelected -> BryceWireSelected
                                obj.booleanRole == BooleanRole.NEGATIVE -> Color(0xFFB84500)
                                obj.booleanRole == BooleanRole.INTERSECT -> Color(0xFF5A2EA6)
                                obj.type == ObjectType.TERRAIN -> Color(0xFF1F4731)
                                obj.type == ObjectType.LATTICE -> Color(0xFF2B4A6F)
                                obj.type == ObjectType.TREE -> Color(0xFF195932)
                                obj.type == ObjectType.METABALL -> Color(0xFF0A6078)
                                obj.type == ObjectType.MESH -> Color(0xFF4A2E7A)
                                obj.type == ObjectType.WATER_PLANE -> Color(0xFF285F82).copy(alpha = 0.45f)
                                obj.type == ObjectType.GROUND_PLANE -> BryceWireGrid.copy(alpha = 0.50f)
                                obj.type == ObjectType.LIGHT -> Color(0xFFB36B00)
                                else -> BryceWireInk
                            }
                        } else {
                            when {
                                isSelected -> BryceCrimson
                                obj.booleanRole == BooleanRole.NEGATIVE -> Color(0xFFFF8A65)
                                obj.booleanRole == BooleanRole.INTERSECT -> Color(0xFFA78BFA)
                                obj.type == ObjectType.TERRAIN -> BryceEmerald.copy(alpha = 0.85f)
                                obj.type == ObjectType.LATTICE -> Color(0xFF60A5FA).copy(alpha = 0.85f)
                                obj.type == ObjectType.TREE -> Color(0xFF4ADE80).copy(alpha = 0.88f)
                                obj.type == ObjectType.METABALL -> BryceCyan.copy(alpha = 0.90f)
                                obj.type == ObjectType.MESH -> Color(0xFFC084FC).copy(alpha = 0.90f)
                                obj.type == ObjectType.WATER_PLANE -> BryceCyan.copy(alpha = 0.34f)
                                obj.type == ObjectType.GROUND_PLANE -> BryceChromeLight.copy(alpha = 0.25f)
                                obj.type == ObjectType.LIGHT -> BryceAmber
                                else -> Color(0xFF7CC6E8).copy(alpha = 0.85f)
                            }
                        }

                        val strokePx = when {
                            isSelected -> 1.75.dp.toPx()
                            obj.type.isInfinitePlane() -> 0.8.dp.toPx()
                            else -> 1.05.dp.toPx()
                        }
                        val effect = if (obj.booleanRole == BooleanRole.NEGATIVE) dashedNegative else null
                        val segments = WireframeProjector.buildObjectSegments(obj, basis, w, h)
                        for (seg in segments) {
                            drawLine(
                                color = color,
                                start = seg.a,
                                end = seg.b,
                                strokeWidth = strokePx,
                                pathEffect = effect
                            )
                        }

                        // Classic Bryce 3D Selection Bounding Box + Corner Handles
                        if (isSelected && !obj.type.isInfinitePlane()) {
                            val rot = RotMat3.fromEulerDegrees(obj.rotation.x, obj.rotation.y, obj.rotation.z)
                            val sc = obj.safeScale()
                            val minY = when (obj.type) {
                                ObjectType.TERRAIN, ObjectType.TREE -> 0f
                                else -> -1f
                            }
                            val maxY = if (obj.type == ObjectType.TREE) 2.1f else 1f
                            val halfX = if (obj.type.isHeightfield()) 0.5f else 1f
                            val halfZ = if (obj.type.isHeightfield()) 0.5f else 1f
                            val corners = arrayOf(
                                Vec3(-halfX, minY, -halfZ), Vec3(halfX, minY, -halfZ),
                                Vec3(halfX, maxY, -halfZ), Vec3(-halfX, maxY, -halfZ),
                                Vec3(-halfX, minY, halfZ), Vec3(halfX, minY, halfZ),
                                Vec3(halfX, maxY, halfZ), Vec3(-halfX, maxY, halfZ)
                            ).map { l ->
                                rot.mul(Vec3(l.x * sc.x, l.y * sc.y, l.z * sc.z)) + obj.position
                            }
                            val projected = corners.map { WireframeProjector.project(it, basis, w, h) }
                            val boxEdges = arrayOf(
                                0 to 1, 1 to 2, 2 to 3, 3 to 0,
                                4 to 5, 5 to 6, 6 to 7, 7 to 4,
                                0 to 4, 1 to 5, 2 to 6, 3 to 7
                            )
                            val bboxColor = if (isClassicSilver) Color(0xFF991B1B) else BryceAmber.copy(alpha = 0.75f)
                            for ((i, j) in boxEdges) {
                                val a = projected[i] ?: continue
                                val b = projected[j] ?: continue
                                drawLine(bboxColor, a.offset, b.offset, 1.dp.toPx(), pathEffect = dashedBbox)
                            }
                            projected.filterNotNull().forEach { p ->
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(p.offset.x - 2.5.dp.toPx(), p.offset.y - 2.5.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(5.dp.toPx(), 5.dp.toPx())
                                )
                                drawRect(
                                    color = BryceWireSelected,
                                    topLeft = Offset(p.offset.x - 1.5.dp.toPx(), p.offset.y - 1.5.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                        }
                    }

                    // Celestial Sun Indicator Glyph
                    val sunWorld = basis.target + state.scene.sky.sunDirection() * 16f
                    WireframeProjector.project(sunWorld, basis, w, h)?.let { sunProj ->
                        drawCircle(
                            color = BryceAmber.copy(alpha = 0.35f),
                            radius = 11.dp.toPx(),
                            center = sunProj.offset
                        )
                        drawCircle(
                            color = if (isClassicSilver) Color(0xFFD97706) else BryceAmber,
                            radius = 4.5.dp.toPx(),
                            center = sunProj.offset
                        )
                    }
                }
            }

            // Top-left View Mode, Drag Mode & Drafting Style Pill Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                ViewportPlateChip(
                    label = state.scene.camera.viewMode.label.uppercase(),
                    accent = BryceCyan,
                    testTag = "viewport_camera_mode_chip",
                    onClick = onCycleViewMode
                )
                if (!state.showRenderOverlay) {
                    ViewportPlateActionChip(
                        label = state.dragMode.label,
                        icon = if (state.dragMode == ViewportDragMode.ORBIT) Icons.Filled.Public else Icons.Filled.OpenWith,
                        accent = if (state.dragMode == ViewportDragMode.MOVE_OBJECT) BryceAmber else BryceCyan,
                        testTag = "viewport_drag_mode_button",
                        onClick = onToggleDragMode
                    )
                    ViewportPlateActionChip(
                        label = "",
                        icon = Icons.Filled.Contrast,
                        accent = TitaniumWhite,
                        testTag = "toggle_viewport_style_button",
                        onClick = onToggleViewportStyle
                    )
                }
            }

            // ICONIC BRYCE VERTICAL OBJECT FLOATING BADGE COLUMN (A / M / E / ↓ / D / ×)!
            if (selected != null && !state.showRenderOverlay) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                ) {
                    BryceGlyphBadgeButton(
                        glyph = "A",
                        contentDesc = "Object Attributes",
                        accent = BryceEngravedInk,
                        testTag = "quick_attributes_button",
                        onClick = onOpenAttributesLab
                    )
                    BryceGlyphBadgeButton(
                        glyph = "M",
                        contentDesc = "Material Lab",
                        accent = Color(0xFF0B6D91),
                        testTag = "quick_material_lab_button",
                        onClick = onOpenMaterialLab
                    )
                    if (selected.type.isHeightfield()) {
                        BryceGlyphBadgeButton(
                            glyph = "E",
                            contentDesc = if (selected.type == ObjectType.LATTICE) "Lattice Editor" else "Terrain Editor",
                            accent = Color(0xFF146B38),
                            testTag = "quick_terrain_lab_button",
                            onClick = onOpenTerrainLab
                        )
                    } else if (selected.type == ObjectType.TREE) {
                        BryceGlyphBadgeButton(
                            glyph = "E",
                            contentDesc = "Tree Lab Editor",
                            accent = Color(0xFF146B38),
                            testTag = "quick_tree_lab_button",
                            onClick = onOpenTreeLab
                        )
                    }
                    if (!selected.type.isInfinitePlane()) {
                        BryceGlyphBadgeButton(
                            glyph = "↓",
                            contentDesc = "Land Object on Ground",
                            accent = Color(0xFF146B38),
                            testTag = "quick_land_button",
                            onClick = onLandSelected
                        )
                    }
                    BryceGlyphBadgeButton(
                        glyph = "D",
                        contentDesc = "Duplicate Object",
                        accent = BryceEngravedInk,
                        testTag = "quick_duplicate_button",
                        onClick = onDuplicateSelected
                    )
                    BryceGlyphBadgeButton(
                        glyph = "×",
                        contentDesc = "Delete Object",
                        accent = BryceCrimson,
                        testTag = "quick_delete_button",
                        onClick = onDeleteSelected
                    )
                }
            }

            // Bottom Overlay: Progressive Raytrace Controls OR Classic Coordinate Readout
            if (state.showRenderOverlay) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(GunmetalVoid.copy(alpha = 0.86f))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.renderPassLabel} · ${(state.renderElapsedMs / 1000f).let { "%.1fs".format(it) }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (state.isRendering) BryceAmber else BryceEmerald
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            ViewportPlateActionChip(
                                label = "Wire",
                                icon = Icons.Filled.GridOn,
                                accent = BryceCyan,
                                testTag = "back_to_wireframe_button",
                                onClick = onToggleRenderOverlay
                            )
                            if (state.renderedBitmap != null && !state.isRendering) {
                                ViewportPlateActionChip(
                                    label = "PNG",
                                    icon = Icons.Filled.Download,
                                    accent = BryceEmerald,
                                    testTag = "export_png_button",
                                    onClick = onExportPng
                                )
                                ViewportPlateActionChip(
                                    label = "",
                                    icon = Icons.Filled.Share,
                                    accent = TitaniumWhite,
                                    testTag = "share_png_button",
                                    onClick = onSharePng
                                )
                            }
                        }
                    }
                    if (state.isRendering) {
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { state.renderProgress.coerceIn(0f, 1f) },
                            color = BryceCyan,
                            trackColor = BryceChromeDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            } else if (selected != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(BryceRecessInner.copy(alpha = 0.84f))
                        .border(1.dp, BryceChromeLight.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val extraTag = when {
                        selected.type == ObjectType.METABALL -> " [M${selected.metaballGroupId}${if (selected.booleanRole == BooleanRole.NEGATIVE) "-" else "+"}]"
                        selected.type == ObjectType.MESH && selected.meshData != null -> " [${selected.meshData.triangleCount}T]"
                        selected.booleanRole != BooleanRole.NEUTRAL -> " [${selected.booleanRole.badge}G${selected.booleanGroupId}]"
                        else -> ""
                    }
                    Text(
                        text = "${selected.name}$extraTag  X:${"%.1f".format(selected.position.x)} Y:${"%.1f".format(selected.position.y)} Z:${"%.1f".format(selected.position.z)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TitaniumWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewportPlateChip(
    label: String,
    accent: Color,
    testTag: String = "",
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(BryceRecessInner.copy(alpha = 0.84f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent)
    }
}

@Composable
private fun ViewportPlateActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(BryceRecessInner.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label.ifBlank { testTag },
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        if (label.isNotBlank()) {
            Spacer(Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TitaniumWhite)
        }
    }
}
