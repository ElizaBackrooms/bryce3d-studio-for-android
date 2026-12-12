package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BooleanRole
import com.example.engine.ObjectType
import com.example.engine.SceneObject
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceViolet
import com.example.ui.theme.GunmetalVoid

private val lightColorSwatches = listOf(
    0xFFFFFFFF, 0xFFFFE5A0, 0xFFFF9E6D, 0xFF9EEBFF,
    0xFF7BE8B0, 0xFFD0A8FF, 0xFFFF6B8A, 0xFF70A1FF
)

/**
 * Classic Bryce 3D "[A] Object Attributes" Dialog!
 * Full 3-axis Origin (X/Y/Z), Size (X/Y/Z), Rotate (Pitch/Yaw/Roll),
 * Boolean CSG Role & Group, Radial Light Intensity/Color, and Land/Randomize/Reset tools.
 */
@Composable
fun AttributesLabModal(
    obj: SceneObject,
    uniformScaleLock: Boolean,
    onRename: (String) -> Unit,
    onSetPosition: (x: Float?, y: Float?, z: Float?) -> Unit,
    onSetScale: (x: Float?, y: Float?, z: Float?) -> Unit,
    onSetRotation: (pitch: Float?, yaw: Float?, roll: Float?) -> Unit,
    onToggleScaleLock: () -> Unit,
    onSetBoolean: (BooleanRole, Int?) -> Unit,
    onSetMetaball: (groupId: Int?, influence: Float?, negative: Boolean?) -> Unit,
    onSetLightIntensity: (Float) -> Unit,
    onSetLightColor: (Long) -> Unit,
    onLandObject: () -> Unit,
    onRandomize: () -> Unit,
    onResetTransform: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.72f))
            .padding(14.dp)
            .testTag("attributes_lab_modal")
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = BryceEngravedInk)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "OBJECT ATTRIBUTES [A]",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                "${obj.type.label} · General & Linking Matrix",
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_attributes_lab")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Object Attributes", tint = BryceEngravedInk)
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = obj.name,
                    onValueChange = onRename,
                    label = { Text("Object Name", color = BryceEngravedSubtle) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = BryceEngravedInk,
                        unfocusedTextColor = BryceEngravedInk,
                        focusedBorderColor = BryceCyan,
                        unfocusedBorderColor = BryceBevelShadow,
                        focusedContainerColor = BryceChromeLight,
                        unfocusedContainerColor = BryceChromeLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attributes_name_input")
                )

                Spacer(Modifier.height(10.dp))

                // Classic Bryce Quick Transform Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    if (!obj.type.isInfinitePlane()) {
                        BryceToolPill("Land ↓", Icons.Filled.ArrowDownward, BryceEmerald, testTag = "attr_land_btn", onClick = onLandObject)
                        BryceToolPill("Randomize", Icons.Filled.Casino, BryceAmber, testTag = "attr_random_btn", onClick = onRandomize)
                    }
                    BryceToolPill("Reset", Icons.Filled.RestartAlt, BryceCyan, testTag = "attr_reset_btn", onClick = onResetTransform)
                    BryceToolPill("Duplicate", Icons.Filled.ContentCopy, BryceCyan, testTag = "attr_dup_btn", onClick = onDuplicate)
                    BryceToolPill("Delete", Icons.Filled.Delete, BryceCrimson, testTag = "attr_del_btn", onClick = onDelete)
                }

                Spacer(Modifier.height(10.dp))

                // Boolean CSG Section
                if (obj.type.supportsBoolean()) {
                    Text(
                        "BOOLEAN CSG ATTRIBUTES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BryceEngravedInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        BooleanRole.entries.forEach { role ->
                            val c = when (role) {
                                BooleanRole.NEUTRAL -> BryceEngravedSubtle
                                BooleanRole.POSITIVE -> BryceEmerald
                                BooleanRole.NEGATIVE -> BryceCrimson
                                BooleanRole.INTERSECT -> BryceViolet
                            }
                            BryceToolPill(
                                label = "${role.label} (${role.badge})",
                                accent = c,
                                selected = obj.booleanRole == role,
                                testTag = "attr_csg_${role.name.lowercase()}",
                                onClick = { onSetBoolean(role, null) }
                            )
                        }
                        if (obj.booleanRole != BooleanRole.NEUTRAL) {
                            BryceToolPill(
                                label = "Group ${obj.booleanGroupId}",
                                accent = BryceAmber,
                                selected = true,
                                testTag = "attr_csg_group",
                                onClick = { onSetBoolean(obj.booleanRole, (obj.booleanGroupId % 4) + 1) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Metaball Organic Field Blending Section
                if (obj.type == ObjectType.METABALL) {
                    Text(
                        "METABALL ORGANIC BLEND FIELD",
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
                        for (g in 1..4) {
                            BryceToolPill(
                                label = "Group M$g",
                                accent = BryceCyan,
                                selected = obj.metaballGroupId == g,
                                testTag = "attr_metaball_group_$g",
                                onClick = { onSetMetaball(g, null, null) }
                            )
                        }
                        val isNeg = obj.booleanRole == BooleanRole.NEGATIVE
                        BryceToolPill(
                            label = if (isNeg) "Negative Cavity (-)" else "Positive Fuse (+)",
                            accent = if (isNeg) BryceCrimson else BryceEmerald,
                            selected = isNeg,
                            testTag = "attr_metaball_sign",
                            onClick = { onSetMetaball(null, null, !isNeg) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    StudioSlider(
                        label = "Field Influence Radius",
                        value = obj.metaballInfluence,
                        valueRange = 0.55f..2.2f,
                        valueFormat = "%.2f",
                        accent = BryceCyan,
                        onValueChange = { onSetMetaball(null, it, null) }
                    )
                    Spacer(Modifier.height(10.dp))
                }

                // Imported Wavefront .OBJ Mesh Readout
                if (obj.type == ObjectType.MESH && obj.meshData != null) {
                    Text(
                        "WAVEFRONT .OBJ GEOMETRY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BryceEngravedInk
                    )
                    Text(
                        "${obj.meshData.sourceName} · ${obj.meshData.vertexCount} vertices · ${obj.meshData.triangleCount} raytraced triangles (BVH)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BryceEngravedSubtle
                    )
                    Spacer(Modifier.height(10.dp))
                }

                // Radial Light Properties
                if (obj.type == ObjectType.LIGHT) {
                    Text(
                        "RADIAL LIGHT LAB",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BryceEngravedInk
                    )
                    Spacer(Modifier.height(4.dp))
                    StudioSlider(
                        label = "Light Intensity",
                        value = obj.lightIntensity,
                        valueRange = 0.2f..4.5f,
                        accent = BryceAmber,
                        onValueChange = onSetLightIntensity
                    )
                    Spacer(Modifier.height(6.dp))
                    ColorSwatchRow(
                        label = "Light Emission Tint",
                        selectedArgb = obj.material.diffuseColor,
                        swatches = lightColorSwatches,
                        onSelect = onSetLightColor
                    )
                    Spacer(Modifier.height(10.dp))
                }

                // Origin / Position Matrix
                Text(
                    "ORIGIN (POSITION X / Y / Z)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(4.dp))
                if (!obj.type.isInfinitePlane()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioSlider("X", obj.position.x, -12f..12f, "%.2f", BryceCrimson, { onSetPosition(it, null, null) }, Modifier.weight(1f))
                        StudioSlider("Y", obj.position.y, -3f..10f, "%.2f", BryceEmerald, { onSetPosition(null, it, null) }, Modifier.weight(1f))
                        StudioSlider("Z", obj.position.z, -14f..10f, "%.2f", BryceCyan, { onSetPosition(null, null, it) }, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "SIZE (SCALE X / Y / Z)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BryceEngravedInk
                        )
                        BryceToolPill(
                            label = if (uniformScaleLock) "Locked" else "Free XYZ",
                            icon = if (uniformScaleLock) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            accent = BryceAmber,
                            selected = uniformScaleLock,
                            testTag = "attr_scale_lock",
                            onClick = onToggleScaleLock
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioSlider("X", obj.scale.x, 0.2f..14f, "%.2f", BryceCrimson, { onSetScale(it, null, null) }, Modifier.weight(1f))
                        StudioSlider("Y", obj.scale.y, 0.2f..10f, "%.2f", BryceEmerald, { onSetScale(null, it, null) }, Modifier.weight(1f))
                        StudioSlider("Z", obj.scale.z, 0.2f..14f, "%.2f", BryceCyan, { onSetScale(null, null, it) }, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        "ROTATE (PITCH X / YAW Y / ROLL Z)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BryceEngravedInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioSlider("Pitch", obj.rotation.x, -180f..180f, "%.0f°", BryceCrimson, { onSetRotation(it, null, null) }, Modifier.weight(1f))
                        StudioSlider("Yaw", obj.rotation.y, -180f..180f, "%.0f°", BryceEmerald, { onSetRotation(null, it, null) }, Modifier.weight(1f))
                        StudioSlider("Roll", obj.rotation.z, -180f..180f, "%.0f°", BryceCyan, { onSetRotation(null, null, it) }, Modifier.weight(1f))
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

                BryceLabCheckFooter(
                    hintText = "Bryce Object Attributes Matrix",
                    confirmTag = "accept_attributes_lab",
                    onConfirm = onDismiss
                )
            }
        }
    }
}
