package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SkarduLightColorScheme = lightColorScheme(
    primary = SkarduCrimson,
    onPrimary = SkarduWhite,
    primaryContainer = SkarduCrimsonContainer,
    onPrimaryContainer = SkarduCrimsonDark,
    secondary = SkarduNavy,
    onSecondary = SkarduWhite,
    secondaryContainer = SkarduNavyContainer,
    onSecondaryContainer = SkarduNavyDark,
    tertiary = SkarduGold,
    onTertiary = SkarduText,
    tertiaryContainer = SkarduGoldContainer,
    onTertiaryContainer = SkarduText,
    background = SkarduBackground,
    onBackground = SkarduText,
    surface = SkarduWhite,
    onSurface = SkarduText,
    surfaceVariant = SkarduSurfaceVariant,
    onSurfaceVariant = SkarduTextSecondary,
    outline = SkarduOutline,
    error = SkarduCrimsonDark,
    onError = SkarduWhite
)

val SkarduShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkarduFoodTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkarduLightColorScheme,
        typography = Typography,
        shapes = SkarduShapes,
        content = content
    )
}
