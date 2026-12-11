package com.dokanerhisab.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dokanerhisab.app.R

val BengaliFont = FontFamily(
    Font(R.font.noto_sans_bengali_regular, FontWeight.Normal),
    Font(R.font.noto_sans_bengali_medium, FontWeight.Medium),
    Font(R.font.noto_sans_bengali_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_bengali_bold, FontWeight.Bold),
)

/** Fixed wallet accent colours (both themes). */
object Brand {
    val Teal = Color(0xFF0F766E)
    val Amber = Color(0xFFF59E0B)
    val Cash = Color(0xFF10B981)
    val Digital = Color(0xFFDB2777)
    val Bank = Color(0xFF3B82F6)
    val Vault = Color(0xFFF59E0B)
}

/** A user-selectable accent palette; neutral surfaces stay shared in both modes. */
data class ThemePalette(
    val id: String,
    val labelBn: String,
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightTertiary: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkTertiary: Color,
    val darkOnTertiary: Color,
    val gradient: List<Color>
)

object Palettes {
    val all: List<ThemePalette> = listOf(
        ThemePalette(
            id = "emerald",
            labelBn = "সবুজ",
            lightPrimary = Color(0xFF0F766E),
            lightPrimaryContainer = Color(0xFFCCFBF1),
            lightOnPrimaryContainer = Color(0xFF04332D),
            lightSecondary = Color(0xFF0D9488),
            lightSecondaryContainer = Color(0xFFD5F5F0),
            lightOnSecondaryContainer = Color(0xFF064E46),
            lightTertiary = Color(0xFFB45309),
            darkPrimary = Color(0xFF5EEAD4),
            darkOnPrimary = Color(0xFF00302B),
            darkPrimaryContainer = Color(0xFF115E56),
            darkOnPrimaryContainer = Color(0xFFCCFBF1),
            darkSecondary = Color(0xFF2DD4BF),
            darkOnSecondary = Color(0xFF003731),
            darkSecondaryContainer = Color(0xFF0B544C),
            darkOnSecondaryContainer = Color(0xFFA7F3EA),
            darkTertiary = Color(0xFFFBBF24),
            darkOnTertiary = Color(0xFF402D00),
            gradient = listOf(Color(0xFF0B4F47), Color(0xFF0F766E), Color(0xFF0D9488))
        ),
        ThemePalette(
            id = "ocean",
            labelBn = "নীল",
            lightPrimary = Color(0xFF1D4ED8),
            lightPrimaryContainer = Color(0xFFDBEAFE),
            lightOnPrimaryContainer = Color(0xFF172554),
            lightSecondary = Color(0xFF0284C7),
            lightSecondaryContainer = Color(0xFFE0F2FE),
            lightOnSecondaryContainer = Color(0xFF0C4A6E),
            lightTertiary = Color(0xFF0F766E),
            darkPrimary = Color(0xFF93C5FD),
            darkOnPrimary = Color(0xFF1E3A8A),
            darkPrimaryContainer = Color(0xFF1E40AF),
            darkOnPrimaryContainer = Color(0xFFDBEAFE),
            darkSecondary = Color(0xFF38BDF8),
            darkOnSecondary = Color(0xFF082F49),
            darkSecondaryContainer = Color(0xFF075985),
            darkOnSecondaryContainer = Color(0xFFE0F2FE),
            darkTertiary = Color(0xFF5EEAD4),
            darkOnTertiary = Color(0xFF00302B),
            gradient = listOf(Color(0xFF0B2A6B), Color(0xFF1E40AF), Color(0xFF2563EB))
        ),
        ThemePalette(
            id = "sunset",
            labelBn = "কমলা",
            lightPrimary = Color(0xFFC2410C),
            lightPrimaryContainer = Color(0xFFFFEDD5),
            lightOnPrimaryContainer = Color(0xFF431407),
            lightSecondary = Color(0xFFEA580C),
            lightSecondaryContainer = Color(0xFFFFE4CC),
            lightOnSecondaryContainer = Color(0xFF7C2D12),
            lightTertiary = Color(0xFFB45309),
            darkPrimary = Color(0xFFFDBA74),
            darkOnPrimary = Color(0xFF4A1D00),
            darkPrimaryContainer = Color(0xFF9A3412),
            darkOnPrimaryContainer = Color(0xFFFFEDD5),
            darkSecondary = Color(0xFFFB923C),
            darkOnSecondary = Color(0xFF431407),
            darkSecondaryContainer = Color(0xFF7C2D12),
            darkOnSecondaryContainer = Color(0xFFFFEDD5),
            darkTertiary = Color(0xFFFCD34D),
            darkOnTertiary = Color(0xFF422006),
            gradient = listOf(Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFFEA580C))
        ),
        ThemePalette(
            id = "rose",
            labelBn = "গোলাপি",
            lightPrimary = Color(0xFFBE185D),
            lightPrimaryContainer = Color(0xFFFCE7F3),
            lightOnPrimaryContainer = Color(0xFF500724),
            lightSecondary = Color(0xFFDB2777),
            lightSecondaryContainer = Color(0xFFFCE7F3),
            lightOnSecondaryContainer = Color(0xFF831843),
            lightTertiary = Color(0xFF9333EA),
            darkPrimary = Color(0xFFF9A8D4),
            darkOnPrimary = Color(0xFF500724),
            darkPrimaryContainer = Color(0xFF9D174D),
            darkOnPrimaryContainer = Color(0xFFFCE7F3),
            darkSecondary = Color(0xFFF472B6),
            darkOnSecondary = Color(0xFF500724),
            darkSecondaryContainer = Color(0xFF9D174D),
            darkOnSecondaryContainer = Color(0xFFFCE7F3),
            darkTertiary = Color(0xFFD8B4FE),
            darkOnTertiary = Color(0xFF3B0764),
            gradient = listOf(Color(0xFF831843), Color(0xFFBE185D), Color(0xFFDB2777))
        ),
        ThemePalette(
            id = "graphite",
            labelBn = "ধূসর",
            lightPrimary = Color(0xFF334155),
            lightPrimaryContainer = Color(0xFFE2E8F0),
            lightOnPrimaryContainer = Color(0xFF0F172A),
            lightSecondary = Color(0xFF64748B),
            lightSecondaryContainer = Color(0xFFE8EDF3),
            lightOnSecondaryContainer = Color(0xFF1E293B),
            lightTertiary = Color(0xFF0F766E),
            darkPrimary = Color(0xFFCBD5E1),
            darkOnPrimary = Color(0xFF0F172A),
            darkPrimaryContainer = Color(0xFF475569),
            darkOnPrimaryContainer = Color(0xFFE2E8F0),
            darkSecondary = Color(0xFF94A3B8),
            darkOnSecondary = Color(0xFF1E293B),
            darkSecondaryContainer = Color(0xFF334155),
            darkOnSecondaryContainer = Color(0xFFE2E8F0),
            darkTertiary = Color(0xFF5EEAD4),
            darkOnTertiary = Color(0xFF00302B),
            gradient = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF64748B))
        )
    )

    fun byId(id: String?): ThemePalette = all.firstOrNull { it.id == id } ?: all.first()
}

val LocalPalette = staticCompositionLocalOf { Palettes.all.first() }

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF04332D),
    inversePrimary = Color(0xFF5EEAD4),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F5F0),
    onSecondaryContainer = Color(0xFF064E46),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF5C3A00),
    background = Color(0xFFF5F8F7),
    onBackground = Color(0xFF0F1C1A),
    surface = Color.White,
    onSurface = Color(0xFF15201E),
    surfaceVariant = Color(0xFFE3EBE8),
    onSurfaceVariant = Color(0xFF45564F),
    surfaceTint = Color(0xFF0F766E),
    inverseSurface = Color(0xFF2A3B36),
    inverseOnSurface = Color(0xFFEAF2EF),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF72847E),
    outlineVariant = Color(0xFFC6D5D0),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFBFDFC),
    surfaceDim = Color(0xFFD8E1DE),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F5F3),
    surfaceContainer = Color(0xFFEBF1EF),
    surfaceContainerHigh = Color(0xFFE5EDEA),
    surfaceContainerHighest = Color(0xFFDFE8E5),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF00302B),
    primaryContainer = Color(0xFF115E56),
    onPrimaryContainer = Color(0xFFCCFBF1),
    inversePrimary = Color(0xFF0F766E),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF0B544C),
    onSecondaryContainer = Color(0xFFA7F3EA),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5C4200),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF0E1A18),
    onBackground = Color(0xFFDEE9E5),
    surface = Color(0xFF13211F),
    onSurface = Color(0xFFDEE9E5),
    surfaceVariant = Color(0xFF2A3B36),
    onSurfaceVariant = Color(0xFFB6C7C1),
    surfaceTint = Color(0xFF5EEAD4),
    inverseSurface = Color(0xFFDEE9E5),
    inverseOnSurface = Color(0xFF17221F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF849691),
    outlineVariant = Color(0xFF3D4F4A),
    scrim = Color.Black,
    surfaceBright = Color(0xFF213330),
    surfaceDim = Color(0xFF0A1513),
    surfaceContainerLowest = Color(0xFF081210),
    surfaceContainerLow = Color(0xFF142321),
    surfaceContainer = Color(0xFF182825),
    surfaceContainerHigh = Color(0xFF1D2E2B),
    surfaceContainerHighest = Color(0xFF233632),
)

private fun schemeFor(palette: ThemePalette, dark: Boolean): ColorScheme {
    val base = if (dark) DarkColors else LightColors
    return if (dark) {
        base.copy(
            primary = palette.darkPrimary,
            onPrimary = palette.darkOnPrimary,
            primaryContainer = palette.darkPrimaryContainer,
            onPrimaryContainer = palette.darkOnPrimaryContainer,
            inversePrimary = palette.lightPrimary,
            secondary = palette.darkSecondary,
            onSecondary = palette.darkOnSecondary,
            secondaryContainer = palette.darkSecondaryContainer,
            onSecondaryContainer = palette.darkOnSecondaryContainer,
            tertiary = palette.darkTertiary,
            onTertiary = palette.darkOnTertiary,
            surfaceTint = palette.darkPrimary
        )
    } else {
        base.copy(
            primary = palette.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = palette.lightPrimaryContainer,
            onPrimaryContainer = palette.lightOnPrimaryContainer,
            inversePrimary = palette.darkPrimary,
            secondary = palette.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = palette.lightSecondaryContainer,
            onSecondaryContainer = palette.lightOnSecondaryContainer,
            tertiary = palette.lightTertiary,
            onTertiary = Color.White,
            surfaceTint = palette.lightPrimary
        )
    }
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AppTypography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        displayMedium = base.displayMedium.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        displaySmall = base.displaySmall.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        headlineLarge = base.headlineLarge.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = BengaliFont, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = BengaliFont, fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.copy(fontFamily = BengaliFont, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = BengaliFont),
        bodyMedium = base.bodyMedium.copy(fontFamily = BengaliFont),
        bodySmall = base.bodySmall.copy(fontFamily = BengaliFont),
        labelLarge = base.labelLarge.copy(fontFamily = BengaliFont, fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(fontFamily = BengaliFont),
        labelSmall = base.labelSmall.copy(fontFamily = BengaliFont),
    )
}

@Composable
fun DokanerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeColor: String = "emerald",
    content: @Composable () -> Unit
) {
    val palette = Palettes.byId(themeColor)
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = schemeFor(palette, darkTheme),
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
