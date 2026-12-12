package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ScenePresets
import com.example.engine.SkySettings
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.GunmetalVoid

private val zenithSwatches = listOf(0xFF0D2847, 0xFF1557B0, 0xFF040814, 0xFF3E1813, 0xFF1A0B3B, 0xFF2A3D66, 0xFF0C4A6E, 0xFF1E1B4B)
private val horizonSwatches = listOf(0xFFF2994A, 0xFF9ED8FF, 0xFF152A4A, 0xFFD97242, 0xFF28C7E5, 0xFFF4C0A5, 0xFFFDE68A, 0xFFE879F9)

@Composable
fun SkyLabModal(
    sky: SkySettings,
    onUpdateSky: ((SkySettings) -> SkySettings) -> Unit,
    onApplyPreset: (SkySettings) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.72f))
            .padding(12.dp)
            .testTag("sky_lab_modal")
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
                        Icon(Icons.Filled.WbSunny, contentDescription = null, tint = BryceAmber)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "SKY & FOG LAB",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                "${sky.name} · Sun & Atmosphere Controller",
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_sky_lab")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Sky Lab", tint = BryceEngravedInk)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Live Sky Dome Preview Window + Sun/Moon Trackball
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BryceTrackball(
                        label = "SUN / MOON",
                        accentColor = BryceAmber,
                        indicatorYawDeg = sky.sunAzimuthDeg,
                        indicatorPitchDeg = sky.sunElevationDeg,
                        size = 86.dp,
                        testTag = "sun_trackball"
                    ) { dx, dy ->
                        onUpdateSky {
                            it.copy(
                                name = "Custom Sky",
                                sunAzimuthDeg = (it.sunAzimuthDeg + dx * 0.8f) % 360f,
                                sunElevationDeg = (it.sunElevationDeg - dy * 0.6f).coerceIn(-8f, 86f)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecessedWell(
                            cornerRadius = 4.dp,
                            accentBorder = BryceBevelShadow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(Color(sky.zenithColor), Color(sky.horizonColor))
                                    )
                                )
                                val sunX = size.width * (0.5f + sky.sunAzimuthDeg / 180f).coerceIn(0.12f, 0.88f)
                                val sunY = size.height * (0.85f - sky.sunElevationDeg / 95f).coerceIn(0.15f, 0.85f)
                                val sunCol = if (sky.starsEnabled) Color(0xFFD6EEFF) else Color(0xFFFFF0B8)
                                drawCircle(sunCol.copy(alpha = 0.35f), 16.dp.toPx(), Offset(sunX, sunY))
                                drawCircle(sunCol, 6.dp.toPx(), Offset(sunX, sunY))
                            }
                        }

                        Text(
                            text = "AZIMUTH: ${"%.0f°".format(sky.sunAzimuthDeg)}   ELEV: ${"%.0f°".format(sky.sunElevationDeg)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BryceEngravedInk
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.NightsStay, contentDescription = null, tint = BryceEngravedInk)
                                Spacer(Modifier.width(5.dp))
                                Text("Starfield & Moon", style = MaterialTheme.typography.labelMedium, color = BryceEngravedInk)
                            }
                            Switch(
                                checked = sky.starsEnabled,
                                onCheckedChange = { enabled -> onUpdateSky { it.copy(starsEnabled = enabled, name = "Custom Sky") } },
                                colors = SwitchDefaults.colors(checkedThumbColor = BryceCyan, checkedTrackColor = BryceCyan.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("toggle_starfield")
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("ATMOSPHERE PRESETS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BryceEngravedInk)
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ScenePresets.skyPresets.forEach { preset ->
                        BryceToolPill(
                            label = preset.name,
                            accent = BryceAmber,
                            selected = sky.name == preset.name,
                            testTag = "skylab_preset_${preset.name.lowercase().replace(" ", "_")}",
                            onClick = { onApplyPreset(preset) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                ColorSwatchRow(
                    label = "Zenith Sky Color",
                    selectedArgb = sky.zenithColor,
                    swatches = zenithSwatches,
                    onSelect = { c -> onUpdateSky { it.copy(zenithColor = c, name = "Custom Sky") } }
                )
                Spacer(Modifier.height(8.dp))
                ColorSwatchRow(
                    label = "Horizon & Fog Tint",
                    selectedArgb = sky.horizonColor,
                    swatches = horizonSwatches,
                    onSelect = { c -> onUpdateSky { it.copy(horizonColor = c, fogColor = c, name = "Custom Sky") } }
                )

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Haze Density", sky.hazeDensity, 0f..0.95f, "%.2f", BryceAmber, { v -> onUpdateSky { it.copy(hazeDensity = v, name = "Custom Sky") } }, Modifier.weight(1f))
                    StudioSlider("Distance Fog", sky.fogDensity, 0f..0.08f, "%.3f", BryceCyan, { v -> onUpdateSky { it.copy(fogDensity = v, name = "Custom Sky") } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider("Cloud Cover", sky.cloudCover, 0f..0.95f, "%.2f", BryceChromeLight, { v -> onUpdateSky { it.copy(cloudCover = v, name = "Custom Sky") } }, Modifier.weight(1f))
                    StudioSlider("Cloud Height", sky.cloudAltitude, 0.45f..2.3f, "%.2f", BryceCyan, { v -> onUpdateSky { it.copy(cloudAltitude = v, name = "Custom Sky") } }, Modifier.weight(1f))
                }
                StudioSlider("Sun / Moon Halo", sky.sunGlow, 0.2f..2.2f, "%.2f", BryceEmerald, { v -> onUpdateSky { it.copy(sunGlow = v, name = "Custom Sky") } })

                BryceLabCheckFooter(
                    hintText = "Drag Sun/Moon sphere to shift shadows & reflections",
                    confirmTag = "accept_sky_lab",
                    onConfirm = onDismiss
                )
            }
        }
    }
}
