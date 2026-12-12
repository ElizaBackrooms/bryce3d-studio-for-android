package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnimationTrack
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelHighlight
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceRecessInner

/**
 * Classic Bryce Bottom Collapsible Keyframe Animation Timeline Scrubber.
 * Supports smooth Hermite keyframing of objects, camera, and sun elevation/azimuth.
 */
@Composable
fun AnimationTimelineBar(
    animation: AnimationTrack,
    currentTimeSec: Float,
    isExpanded: Boolean,
    isPlaying: Boolean,
    loopEnabled: Boolean,
    onToggleExpanded: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLoop: () -> Unit,
    onScrub: (Float) -> Unit,
    onAddKeyframe: () -> Unit,
    onRemoveKeyframe: () -> Unit,
    onClearKeyframes: () -> Unit,
    onCycleDuration: () -> Unit,
    onLoadDemoAnimation: () -> Unit,
    modifier: Modifier = Modifier
) {
    MetallicPanel(
        cornerRadius = 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("animation_timeline_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            // Compact Bryce Timeline Header Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 2.dp)
                    .testTag("timeline_toggle_header")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                        contentDescription = if (isExpanded) "Collapse Timeline" else "Expand Timeline",
                        tint = BryceEngravedInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "TIMELINE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                        color = BryceEngravedInk
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${"%.1f".format(currentTimeSec)}s / ${"%.0f".format(animation.durationSec)}s · ${animation.keyframes.size} Keys",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = BryceEngravedSubtle
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BryceToolPill(
                        label = if (isPlaying) "Stop" else "Play",
                        icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        selected = isPlaying,
                        accent = BryceEmerald,
                        testTag = "timeline_quick_play_button",
                        onClick = onTogglePlay
                    )
                }
            }

            if (isExpanded) {
                Spacer(Modifier.height(4.dp))

                // Grooved Metallic Scrubber Track with Golden Keyframe Diamonds
                BryceTimelineScrubber(
                    durationSec = animation.durationSec,
                    currentTimeSec = currentTimeSec,
                    keyframeTimes = animation.keyframes.map { it.timeSec },
                    onScrub = onScrub
                )

                Spacer(Modifier.height(5.dp))

                // Transport & Keyframe Action Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    BryceToolPill(
                        label = "",
                        icon = Icons.Filled.FastRewind,
                        testTag = "timeline_step_back",
                        onClick = { onScrub((currentTimeSec - 0.25f).coerceAtLeast(0f)) }
                    )
                    BryceToolPill(
                        label = "",
                        icon = Icons.Filled.FastForward,
                        testTag = "timeline_step_forward",
                        onClick = { onScrub((currentTimeSec + 0.25f).coerceAtMost(animation.durationSec)) }
                    )
                    BryceToolPill(
                        label = "Loop",
                        icon = Icons.Filled.Repeat,
                        selected = loopEnabled,
                        accent = BryceCyan,
                        testTag = "timeline_loop_button",
                        onClick = onToggleLoop
                    )
                    BryceToolPill(
                        label = "+Key",
                        icon = Icons.Filled.Add,
                        accent = BryceAmber,
                        testTag = "timeline_add_key_button",
                        onClick = onAddKeyframe
                    )
                    BryceToolPill(
                        label = "-Key",
                        icon = Icons.Filled.Remove,
                        accent = BryceCrimson,
                        testTag = "timeline_remove_key_button",
                        onClick = onRemoveKeyframe
                    )
                    BryceToolPill(
                        label = "Demo",
                        icon = Icons.Filled.AutoAwesome,
                        accent = BryceCyan,
                        testTag = "timeline_demo_button",
                        onClick = onLoadDemoAnimation
                    )
                    BryceToolPill(
                        label = "${animation.durationSec.toInt()}s",
                        accent = BryceAmber,
                        testTag = "timeline_duration_button",
                        onClick = onCycleDuration
                    )
                    if (animation.keyframes.isNotEmpty()) {
                        BryceToolPill(
                            label = "Clear",
                            icon = Icons.Filled.DeleteSweep,
                            accent = BryceCrimson,
                            testTag = "timeline_clear_button",
                            onClick = onClearKeyframes
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BryceTimelineScrubber(
    durationSec: Float,
    currentTimeSec: Float,
    keyframeTimes: List<Float>,
    onScrub: (Float) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val latestOnScrub by rememberUpdatedState(onScrub)
    val safeDur = durationSec.coerceAtLeast(1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(safeDur) {
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    latestOnScrub(frac * safeDur)
                }
            }
            .pointerInput(safeDur) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    latestOnScrub(frac * safeDur)
                }
            }
            .testTag("timeline_scrubber_track")
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(30.dp)) {
            val pad = 10.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val trackY = size.height * 0.56f
            val trackH = 8.dp.toPx()

            // Recessed groove
            drawRoundRect(
                color = BryceRecessInner,
                topLeft = Offset(pad, trackY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawLine(
                color = BryceBevelHighlight.copy(alpha = 0.7f),
                start = Offset(pad, trackY + trackH / 2f + 1f),
                end = Offset(pad + usableW, trackY + trackH / 2f + 1f),
                strokeWidth = 1f
            )

            // Tick marks every 0.5s
            val totalTicks = (safeDur * 2f).toInt().coerceIn(2, 32)
            for (i in 0..totalTicks) {
                val x = pad + (i.toFloat() / totalTicks) * usableW
                val major = i % 2 == 0
                drawLine(
                    color = BryceEngravedInk.copy(alpha = if (major) 0.55f else 0.25f),
                    start = Offset(x, 2.dp.toPx()),
                    end = Offset(x, if (major) 8.dp.toPx() else 5.dp.toPx()),
                    strokeWidth = if (major) 1.4f else 1f
                )
            }

            // Progress fill
            val playFrac = (currentTimeSec / safeDur).coerceIn(0f, 1f)
            val playX = pad + playFrac * usableW
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(BryceCyan.copy(alpha = 0.45f), BryceCyan)),
                topLeft = Offset(pad, trackY - trackH / 2f + 1f),
                size = Size((playX - pad).coerceAtLeast(2f), (trackH - 2f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // Golden Bryce Keyframe Diamonds (◆)
            for (kfTime in keyframeTimes) {
                val kx = pad + (kfTime / safeDur).coerceIn(0f, 1f) * usableW
                val d = 5.5.dp.toPx()
                val diamond = Path().apply {
                    moveTo(kx, trackY - d)
                    lineTo(kx + d, trackY)
                    lineTo(kx, trackY + d)
                    lineTo(kx - d, trackY)
                    close()
                }
                drawPath(diamond, BryceAmber)
                drawPath(diamond, BryceBevelShadow, style = Stroke(1.2.dp.toPx()))
            }

            // Rolling Chrome Playhead Bead
            val beadR = 7.5.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, BryceChromeLight, BryceCyan, BryceBevelShadow),
                    center = Offset(playX - beadR * 0.3f, trackY - beadR * 0.3f),
                    radius = beadR * 1.4f
                ),
                radius = beadR,
                center = Offset(playX, trackY)
            )
            drawCircle(BryceBevelShadow, beadR, Offset(playX, trackY), style = Stroke(1.2.dp.toPx()))
        }
    }
}
