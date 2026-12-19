package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SkyBlasterColorScheme = lightColorScheme(
    primary = CoralBlaze,
    onPrimary = Color.White,
    primaryContainer = SunGoldLight,
    onPrimaryContainer = DeepIndigo,
    secondary = SkyCyan,
    onSecondary = DeepIndigo,
    secondaryContainer = Color(0xFFD6FAFD),
    onSecondaryContainer = DeepIndigo,
    tertiary = SunGold,
    onTertiary = DeepIndigo,
    background = DeepIndigo,
    onBackground = WarmCream,
    surface = WarmCream,
    onSurface = DeepIndigo,
    surfaceVariant = Color(0xFFEFF5FA),
    onSurfaceVariant = DeepIndigoLight,
    error = CrimsonHp,
    onError = Color.White,
    outline = InkOutline,
)

private val SkyBlasterShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun SkyBlasterTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SkyBlasterColorScheme,
        typography = SkyBlasterTypography,
        shapes = SkyBlasterShapes,
        content = content,
    )
}
