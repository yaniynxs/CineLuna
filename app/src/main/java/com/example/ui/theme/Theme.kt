package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Application Theme Modes:
 * - SYSTEM: Automatically follows device Android system dark/light mode setting.
 * - LIGHT: Ethereal Dawn bright theme with crisp surfaces and royal indigo accents.
 * - DARK: Celestial Midnight theme with deep space midnight blue canvas, luminous periwinkle starlight, and gold accents.
 * - NIGHT: Astronomical Night Mode using deep observatory blues and high-contrast starlight text to preserve night vision.
 */
enum class AppThemeMode(val displayName: String, val description: String) {
    SYSTEM("System Default", "Adapts to device display mode"),
    LIGHT("Light Mode", "Crisp daylight with royal indigo"),
    DARK("Dark Mode", "Deep celestial midnight vision"),
    NIGHT("Night Mode", "Deep observatory blues & high-contrast text to preserve night vision")
}

/**
 * Extended Color Scheme for CineLuna celestial design tokens.
 * Provides adaptive semantic colors for moon visibility, qibla alignment,
 * celestial gradients, and ambient glows that transition cleanly between light, dark, and night observation themes.
 */
data class ExtendedColorScheme(
    val moonGold: Color,
    val onMoonGold: Color,
    val moonGoldContainer: Color,
    val onMoonGoldContainer: Color,
    val qiblaEmerald: Color,
    val onQiblaEmerald: Color,
    val qiblaContainer: Color,
    val onQiblaContainer: Color,
    val starlightGlow: Color,
    val accentGlow: Color,
    val cardBorder: Color,
    val nebulaGradient: Brush,
    val cardBackgroundGradient: Brush,
    val isDark: Boolean,
    val isNightMode: Boolean = false
)

val CineLunaDarkExtendedColors = ExtendedColorScheme(
    moonGold = AppColors.GlowMoonGold,             // #FDE047
    onMoonGold = Color(0xFF422006),
    moonGoldContainer = Color(0xFF713F12),
    onMoonGoldContainer = Color(0xFFFEF08A),
    qiblaEmerald = AppColors.GlowEmerald,           // #34D399
    onQiblaEmerald = Color(0xFF022C22),
    qiblaContainer = Color(0xFF064E3B),
    onQiblaContainer = Color(0xFFA7F3D0),
    starlightGlow = AppColors.GlowPeriwinkle,       // #A5B4FC
    accentGlow = AppColors.GlowViolet,              // #C084FC
    cardBorder = AppColors.CineLunaBorder,          // #3B488C
    nebulaGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0E1438),
            Color(0xFF1B1744),
            Color(0xFF161E4E)
        )
    ),
    cardBackgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0E1438),
            Color(0xFF070B24)
        )
    ),
    isDark = true
)

val CineLunaLightExtendedColors = ExtendedColorScheme(
    moonGold = AppColors.DawnTertiary,             // #D97706
    onMoonGold = Color.White,
    moonGoldContainer = Color(0xFFFEF3C7),
    onMoonGoldContainer = Color(0xFF78350F),
    qiblaEmerald = Color(0xFF059669),
    onQiblaEmerald = Color.White,
    qiblaContainer = Color(0xFFD1FAE5),
    onQiblaContainer = Color(0xFF065F46),
    starlightGlow = AppColors.DawnPrimary,         // #4F46E5
    accentGlow = AppColors.DawnSecondary,          // #7C3AED
    cardBorder = AppColors.DawnBorder,             // #D6D1F8
    nebulaGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF1EFFB),
            Color(0xFFE8E5FB),
            Color(0xFFFAF9FE)
        )
    ),
    cardBackgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFF6F5FD)
        )
    ),
    isDark = false,
    isNightMode = false
)

val CineLunaAstroNightExtendedColors = ExtendedColorScheme(
    moonGold = AppColors.AstroObservationTertiary,        // #FBBF24
    onMoonGold = AppColors.AstroObservationAbyss,
    moonGoldContainer = Color(0xFF1E293B),
    onMoonGoldContainer = Color(0xFFFEF08A),
    qiblaEmerald = Color(0xFF34D399),
    onQiblaEmerald = Color(0xFF011B16),
    qiblaContainer = Color(0xFF082E3A),
    onQiblaContainer = Color(0xFFD1FAE5),
    starlightGlow = AppColors.AstroObservationPrimary,    // #7CC4FF
    accentGlow = AppColors.AstroObservationSecondary,     // #93C5FD
    cardBorder = AppColors.AstroObservationBorder,        // #28559A
    nebulaGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF030A1C),
            Color(0xFF07132E),
            Color(0xFF0C1E45)
        )
    ),
    cardBackgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF07132E),
            Color(0xFF030A1C)
        )
    ),
    isDark = true,
    isNightMode = true
)

val LocalExtendedColorScheme = staticCompositionLocalOf {
    CineLunaDarkExtendedColors
}

/**
 * Accessor for extended celestial color tokens.
 */
val MaterialTheme.extendedColorScheme: ExtendedColorScheme
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColorScheme.current

// =========================================================================
// CINELUNA CELESTIAL DARK THEME
// Deep Space Midnight Blues, Nebula Purples, and Soft Glowing Accents
// Tailored for nocturnal celestial stargazing and astronomical observation
// =========================================================================
val CineLunaDarkColorScheme: ColorScheme =
  darkColorScheme(
    // Primary: Soft luminous periwinkle starlight glow
    primary = AppColors.GlowPeriwinkle,               // #A5B4FC
    onPrimary = Color(0xFF06091F),                   // Contrast deep space navy
    primaryContainer = AppColors.CineLunaPurpleVariant,// #262066 Cosmic purple container
    onPrimaryContainer = AppColors.GlowStarlight,     // #E0E7FF Soft starlight glow text
    inversePrimary = AppColors.DawnPrimary,           // #4F46E5
    
    // Secondary: Electric cosmic amethyst violet
    secondary = AppColors.GlowViolet,                 // #C084FC
    onSecondary = Color(0xFF040612),
    secondaryContainer = AppColors.CineLunaRoyalViolet, // #3B3388 Deep royal violet container
    onSecondaryContainer = Color(0xFFF5F3FF),
    
    // Tertiary: Radiant crescent lunar gold
    tertiary = AppColors.GlowMoonGold,                // #FDE047
    onTertiary = Color(0xFF040612),
    tertiaryContainer = Color(0xFF452B05),
    onTertiaryContainer = Color(0xFFFEF08A),
    
    // Canvas & Surfaces: Deep midnight blues and twilight purples
    background = AppColors.CineLunaNightNavy,         // #070B24 Deep midnight blue canvas
    onBackground = AppColors.SterlingSilver,          // #F8FAFC Ultra-bright silver text
    
    surface = AppColors.CineLunaNebulaSurface,        // #0E1438 Deep blue nebula card surface
    onSurface = AppColors.SterlingSilver,             // #F8FAFC Sterling silver text
    surfaceVariant = AppColors.CineLunaPurpleSurface, // #1B1744 Twilight purple section container
    onSurfaceVariant = AppColors.PlatinumSilver,      // #CBD5E1 Soft metallic silver
    surfaceTint = AppColors.GlowPeriwinkle,
    
    inverseSurface = Color(0xFFF1EFFB),
    inverseOnSurface = Color(0xFF0F172A),
    
    // Tonal Elevation Containers
    surfaceContainerLowest = AppColors.CineLunaVoid,  // #030511 Deep cosmic void
    surfaceContainerLow = Color(0xFF0B1030),
    surfaceContainer = AppColors.CineLunaNebulaSurface,// #0E1438
    surfaceContainerHigh = AppColors.CineLunaNebulaElevated, // #161E4E Elevated nebula surface
    surfaceContainerHighest = AppColors.CineLunaPurpleVariant, // #262066
    surfaceDim = AppColors.CineLunaNightNavy,
    surfaceBright = Color(0xFF161E4E),
    
    // Borders & Glow Outlines
    outline = AppColors.CineLunaBorder,               // #3B488C Luminous periwinkle-indigo border
    outlineVariant = AppColors.CineLunaPurpleBorder,  // #5B46B2 Soft glowing purple outline
    scrim = Color(0xFF000000),
    
    // Status indicators
    error = AppColors.Danger,                         // #F43F5E Nebula rose
    onError = Color(0xFF040612),
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6)
  )

// =========================================================================
// CINELUNA ETHEREAL DAWN LIGHT THEME
// Soft lavender mist, clean periwinkle white, and royal cosmic violet
// =========================================================================
val CineLunaLightColorScheme: ColorScheme =
  lightColorScheme(
    primary = AppColors.DawnPrimary,                  // #4F46E5 Deep royal indigo
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEEF2FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    inversePrimary = AppColors.GlowPeriwinkle,
    
    secondary = AppColors.DawnSecondary,              // #7C3AED Royal cosmic violet
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = Color(0xFF3B0764),
    
    tertiary = AppColors.DawnTertiary,                // #D97706 Sunlit gold
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    
    background = AppColors.DawnBackground,            // #F6F5FD Ethereal twilight dawn mist
    onBackground = AppColors.TextPrimary,             // #0F172A Slate black
    
    surface = AppColors.DawnSurface,                  // #FFFFFF Pure crisp card surface
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.DawnSurfaceVariant,    // #E8E5FB Soft periwinkle container
    onSurfaceVariant = AppColors.TextSecondary,
    surfaceTint = AppColors.DawnPrimary,
    
    inverseSurface = AppColors.CineLunaPurpleSurface,
    inverseOnSurface = AppColors.SterlingSilver,
    
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F7FD),
    surfaceContainer = Color(0xFFF1EFFB),
    surfaceContainerHigh = AppColors.DawnSurfaceElevated,
    surfaceContainerHighest = AppColors.DawnSurfaceVariant,
    surfaceDim = Color(0xFFE8E5FB),
    surfaceBright = Color(0xFFFFFFFF),
    
    outline = AppColors.DawnBorder,                   // #D6D1F8 Delicate lavender border
    outlineVariant = Color(0xFFC7D2FE),
    scrim = Color(0xFF000000),
    
    error = AppColors.Danger,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF9F1239)
  )

// =========================================================================
// CINELUNA ASTRONOMICAL NIGHT MODE THEME
// Deep Observatory Blues & High-Contrast Starlight Text for Night Vision
// =========================================================================
val CineLunaAstroNightColorScheme: ColorScheme =
  darkColorScheme(
    primary = AppColors.AstroObservationPrimary,          // #7CC4FF Crisp sky-blue accent
    onPrimary = AppColors.AstroObservationOnPrimary,      // #020B1F Deep navy ink
    primaryContainer = AppColors.AstroObservationContainer,// #102A5C Deep Prussian blue container
    onPrimaryContainer = AppColors.AstroObservationTextPrimary,// #F3F7FF High-contrast starlight white
    inversePrimary = AppColors.DawnPrimary,

    secondary = AppColors.AstroObservationSecondary,      // #93C5FD Ice-blue secondary
    onSecondary = AppColors.AstroObservationOnPrimary,
    secondaryContainer = Color(0xFF0E2552),
    onSecondaryContainer = AppColors.AstroObservationTextSecondary,// #D6E6FF

    tertiary = AppColors.AstroObservationTertiary,        // #FBBF24 Warm celestial gold
    onTertiary = AppColors.AstroObservationAbyss,
    tertiaryContainer = Color(0xFF172B4D),
    onTertiaryContainer = Color(0xFFFEF3C7),

    background = AppColors.AstroObservationCanvas,        // #030A1C Deep benthic blue canvas
    onBackground = AppColors.AstroObservationTextPrimary, // #F3F7FF High-contrast text (>17:1)

    surface = AppColors.AstroObservationSurface,          // #07132E Deep sapphire card
    onSurface = AppColors.AstroObservationTextPrimary,    // #F3F7FF
    surfaceVariant = AppColors.AstroObservationElevated,  // #0C1E45 Deep cobalt surface
    onSurfaceVariant = AppColors.AstroObservationTextSecondary,// #D6E6FF Crisp secondary telemetry (>13:1)
    surfaceTint = AppColors.AstroObservationPrimary,

    inverseSurface = Color(0xFFE0EEFF),
    inverseOnSurface = Color(0xFF030A1C),

    surfaceContainerLowest = AppColors.AstroObservationAbyss, // #01040D
    surfaceContainerLow = Color(0xFF050E24),
    surfaceContainer = AppColors.AstroObservationSurface,     // #07132E
    surfaceContainerHigh = AppColors.AstroObservationElevated,// #0C1E45
    surfaceContainerHighest = AppColors.AstroObservationContainer,// #102A5C
    surfaceDim = AppColors.AstroObservationCanvas,
    surfaceBright = AppColors.AstroObservationElevated,

    outline = AppColors.AstroObservationBorder,           // #28559A High-clarity cobalt border
    outlineVariant = AppColors.AstroObservationBorderSoft,// #1B3A6E Subtle horizon blue border
    scrim = Color(0xFF000000),

    error = AppColors.AstroObservationError,              // #FF7A90
    onError = AppColors.AstroObservationAbyss,
    errorContainer = Color(0xFF3F0D1E),
    onErrorContainer = Color(0xFFFFE4E8)
  )

/**
 * Main Material Design 3 Theme provider for CineLuna.
 * Supports:
 * - Dynamic light/dark/astronomical-night theme resolution
 * - Material 3 dynamic color generation on Android 12+ (automatically bypassed in Astronomical Night Mode to preserve night vision)
 * - Standardized Material 3 Typography and Shapes
 * - Adaptive system status/navigation bar contrast
 * - Custom extended celestial color tokens
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    nightMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveDark = darkTheme || nightMode
    val colorScheme = when {
        nightMode -> CineLunaAstroNightColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        effectiveDark -> CineLunaDarkColorScheme
        else -> CineLunaLightColorScheme
    }

    val extendedColors = when {
        nightMode -> CineLunaAstroNightExtendedColors
        effectiveDark -> CineLunaDarkExtendedColors
        else -> CineLunaLightExtendedColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                // Set status bar & navigation bar icons: dark icons for light theme, light icons for dark & astronomical night mode
                insetsController.isAppearanceLightStatusBars = !effectiveDark
                insetsController.isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    CompositionLocalProvider(LocalExtendedColorScheme provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

/**
 * Overload for MyApplicationTheme accepting [AppThemeMode] (SYSTEM, LIGHT, DARK, NIGHT).
 */
@Composable
fun MyApplicationTheme(
    themeMode: AppThemeMode,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isNight = themeMode == AppThemeMode.NIGHT
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.NIGHT -> true
    }
    MyApplicationTheme(
        darkTheme = isDark,
        nightMode = isNight,
        dynamicColor = dynamicColor,
        content = content
    )
}
