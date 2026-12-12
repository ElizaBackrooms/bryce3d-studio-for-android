package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BooleanRole
import com.example.engine.ObjectType
import com.example.engine.ScenePresets
import com.example.engine.SkySettings
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelHighlight
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeDark
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceRecessWell
import com.example.ui.theme.BryceViolet
import com.example.ui.theme.TitaniumWhite
import com.example.viewmodel.ActiveLab
import com.example.viewmodel.StudioPalette
import com.example.viewmodel.StudioUiState

/**
 * Iconic Old-School Bryce 3D Top Sculpted Shelf (Create · Edit · Sky & Fog).
 */
@Composable
fun PaletteDeck(
    state: StudioUiState,
    isOfflineMode: Boolean,
    onSelectPalette: (StudioPalette) -> Unit,
    onAddObject: (ObjectType) -> Unit,
    onOpenLab: (ActiveLab) -> Unit,
    onSaveCloud: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onLandObject: () -> Unit,
    onRandomizeObject: () -> Unit,
    onSetPosition: (x: Float?, y: Float?, z: Float?) -> Unit,
    onSetScale: (x: Float?, y: Float?, z: Float?) -> Unit,
    onSetRotation: (pitch: Float?, yaw: Float?, roll: Float?) -> Unit,
    onToggleScaleLock: () -> Unit,
    onSetBoolean: (BooleanRole, Int?) -> Unit,
    onSetMetaball: (groupId: Int?, influence: Float?, negative: Boolean?) -> Unit,
    onApplySkyPreset: (SkySettings) -> Unit,
    onUpdateSky: ((SkySettings) -> SkySettings) -> Unit,
    modifier: Modifier = Modifier
) {
    MetallicPanel(
        cornerRadius = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            // Classic Engraved Top Menu / Title Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenLab(ActiveLab.NEW_SCENE) }
                        .testTag("scene_title_file_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "BRYCE 3D",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            ),
                            color = BryceEngravedInk
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isOfflineMode) "LOCAL" else "CLOUD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isOfflineMode) BryceAmber else BryceCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .drawBehind { drawRect(BryceRecessWell) }
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = state.scene.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = BryceEngravedSubtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onOpenLab(ActiveLab.NEW_SCENE) },
                    modifier = Modifier.size(32.dp).testTag("new_scene_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                        contentDescription = "New Scene & File Menu",
                        tint = BryceCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onUndo,
                    enabled = state.canUndo,
                    modifier = Modifier.size(32.dp).testTag("undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (state.canUndo) BryceEngravedInk else BryceChromeDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = state.canRedo,
                    modifier = Modifier.size(32.dp).testTag("redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (state.canRedo) BryceEngravedInk else BryceChromeDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onOpenLab(ActiveLab.OBJECTS_SHEET) },
                    modifier = Modifier.size(32.dp).testTag("objects_list_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = "Scene Objects Hierarchy",
                        tint = BryceEngravedInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onOpenLab(ActiveLab.SCENE_LIBRARY) },
                    modifier = Modifier.size(32.dp).testTag("scene_library_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = if (isOfflineMode) "Local Scene Library" else "Cloud Scene Library",
                        tint = BryceAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onOpenLab(ActiveLab.HELP) },
                    modifier = Modifier.size(30.dp).testTag("help_resources_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Help, Free Textures & YouTube Tutorials",
                        tint = BryceCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onSaveCloud,
                    enabled = !state.isSavingCloud,
                    modifier = Modifier.size(30.dp).testTag("save_cloud_button")
                ) {
                    if (state.isSavingCloud) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = BryceCyan
                        )
                    } else {
                        Icon(
                            imageVector = if (!isOfflineMode && state.scene.cloudId != null) Icons.Filled.CloudDone else Icons.Filled.Save,
                            contentDescription = if (isOfflineMode) "Save Scene Locally" else "Save Scene to Cloud",
                            tint = BryceEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Iconic 3-Tab Sculpted Arch: Create | Edit | Sky & Fog
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BrycePaletteTab(
                    label = "CREATE",
                    selected = state.activePalette == StudioPalette.CREATE,
                    accent = BryceCyan,
                    testTag = "tab_create",
                    onClick = { onSelectPalette(StudioPalette.CREATE) },
                    modifier = Modifier.weight(1f)
                )
                BrycePaletteTab(
                    label = "EDIT",
                    selected = state.activePalette == StudioPalette.EDIT,
                    accent = BryceEmerald,
                    testTag = "tab_edit",
                    onClick = { onSelectPalette(StudioPalette.EDIT) },
                    modifier = Modifier.weight(1f)
                )
                BrycePaletteTab(
                    label = "SKY & FOG",
                    selected = state.activePalette == StudioPalette.SKY_FOG,
                    accent = BryceAmber,
                    testTag = "tab_sky_fog",
                    onClick = { onSelectPalette(StudioPalette.SKY_FOG) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Engraved Shelf Groove Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .height(2.dp)
                    .drawBehind {
                        drawLine(BryceBevelShadow, Offset(0f, 0f), Offset(size.width, 0f), 1.5f)
                        drawLine(BryceBevelHighlight, Offset(0f, 1.5f), Offset(size.width, 1.5f), 1.5f)
                    }
            )

            // Contextual Classic Bryce Shelf Tray
            when (state.activePalette) {
                StudioPalette.CREATE -> CreateSculptureTray(
                    onAddObject = onAddObject,
                    onOpenMeshImport = { onOpenLab(ActiveLab.MESH_IMPORT) }
                )
                StudioPalette.EDIT -> EditSculptureTray(
                    state = state,
                    onOpenLab = onOpenLab,
                    onLandObject = onLandObject,
                    onRandomizeObject = onRandomizeObject,
                    onSetPosition = onSetPosition,
                    onSetScale = onSetScale,
                    onSetRotation = onSetRotation,
                    onToggleScaleLock = onToggleScaleLock,
                    onSetBoolean = onSetBoolean,
                    onSetMetaball = onSetMetaball
                )
                StudioPalette.SKY_FOG -> SkySculptureTray(
                    state = state,
                    onOpenSkyLab = { onOpenLab(ActiveLab.SKY_LAB) },
                    onApplySkyPreset = onApplySkyPreset,
                    onUpdateSky = onUpdateSky
                )
            }
        }
    }
}

@Composable
private fun CreateSculptureTray(
    onAddObject: (ObjectType) -> Unit,
    onOpenMeshImport: () -> Unit
) {
    // Authentic Bryce 5 Create Shelf: Terrain, Lattice, Tree, Metaball, OBJ Mesh, Water, Ground, Primitives, Light
    val order = listOf(
        ObjectType.TERRAIN to "create_terrain",
        ObjectType.LATTICE to "create_lattice",
        ObjectType.TREE to "create_tree",
        ObjectType.METABALL to "create_metaball",
        ObjectType.MESH to "create_mesh_obj",
        ObjectType.WATER_PLANE to "create_water",
        ObjectType.GROUND_PLANE to "create_ground",
        ObjectType.SPHERE to "create_sphere",
        ObjectType.CUBE to "create_cube",
        ObjectType.TORUS to "create_torus",
        ObjectType.CONE to "create_cone",
        ObjectType.CYLINDER to "create_cylinder",
        ObjectType.PYRAMID to "create_pyramid",
        ObjectType.LIGHT to "create_light"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        order.forEach { (type, tag) ->
            BrycePrimitiveSculptureTile(
                type = type,
                testTag = tag,
                onClick = {
                    if (type == ObjectType.MESH) onOpenMeshImport() else onAddObject(type)
                }
            )
        }
    }
}

@Composable
private fun EditSculptureTray(
    state: StudioUiState,
    onOpenLab: (ActiveLab) -> Unit,
    onLandObject: () -> Unit,
    onRandomizeObject: () -> Unit,
    onSetPosition: (x: Float?, y: Float?, z: Float?) -> Unit,
    onSetScale: (x: Float?, y: Float?, z: Float?) -> Unit,
    onSetRotation: (pitch: Float?, yaw: Float?, roll: Float?) -> Unit,
    onToggleScaleLock: () -> Unit,
    onSetBoolean: (BooleanRole, Int?) -> Unit,
    onSetMetaball: (groupId: Int?, influence: Float?, negative: Boolean?) -> Unit
) {
    val obj = state.selectedObject
    if (obj == null) {
        Text(
            text = "Select an object in the wireframe viewport or Layers list to edit transforms, attributes, materials, or CSG Booleans.",
            style = MaterialTheme.typography.bodySmall,
            color = BryceEngravedSubtle,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Row 1: Classic Bryce Quick Tool Strip (A / M / E / ↓ / Rand / CSG / Scale Lock)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            BryceToolPill("Attr [A]", Icons.Filled.Tune, BryceCyan, testTag = "edit_open_attributes", onClick = { onOpenLab(ActiveLab.ATTRIBUTES) })
            BryceToolPill("Mat [M]", Icons.Filled.Palette, BryceCyan, testTag = "edit_open_material_lab", onClick = { onOpenLab(ActiveLab.MATERIAL_LAB) })
            if (obj.type.isHeightfield()) {
                BryceToolPill(
                    label = if (obj.type == ObjectType.LATTICE) "Lattice [E]" else "Terr [E]",
                    icon = Icons.Filled.Terrain,
                    accent = BryceEmerald,
                    testTag = "edit_open_terrain_lab",
                    onClick = { onOpenLab(ActiveLab.TERRAIN_LAB) }
                )
            }
            if (obj.type == ObjectType.TREE) {
                BryceToolPill(
                    label = "Tree [E]",
                    icon = Icons.Filled.Park,
                    accent = BryceEmerald,
                    testTag = "edit_open_tree_lab",
                    onClick = { onOpenLab(ActiveLab.TREE_LAB) }
                )
            }
            if (obj.type == ObjectType.METABALL) {
                BryceToolPill(
                    label = "M${obj.metaballGroupId}",
                    accent = BryceCyan,
                    selected = true,
                    testTag = "edit_metaball_group_cycle",
                    onClick = { onSetMetaball((obj.metaballGroupId % 4) + 1, null, null) }
                )
                val isNeg = obj.booleanRole == BooleanRole.NEGATIVE
                BryceToolPill(
                    label = if (isNeg) "Cavity -" else "Fuse +",
                    accent = if (isNeg) BryceCrimson else BryceEmerald,
                    selected = isNeg,
                    testTag = "edit_metaball_sign_toggle",
                    onClick = { onSetMetaball(null, null, !isNeg) }
                )
            }
            if (!obj.type.isInfinitePlane()) {
                BryceToolPill("Land ↓", Icons.Filled.ArrowDownward, BryceEmerald, testTag = "edit_land_object", onClick = onLandObject)
                BryceToolPill("Rand", Icons.Filled.Casino, BryceAmber, testTag = "edit_randomize_object", onClick = onRandomizeObject)
            }
            if (obj.type.supportsBoolean()) {
                BooleanRole.entries.forEach { role ->
                    val roleColor = when (role) {
                        BooleanRole.NEUTRAL -> BryceEngravedSubtle
                        BooleanRole.POSITIVE -> BryceEmerald
                        BooleanRole.NEGATIVE -> BryceCrimson
                        BooleanRole.INTERSECT -> BryceViolet
                    }
                    BryceToolPill(
                        label = role.badge,
                        accent = roleColor,
                        selected = obj.booleanRole == role,
                        testTag = "csg_role_${role.name.lowercase()}",
                        onClick = { onSetBoolean(role, null) }
                    )
                }
                if (obj.booleanRole != BooleanRole.NEUTRAL) {
                    BryceToolPill(
                        label = "G${obj.booleanGroupId}",
                        accent = BryceAmber,
                        selected = true,
                        testTag = "csg_group_cycle",
                        onClick = { onSetBoolean(obj.booleanRole, (obj.booleanGroupId % 4) + 1) }
                    )
                }
            }
            BryceToolPill(
                label = if (state.uniformScaleLock) "Lock" else "XYZ",
                icon = if (state.uniformScaleLock) Icons.Filled.Lock else Icons.Filled.LockOpen,
                accent = BryceAmber,
                selected = state.uniformScaleLock,
                testTag = "toggle_scale_lock",
                onClick = onToggleScaleLock
            )
        }

        // Row 2: Compact Bryce Rolling-Bead Transform Sliders
        if (!obj.type.isInfinitePlane()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StudioSlider("Pos X", obj.position.x, -10f..10f, "%.1f", BryceCrimson, { onSetPosition(it, null, null) }, Modifier.weight(1f))
                StudioSlider("Pos Y", obj.position.y, -2f..8f, "%.1f", BryceEmerald, { onSetPosition(null, it, null) }, Modifier.weight(1f))
                StudioSlider("Pos Z", obj.position.z, -12f..8f, "%.1f", BryceCyan, { onSetPosition(null, null, it) }, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StudioSlider(
                    label = if (state.uniformScaleLock) "Size" else "Scale X",
                    value = obj.scale.x,
                    valueRange = 0.25f..12f,
                    valueFormat = "%.1f",
                    accent = BryceCyan,
                    onValueChange = { onSetScale(it, null, null) },
                    modifier = Modifier.weight(1f)
                )
                StudioSlider("Height Y", obj.scale.y, 0.25f..8f, "%.1f", BryceEmerald, { onSetScale(null, it, null) }, Modifier.weight(1f))
                StudioSlider("Yaw", obj.rotation.y, -180f..180f, "%.0f°", BryceAmber, { onSetRotation(null, it, null) }, Modifier.weight(1f))
            }
        } else {
            StudioSlider(
                label = "Plane Elevation Y",
                value = obj.position.y,
                valueRange = -3f..4f,
                valueFormat = "%.2f",
                accent = BryceCyan,
                onValueChange = { onSetPosition(null, it, null) }
            )
        }
    }
}

@Composable
private fun SkySculptureTray(
    state: StudioUiState,
    onOpenSkyLab: () -> Unit,
    onApplySkyPreset: (SkySettings) -> Unit,
    onUpdateSky: ((SkySettings) -> SkySettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Classic Bryce Sky Dome Gradient Thumbnail Shelf!
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            BryceToolPill(
                label = "Sky Lab",
                icon = Icons.Filled.LightMode,
                accent = BryceAmber,
                selected = true,
                testTag = "open_sky_lab_button",
                onClick = onOpenSkyLab
            )
            ScenePresets.skyPresets.forEach { preset ->
                val isSelected = state.scene.sky.name == preset.name
                ClassicSkyThumbTile(
                    preset = preset,
                    selected = isSelected,
                    onClick = { onApplySkyPreset(preset) }
                )
            }
        }

        // Direct Classic Bryce Atmosphere Quick-Scrub Beads (Haze / Fog / Clouds)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StudioSlider(
                label = "Haze",
                value = state.scene.sky.hazeDensity,
                valueRange = 0f..0.95f,
                valueFormat = "%.2f",
                accent = BryceAmber,
                onValueChange = { v -> onUpdateSky { it.copy(hazeDensity = v, name = "Custom Sky") } },
                modifier = Modifier.weight(1f)
            )
            StudioSlider(
                label = "Fog",
                value = state.scene.sky.fogDensity,
                valueRange = 0f..0.07f,
                valueFormat = "%.3f",
                accent = BryceCyan,
                onValueChange = { v -> onUpdateSky { it.copy(fogDensity = v, name = "Custom Sky") } },
                modifier = Modifier.weight(1f)
            )
            StudioSlider(
                label = "Clouds",
                value = state.scene.sky.cloudCover,
                valueRange = 0f..0.95f,
                valueFormat = "%.2f",
                accent = BryceChromeLight,
                onValueChange = { v -> onUpdateSky { it.copy(cloudCover = v, name = "Custom Sky") } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ClassicSkyThumbTile(
    preset: SkySettings,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 42.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.2.dp,
                color = if (selected) BryceCrimson else BryceBevelShadow,
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("sky_preset_${preset.name.lowercase().replace(" ", "_")}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(preset.zenithColor), Color(preset.horizonColor))
                )
            )
            // Mini sun/moon disk inside sky preview
            val sunX = size.width * (0.5f + (preset.sunAzimuthDeg / 160f)).coerceIn(0.18f, 0.82f)
            val sunY = size.height * (0.72f - (preset.sunElevationDeg / 100f)).coerceIn(0.18f, 0.72f)
            val sunCol = if (preset.starsEnabled) Color(0xFFD6EAFF) else Color(0xFFFFF1B8)
            drawCircle(sunCol.copy(alpha = 0.4f), radius = 8.dp.toPx(), center = Offset(sunX, sunY))
            drawCircle(sunCol, radius = 3.2.dp.toPx(), center = Offset(sunX, sunY))
            // Subtle horizon shadow bar for legible label
            drawRect(
                color = Color(0x88101620),
                topLeft = Offset(0f, size.height * 0.58f),
                size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.42f)
            )
        }
        Text(
            text = preset.name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = TitaniumWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 3.dp, vertical = 2.dp)
        )
    }
}
