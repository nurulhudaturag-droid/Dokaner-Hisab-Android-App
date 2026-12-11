package com.dokanerhisab.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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

/** Fixed brand colours for the hero gradient and wallet accents (both themes). */
object Brand {
    val Deep = Color(0xFF0B4F47)
    val Teal = Color(0xFF0F766E)
    val Mint = Color(0xFF5EEAD4)
    val Amber = Color(0xFFF59E0B)
    val Cash = Color(0xFF10B981)
    val Digital = Color(0xFFDB2777)
    val Bank = Color(0xFF3B82F6)
    val Vault = Color(0xFFF59E0B)
    val Gradient = listOf(Deep, Teal, Color(0xFF0D9488))
}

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
fun DokanerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
