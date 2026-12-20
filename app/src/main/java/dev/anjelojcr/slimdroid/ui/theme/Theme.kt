package dev.anjelojcr.slimdroid.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.tools.ThemePalette

object CategoryAccents {
    val Apps = Color(0xFF6366F1)        // Indigo
    val Apk = Color(0xFF14B8A6)         // Teal
    val Automation = Color(0xFFF59E0B)  // Amber
    val SystemUi = Color(0xFFA855F7)    // Purple
    val Performance = Color(0xFFEF4444) // Red/Coral
    val Device = Color(0xFF10B981)      // Emerald
    val Connectivity = Color(0xFF0EA5E9)// Sky Blue
    val QuickTweaks = Color(0xFFEC4899) // Pink/Rose
    val Battery = Color(0xFF22C55E)     // Green
}

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF00344C),
    primaryContainer = Color(0xFF0B4A6F),
    onPrimaryContainer = Color(0xFFCEEFFF),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF253244),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF003824),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF0B1118),
    onBackground = Color(0xFFEAF1F8),
    surface = Color(0xFF0B1118),
    onSurface = Color(0xFFEAF1F8),
    surfaceVariant = Color(0xFF192330),
    onSurfaceVariant = Color(0xFF9FB0C4),
    surfaceContainerLowest = Color(0xFF070B10),
    surfaceContainerLow = Color(0xFF111923),
    surfaceContainer = Color(0xFF16202C),
    surfaceContainerHigh = Color(0xFF1E2B3B),
    surfaceContainerHighest = Color(0xFF273649),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1919),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF5F7FB),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6ECF5),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFE),
    surfaceContainer = Color(0xFFF0F4FA),
    surfaceContainerHigh = Color(0xFFE6ECF5),
    surfaceContainerHighest = Color(0xFFDCE5F2),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private fun buildPaletteScheme(palette: ThemePalette, dark: Boolean): ColorScheme {
    val base = if (dark) DarkColors else LightColors
    return when (palette) {
        ThemePalette.DYNAMIC, ThemePalette.CYBER_BLUE -> base
        ThemePalette.EMERALD -> if (dark) {
            base.copy(
                primary = Color(0xFF34D399),
                onPrimary = Color(0xFF003824),
                primaryContainer = Color(0xFF065F46),
                onPrimaryContainer = Color(0xFFD1FAE5),
                secondary = Color(0xFF2DD4BF),
                secondaryContainer = Color(0xFF134E4A),
                tertiary = Color(0xFF38BDF8),
                tertiaryContainer = Color(0xFF0C4A6E)
            )
        } else {
            base.copy(
                primary = Color(0xFF059669),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD1FAE5),
                onPrimaryContainer = Color(0xFF064E3B),
                secondary = Color(0xFF0D9488),
                secondaryContainer = Color(0xFFCCFBF1),
                tertiary = Color(0xFF0284C7),
                tertiaryContainer = Color(0xFFE0F2FE)
            )
        }
        ThemePalette.AMETHYST -> if (dark) {
            base.copy(
                primary = Color(0xFFC084FC),
                onPrimary = Color(0xFF3B0764),
                primaryContainer = Color(0xFF581C87),
                onPrimaryContainer = Color(0xFFF3E8FF),
                secondary = Color(0xFF818CF8),
                secondaryContainer = Color(0xFF312E81),
                tertiary = Color(0xFFF472B6),
                tertiaryContainer = Color(0xFF831843)
            )
        } else {
            base.copy(
                primary = Color(0xFF7C3AED),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFEDE9FE),
                onPrimaryContainer = Color(0xFF4C1D95),
                secondary = Color(0xFF4F46E5),
                secondaryContainer = Color(0xFFE0E7FF),
                tertiary = Color(0xFFDB2777),
                tertiaryContainer = Color(0xFFFCE7F3)
            )
        }
        ThemePalette.CRIMSON -> if (dark) {
            base.copy(
                primary = Color(0xFFFB7185),
                onPrimary = Color(0xFF4C0519),
                primaryContainer = Color(0xFF881337),
                onPrimaryContainer = Color(0xFFFFE4E6),
                secondary = Color(0xFFFB923C),
                secondaryContainer = Color(0xFF7C2D12),
                tertiary = Color(0xFFFBBF24),
                tertiaryContainer = Color(0xFF78350F)
            )
        } else {
            base.copy(
                primary = Color(0xFFE11D48),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFFE4E6),
                onPrimaryContainer = Color(0xFF881337),
                secondary = Color(0xFFEA580C),
                secondaryContainer = Color(0xFFFFEDD5),
                tertiary = Color(0xFFD97706),
                tertiaryContainer = Color(0xFFFEF3C7)
            )
        }
        ThemePalette.AMBER -> if (dark) {
            base.copy(
                primary = Color(0xFFFBBF24),
                onPrimary = Color(0xFF451A03),
                primaryContainer = Color(0xFF78350F),
                onPrimaryContainer = Color(0xFFFEF3C7),
                secondary = Color(0xFFFB923C),
                secondaryContainer = Color(0xFF7C2D12),
                tertiary = Color(0xFF34D399),
                tertiaryContainer = Color(0xFF064E3B)
            )
        } else {
            base.copy(
                primary = Color(0xFFD97706),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEF3C7),
                onPrimaryContainer = Color(0xFF78350F),
                secondary = Color(0xFFEA580C),
                secondaryContainer = Color(0xFFFFEDD5),
                tertiary = Color(0xFF059669),
                tertiaryContainer = Color(0xFFD1FAE5)
            )
        }
        ThemePalette.ROSE -> if (dark) {
            base.copy(
                primary = Color(0xFFF472B6),
                onPrimary = Color(0xFF500724),
                primaryContainer = Color(0xFF831843),
                onPrimaryContainer = Color(0xFFFCE7F3),
                secondary = Color(0xFFC084FC),
                secondaryContainer = Color(0xFF581C87),
                tertiary = Color(0xFF38BDF8),
                tertiaryContainer = Color(0xFF0C4A6E)
            )
        } else {
            base.copy(
                primary = Color(0xFFDB2777),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFCE7F3),
                onPrimaryContainer = Color(0xFF831843),
                secondary = Color(0xFF7C3AED),
                secondaryContainer = Color(0xFFEDE9FE),
                tertiary = Color(0xFF0284C7),
                tertiaryContainer = Color(0xFFE0F2FE)
            )
        }
        ThemePalette.MONOCHROME -> if (dark) {
            base.copy(
                primary = Color(0xFFE2E8F0),
                onPrimary = Color(0xFF0F172A),
                primaryContainer = Color(0xFF334155),
                onPrimaryContainer = Color(0xFFF1F5F9),
                secondary = Color(0xFF94A3B8),
                secondaryContainer = Color(0xFF1E293B),
                tertiary = Color(0xFFCBD5E1),
                tertiaryContainer = Color(0xFF334155)
            )
        } else {
            base.copy(
                primary = Color(0xFF1E293B),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE2E8F0),
                onPrimaryContainer = Color(0xFF0F172A),
                secondary = Color(0xFF475569),
                secondaryContainer = Color(0xFFE2E8F0),
                tertiary = Color(0xFF334155),
                tertiaryContainer = Color(0xFFCBD5E1)
            )
        }
    }
}

@Composable
fun SlimDroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    pureBlack: Boolean = false,
    palette: ThemePalette = ThemePalette.DYNAMIC,
    content: @Composable () -> Unit
) {
    val baseScheme = when {
        palette == ThemePalette.DYNAMIC && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> buildPaletteScheme(palette, darkTheme)
    }
    val colorScheme = if (darkTheme && pureBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF09090B),
            surfaceContainer = Color(0xFF101014),
            surfaceContainerHigh = Color(0xFF18181F)
        )
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = ExpressiveShapes,
        content = content
    )
}
