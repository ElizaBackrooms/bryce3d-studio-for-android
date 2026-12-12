package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelHighlight
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeBase
import com.example.ui.theme.BryceChromeDark
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceChromeMid
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceCyanGlow
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceRecessInner
import com.example.ui.theme.BryceRecessWell
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Classic 1997-2001 Kai Krause Brushed Silver-Pewter Sculpted Chassis Panel.
 * Features brushed aluminum horizontal grain, crisp top-left highlight bevel,
 * and chiseled bottom-right shadow rim.
 */
@Composable
fun MetallicPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(BryceChromeLight, BryceChromeMid, BryceChromeBase, BryceChromeDark)
                    )
                )
                // Subtle brushed horizontal aluminum micro-grain
                val step = 4.dp.toPx()
                var y = 2f
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
                // Classic 3D outer raised bevel
                drawLine(BryceBevelHighlight, Offset(0f, 1f), Offset(size.width, 1f), 2f)
                drawLine(BryceBevelHighlight, Offset(1f, 0f), Offset(1f, size.height), 2f)
                drawLine(BryceBevelShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 2.2f)
                drawLine(BryceBevelShadow, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 2.2f)
            }
    ) {
        content()
    }
}

/**
 * Deeply recessed beveled well for viewports, Nano-Previews, and instrument gauges.
 */
@Composable
fun RecessedWell(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 4.dp,
    accentBorder: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(BryceRecessInner)
            .drawBehind {
                // Sunken inverse bevel: dark top-left, bright bottom-right catch light
                drawLine(BryceBevelShadow, Offset(0f, 0f), Offset(size.width, 0f), 2.5f)
                drawLine(BryceBevelShadow, Offset(0f, 0f), Offset(0f, size.height), 2.5f)
                drawLine(BryceBevelHighlight.copy(alpha = 0.75f), Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.8f)
                drawLine(BryceBevelHighlight.copy(alpha = 0.75f), Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 1.8f)
            }
            .then(
                if (accentBorder != null) {
                    Modifier.border(1.5.dp, accentBorder, shape)
                } else {
                    Modifier.border(1.dp, BryceBevelShadow, shape)
                }
            )
    ) {
        content()
    }
}

/**
 * Classic Bryce 3D Engraved Arch Mode Tab (Create · Edit · Sky & Fog).
 */
@Composable
fun BrycePaletteTab(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .drawBehind {
                if (selected) {
                    // Raised bright silver active tab
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(BryceBevelHighlight, BryceChromeLight, BryceChromeMid)
                        )
                    )
                    drawLine(BryceBevelHighlight, Offset(0f, 1f), Offset(size.width, 1f), 2f)
                    drawLine(BryceBevelHighlight, Offset(1f, 0f), Offset(1f, size.height), 2f)
                    drawLine(BryceBevelShadow, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 2f)
                } else {
                    // Recessed darker pewter inactive tab
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(BryceChromeDark, BryceChromeBase, BryceChromeDark)
                        )
                    )
                    drawLine(BryceBevelShadow, Offset(0f, 1f), Offset(size.width, 1f), 2f)
                    drawLine(BryceBevelShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.5f)
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Iconic tiny glowing jewel bead
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) Brush.radialGradient(listOf(Color.White, accent, BryceBevelShadow))
                        else Brush.radialGradient(listOf(BryceChromeMid, BryceBevelShadow))
                    )
                    .border(0.75.dp, BryceBevelShadow, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = if (selected) BryceEngravedInk else BryceEngravedInk.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Classic Chiseled Silver-Pewter Hardware Button (presses inward with sunken bevel when active).
 */
@Composable
fun BryceToolPill(
    label: String,
    icon: ImageVector? = null,
    accent: Color = BryceCyan,
    selected: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp, minWidth = 44.dp)
            .clip(shape)
            .drawBehind {
                if (selected) {
                    // Pressed-in sunken metallic button
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(BryceRecessWell, BryceChromeDark)
                        )
                    )
                    drawLine(BryceBevelShadow, Offset(0f, 1f), Offset(size.width, 1f), 2.2f)
                    drawLine(BryceBevelShadow, Offset(1f, 0f), Offset(1f, size.height), 2.2f)
                    drawLine(BryceBevelHighlight.copy(alpha = 0.8f), Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.5f)
                    drawLine(BryceBevelHighlight.copy(alpha = 0.8f), Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 1.5f)
                } else {
                    // Raised brushed silver button
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(BryceChromeLight, BryceChromeMid, BryceChromeBase)
                        )
                    )
                    drawLine(BryceBevelHighlight, Offset(0f, 1f), Offset(size.width, 1f), 1.8f)
                    drawLine(BryceBevelHighlight, Offset(1f, 0f), Offset(1f, size.height), 1.8f)
                    drawLine(BryceBevelShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 2f)
                    drawLine(BryceBevelShadow, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 2f)
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag(testTag)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color.White, accent)))
            )
            Spacer(Modifier.width(5.dp))
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label.ifBlank { testTag },
                tint = if (selected) accent else BryceEngravedInk,
                modifier = Modifier.size(14.dp)
            )
            if (label.isNotBlank()) Spacer(Modifier.width(4.dp))
        }
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = if (selected) TitaniumWhite else BryceEngravedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Iconic Kai Krause Small Square Chiseled Letter Tile (A / M / E / ↓ / D / ×)
 * floating beside selected objects in the Bryce wireframe viewport!
 */
@Composable
fun BryceGlyphBadgeButton(
    glyph: String,
    contentDesc: String,
    accent: Color = BryceEngravedInk,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(3.dp))
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(BryceBevelHighlight, BryceChromeLight, BryceChromeBase)
                    )
                )
                drawLine(BryceBevelHighlight, Offset(0f, 1f), Offset(size.width, 1f), 1.8f)
                drawLine(BryceBevelHighlight, Offset(1f, 0f), Offset(1f, size.height), 1.8f)
                drawLine(BryceBevelShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 2f)
                drawLine(BryceBevelShadow, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 2f)
            }
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag)
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
            color = accent
        )
    }
}

/**
 * Iconic Kai Krause 3D-shaded Brushed Chrome Trackball!
 * Sits inside a deeply recessed circular bezel with realistic specular highlight & reticle.
 */
@Composable
fun BryceTrackball(
    label: String,
    accentColor: Color,
    indicatorYawDeg: Float,
    indicatorPitchDeg: Float,
    size: Dp = 64.dp,
    testTag: String,
    onDragDelta: (dx: Float, dy: Float) -> Unit
) {
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .semantics { contentDescription = label }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        latestOnDragDelta(dragAmount.x, dragAmount.y)
                    }
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)

                // Recessed circular cup shadow
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(BryceBevelShadow, BryceRecessInner, BryceBevelHighlight),
                        start = Offset(0f, 0f),
                        end = Offset(this.size.width, this.size.height)
                    ),
                    radius = radius
                )

                // Sculpted 3D Brushed Chrome Sphere
                val orbR = radius * 0.84f
                val specCenter = Offset(center.x - orbR * 0.34f, center.y - orbR * 0.36f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            BryceChromeLight,
                            BryceChromeBase,
                            BryceChromeDark,
                            BryceRecessInner
                        ),
                        center = specCenter,
                        radius = orbR * 1.5f
                    ),
                    radius = orbR,
                    center = center
                )

                // Subtle engraved latitude/longitude reticle
                drawCircle(
                    color = BryceEngravedInk.copy(alpha = 0.22f),
                    radius = orbR * 0.56f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawLine(
                    color = BryceEngravedInk.copy(alpha = 0.20f),
                    start = Offset(center.x - orbR * 0.82f, center.y),
                    end = Offset(center.x + orbR * 0.82f, center.y),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = BryceEngravedInk.copy(alpha = 0.20f),
                    start = Offset(center.x, center.y - orbR * 0.82f),
                    end = Offset(center.x, center.y + orbR * 0.82f),
                    strokeWidth = 1.dp.toPx()
                )

                // Glowing directional jewel pip
                val yawRad = (indicatorYawDeg * PI / 180.0).toFloat()
                val pitchRad = (indicatorPitchDeg.coerceIn(-80f, 80f) * PI / 180.0).toFloat()
                val pipX = center.x + sin(yawRad) * cos(pitchRad) * orbR * 0.70f
                val pipY = center.y - sin(pitchRad) * orbR * 0.70f
                drawCircle(
                    color = accentColor.copy(alpha = 0.45f),
                    radius = 6.dp.toPx(),
                    center = Offset(pipX, pipY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, accentColor),
                        center = Offset(pipX - 1.5f, pipY - 1.5f),
                        radius = 4.dp.toPx()
                    ),
                    radius = 3.4.dp.toPx(),
                    center = Offset(pipX, pipY)
                )
            }
        }
        if (label.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = BryceEngravedInk
            )
        }
    }
}

/**
 * The Legendary Oversized Bryce Pearl/Crystal Render Sphere!
 */
@Composable
fun BryceRenderOrb(
    isRendering: Boolean,
    progress: Float,
    size: Dp = 62.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isRendering) BryceAmber else BryceCyan
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .drawBehind {
                    val r = this.size.minDimension / 2f
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    // Deep recessed aluminum socket
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(BryceBevelShadow, BryceRecessInner, BryceBevelHighlight),
                            start = Offset.Zero,
                            end = Offset(this.size.width, this.size.height)
                        ),
                        radius = r,
                        center = center
                    )
                    // Gleaming pearl-cyan Bryce Render Sphere
                    val orbR = r * 0.85f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White,
                                if (isRendering) Color(0xFFFFD479) else BryceCyanGlow,
                                accent,
                                Color(0xFF104866),
                                GunmetalVoid
                            ),
                            center = Offset(center.x - orbR * 0.30f, center.y - orbR * 0.34f),
                            radius = orbR * 1.38f
                        ),
                        radius = orbR,
                        center = center
                    )
                    // Specular glass highlight crescent
                    drawOval(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(center.x - orbR * 0.48f, center.y - orbR * 0.62f),
                        size = Size(orbR * 0.44f, orbR * 0.24f)
                    )
                    if (isRendering) {
                        drawArc(
                            color = BryceEmerald,
                            startAngle = -90f,
                            sweepAngle = 360f * progress.coerceIn(0f, 1f),
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                    }
                }
                .clickable(onClick = onClick)
                .testTag("render_orb_button")
        ) {
            Icon(
                imageVector = if (isRendering) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                contentDescription = if (isRendering) "Stop Raytrace Render" else "Render 3D Scene",
                tint = BryceRecessInner,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (isRendering) "${(progress * 100).toInt()}%" else "RENDER",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
            color = if (isRendering) BryceAmber else BryceEngravedInk
        )
    }
}

/**
 * Classic Bryce Camera Memory Dot (1–5).
 * Tap empty dimple to save camera; tap filled jewel dot to recall; long-press to clear.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BryceMemoryDot(
    slotNumber: Int,
    isSaved: Boolean,
    isActive: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
            .semantics {
                contentDescription = if (isSaved) "Recall Camera Memory $slotNumber" else "Save Camera Memory $slotNumber"
            }
            .testTag("cam_memory_dot_$slotNumber")
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(r, r)
            // Recessed dimple rim
            drawCircle(BryceBevelShadow, r, c)
            if (isSaved) {
                val beadCol = if (isActive) BryceAmber else BryceCyan
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, beadCol, BryceBevelShadow),
                        center = Offset(r * 0.7f, r * 0.7f),
                        radius = r * 1.15f
                    ),
                    radius = r * 0.80f,
                    center = c
                )
            } else {
                drawCircle(BryceChromeDark, r * 0.72f, c)
                drawCircle(BryceRecessWell, r * 0.48f, c)
            }
        }
    }
}

/**
 * Authentic Old-School Bryce 3D Grooved Metallic Track + Rolling 3D Bead Slider!
 */
@Composable
fun StudioSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueFormat: String = "%.2f",
    accent: Color = BryceCyan,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = BryceEngravedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = valueFormat.format(value),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = BryceEngravedSubtle
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        latestOnValueChange(valueRange.start + frac * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        latestOnValueChange(valueRange.start + frac * span)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                val trackH = 6.dp.toPx()
                val cy = size.height / 2f
                val beadR = 7.5.dp.toPx()
                val usableW = (size.width - beadR * 2f).coerceAtLeast(1f)
                val beadX = beadR + fraction * usableW

                // Recessed dark metallic groove
                drawRoundRect(
                    color = BryceRecessInner,
                    topLeft = Offset(beadR * 0.5f, cy - trackH / 2f),
                    size = Size(size.width - beadR, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // Active glowing fill inside groove
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent)),
                    topLeft = Offset(beadR * 0.5f, cy - trackH / 2f + 1f),
                    size = Size((beadX - beadR * 0.5f).coerceAtLeast(2f), (trackH - 2f).coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // Bottom groove catch-light
                drawLine(
                    color = BryceBevelHighlight.copy(alpha = 0.7f),
                    start = Offset(beadR, cy + trackH / 2f + 0.5f),
                    end = Offset(size.width - beadR, cy + trackH / 2f + 0.5f),
                    strokeWidth = 1f
                )

                // 3D-shaded rolling chrome bead
                drawCircle(
                    color = BryceBevelShadow.copy(alpha = 0.65f),
                    radius = beadR,
                    center = Offset(beadX + 1f, cy + 1.5f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, BryceChromeLight, accent.copy(alpha = 0.55f), BryceBevelShadow),
                        center = Offset(beadX - beadR * 0.35f, cy - beadR * 0.35f),
                        radius = beadR * 1.4f
                    ),
                    radius = beadR,
                    center = Offset(beadX, cy)
                )
                drawCircle(
                    color = BryceBevelShadow,
                    radius = beadR,
                    center = Offset(beadX, cy),
                    style = Stroke(1.dp.toPx())
                )
            }
        }
    }
}

/**
 * Classic Bryce Recessed Color Swatch Well Row.
 */
@Composable
fun ColorSwatchRow(
    label: String,
    selectedArgb: Long,
    swatches: List<Long>,
    onSelect: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = BryceEngravedInk
        )
        Spacer(Modifier.height(5.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            swatches.forEach { argb ->
                val isSelected = (argb and 0xFFFFFFL) == (selectedArgb and 0xFFFFFFL)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.2.dp,
                            color = if (isSelected) BryceCrimson else BryceBevelShadow,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { onSelect(argb) }
                )
            }
        }
    }
}

/**
 * Iconic Kai Krause Lab Dialog Bottom-Right Checkmark (✓) & Cancel (×) Corner Controls!
 */
@Composable
fun BryceLabCheckFooter(
    hintText: String,
    confirmTag: String,
    onConfirm: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    Spacer(Modifier.height(10.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(BryceBevelShadow, Offset(0f, 0f), Offset(size.width, 0f), 1.5f)
                drawLine(BryceBevelHighlight, Offset(0f, 1.5f), Offset(size.width, 1.5f), 1.5f)
            }
            .padding(top = 8.dp)
    ) {
        Text(
            text = hintText,
            style = MaterialTheme.typography.labelSmall,
            color = BryceEngravedSubtle,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onCancel != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            drawCircle(Brush.radialGradient(listOf(BryceChromeLight, BryceChromeDark)))
                            drawCircle(BryceBevelShadow, size.minDimension / 2f, style = Stroke(1.5.dp.toPx()))
                        }
                        .clickable(onClick = onCancel)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = BryceCrimson, modifier = Modifier.size(20.dp))
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(Color.White, BryceChromeLight, BryceEmerald.copy(alpha = 0.55f), BryceBevelShadow)
                            )
                        )
                        drawCircle(BryceBevelShadow, size.minDimension / 2f, style = Stroke(1.5.dp.toPx()))
                    }
                    .clickable(onClick = onConfirm)
                    .testTag(confirmTag)
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Accept Changes", tint = BryceEngravedInk, modifier = Modifier.size(22.dp))
            }
        }
    }
}
