package app.cineshelf.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// "Shelf" palette: deep navy, warm amber for actions, teal for progress and secondary accents.
val ShelfNavy = Color(0xFF0E1320)
val ShelfRaised = Color(0xFF171E30)
val ShelfRaisedHigh = Color(0xFF212A41)
val Amber = Color(0xFFFFB454)
val Teal = Color(0xFF3DD6C6)
val Paper = Color(0xFFF2F0EA)
val Muted = Color(0xFFA9B0C3)

private val Scheme = darkColorScheme(
    primary = Amber,
    onPrimary = Color(0xFF1B1200),
    secondary = Teal,
    onSecondary = Color(0xFF00201D),
    background = ShelfNavy,
    onBackground = Paper,
    surface = ShelfNavy,
    onSurface = Paper,
    surfaceVariant = ShelfRaisedHigh,
    onSurfaceVariant = Muted,
    surfaceContainer = ShelfRaised,
    surfaceContainerHigh = ShelfRaisedHigh,
    surfaceContainerHighest = ShelfRaisedHigh,
    outline = Color(0xFF59627A),
    outlineVariant = Color(0xFF2A3350),
    error = Color(0xFFFF9A8F),
    onError = Color(0xFF3A0905),
)

private val Type = Typography().let { d ->
    d.copy(
        headlineLarge = d.headlineLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
        headlineMedium = d.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
        titleLarge = d.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = d.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = d.labelMedium.copy(fontWeight = FontWeight.Medium),
        bodyMedium = d.bodyMedium.copy(lineHeight = 21.sp),
    )
}

@Composable
fun CineShelfTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
}
