package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BryceClassicColorScheme = lightColorScheme(
    primary = BryceCyan,
    onPrimary = TitaniumWhite,
    primaryContainer = BryceChromeLight,
    onPrimaryContainer = BryceEngravedInk,
    secondary = BryceAmber,
    onSecondary = GunmetalVoid,
    secondaryContainer = BryceChromeMid,
    onSecondaryContainer = BryceEngravedInk,
    tertiary = BryceEmerald,
    onTertiary = TitaniumWhite,
    background = BryceChromeBase,
    onBackground = BryceEngravedInk,
    surface = BryceChromeMid,
    onSurface = BryceEngravedInk,
    surfaceVariant = BryceChromeLight,
    onSurfaceVariant = BryceEngravedSubtle,
    outline = BryceBevelShadow,
    outlineVariant = BryceChromeDark,
    error = BryceCrimson,
    onError = TitaniumWhite
)

private val BryceShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun BryceStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BryceClassicColorScheme,
        typography = BryceTypography,
        shapes = BryceShapes,
        content = content
    )
}
