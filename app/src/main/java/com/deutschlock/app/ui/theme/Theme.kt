package com.deutschlock.app.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop

val LocalLiquidGlass = staticCompositionLocalOf { false }
val LocalLiquidGlassAmoled = staticCompositionLocalOf { false }
val LocalLiquidGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
val LocalLiquidGlassFrost = staticCompositionLocalOf { BlockedGlassDefaults.FROST }
val LocalLiquidGlassDistortion = staticCompositionLocalOf { BlockedGlassDefaults.DISTORTION }

private object BlockedGlassDefaults {
    const val FROST = 12
    const val DISTORTION = 68
}

private val LiquidGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val DeutschLockLightColorScheme = lightColorScheme(
    primary = Color(0xFFC23A2A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAD0C9),
    onPrimaryContainer = Color(0xFF42150F),
    secondary = Color(0xFF5E5B55),
    secondaryContainer = Color(0xFFEAD0C9),
    onSecondaryContainer = Color(0xFF321611),
    onSecondary = Color.White,
    background = Color(0xFFF3EEE3),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFBF8F1),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFEEE7D8),
    onSurfaceVariant = Color(0xFF5E5B55),
    outline = Color(0xFFB7B7B7),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val DeutschLockDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8876),
    onPrimary = Color(0xFF4A1008),
    primaryContainer = Color(0xFF70291F),
    onPrimaryContainer = Color(0xFFFFDAD3),
    secondary = Color(0xFFC9BDB2),
    onSecondary = Color(0xFF332D27),
    background = Color(0xFF1C1A17),
    onBackground = Color(0xFFF3EEE3),
    surface = Color(0xFF25221E),
    onSurface = Color(0xFFF3EEE3),
    surfaceVariant = Color(0xFF37332E),
    onSurfaceVariant = Color(0xFFCEC6BB),
    outline = Color(0xFF81796F),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF690005),
)

@Composable
fun DeutschLockTheme(
    dark: Boolean = true,
    liquidGlass: Boolean = false,
    amoled: Boolean = false,
    glassFrost: Int = BlockedGlassDefaults.FROST,
    glassDistortion: Int = BlockedGlassDefaults.DISTORTION,
    content: @Composable () -> Unit,
) {
    // Liquid Glass defaults to its light appearance; AMOLED switches only its canvas and roles to dark.
    val effectiveDark = if (liquidGlass) amoled else dark
    val status = if (effectiveDark) {
        StatusColors(Color(0xFF8AC793), Color(0xFFFFC66E), Color(0xFFFFB4A9))
    } else {
        StatusColors(Color(0xFF426B4C), Color(0xFF8A5413), Color(0xFFB3261E))
    }
    val baseScheme = if (effectiveDark) DeutschLockDarkColorScheme else DeutschLockLightColorScheme
    val colorScheme = if (liquidGlass) {
        if (effectiveDark) {
            baseScheme.copy(
                primary = Color(0xFFA9C9FF),
                onPrimary = Color(0xFF10233D),
                primaryContainer = Color(0xFF293B53),
                onPrimaryContainer = Color(0xFFD7E6FF),
                secondary = Color(0xFFB9C9E0),
                onSecondary = Color(0xFF202A38),
                secondaryContainer = Color(0xFF303B4B),
                onSecondaryContainer = Color(0xFFE0E7F1),
                background = Color.Black,
                onBackground = Color(0xFFF5F5F7),
                surface = Color(0xFF1C1C1E).copy(alpha = 0.82f),
                onSurface = Color(0xFFF5F5F7),
                surfaceVariant = Color(0xFF2C2C2E).copy(alpha = 0.76f),
                onSurfaceVariant = Color(0xFFD0D3D8),
                outline = Color(0xFF48484A),
                outlineVariant = Color(0xFF38383A),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
            )
        } else {
            baseScheme.copy(
                primary = Color(0xFF007AFF),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDCEBFF),
                onPrimaryContainer = Color(0xFF001D36),
                secondary = Color(0xFF5E5E62),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE5E5EA),
                onSecondaryContainer = Color(0xFF1C1C1E),
                background = Color(0xFFF2F2F7),
                onBackground = Color(0xFF1C1C1E),
                surface = Color.White.copy(alpha = 0.78f),
                onSurface = Color(0xFF1C1C1E),
                surfaceVariant = Color.White.copy(alpha = 0.70f),
                onSurfaceVariant = Color(0xFF4B4B50),
                outline = Color(0xFFD1D1D6),
                outlineVariant = Color(0xFFE5E5EA),
                error = Color(0xFFBA1A1A),
                onError = Color.White,
            )
        }
    } else baseScheme
    val typography = if (liquidGlass) {
        val system = FontFamily.SansSerif
        DeutschLockTypography.copy(
            displayLarge = DeutschLockTypography.displayLarge.copy(fontFamily = system, fontWeight = FontWeight.Bold),
            displayMedium = DeutschLockTypography.displayMedium.copy(fontFamily = system, fontWeight = FontWeight.Bold),
            displaySmall = DeutschLockTypography.displaySmall.copy(fontFamily = system, fontWeight = FontWeight.Bold),
            headlineLarge = DeutschLockTypography.headlineLarge.copy(fontFamily = system, fontWeight = FontWeight.Bold),
            headlineMedium = DeutschLockTypography.headlineMedium.copy(fontFamily = system, fontWeight = FontWeight.SemiBold),
            headlineSmall = DeutschLockTypography.headlineSmall.copy(fontFamily = system, fontWeight = FontWeight.SemiBold),
            titleLarge = DeutschLockTypography.titleLarge.copy(fontFamily = system, fontWeight = FontWeight.SemiBold),
            titleMedium = DeutschLockTypography.titleMedium.copy(fontFamily = system),
            titleSmall = DeutschLockTypography.titleSmall.copy(fontFamily = system),
            bodyLarge = DeutschLockTypography.bodyLarge.copy(fontFamily = system),
            bodyMedium = DeutschLockTypography.bodyMedium.copy(fontFamily = system),
            bodySmall = DeutschLockTypography.bodySmall.copy(fontFamily = system),
            labelLarge = DeutschLockTypography.labelLarge.copy(fontFamily = system, fontWeight = FontWeight.Medium),
            labelMedium = DeutschLockTypography.labelMedium.copy(fontFamily = system, fontWeight = FontWeight.Medium),
            labelSmall = DeutschLockTypography.labelSmall.copy(fontFamily = system),
        )
    } else DeutschLockTypography
    val shapes = if (liquidGlass) LiquidGlassShapes else MaterialTheme.shapes
    CompositionLocalProvider(
        LocalStatusColors provides status,
        LocalLiquidGlass provides liquidGlass,
        LocalLiquidGlassAmoled provides (liquidGlass && amoled),
        LocalLiquidGlassFrost provides glassFrost.coerceIn(0, 100),
        LocalLiquidGlassDistortion provides glassDistortion.coerceIn(0, 100),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
        ) {
            if (liquidGlass) {
                CompositionLocalProvider(
                    LocalIndication provides LiquidGlassPressIndication(colorScheme.primary),
                    content = content,
                )
            } else {
                content()
            }
        }
    }
}
