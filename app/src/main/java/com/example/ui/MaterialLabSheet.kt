package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.MaterialCategory
import com.example.engine.MaterialSpec
import com.example.engine.ScenePresets
import com.example.engine.TextureType
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeDark
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceRecessInner
import com.example.ui.theme.BryceRecessWell
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite

private val materialColorSwatches = listOf(
    0xFFE2ECF5, 0xFF38D9F5, 0xFF0A4D68, 0xFF2ECC71,
    0xFF4A5D4E, 0xFFE5B349, 0xFFD9643A, 0xFFE05263,
    0xFF8B5CF6, 0xFF1E293B
)

@Composable
fun MaterialLabModal(
    objectName: String,
    material: MaterialSpec,
    previewBitmap: Bitmap?,
    onUpdateMaterial: ((MaterialSpec) -> MaterialSpec) -> Unit,
    onApplyPreset: (MaterialSpec) -> Unit,
    onOpenMoreTextures: () -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var selectedCategory by remember { mutableStateOf(MaterialCategory.ALL) }
    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == MaterialCategory.ALL) {
            ScenePresets.categorizedMaterials
        } else {
            ScenePresets.categorizedMaterials.filter { it.category == selectedCategory }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.72f))
            .padding(12.dp)
            .testTag("material_lab_modal")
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
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = BryceEngravedInk)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "MATERIAL LAB [M]",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                "$objectName · ${material.name} (${ScenePresets.materialPresets.size} Presets)",
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_material_lab")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Material Lab", tint = BryceEngravedInk)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Top Row: Classic Bryce Live Material Preview Orb + Channel Bead Matrix
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RecessedWell(
                        cornerRadius = 5.dp,
                        accentBorder = BryceBevelShadow,
                        modifier = Modifier.size(106.dp)
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Live raytraced material preview orb",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("RAY", style = MaterialTheme.typography.labelSmall, color = TitaniumWhite)
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecessedWell(cornerRadius = 4.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp, horizontal = 6.dp)
                            ) {
                                ChannelBead("DIF", true, Color(material.diffuseColor))
                                ChannelBead("REF", material.reflectivity > 0.05f, BryceCyan)
                                ChannelBead("TRN", material.transparency > 0.05f, BryceEmerald)
                                ChannelBead("BMP", material.bumpStrength > 0.03f, BryceAmber)
                                ChannelBead("TEX", material.textureType != TextureType.SOLID, BryceCyan)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "TEXTURE LIBRARY (${filteredPresets.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BryceEngravedInk
                            )
                            BryceToolPill(
                                label = "More Online",
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                accent = BryceCyan,
                                testTag = "material_lab_more_textures_button",
                                onClick = onOpenMoreTextures
                            )
                        }

                        // Category Filter Tabs (Classic Bryce Material Preset Categories)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            MaterialCategory.entries.forEach { cat ->
                                BryceToolPill(
                                    label = cat.label,
                                    accent = BryceCyan,
                                    selected = selectedCategory == cat,
                                    testTag = "mat_cat_${cat.name.lowercase()}",
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Visual Bryce Material Orb Swatch Tray (2-row horizontal scroll gallery)
                RecessedWell(
                    cornerRadius = 5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    val rows = remember(filteredPresets) {
                        val half = (filteredPresets.size + 1) / 2
                        if (filteredPresets.size <= 6) {
                            listOf(filteredPresets)
                        } else {
                            listOf(filteredPresets.take(half), filteredPresets.drop(half))
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(6.dp)
                    ) {
                        rows.forEach { rowPresets ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowPresets.forEach { entry ->
                                    MaterialPresetOrbTile(
                                        preset = entry.spec,
                                        selected = material.name == entry.spec.name,
                                        onClick = { onApplyPreset(entry.spec) }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "DEEP TEXTURE COMPONENT (${TextureType.entries.size} SHADERS)",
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
                    TextureType.entries.forEach { tex ->
                        BryceToolPill(
                            label = tex.label,
                            accent = BryceAmber,
                            selected = material.textureType == tex,
                            testTag = "mat_tex_${tex.name.lowercase()}",
                            onClick = { onUpdateMaterial { it.copy(textureType = tex, name = "Custom ${tex.label}") } }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                ColorSwatchRow(
                    label = "Channel A · Diffuse Primary",
                    selectedArgb = material.diffuseColor,
                    swatches = materialColorSwatches,
                    onSelect = { c -> onUpdateMaterial { it.copy(diffuseColor = c, name = "Custom") } }
                )

                Spacer(Modifier.height(8.dp))
                ColorSwatchRow(
                    label = "Channel B · Texture Secondary",
                    selectedArgb = material.secondaryColor,
                    swatches = materialColorSwatches,
                    onSelect = { c -> onUpdateMaterial { it.copy(secondaryColor = c, name = "Custom") } }
                )

                Spacer(Modifier.height(10.dp))
                Text("OPTICS & SURFACE CHANNELS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BryceEngravedInk)
                Spacer(Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Reflectivity", material.reflectivity, 0f..0.95f, "%.2f", BryceCyan, { v -> onUpdateMaterial { it.copy(reflectivity = v, name = "Custom") } }, Modifier.weight(1f))
                    StudioSlider("Transparency", material.transparency, 0f..0.92f, "%.2f", BryceEmerald, { v -> onUpdateMaterial { it.copy(transparency = v, name = "Custom") } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Refraction (IOR)", material.ior, 1.05f..2.2f, "%.2f", BryceEmerald, { v -> onUpdateMaterial { it.copy(ior = v) } }, Modifier.weight(1f))
                    StudioSlider("Specularity", material.specular, 0f..1.0f, "%.2f", BryceAmber, { v -> onUpdateMaterial { it.copy(specular = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Spec Halo", material.shininess, 8f..200f, "%.0f", BryceAmber, { v -> onUpdateMaterial { it.copy(shininess = v) } }, Modifier.weight(1f))
                    StudioSlider("Ambience", material.ambient, 0.02f..0.6f, "%.2f", BryceChromeDark, { v -> onUpdateMaterial { it.copy(ambient = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Tex Scale", material.textureScale, 0.25f..6.0f, "%.2f", BryceCyan, { v -> onUpdateMaterial { it.copy(textureScale = v) } }, Modifier.weight(1f))
                    StudioSlider("Bump Height", material.bumpStrength, 0f..0.65f, "%.2f", BryceAmber, { v -> onUpdateMaterial { it.copy(bumpStrength = v) } }, Modifier.weight(1f))
                }

                BryceLabCheckFooter(
                    hintText = "Live Raytraced Optics & 36 Preloaded Bryce Textures",
                    confirmTag = "accept_material_lab",
                    onConfirm = onDismiss
                )
            }
        }
    }
}

/**
 * Classic Bryce Material Preset Thumbnail Card with procedural mini-orb rendering!
 */
@Composable
private fun MaterialPresetOrbTile(
    preset: MaterialSpec,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    val c1 = Color(preset.diffuseColor)
    val c2 = Color(preset.secondaryColor)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clip(shape)
            .background(if (selected) BryceChromeLight else BryceRecessInner)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) BryceCrimson else BryceBevelShadow,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .testTag("mat_preset_${preset.name.lowercase().replace(" ", "_")}")
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val r = size.minDimension * 0.46f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val specOffset = Offset(center.x - r * 0.34f, center.y - r * 0.34f)

            // Base procedural orb fill
            val baseColors = when (preset.textureType) {
                TextureType.CHECKER, TextureType.STRIPES, TextureType.CIRCUIT_GRID ->
                    listOf(c1, c2, c1, c2)
                TextureType.LAVA_CRUST ->
                    listOf(Color(0xFFFFD166), c1, c2)
                TextureType.ALPINE ->
                    listOf(c2, c2, c1, Color(0xFF222A25))
                TextureType.PLASMA_NEBULA ->
                    listOf(Color(0xFFE879F9), c1, c2)
                else ->
                    listOf(
                        if (preset.transparency > 0.3f || preset.reflectivity > 0.5f) Color.White else c1,
                        c1,
                        c2
                    )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = baseColors,
                    center = specOffset,
                    radius = r * 1.45f
                ),
                radius = r,
                center = center
            )

            // Pattern micro-glyph overlays so each texture family is immediately recognizable
            when (preset.textureType) {
                TextureType.CHECKER -> {
                    val q = r * 0.52f
                    drawRect(c2.copy(alpha = 0.72f), Offset(center.x - q, center.y - q), Size(q, q))
                    drawRect(c2.copy(alpha = 0.72f), Offset(center.x, center.y), Size(q, q))
                }
                TextureType.BRICK -> {
                    for (i in -1..1) {
                        val y = center.y + i * r * 0.45f
                        drawLine(c2.copy(alpha = 0.8f), Offset(center.x - r * 0.75f, y), Offset(center.x + r * 0.75f, y), 1.3f)
                    }
                    drawLine(c2.copy(alpha = 0.8f), Offset(center.x, center.y - r * 0.45f), Offset(center.x, center.y), 1.3f)
                    drawLine(c2.copy(alpha = 0.8f), Offset(center.x - r * 0.35f, center.y), Offset(center.x - r * 0.35f, center.y + r * 0.45f), 1.3f)
                }
                TextureType.CIRCUIT_GRID -> {
                    drawLine(c1, Offset(center.x - r * 0.75f, center.y), Offset(center.x + r * 0.75f, center.y), 1.4f)
                    drawLine(c1, Offset(center.x, center.y - r * 0.75f), Offset(center.x, center.y + r * 0.75f), 1.4f)
                }
                TextureType.HEX_TILES, TextureType.VORONOI_CELLS -> {
                    drawCircle(c2.copy(alpha = 0.7f), r * 0.45f, center, style = Stroke(1.3f))
                    drawCircle(c2.copy(alpha = 0.5f), r * 0.82f, center, style = Stroke(1.1f))
                }
                TextureType.WOOD, TextureType.SAND_DUNES -> {
                    drawCircle(c2.copy(alpha = 0.55f), r * 0.32f, center, style = Stroke(1.4f))
                    drawCircle(c2.copy(alpha = 0.45f), r * 0.64f, center, style = Stroke(1.4f))
                }
                TextureType.STRIPES -> {
                    drawLine(c2, Offset(center.x - r * 0.6f, center.y - r * 0.5f), Offset(center.x + r * 0.5f, center.y + r * 0.6f), 3.2f)
                    drawLine(c2, Offset(center.x - r * 0.2f, center.y - r * 0.75f), Offset(center.x + r * 0.75f, center.y + r * 0.2f), 2.8f)
                }
                else -> Unit
            }

            // Glass / Specular gloss dot
            if (preset.specular > 0.45f || preset.transparency > 0.2f) {
                drawCircle(
                    color = Color.White.copy(alpha = (0.35f + preset.specular * 0.55f).coerceIn(0f, 0.9f)),
                    radius = r * 0.22f,
                    center = Offset(center.x - r * 0.34f, center.y - r * 0.34f)
                )
            }
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = r,
                center = center,
                style = Stroke(1.dp.toPx())
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = preset.name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
            color = if (selected) BryceEngravedInk else TitaniumWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChannelBead(label: String, active: Boolean, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(
                    if (active) Brush.radialGradient(listOf(Color.White, color, BryceBevelShadow))
                    else Brush.radialGradient(listOf(BryceChromeDark, BryceRecessWell))
                )
                .border(0.8.dp, BryceBevelShadow, CircleShape)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = if (active) TitaniumWhite else BryceChromeDark
        )
    }
}
