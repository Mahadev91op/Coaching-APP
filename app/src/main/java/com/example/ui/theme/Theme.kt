package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PastelPair(
    val background: Color,
    val foreground: Color,
)

@Immutable
data class GurukulSemanticColors(
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val notesTeal: Color,
    val notesTealSoft: Color,
    val primarySoft: Color,
    val violet: Color,
    val violetSoft: Color,
    val whatsapp: Color,
    val cardSurface: Color,
    val border: Color,
    val borderStrong: Color,
    val slateText: Color,
    val mutedText: Color,
    val tint: Color,
    val otpOrange: Color,
    val pillEmerald: Color,
    val securitySky: Color,
    val securitySkySoft: Color,
    val sky: PastelPair,
    val mint: PastelPair,
    val lemon: PastelPair,
    val cream: PastelPair,
    val amber: PastelPair,
    val rose: PastelPair,
    val lavender: PastelPair,
    val butter: PastelPair,
    val teal: PastelPair,
) {
    fun pastelFor(tokenKey: String): PastelPair = when (tokenKey.lowercase()) {
        "sky" -> sky
        "mint" -> mint
        "lemon" -> lemon
        "cream" -> cream
        "amber" -> amber
        "rose" -> rose
        "lavender" -> lavender
        "butter" -> butter
        "teal" -> teal
        else -> butter
    }
}

private val WarmSandLightSemantics = GurukulSemanticColors(
    success = EmeraldAccent,
    successSoft = EmeraldSoft,
    warning = AmberFeatured,
    warningSoft = AmberSoft,
    danger = RoseDiscount,
    dangerSoft = RoseSoft,
    notesTeal = TealNotes,
    notesTealSoft = TealSoft,
    primarySoft = BrandIndigoSoft,
    violet = BrandViolet,
    violetSoft = BrandVioletSoft,
    whatsapp = WhatsAppBrand,
    cardSurface = LightSurfaceWhite,
    border = LightBorder,
    borderStrong = LightBorderStrong,
    slateText = LightSlate,
    mutedText = LightMuted,
    tint = LightSurface,
    otpOrange = OtpBubbleOrange,
    pillEmerald = EmeraldPill,
    securitySky = SecuritySky,
    securitySkySoft = SecuritySkySoft,
    sky = PastelPair(PastelSkyBg, PastelSkyFg),
    mint = PastelPair(PastelMintBg, PastelMintFg),
    lemon = PastelPair(PastelLemonBg, PastelLemonFg),
    cream = PastelPair(PastelCreamBg, PastelCreamFg),
    amber = PastelPair(PastelAmberBg, PastelAmberFg),
    rose = PastelPair(PastelRoseBg, PastelRoseFg),
    lavender = PastelPair(PastelLavenderBg, PastelLavenderFg),
    butter = PastelPair(PastelButterBg, PastelButterFg),
    teal = PastelPair(PastelTealBg, PastelTealFg),
)

private val WarmDarkSemantics = GurukulSemanticColors(
    success = DarkEmerald,
    successSoft = DarkEmeraldSoft,
    warning = DarkAmber,
    warningSoft = DarkAmberSoft,
    danger = DarkRose,
    dangerSoft = DarkRoseSoft,
    notesTeal = DarkTeal,
    notesTealSoft = DarkTealSoft,
    primarySoft = DarkPrimarySoft,
    violet = Color(0xFFA78BFA),
    violetSoft = Color(0xFF2E1065),
    whatsapp = WhatsAppBrand,
    cardSurface = DarkSurface,
    border = DarkBorder,
    borderStrong = Color(0xFF4A4338),
    slateText = DarkSlate,
    mutedText = DarkMuted,
    tint = DarkTint,
    otpOrange = Color(0xFFFB923C),
    pillEmerald = DarkEmerald,
    securitySky = Color(0xFF38BDF8),
    securitySkySoft = Color(0xFF0C2433),
    sky = PastelPair(Color(0xFF152530), Color(0xFF7DD3FC)),
    mint = PastelPair(Color(0xFF11291A), Color(0xFF86EFAC)),
    lemon = PastelPair(Color(0xFF2F280D), Color(0xFFFDE047)),
    cream = PastelPair(Color(0xFF332110), Color(0xFFFDBA74)),
    amber = PastelPair(Color(0xFF33240C), Color(0xFFFBBF24)),
    rose = PastelPair(Color(0xFF341520), Color(0xFFFDA4AF)),
    lavender = PastelPair(Color(0xFF251C42), Color(0xFFC4B5FD)),
    butter = PastelPair(Color(0xFF332B0D), Color(0xFFFEF08A)),
    teal = PastelPair(Color(0xFF102A28), Color(0xFF5EEAD4)),
)

val LocalGurukulColors = staticCompositionLocalOf { WarmSandLightSemantics }

private val WarmSandLightColorScheme = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = LightSurfaceWhite,
    primaryContainer = BrandIndigoSoft,
    onPrimaryContainer = BrandIndigoPressed,
    secondary = EmeraldAccent,
    onSecondary = LightSurfaceWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldAccent,
    tertiary = TealNotes,
    onTertiary = LightSurfaceWhite,
    tertiaryContainer = TealSoft,
    onTertiaryContainer = TealNotes,
    background = LightCanvas,            // Warm Sand #F6F2E9
    onBackground = LightInk,
    surface = LightSurfaceWhite,         // Warm Ivory #FFFDF8 for cards/bars
    onSurface = LightInk,
    surfaceVariant = LightSurface,       // Soft Almond #EFE9DC for wells/inputs
    onSurfaceVariant = LightSlate,
    outline = LightBorder,
    outlineVariant = LightBorderStrong,
    error = RoseDiscount,
    onError = LightSurfaceWhite,
    errorContainer = RoseSoft,
    onErrorContainer = RoseDiscount,
)

private val WarmDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkCanvas,
    primaryContainer = DarkPrimarySoft,
    onPrimaryContainer = DarkInk,
    secondary = DarkEmerald,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkEmeraldSoft,
    onSecondaryContainer = DarkEmerald,
    tertiary = DarkTeal,
    onTertiary = DarkCanvas,
    tertiaryContainer = DarkTealSoft,
    onTertiaryContainer = DarkTeal,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkTint,
    onSurfaceVariant = DarkSlate,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkRose,
    onError = DarkCanvas,
    errorContainer = DarkRoseSoft,
    onErrorContainer = DarkRose,
)

private val GurukulShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ApexHubTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) WarmDarkColorScheme else WarmSandLightColorScheme
    val semanticColors = if (darkTheme) WarmDarkSemantics else WarmSandLightSemantics

    CompositionLocalProvider(LocalGurukulColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = GurukulShapes,
            content = content,
        )
    }
}

object ApexTheme {
    val colors: GurukulSemanticColors
        @Composable get() = LocalGurukulColors.current
}
