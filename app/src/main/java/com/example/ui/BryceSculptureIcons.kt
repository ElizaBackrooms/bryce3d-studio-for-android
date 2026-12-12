package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ObjectType
import com.example.ui.theme.BryceBevelHighlight
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeBase
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceChromeMid
import com.example.ui.theme.BryceEngravedInk

/**
 * Iconic Old-School Bryce 3D "Create" Shelf Miniature 3D Sculpture Tile!
 * Each primitive is drawn as a miniature 3D-shaded metallic/stone sculpture
 * resting on a chiseled Kai Krause silver-pewter pedestal.
 */
@Composable
fun BrycePrimitiveSculptureTile(
    type: ObjectType,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
            .drawBehind {
                // Classic chiseled silver-pewter pedestal bevel
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(BryceChromeLight, BryceChromeMid, BryceChromeBase)
                    )
                )
                drawLine(BryceBevelHighlight, Offset(0f, 0f), Offset(size.width, 0f), 1.5f)
                drawLine(BryceBevelHighlight, Offset(0f, 0f), Offset(0f, size.height), 1.5f)
                drawLine(BryceBevelShadow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.8f)
                drawLine(BryceBevelShadow, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 1.8f)
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .semantics { contentDescription = "Create ${type.label}" }
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.size(32.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.52f

                // Ground drop shadow under each 3D miniature sculpture
                drawOval(
                    color = Color(0x44101620),
                    topLeft = Offset(w * 0.14f, h * 0.78f),
                    size = Size(w * 0.72f, h * 0.16f)
                )

                when (type) {
                    ObjectType.TERRAIN -> {
                        // Shaded Alpine Mountain Peak with snow cap
                        val mountain = Path().apply {
                            moveTo(w * 0.06f, h * 0.84f)
                            lineTo(w * 0.34f, h * 0.32f)
                            lineTo(w * 0.48f, h * 0.48f)
                            lineTo(w * 0.64f, h * 0.16f)
                            lineTo(w * 0.94f, h * 0.84f)
                            close()
                        }
                        drawPath(
                            mountain,
                            Brush.linearGradient(
                                listOf(Color(0xFF4F6B56), Color(0xFF283A32), Color(0xFF1A2424)),
                                start = Offset(w * 0.2f, h * 0.1f),
                                end = Offset(w * 0.9f, h * 0.9f)
                            )
                        )
                        val snow = Path().apply {
                            moveTo(w * 0.64f, h * 0.16f)
                            lineTo(w * 0.55f, h * 0.38f)
                            lineTo(w * 0.65f, h * 0.34f)
                            lineTo(w * 0.74f, h * 0.40f)
                            close()
                        }
                        drawPath(snow, Color(0xFFF2F7FC))
                        drawPath(mountain, Color(0xFF1F2A2A), style = Stroke(1.dp.toPx()))
                    }

                    ObjectType.WATER_PLANE -> {
                        // Classic Bryce glossy blue tilted water plane with specular shimmer
                        val plane = Path().apply {
                            moveTo(w * 0.16f, h * 0.36f)
                            lineTo(w * 0.88f, h * 0.36f)
                            lineTo(w * 0.96f, h * 0.76f)
                            lineTo(w * 0.04f, h * 0.76f)
                            close()
                        }
                        drawPath(
                            plane,
                            Brush.linearGradient(
                                listOf(Color(0xFF7BE8FF), Color(0xFF167BA8), Color(0xFF0A3954)),
                                start = Offset(0f, h * 0.36f),
                                end = Offset(w, h * 0.78f)
                            )
                        )
                        for (i in 0..2) {
                            val y = h * (0.47f + i * 0.10f)
                            drawLine(Color(0xBBDCF8FF), Offset(w * (0.20f + i * 0.05f), y), Offset(w * (0.78f - i * 0.04f), y), 1.2f)
                        }
                        drawPath(plane, Color(0xFF16384C), style = Stroke(1.dp.toPx()))
                    }

                    ObjectType.GROUND_PLANE -> {
                        // Classic Bryce perspective checkerboard horizon plane
                        val plane = Path().apply {
                            moveTo(w * 0.18f, h * 0.36f)
                            lineTo(w * 0.82f, h * 0.36f)
                            lineTo(w * 0.96f, h * 0.78f)
                            lineTo(w * 0.04f, h * 0.78f)
                            close()
                        }
                        drawPath(plane, Color(0xFFD8DEE6))
                        val darkTile1 = Path().apply {
                            moveTo(w * 0.18f, h * 0.36f); lineTo(w * 0.50f, h * 0.36f)
                            lineTo(w * 0.50f, h * 0.55f); lineTo(w * 0.11f, h * 0.55f); close()
                        }
                        val darkTile2 = Path().apply {
                            moveTo(w * 0.50f, h * 0.55f); lineTo(w * 0.89f, h * 0.55f)
                            lineTo(w * 0.96f, h * 0.78f); lineTo(w * 0.50f, h * 0.78f); close()
                        }
                        drawPath(darkTile1, Color(0xFF3E4958))
                        drawPath(darkTile2, Color(0xFF3E4958))
                        drawPath(plane, Color(0xFF202730), style = Stroke(1.dp.toPx()))
                    }

                    ObjectType.SPHERE -> {
                        val r = w * 0.36f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFFB5C7DA), Color(0xFF53667A), Color(0xFF1E2733)),
                                center = Offset(cx - r * 0.32f, cy - r * 0.35f),
                                radius = r * 1.45f
                            ),
                            radius = r,
                            center = Offset(cx, cy)
                        )
                        drawCircle(Color(0xFF222B38), r, Offset(cx, cy), style = Stroke(0.8.dp.toPx()))
                    }

                    ObjectType.CUBE -> {
                        // Shaded 3-face isometric cube
                        val top = Path().apply {
                            moveTo(cx, h * 0.16f); lineTo(w * 0.84f, h * 0.34f)
                            lineTo(cx, h * 0.52f); lineTo(w * 0.16f, h * 0.34f); close()
                        }
                        val left = Path().apply {
                            moveTo(w * 0.16f, h * 0.34f); lineTo(cx, h * 0.52f)
                            lineTo(cx, h * 0.84f); lineTo(w * 0.16f, h * 0.66f); close()
                        }
                        val right = Path().apply {
                            moveTo(w * 0.84f, h * 0.34f); lineTo(cx, h * 0.52f)
                            lineTo(cx, h * 0.84f); lineTo(w * 0.84f, h * 0.66f); close()
                        }
                        drawPath(top, Color(0xFFE7EEF6))
                        drawPath(left, Color(0xFF8C9BB0))
                        drawPath(right, Color(0xFF475466))
                        drawPath(top, Color(0xFF252E3A), style = Stroke(0.9.dp.toPx()))
                        drawPath(left, Color(0xFF252E3A), style = Stroke(0.9.dp.toPx()))
                        drawPath(right, Color(0xFF252E3A), style = Stroke(0.9.dp.toPx()))
                    }

                    ObjectType.TORUS -> {
                        // Classic metallic shaded donut ring
                        drawOval(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFF5FAFF), Color(0xFF7B95B2), Color(0xFF293545)),
                                center = Offset(cx - w * 0.14f, cy - h * 0.14f),
                                radius = w * 0.55f
                            ),
                            topLeft = Offset(w * 0.12f, h * 0.26f),
                            size = Size(w * 0.76f, h * 0.50f),
                            style = Stroke(width = 6.5.dp.toPx())
                        )
                        drawOval(
                            color = Color(0x99FFFFFF),
                            topLeft = Offset(w * 0.15f, h * 0.28f),
                            size = Size(w * 0.70f, h * 0.44f),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    ObjectType.CONE -> {
                        val cone = Path().apply {
                            moveTo(cx, h * 0.12f)
                            lineTo(w * 0.84f, h * 0.78f)
                            lineTo(w * 0.16f, h * 0.78f)
                            close()
                        }
                        drawPath(
                            cone,
                            Brush.horizontalGradient(
                                listOf(Color(0xFFE3ECF5), Color(0xFF93A6BC), Color(0xFF394656))
                            )
                        )
                        drawOval(Color(0xFF4C5A6B), Offset(w * 0.16f, h * 0.70f), Size(w * 0.68f, h * 0.15f))
                        drawPath(cone, Color(0xFF242D38), style = Stroke(0.9.dp.toPx()))
                    }

                    ObjectType.CYLINDER -> {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFDFE9F4), Color(0xFF9FB0C4), Color(0xFF3D4B5D)),
                                startX = w * 0.22f,
                                endX = w * 0.78f
                            ),
                            topLeft = Offset(w * 0.22f, h * 0.26f),
                            size = Size(w * 0.56f, h * 0.50f)
                        )
                        drawOval(Color(0xFF475567), Offset(w * 0.22f, h * 0.68f), Size(w * 0.56f, h * 0.15f))
                        drawOval(Color(0xFFEDF4FB), Offset(w * 0.22f, h * 0.19f), Size(w * 0.56f, h * 0.15f))
                        drawOval(Color(0xFF28323F), Offset(w * 0.22f, h * 0.19f), Size(w * 0.56f, h * 0.15f), style = Stroke(0.9.dp.toPx()))
                    }

                    ObjectType.PYRAMID -> {
                        val leftFace = Path().apply {
                            moveTo(cx, h * 0.14f); lineTo(w * 0.14f, h * 0.74f); lineTo(cx, h * 0.84f); close()
                        }
                        val rightFace = Path().apply {
                            moveTo(cx, h * 0.14f); lineTo(cx, h * 0.84f); lineTo(w * 0.86f, h * 0.74f); close()
                        }
                        drawPath(leftFace, Brush.verticalGradient(listOf(Color(0xFFF3D59B), Color(0xFFC08E43))))
                        drawPath(rightFace, Brush.verticalGradient(listOf(Color(0xFF9F6F2B), Color(0xFF563B14))))
                        drawPath(leftFace, Color(0xFF2E2110), style = Stroke(0.9.dp.toPx()))
                        drawPath(rightFace, Color(0xFF2E2110), style = Stroke(0.9.dp.toPx()))
                    }

                    ObjectType.LATTICE -> {
                        // Symmetrical Dual-Sided Crystal Lattice (mirrored top + bottom peaks)
                        val upper = Path().apply {
                            moveTo(w * 0.10f, cy)
                            lineTo(w * 0.36f, h * 0.24f)
                            lineTo(cx, h * 0.34f)
                            lineTo(w * 0.68f, h * 0.14f)
                            lineTo(w * 0.90f, cy)
                            close()
                        }
                        val lower = Path().apply {
                            moveTo(w * 0.10f, cy)
                            lineTo(w * 0.36f, h * 0.80f)
                            lineTo(cx, h * 0.70f)
                            lineTo(w * 0.68f, h * 0.88f)
                            lineTo(w * 0.90f, cy)
                            close()
                        }
                        drawPath(upper, Brush.verticalGradient(listOf(Color(0xFFEAF4FF), Color(0xFF8AA4BE))))
                        drawPath(lower, Brush.verticalGradient(listOf(Color(0xFF5D728A), Color(0xFF283444))))
                        drawLine(Color(0xFFFFFFFF), Offset(w * 0.10f, cy), Offset(w * 0.90f, cy), 1.2.dp.toPx())
                        drawPath(upper, Color(0xFF1F2B38), style = Stroke(0.9.dp.toPx()))
                        drawPath(lower, Color(0xFF1F2B38), style = Stroke(0.9.dp.toPx()))
                    }

                    ObjectType.METABALL -> {
                        // Fused Liquid-Chrome Twin Metaball Blobs
                        val r1 = w * 0.27f
                        val r2 = w * 0.22f
                        val c1 = Offset(w * 0.38f, h * 0.56f)
                        val c2 = Offset(w * 0.66f, h * 0.38f)
                        // Connecting organic neck
                        drawLine(
                            brush = Brush.linearGradient(listOf(Color(0xFFCFDCEB), Color(0xFF4F647B))),
                            start = c1,
                            end = c2,
                            strokeWidth = w * 0.26f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White, Color(0xFFBFD4EC), Color(0xFF465C75), Color(0xFF1A2430)),
                                center = Offset(c1.x - r1 * 0.3f, c1.y - r1 * 0.3f),
                                radius = r1 * 1.45f
                            ),
                            radius = r1,
                            center = c1
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White, Color(0xFFA7E8FF), Color(0xFF3E6F8E), Color(0xFF162738)),
                                center = Offset(c2.x - r2 * 0.3f, c2.y - r2 * 0.3f),
                                radius = r2 * 1.45f
                            ),
                            radius = r2,
                            center = c2
                        )
                    }

                    ObjectType.TREE -> {
                        // Sculpted Bryce 5 Evergreen Tree
                        drawRect(
                            color = Color(0xFF5D3E2B),
                            topLeft = Offset(cx - w * 0.08f, h * 0.62f),
                            size = Size(w * 0.16f, h * 0.24f)
                        )
                        val tier1 = Path().apply {
                            moveTo(cx, h * 0.34f); lineTo(w * 0.84f, h * 0.68f); lineTo(w * 0.16f, h * 0.68f); close()
                        }
                        val tier2 = Path().apply {
                            moveTo(cx, h * 0.12f); lineTo(w * 0.74f, h * 0.48f); lineTo(w * 0.26f, h * 0.48f); close()
                        }
                        drawPath(tier1, Brush.verticalGradient(listOf(Color(0xFF3F8A56), Color(0xFF1F4B2E))))
                        drawPath(tier2, Brush.verticalGradient(listOf(Color(0xFF64B578), Color(0xFF285F39))))
                        drawPath(tier1, Color(0xFF163220), style = Stroke(0.8.dp.toPx()))
                        drawPath(tier2, Color(0xFF163220), style = Stroke(0.8.dp.toPx()))
                    }

                    ObjectType.MESH -> {
                        // Faceted Wireframe + Shaded Wavefront .OBJ Polyhedral Crystal
                        val gem = Path().apply {
                            moveTo(cx, h * 0.12f)
                            lineTo(w * 0.84f, h * 0.38f)
                            lineTo(w * 0.72f, h * 0.78f)
                            lineTo(cx, h * 0.88f)
                            lineTo(w * 0.28f, h * 0.78f)
                            lineTo(w * 0.16f, h * 0.38f)
                            close()
                        }
                        drawPath(
                            gem,
                            Brush.linearGradient(
                                listOf(Color(0xFFE0F7FF), Color(0xFF6FA0C4), Color(0xFF273D54)),
                                start = Offset(w * 0.2f, h * 0.1f),
                                end = Offset(w * 0.85f, h * 0.88f)
                            )
                        )
                        // Facet wireframe lines
                        val edgeCol = Color(0xFF1A2838)
                        drawPath(gem, edgeCol, style = Stroke(1.dp.toPx()))
                        drawLine(edgeCol, Offset(cx, h * 0.12f), Offset(cx, h * 0.88f), 0.9.dp.toPx())
                        drawLine(edgeCol, Offset(w * 0.16f, h * 0.38f), Offset(w * 0.84f, h * 0.38f), 0.9.dp.toPx())
                        drawLine(edgeCol, Offset(w * 0.28f, h * 0.78f), Offset(cx, h * 0.38f), 0.9.dp.toPx())
                        drawLine(edgeCol, Offset(w * 0.72f, h * 0.78f), Offset(cx, h * 0.38f), 0.9.dp.toPx())
                    }

                    ObjectType.LIGHT -> {
                        // Classic Bryce radial starburst light orb
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFFFFD86B), Color(0x00FFAA22)),
                                center = Offset(cx, cy),
                                radius = w * 0.45f
                            ),
                            radius = w * 0.45f,
                            center = Offset(cx, cy)
                        )
                        val rayColor = Color(0xFFFFB830)
                        drawLine(rayColor, Offset(cx, h * 0.08f), Offset(cx, h * 0.92f), 1.4.dp.toPx())
                        drawLine(rayColor, Offset(w * 0.08f, cy), Offset(w * 0.92f, cy), 1.4.dp.toPx())
                        drawLine(rayColor, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), 1.1.dp.toPx())
                        drawLine(rayColor, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), 1.1.dp.toPx())
                        drawCircle(Color(0xFFFFF8D6), w * 0.14f, Offset(cx, cy))
                    }
                }
            }
        }
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = BryceEngravedInk,
            maxLines = 1
        )
    }
}
