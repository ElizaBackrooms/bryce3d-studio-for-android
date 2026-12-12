package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BryceScene
import com.example.engine.ScenePresets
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

/**
 * Classic Bryce 3D "File · New Scene & Document Actions" Sculpted Dialog.
 * Lets users start a blank Ground/Ocean/Space scene, load a template, rename,
 * save/clone, import .OBJ, clear all objects, or export the current render.
 */
@Composable
fun NewSceneModal(
    currentSceneName: String,
    objectCount: Int,
    hasRenderedImage: Boolean,
    isOfflineMode: Boolean,
    onSceneNameChange: (String) -> Unit,
    onCreateBlankScene: (BryceScene) -> Unit,
    onLoadTemplate: (BryceScene) -> Unit,
    onSaveScene: () -> Unit,
    onSaveAsCopy: () -> Unit,
    onCloneAsUnsaved: () -> Unit,
    onOpenSceneLibrary: () -> Unit,
    onOpenObjImport: () -> Unit,
    onExportPng: () -> Unit,
    onClearObjects: () -> Unit,
    onOpenHelp: () -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val blankGround = remember { ScenePresets.createBlankGroundScene() }
    val blankWater = remember { ScenePresets.createBlankWaterScene() }
    val emptySpace = remember { ScenePresets.createEmptySpaceScene() }
    val templates = remember {
        listOf(
            "Sunset Lake" to ScenePresets.createSunsetAlpineLake(),
            "Checker Chrome" to ScenePresets.createClassicCheckerChrome(),
            "Boolean CSG" to ScenePresets.createBooleanTempleMonolith(),
            "Mars Crater" to ScenePresets.createMartianCraterVista()
        )
    }
    val oasisTemplate = remember { ScenePresets.createMetaballTreeOasis() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.74f))
            .padding(12.dp)
            .testTag("new_scene_modal")
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, tint = BryceEngravedInk)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "FILE · NEW SCENE",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                text = "$objectCount objects in current stage · Undoable",
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_new_scene_modal")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close File Dialog", tint = BryceEngravedInk)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Start a Fresh Blank Scene
                Text(
                    text = "CREATE NEW BLANK SCENE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BryceToolPill(
                        label = "Ground",
                        icon = Icons.Filled.GridOn,
                        accent = BryceCyan,
                        selected = false,
                        testTag = "new_blank_ground_button",
                        onClick = { onCreateBlankScene(blankGround) },
                        modifier = Modifier.weight(1f)
                    )
                    BryceToolPill(
                        label = "Ocean",
                        icon = Icons.Filled.Waves,
                        accent = BryceCyan,
                        selected = false,
                        testTag = "new_blank_water_button",
                        onClick = { onCreateBlankScene(blankWater) },
                        modifier = Modifier.weight(1f)
                    )
                    BryceToolPill(
                        label = "Space",
                        icon = Icons.Filled.NightsStay,
                        accent = BryceViolet,
                        selected = false,
                        testTag = "new_empty_space_button",
                        onClick = { onCreateBlankScene(emptySpace) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Current Scene Name & Document Actions
                Text(
                    text = "CURRENT DOCUMENT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(5.dp))
                OutlinedTextField(
                    value = currentSceneName,
                    onValueChange = onSceneNameChange,
                    label = { Text("Scene Title", color = BryceEngravedSubtle) },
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
                        .testTag("file_scene_name_input")
                )

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill(
                        label = if (isOfflineMode) "Save Local" else "Save Cloud",
                        icon = if (isOfflineMode) Icons.Filled.Save else Icons.Filled.CloudUpload,
                        accent = BryceEmerald,
                        selected = true,
                        testTag = "file_save_button",
                        onClick = {
                            onSaveScene()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BryceToolPill(
                        label = "Save Copy",
                        icon = Icons.Filled.ContentCopy,
                        accent = BryceCyan,
                        testTag = "file_save_copy_button",
                        onClick = {
                            onSaveAsCopy()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill(
                        label = "Open Library",
                        icon = Icons.Filled.FolderOpen,
                        accent = BryceAmber,
                        testTag = "file_open_library_button",
                        onClick = onOpenSceneLibrary,
                        modifier = Modifier.weight(1f)
                    )
                    BryceToolPill(
                        label = "Import .OBJ",
                        icon = Icons.Filled.FileOpen,
                        accent = BryceCyan,
                        testTag = "file_import_obj_button",
                        onClick = onOpenObjImport,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    BryceToolPill(
                        label = if (hasRenderedImage) "Export PNG" else "Render PNG",
                        icon = Icons.Filled.Download,
                        accent = BryceEmerald,
                        testTag = "file_export_png_button",
                        onClick = {
                            onDismiss()
                            onExportPng()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BryceToolPill(
                        label = "Clone Draft",
                        icon = Icons.AutoMirrored.Filled.NoteAdd,
                        accent = BryceAmber,
                        testTag = "file_clone_draft_button",
                        onClick = onCloneAsUnsaved,
                        modifier = Modifier.weight(1f)
                    )
                    BryceToolPill(
                        label = "Clear All",
                        icon = Icons.Filled.DeleteSweep,
                        accent = BryceCrimson,
                        testTag = "file_clear_objects_button",
                        onClick = onClearObjects,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Quick Starter Templates
                Text(
                    text = "START FROM CLASSIC TEMPLATE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BryceEngravedInk
                )
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    templates.take(2).forEach { (title, tmpl) ->
                        BryceToolPill(
                            label = title,
                            icon = Icons.Filled.Landscape,
                            accent = BryceCyan,
                            testTag = "new_template_${title.lowercase().replace(" ", "_")}",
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
                            testTag = "new_template_${title.lowercase().replace(" ", "_")}",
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
                    testTag = "new_template_oasis",
                    onClick = { onLoadTemplate(oasisTemplate) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                BryceToolPill(
                    label = "Help · Free Texture Websites & YouTube Tutorials",
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    accent = BryceCyan,
                    testTag = "file_open_help_button",
                    onClick = onOpenHelp,
                    modifier = Modifier.fillMaxWidth()
                )

                BryceLabCheckFooter(
                    hintText = "Starting a new scene keeps Undo history intact",
                    confirmTag = "new_scene_done_button",
                    onConfirm = onDismiss
                )
            }
        }
    }
}
