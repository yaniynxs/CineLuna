package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * CineLuna Celestial Theme Palette
 * Focused on deep midnight blues, twilight purples, cosmic amethysts,
 * and soft ethereal glowing UI elements.
 */
object AppColors {
    // ==========================================
    // CINELUNA DEEP CELESTIAL DARK PALETTE
    // Deep Midnight Space Blues & Twilight Purples
    // ==========================================
    val CineLunaVoid = Color(0xFF030511)            // Absolute cosmic abyss / ultra-deep space
    val CineLunaNightNavy = Color(0xFF070B24)        // Deep midnight cosmic blue canvas
    val CineLunaNebulaSurface = Color(0xFF0E1438)    // Rich deep blue nebula card surface
    val CineLunaNebulaElevated = Color(0xFF161E4E)   // Luminous elevated container with violet undertones
    val CineLunaPurpleSurface = Color(0xFF1B1744)    // Cosmic twilight purple card container
    val CineLunaPurpleVariant = Color(0xFF262066)    // Grouped section / active chip deep violet
    val CineLunaRoyalViolet = Color(0xFF3B3388)      // Royal twilight purple accent container

    // Soft Glowing UI Accents & Luminescence
    val GlowStarlight = Color(0xFFE0E7FF)            // Soft ethereal starlight white-lavender glow
    val GlowPeriwinkle = Color(0xFFA5B4FC)           // Luminous periwinkle starlight (Primary glow)
    val GlowLilac = Color(0xFFC7D2FE)                // Soft lilac beam glow
    val GlowViolet = Color(0xFFC084FC)               // Electric cosmic amethyst glow (Secondary accent)
    val GlowPurple = Color(0xFFA855F7)               // Vibrant nebula purple glow
    val GlowCyan = Color(0xFF38BDF8)                 // Ethereal aurora cyan glow
    val GlowMoonGold = Color(0xFFFDE047)             // Soft radiant crescent gold glow
    val GlowEmerald = Color(0xFF34D399)              // Soft jade emerald alignment glow

    // High-Contrast Luminous Silver & Celestial Tones
    val SterlingSilver = Color(0xFFF8FAFC)           // Ultra-bright sterling silver text
    val LunarSilver = Color(0xFFE2E8F0)              // Crisp celestial moon silver for titles
    val PlatinumSilver = Color(0xFFCBD5E1)           // Soft metallic silver for secondary telemetry
    val MutedTwilight = Color(0xFF94A3B8)            // Muted twilight slate for captions
    val CineLunaBorder = Color(0xFF3B488C)           // Luminous periwinkle-indigo border stroke
    val CineLunaPurpleBorder = Color(0xFF5B46B2)     // Glowing purple-indigo accent border

    // Backward-compatible dark constants
    val AstroVoid = CineLunaVoid
    val AstroBackground = CineLunaNightNavy
    val AstroSurface = CineLunaNebulaSurface
    val AstroSurfaceElevated = CineLunaNebulaElevated
    val AstroSurfaceVariant = CineLunaPurpleVariant
    val MutedSilver = MutedTwilight
    val SilverBorder = CineLunaBorder
    val StarlightGlow = GlowStarlight
    val IndigoPrimary = GlowPeriwinkle
    val IndigoSecondary = GlowViolet
    val IndigoTertiary = Color(0xFF818CF8)
    val CelestialGold = Color(0xFFFBBF24)

    // ==========================================
    // ASTRONOMICAL NIGHT MODE PALETTE (Deep Blues + High-Contrast Text)
    // Tuned for stargazing & night-vision preservation without harsh glare
    // ==========================================
    val AstroObservationAbyss = Color(0xFF01040D)        // Deepest abyssal blue-black (OLED friendly)
    val AstroObservationCanvas = Color(0xFF030A1C)       // Benthic midnight-blue observation canvas
    val AstroObservationSurface = Color(0xFF07132E)      // Deep sapphire card surface
    val AstroObservationElevated = Color(0xFF0C1E45)     // Elevated cobalt container
    val AstroObservationContainer = Color(0xFF102A5C)    // Active Prussian blue container
    val AstroObservationBorder = Color(0xFF28559A)       // High-visibility cobalt border
    val AstroObservationBorderSoft = Color(0xFF1B3A6E)   // Subtle horizon blue outline
    val AstroObservationPrimary = Color(0xFF7CC4FF)      // High-contrast cool sky-blue primary
    val AstroObservationOnPrimary = Color(0xFF020B1F)    // Crisp deep navy ink on primary
    val AstroObservationSecondary = Color(0xFF93C5FD)    // Soft ice-blue secondary highlight
    val AstroObservationTertiary = Color(0xFFFBBF24)     // Calibrated warm celestial amber
    val AstroObservationTextPrimary = Color(0xFFF3F7FF)  // High-contrast cool starlight white (>17:1)
    val AstroObservationTextSecondary = Color(0xFFD6E6FF)// High-contrast ice silver (>13:1)
    val AstroObservationError = Color(0xFFFF7A90)        // Crisp readable coral-rose alert

    // ==========================================
    // CINELUNA ETHEREAL DAWN LIGHT PALETTE
    // Soft lavender mist, clean periwinkle white, and royal cosmic purple
    // ==========================================
    val DawnBackground = Color(0xFFF6F5FD)          // Ethereal twilight dawn background mist
    val DawnSurface = Color(0xFFFFFFFF)             // Pure crisp white card surface
    val DawnSurfaceElevated = Color(0xFFF0EEFF)     // Soft lavender elevated surface
    val DawnSurfaceVariant = Color(0xFFE8E5FB)      // Soft pastel purple-periwinkle container
    val DawnBorder = Color(0xFFD6D1F8)              // Subtle lavender border stroke
    val DawnPrimary = Color(0xFF4F46E5)             // Deep royal indigo for headers and buttons
    val DawnSecondary = Color(0xFF7C3AED)           // Royal cosmic violet for active elements
    val DawnTertiary = Color(0xFFD97706)            // Warm sunlit gold accent

    // Backward-compatible light constants
    val Background = DawnBackground
    val Surface = DawnSurface
    val SurfaceVariant = DawnSurfaceVariant
    val Border = DawnBorder
    val Primary = DawnPrimary
    val PrimaryLight = Color(0xFFEEF2FF)
    val Secondary = DawnSecondary
    val SecondaryLight = Color(0xFFF3E8FF)
    val DarkGreen = Color(0xFF1E1B4B)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    // Status indicators
    val Success = Color(0xFF10B981)                 // Cosmic emerald for positive indicators
    val Warning = Color(0xFFF59E0B)                 // Warm celestial amber
    val Danger = Color(0xFFF43F5E)                  // Radiant nebula rose/red
    val Info = Color(0xFF38BDF8)                    // Aurora sky cyan
    val MoonGold = Color(0xFFFBBF24)                // Radiant crescent gold

    // ==========================================
    // CELESTIAL GLOW GRADIENT BRUSHES
    // ==========================================
    val CosmicNebulaGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0E1438),
            Color(0xFF1B1744),
            Color(0xFF161E4E)
        )
    )

    val LuminousPurpleGlowGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF6366F1),
            Color(0xFFA855F7),
            Color(0xFFEC4899)
        )
    )

    val DeepCelestialVoidGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF070B24),
            Color(0xFF0E1438),
            Color(0xFF030511)
        )
    )

    val StarlightOrbGlow = Brush.radialGradient(
        colors = listOf(
            Color(0xFFA5B4FC).copy(alpha = 0.45f),
            Color(0xFF818CF8).copy(alpha = 0.20f),
            Color.Transparent
        )
    )

    val AmethystOrbGlow = Brush.radialGradient(
        colors = listOf(
            Color(0xFFC084FC).copy(alpha = 0.40f),
            Color(0xFF6366F1).copy(alpha = 0.15f),
            Color.Transparent
        )
    )
}
