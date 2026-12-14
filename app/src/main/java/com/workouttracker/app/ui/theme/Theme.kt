package com.workouttracker.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Accent = Color(0xFF3DDC97)
val AccentDark = Color(0xFF0E7A52)
val Warm = Color(0xFFFFB547)
val Gold = Color(0xFFFFD166)

private val Dark = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF00281A),
    primaryContainer = Color(0xFF123D2C),
    onPrimaryContainer = Color(0xFFB7F5D9),
    secondary = Color(0xFF8FB8FF),
    onSecondary = Color(0xFF0A1F44),
    secondaryContainer = Color(0xFF1C2A40),
    onSecondaryContainer = Color(0xFFD5E3FF),
    tertiary = Warm,
    onTertiary = Color(0xFF3A2500),
    tertiaryContainer = Color(0xFF3D2E12),
    onTertiaryContainer = Color(0xFFFFDDA8),
    background = Color(0xFF0E1113),
    onBackground = Color(0xFFE6E9EA),
    surface = Color(0xFF0E1113),
    onSurface = Color(0xFFE6E9EA),
    surfaceVariant = Color(0xFF242A2E),
    onSurfaceVariant = Color(0xFFA6AFB4),
    surfaceContainerLowest = Color(0xFF0A0C0E),
    surfaceContainerLow = Color(0xFF14181B),
    surfaceContainer = Color(0xFF181D20),
    surfaceContainerHigh = Color(0xFF1F2528),
    surfaceContainerHighest = Color(0xFF283034),
    outline = Color(0xFF4A5357),
    outlineVariant = Color(0xFF2E3539),
    error = Color(0xFFFF6B6B),
)

private val Light = lightColorScheme(
    primary = AccentDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F4DE),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF3459A8),
    secondaryContainer = Color(0xFFDCE6FF),
    tertiary = Color(0xFFA0620A),
    tertiaryContainer = Color(0xFFFFE3BC),
    onTertiaryContainer = Color(0xFF2E1A00),
    background = Color(0xFFF6F8F7),
    surface = Color(0xFFF6F8F7),
    surfaceVariant = Color(0xFFE2E7E5),
    onSurfaceVariant = Color(0xFF586360),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F3F2),
    surfaceContainer = Color(0xFFEAEFED),
    surfaceContainerHigh = Color(0xFFE4EAE8),
    surfaceContainerHighest = Color(0xFFDDE4E1),
    outlineVariant = Color(0xFFD3DAD7),
)

private val AppTypography = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val NumberStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp)

@Composable
fun WorkoutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
