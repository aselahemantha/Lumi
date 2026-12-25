package com.nebulatech.lumi.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class LumiExtendedColors(
    val background: Color,
    val cardSurface: Color,
    val surfaceWarm: Color,
    val surfaceSoft: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val textPrimary: Color,
    val textStrong: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val primary: Color,
    val primaryContainer: Color,
    val dividerSubtle: Color,
    val borderSoft: Color,
    val outlineVariant: Color,
    val roseTintLightest: Color,
    val roseTintLight: Color,
    val roseTintMedium: Color,
    val roseTintSurface: Color,
)

private val LightExtendedColors = LumiExtendedColors(
    background = Background,
    cardSurface = SurfaceContainerLowest,
    surfaceWarm = SurfaceWarm,
    surfaceSoft = SurfaceSoft,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    textPrimary = TextPrimary,
    textStrong = TextStrong,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    textSubtle = TextSubtle,
    primary = Primary,
    primaryContainer = PrimaryContainer,
    dividerSubtle = DividerSubtle,
    borderSoft = BorderSoft,
    outlineVariant = OutlineVariant,
    roseTintLightest = RoseTintLightest,
    roseTintLight = RoseTintLight,
    roseTintMedium = RoseTintMedium,
    roseTintSurface = RoseTintLightest,
)

private val DarkExtendedColors = LumiExtendedColors(
    background = Color(0xFF0E0A0C),
    cardSurface = Color(0xFF1A1417),
    surfaceWarm = Color(0xFF140F12),
    surfaceSoft = Color(0xFF221B1F),
    surfaceContainerLow = Color(0xFF1F181C),
    surfaceContainer = Color(0xFF261E23),
    textPrimary = Color(0xFFF3E9ED),
    textStrong = Color(0xFFE5D7DD),
    textSecondary = Color(0xFFCEC0C6),
    textMuted = Color(0xFFB3A2A9),
    textSubtle = Color(0xFF9C8B92),
    primary = DarkPrimary,
    primaryContainer = DarkPrimaryContainer,
    dividerSubtle = Color(0xFF2A2126),
    borderSoft = Color(0xFF3A2E34),
    outlineVariant = Color(0xFF4A3C43),
    roseTintLightest = Color(0xFF281921),
    roseTintLight = Color(0xFF34202A),
    roseTintMedium = Color(0xFF472B39),
    roseTintSurface = Color(0xFF2B1B23),
)

val LocalLumiColors = staticCompositionLocalOf { LightExtendedColors }

object LumiThemeDefaults {
    val colors: LumiExtendedColors
        @Composable
        get() = LocalLumiColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Outline,
    outlineVariant = OutlineVariant,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = Color(0xFF0E0A0C),
    onBackground = Color(0xFFF3E9ED),
    surface = Color(0xFF1A1417),
    onSurface = Color(0xFFF3E9ED),
    surfaceVariant = Color(0xFF2D2328),
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF4A3C43),
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

@Composable
fun LumiTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLumiColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
