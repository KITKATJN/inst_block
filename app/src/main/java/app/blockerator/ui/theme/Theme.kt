package app.blockerator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Brand {
    val Violet = Color(0xFF5B4BDB)
    val VioletSoft = Color(0xFFC9C1FF)
    val Mint = Color(0xFF12B886)
    val Coral = Color(0xFFFF6B6B)
    val Amber = Color(0xFFF59F00)
    val Sky = Color(0xFF339AF0)

    /** Hero cards on the home screen. */
    val hero = Brush.linearGradient(listOf(Color(0xFF3A2BB8), Color(0xFF6A55EE), Color(0xFF9B6CF2)))

    /** Full-screen gates (pause, challenge): calm night sky. */
    val night = Brush.verticalGradient(listOf(Color(0xFF0F0C29), Color(0xFF2B2565), Color(0xFF1A1640)))

    val onDark = Color.White
    val onDarkMuted = Color(0xCCFFFFFF)
    val onDarkFaint = Color(0x26FFFFFF)
}

private val LightColors = lightColorScheme(
    primary = Brand.Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E3FF),
    onPrimaryContainer = Color(0xFF1D1160),
    secondary = Brand.Mint,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F5E9),
    onSecondaryContainer = Color(0xFF00382A),
    tertiary = Brand.Amber,
    tertiaryContainer = Color(0xFFFFF0CC),
    onTertiaryContainer = Color(0xFF4A3000),
    error = Color(0xFFE03131),
    errorContainer = Color(0xFFFFE3E3),
    onErrorContainer = Color(0xFF5C0F0F),
    background = Color(0xFFF6F5FB),
    onBackground = Color(0xFF1B1A22),
    surface = Color(0xFFF6F5FB),
    onSurface = Color(0xFF1B1A22),
    surfaceVariant = Color(0xFFEDEAF6),
    onSurfaceVariant = Color(0xFF5E5B6B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFAFF),
    surfaceContainer = Color(0xFFF1EFF8),
    surfaceContainerHigh = Color(0xFFEAE7F4),
    outline = Color(0xFFB9B4C8),
    outlineVariant = Color(0xFFE4E0EE),
)

private val DarkColors = darkColorScheme(
    primary = Brand.VioletSoft,
    onPrimary = Color(0xFF261A80),
    primaryContainer = Color(0xFF3B2F9E),
    onPrimaryContainer = Color(0xFFE7E3FF),
    secondary = Color(0xFF63E6BE),
    onSecondary = Color(0xFF003828),
    secondaryContainer = Color(0xFF0B4A39),
    onSecondaryContainer = Color(0xFFC3FAE8),
    tertiary = Color(0xFFFFD43B),
    tertiaryContainer = Color(0xFF4A3800),
    onTertiaryContainer = Color(0xFFFFF0CC),
    error = Color(0xFFFF8787),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFE3E3),
    background = Color(0xFF121018),
    onBackground = Color(0xFFE8E5F0),
    surface = Color(0xFF121018),
    onSurface = Color(0xFFE8E5F0),
    surfaceVariant = Color(0xFF2A2734),
    onSurfaceVariant = Color(0xFFC9C5D6),
    surfaceContainerLowest = Color(0xFF1C1A24),
    surfaceContainerLow = Color(0xFF1E1C27),
    surfaceContainer = Color(0xFF24212E),
    surfaceContainerHigh = Color(0xFF2C2937),
    outline = Color(0xFF6E6A7C),
    outlineVariant = Color(0xFF34313F),
)

private val BaseType = Typography()

private val AppTypography = Typography(
    displayLarge = BaseType.displayLarge.copy(fontWeight = FontWeight.Bold),
    displayMedium = BaseType.displayMedium.copy(fontWeight = FontWeight.Bold),
    displaySmall = BaseType.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = BaseType.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = BaseType.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
    headlineSmall = BaseType.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = BaseType.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = BaseType.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = BaseType.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = BaseType.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = BaseType.bodyMedium.copy(lineHeight = 21.sp),
    bodySmall = BaseType.bodySmall,
    labelLarge = BaseType.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = BaseType.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = BaseType.labelSmall,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BlockeratorTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, typography = AppTypography, shapes = AppShapes) {
        // Screens draw on plain backgrounds, so set the default text color explicitly.
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }
}
