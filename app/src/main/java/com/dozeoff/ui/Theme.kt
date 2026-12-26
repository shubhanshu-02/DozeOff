package com.dozeoff.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.dozeoff.R

// Black, white and grey. The one warm colour is kept for things that need attention.
val Black = Color(0xFF000000)
val White = Color(0xFFF4F4F5)
val Grey = Color(0xFF85858C)
val Line = Color(0xFF222226)
val Amber = Color(0xFFE9B872)

@OptIn(ExperimentalTextApi::class)
private val manrope = FontFamily(
    listOf(200, 300, 400, 500, 600).map {
        Font(R.font.manrope, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    }
)

private val colors = darkColorScheme(
    primary = White,
    onPrimary = Black,
    background = Black,
    onBackground = White,
    surface = Black,
    onSurface = White,
    onSurfaceVariant = Grey,
    surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = Color(0xFF0E0E10),
    surfaceContainerHigh = Color(0xFF141417),
    surfaceContainerHighest = Color(0xFF1A1A1E),
    outline = Color(0xFF3A3A40),
    outlineVariant = Line,
)

private fun typography() = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = manrope),
        headlineMedium = headlineMedium.copy(fontFamily = manrope, fontWeight = FontWeight.Light),
        headlineSmall = headlineSmall.copy(fontFamily = manrope),
        titleLarge = titleLarge.copy(fontFamily = manrope),
        titleMedium = titleMedium.copy(fontFamily = manrope),
        titleSmall = titleSmall.copy(fontFamily = manrope),
        bodyLarge = bodyLarge.copy(fontFamily = manrope),
        bodyMedium = bodyMedium.copy(fontFamily = manrope),
        bodySmall = bodySmall.copy(fontFamily = manrope),
        labelLarge = labelLarge.copy(fontFamily = manrope),
        labelMedium = labelMedium.copy(fontFamily = manrope),
        labelSmall = labelSmall.copy(fontFamily = manrope),
    )
}

@Composable
fun DozeTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = typography(), content = content)

@Composable
fun Backdrop(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Black).drawBehind {
            fun light(color: Color, centre: Offset, radius: Float) = drawCircle(
                Brush.radialGradient(listOf(color, Color.Transparent), centre, radius), radius, centre
            )
            light(Color(0x2E7C93E8), Offset(size.width * 0.85f, size.height * 0.1f), size.width * 0.95f)
            light(Color(0x1A8E7BD6), Offset(size.width * 0.05f, size.height * 0.78f), size.width * 0.9f)
        }
    ) {
        CompositionLocalProvider(LocalContentColor provides White, content = content)
    }
}
