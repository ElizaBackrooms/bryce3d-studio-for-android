package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ViewInAr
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BryceAmber
import com.example.ui.theme.BryceBevelShadow
import com.example.ui.theme.BryceChromeLight
import com.example.ui.theme.BryceCrimson
import com.example.ui.theme.BryceCyan
import com.example.ui.theme.BryceEmerald
import com.example.ui.theme.BryceEngravedInk
import com.example.ui.theme.BryceEngravedSubtle
import com.example.ui.theme.BryceRecessInner
import com.example.ui.theme.GunmetalVoid
import com.example.ui.theme.TitaniumWhite

enum class HelpTab(val label: String) {
    TEXTURES("Textures"),
    YOUTUBE("YouTube"),
    GUIDE("Quick Guide")
}

private data class ExternalResourceItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val domain: String,
    val url: String,
    val icon: ImageVector,
    val accent: Color
)

private val textureWebsiteResources = listOf(
    ExternalResourceItem(
        id = "polyhaven_textures",
        title = "Poly Haven · Free CC0 Textures",
        subtitle = "High-res seamless stone, metal, wood, nature & terrain textures (100% free public domain).",
        domain = "polyhaven.com/textures",
        url = "https://polyhaven.com/textures",
        icon = Icons.Filled.Palette,
        accent = BryceCyan
    ),
    ExternalResourceItem(
        id = "ambientcg_materials",
        title = "ambientCG · 2,000+ PBR Materials",
        subtitle = "Huge library of bricks, marble, fabric, ice, lava, rust, and architectural surfaces.",
        domain = "ambientcg.com",
        url = "https://ambientcg.com/",
        icon = Icons.Filled.Public,
        accent = BryceEmerald
    ),
    ExternalResourceItem(
        id = "3dtextures_me",
        title = "3DTextures.me · Seamless Library",
        subtitle = "Free tileable procedural & photographed material packs for 3D scene inspiration.",
        domain = "3dtextures.me",
        url = "https://3dtextures.me/",
        icon = Icons.Filled.Palette,
        accent = BryceAmber
    ),
    ExternalResourceItem(
        id = "polyhaven_obj_models",
        title = "Poly Haven · Free .OBJ 3D Models",
        subtitle = "Download free Wavefront .OBJ meshes and import them directly via Create → .OBJ Mesh.",
        domain = "polyhaven.com/models",
        url = "https://polyhaven.com/models",
        icon = Icons.Filled.ViewInAr,
        accent = BryceCyan
    )
)

private val youtubeTutorialResources = listOf(
    ExternalResourceItem(
        id = "yt_beginner",
        title = "Bryce 3D Beginner Tutorials",
        subtitle = "Step-by-step walkthroughs covering primitives, camera trackball, lighting, and your first render.",
        domain = "youtube.com · Search",
        url = "https://www.youtube.com/results?search_query=Bryce+3D+tutorial+for+beginners",
        icon = Icons.Filled.PlayCircleFilled,
        accent = BryceCrimson
    ),
    ExternalResourceItem(
        id = "yt_terrain_sky",
        title = "Terrain Editor & Sky Lab Guides",
        subtitle = "Sculpt dramatic alpine peaks, craters, golden sunsets, clouds, and atmospheric fog.",
        domain = "youtube.com · Search",
        url = "https://www.youtube.com/results?search_query=Bryce+3D+terrain+editor+sky+lab+tutorial",
        icon = Icons.Filled.PlayCircleFilled,
        accent = BryceAmber
    ),
    ExternalResourceItem(
        id = "yt_material_lab",
        title = "Material Lab & Deep Texture Editor",
        subtitle = "Master reflective chrome, refractive glass, procedural marble, bump height, and shaders.",
        domain = "youtube.com · Search",
        url = "https://www.youtube.com/results?search_query=Bryce+3D+material+lab+deep+texture+tutorial",
        icon = Icons.Filled.PlayCircleFilled,
        accent = BryceCyan
    ),
    ExternalResourceItem(
        id = "yt_csg_animation",
        title = "Boolean CSG, Metaballs & Animation",
        subtitle = "Carve architecture with Positive/Negative Booleans, fuse Metaballs, and animate keyframes.",
        domain = "youtube.com · Search",
        url = "https://www.youtube.com/results?search_query=Bryce+3D+boolean+CSG+animation+tutorial",
        icon = Icons.Filled.PlayCircleFilled,
        accent = BryceEmerald
    )
)

private data class StudioGuideItem(
    val badge: String,
    val title: String,
    val detail: String,
    val accent: Color
)

private val studioGuideItems = listOf(
    StudioGuideItem(
        badge = "CAM",
        title = "Trackball, Orbit & 5 Memory Dots",
        detail = "Drag the wireframe viewport or chrome Trackball to orbit; pinch to dolly. Tap an empty Memory Dot (1–5) to bookmark a camera angle, tap again to recall, or long-press to clear.",
        accent = BryceCyan
    ),
    StudioGuideItem(
        badge = "A/M/E",
        title = "Floating Object Badges",
        detail = "Select any object to reveal [A] Object Attributes, [M] Material Lab (36 preloaded textures & 18 shaders), [E] Terrain/Lattice/Tree Editor, [↓] Land on Ground, [D] Duplicate, and [×] Delete.",
        accent = BryceEmerald
    ),
    StudioGuideItem(
        badge = "CSG",
        title = "Boolean Carve & Organic Metaballs",
        detail = "Assign Positive (+), Negative (-), or Intersect (∩) to primitives sharing a Group (G1–G4) to carve arches and windows. Place Metaballs in the same Group (M1–M4) to fuse organically.",
        accent = BryceAmber
    ),
    StudioGuideItem(
        badge = "KEY",
        title = "Keyframe Timeline & Progressive Raytracer",
        detail = "Expand the bottom TIMELINE bar to record (+Key) camera, sun, and object transforms across time. Tap the giant Render Orb to raytrace in 4 progressive passes, then export or share PNGs.",
        accent = BryceCyan
    )
)

/**
 * Classic Bryce 3D Help, Free Textures & YouTube Tutorials Sculpted Dialog.
 */
@Composable
fun HelpResourcesModal(
    initialTab: HelpTab = HelpTab.TEXTURES,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(GunmetalVoid.copy(alpha = 0.74f))
            .padding(12.dp)
            .testTag("help_resources_modal")
    ) {
        MetallicPanel(
            cornerRadius = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = BryceEngravedInk
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "HELP · TEXTURES & TUTORIALS [?]",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BryceEngravedInk
                            )
                            Text(
                                text = "Free Texture Sites · YouTube Guides · Studio Manual",
                                style = MaterialTheme.typography.labelSmall,
                                color = BryceEngravedSubtle
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_help_modal")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Help Dialog", tint = BryceEngravedInk)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 3-Tab Sculpted Strip: Textures | YouTube | Quick Guide
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HelpTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            HelpTab.TEXTURES -> Icons.Filled.Palette
                            HelpTab.YOUTUBE -> Icons.Filled.PlayCircleFilled
                            HelpTab.GUIDE -> Icons.AutoMirrored.Filled.MenuBook
                        }
                        val accent = when (tab) {
                            HelpTab.TEXTURES -> BryceCyan
                            HelpTab.YOUTUBE -> BryceCrimson
                            HelpTab.GUIDE -> BryceEmerald
                        }
                        BryceToolPill(
                            label = tab.label,
                            icon = icon,
                            accent = accent,
                            selected = selectedTab == tab,
                            testTag = "help_tab_${tab.name.lowercase()}",
                            onClick = { selectedTab = tab },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                when (selectedTab) {
                    HelpTab.TEXTURES -> {
                        Text(
                            text = "GET MORE FREE TEXTURES & 3D ASSETS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BryceEngravedInk
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Browse free CC0 texture galleries for Material Lab reference colors & patterns, or grab free .OBJ meshes to import into your scenes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BryceEngravedSubtle
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            textureWebsiteResources.forEach { item ->
                                ExternalLinkCard(
                                    item = item,
                                    onClick = { openExternalUrl(context, item.url, onMessage) }
                                )
                            }
                        }
                    }

                    HelpTab.YOUTUBE -> {
                        Text(
                            text = "BRYCE 3D YOUTUBE VIDEO TUTORIALS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BryceEngravedInk
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Open curated YouTube video walkthroughs covering classic Bryce terrain sculpting, lighting, procedural textures, and CSG modeling.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BryceEngravedSubtle
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            youtubeTutorialResources.forEach { item ->
                                ExternalLinkCard(
                                    item = item,
                                    onClick = { openExternalUrl(context, item.url, onMessage) }
                                )
                            }
                        }
                    }

                    HelpTab.GUIDE -> {
                        Text(
                            text = "BRYCE 3D STUDIO QUICK REFERENCE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BryceEngravedInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            studioGuideItems.forEach { item ->
                                GuideReferenceCard(item = item)
                            }
                        }
                    }
                }

                BryceLabCheckFooter(
                    hintText = "External links open safely in your device browser or YouTube app",
                    confirmTag = "accept_help_modal",
                    onConfirm = onDismiss
                )
            }
        }
    }
}

@Composable
private fun ExternalLinkCard(
    item: ExternalResourceItem,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BryceRecessInner)
            .border(1.2.dp, BryceBevelShadow, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag("help_link_${item.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(item.accent.copy(alpha = 0.16f))
                .border(1.dp, item.accent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = item.accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TitaniumWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TitaniumWhite.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.domain,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                color = item.accent
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = "Open ${item.title}",
            tint = BryceChromeLight,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun GuideReferenceCard(item: StudioGuideItem) {
    val shape = RoundedCornerShape(5.dp)
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BryceRecessInner)
            .border(1.dp, BryceBevelShadow, shape)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(42.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(item.accent.copy(alpha = 0.18f))
                .border(1.dp, item.accent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = item.badge,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                color = item.accent
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TitaniumWhite
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TitaniumWhite.copy(alpha = 0.80f)
            )
        }
    }
}

fun openExternalUrl(
    context: Context,
    url: String,
    onError: (String) -> Unit
) {
    val parsed = runCatching { Uri.parse(url) }.getOrNull()
    if (parsed == null || (parsed.scheme != "https" && parsed.scheme != "http")) {
        onError("Invalid link URL")
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        onError("No browser app found to open $url")
    }
}
