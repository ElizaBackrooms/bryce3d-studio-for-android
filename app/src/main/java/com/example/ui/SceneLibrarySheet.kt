package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CloudSceneEntry
import com.example.engine.BooleanRole
import com.example.engine.BryceScene
import com.example.engine.SceneObject
import com.example.engine.ScenePresets
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceChromeMid
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceRecessInner
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite
import com.example.viewmodel.UiState

@Composable
fun CloudSceneLibraryModal(
    currentSceneName: String,
    hasCloudId: Boolean,
    isSaving: Boolean,
    isOfflineMode: Boolean,
    userEmail: String?,
    scenesState: UiState<List<CloudSceneEntry>>,
    onSceneNameChange: (String) -> Unit,
    onSaveCurrent: (asNewCopy: Boolean) -> Unit,
    onLoadScene: (CloudSceneEntry) -> Unit,
    onRenameScene: (String, String) -> Unit,
    onDeleteScene: (String) -> Unit,
    onLoadTemplate: (BryceScene) -> Unit,
    onNewScene: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchToSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var renameTarget by remember { mutableStateOf<CloudSceneEntry?>(null) }
    var renameText by remember { mutableStateOf("") }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.72f))
            .padding(12.dp)
            .testTag("scene_library_modal")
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
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = BryceAmber)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isOfflineMode) "LOCAL SCENE LIBRARY" else "CLOUD SCENE LIBRARY",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                text = if (isOfflineMode) "Offline Mode · Stored on device" else (userEmail ?: "Signed in with Google"),
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    Row {
                        if (isOfflineMode) {
                            IconButton(onClick = onSwitchToSignIn, modifier = Modifier.testTag("switch_to_sign_in_button")) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = "Sign in with Google for Cloud Sync", tint = BryceCyan)
                            }
                        } else {
                            IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = BryceCrimson)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_scene_library")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Scene Library", tint = BryceEngravedInk)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = currentSceneName,
                    onValueChange = onSceneNameChange,
                    label = { Text("Active Scene Name", color = BryceEngravedSubtle) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BryceCyan,
                        unfocusedBorderColor = BryceBevelShadow,
                        focusedTextColor = BryceEngravedInk,
                        unfocusedTextColor = BryceEngravedInk,
                        focusedContainerColor = BryceChromeLight,
                        unfocusedContainerColor = BryceChromeLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scene_name_input")
                )

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill(
                        label = "New Scene",
                        icon = Icons.AutoMirrored.Filled.NoteAdd,
                        accent = BryceCyan,
                        testTag = "library_new_scene_button",
                        onClick = onNewScene,
                        modifier = Modifier.weight(1f)
                    )
                    val primaryLabel = when {
                        isOfflineMode && hasCloudId -> "Update"
                        isOfflineMode -> "Save Local"
                        hasCloudId -> "Update"
                        else -> "Save Cloud"
                    }
                    BryceToolPill(
                        label = primaryLabel,
                        icon = if (isOfflineMode) Icons.Filled.Save else Icons.Filled.CloudUpload,
                        accent = BryceEmerald,
                        selected = true,
                        testTag = "library_save_button",
                        onClick = { if (!isSaving) onSaveCurrent(false) },
                        modifier = Modifier.weight(1f)
                    )
                    if (hasCloudId) {
                        BryceToolPill(
                            label = "Save Copy",
                            icon = Icons.Filled.ContentCopy,
                            accent = BryceAmber,
                            testTag = "library_save_copy_button",
                            onClick = { if (!isSaving) onSaveCurrent(true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("CLASSIC BRYCE TEMPLATES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BryceEngravedInk)
                Spacer(Modifier.height(5.dp))
                val templates = remember {
                    listOf(
                        "Sunset Lake" to ScenePresets.createSunsetAlpineLake(),
                        "Checker Chrome" to ScenePresets.createClassicCheckerChrome(),
                        "Boolean CSG" to ScenePresets.createBooleanTempleMonolith(),
                        "Mars Crater" to ScenePresets.createMartianCraterVista()
                    )
                }
                val oasisTemplate = remember { ScenePresets.createMetaballTreeOasis() }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    templates.take(2).forEach { (title, tmpl) ->
                        BryceToolPill(
                            label = title,
                            icon = Icons.Filled.Landscape,
                            accent = BryceCyan,
                            testTag = "template_${title.lowercase().replace(" ", "_")}",
                            onClick = { onLoadTemplate(tmpl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    templates.drop(2).forEach { (title, tmpl) ->
                        BryceToolPill(
                            label = title,
                            icon = Icons.Filled.Landscape,
                            accent = BryceAmber,
                            testTag = "template_${title.lowercase().replace(" ", "_")}",
                            onClick = { onLoadTemplate(tmpl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                BryceToolPill(
                    label = "Metaball, Tree, Lattice & .OBJ Oasis (Animated)",
                    icon = Icons.Filled.Landscape,
                    accent = BryceEmerald,
                    selected = false,
                    testTag = "template_metaball_tree_oasis",
                    onClick = { onLoadTemplate(oasisTemplate) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isOfflineMode) "SAVED LOCAL SCENES" else "SAVED CLOUD SCENES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(5.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    when (scenesState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BryceCyan)
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = scenesState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BryceCrimson
                                )
                            }
                        }
                        is UiState.Success -> {
                            if (scenesState.data.isEmpty()) {
                                RecessedWell(modifier = Modifier.fillMaxSize()) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (isOfflineMode) {
                                                "No local scenes saved yet. Tap \"Save Local\" to store your 3D world on this device."
                                            } else {
                                                "No cloud scenes saved yet. Tap \"Save Cloud\" to store your current 3D world."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TitaniumWhite.copy(alpha = 0.8f),
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(scenesState.data, key = { it.id }) { entry ->
                                        CloudSceneCard(
                                            entry = entry,
                                            onLoad = { onLoadScene(entry) },
                                            onRename = {
                                                renameTarget = entry
                                                renameText = entry.name
                                            },
                                            onDelete = { onDeleteScene(entry.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                BryceLabCheckFooter(
                    hintText = if (isOfflineMode) "Local on-device library" else "Synced with Google Cloud",
                    confirmTag = "accept_scene_library",
                    onConfirm = onDismiss
                )
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = BryceChromeMid,
            title = { Text("Rename Scene", color = BryceEngravedInk) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(80) },
                    singleLine = true,
                    label = { Text("Scene Name", color = BryceEngravedSubtle) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BryceCyan,
                        unfocusedBorderColor = BryceBevelShadow,
                        focusedTextColor = BryceEngravedInk,
                        unfocusedTextColor = BryceEngravedInk,
                        focusedContainerColor = BryceChromeLight,
                        unfocusedContainerColor = BryceChromeLight
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameScene(target.id, renameText)
                        renameTarget = null
                    }
                ) { Text("Save", color = BryceEngravedInk, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = BryceEngravedSubtle) }
            }
        )
    }
}

@Composable
private fun CloudSceneCard(
    entry: CloudSceneEntry,
    onLoad: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BryceRecessInner)
            .border(1.dp, BryceBevelShadow, shape)
            .clickable(onClick = onLoad)
            .padding(6.dp)
            .testTag("cloud_scene_card_${entry.id}")
    ) {
        RecessedWell(cornerRadius = 3.dp, modifier = Modifier.size(width = 68.dp, height = 50.dp)) {
            if (entry.thumbnail != null) {
                Image(
                    bitmap = entry.thumbnail.asImageBitmap(),
                    contentDescription = "Preview of ${entry.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Landscape, contentDescription = null, tint = TitaniumWhite)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.labelLarge,
                color = TitaniumWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.objectCount} objects · ${entry.scene.sky.name}",
                style = MaterialTheme.typography.labelSmall,
                color = TitaniumWhite.copy(alpha = 0.7f)
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Filled.Edit, contentDescription = "Rename ${entry.name}", tint = BryceCyan)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete ${entry.name}", tint = BryceCrimson)
        }
    }
}

@Composable
fun SceneObjectsModal(
    objects: List<SceneObject>,
    selectedObjectId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.72f))
            .padding(14.dp)
            .testTag("objects_sheet_modal")
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Layers, contentDescription = null, tint = BryceEngravedInk)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "SCENE OBJECTS (${objects.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BryceEngravedInk
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Objects List", tint = BryceEngravedInk)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    items(objects, key = { it.id }) { obj ->
                        val selected = obj.id == selectedObjectId
                        val shape = RoundedCornerShape(4.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (selected) BryceRecessInner else BryceChromeLight)
                                .border(
                                    1.2.dp,
                                    if (selected) BryceCrimson else BryceBevelShadow,
                                    shape
                                )
                                .clickable {
                                    onSelect(obj.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = obj.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TitaniumWhite else BryceEngravedInk
                                )
                                Text(
                                    text = "${obj.type.label} · ${obj.material.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TitaniumWhite.copy(alpha = 0.75f) else BryceEngravedSubtle
                                )
                            }
                            if (obj.booleanRole != BooleanRole.NEUTRAL) {
                                Text(
                                    text = "CSG ${obj.booleanRole.badge} G${obj.booleanGroupId}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BryceAmber
                                )
                            }
                        }
                    }
                }
                BryceLabCheckFooter(
                    hintText = "Tap any object to select in wireframe",
                    confirmTag = "accept_objects_modal",
                    onConfirm = onDismiss
                )
            }
        }
    }
}
