package cc.skysparkle.nocturna.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.nocturna.R

/* Цвета сайта Nocturna (public/css/app.css) */
object Nx {
    val Bg = Color(0xFF0D0B17)
    val Bg2 = Color(0xFF141127)
    val Bg3 = Color(0xFF1B1734)
    val Panel = Color(0x09FFFFFF)
    val Panel2 = Color(0x0FFFFFFF)
    val Line = Color(0x17FFFFFF)
    val Line2 = Color(0x29FFFFFF)
    val Text = Color(0xFFECE8F5)
    val Muted = Color(0xFFA39CBA)
    val Dim = Color(0xFF6F6888)
    val Rose = Color(0xFFD0546B)
    val Rose2 = Color(0xFFE46A81)
    val RoseSoft = Color(0xFFFF9FB5)
    val Ok = Color(0xFF3ECF8E)
    val Warn = Color(0xFFF5B04C)
    val Err = Color(0xFFFF5D73)
    val Star = Color(0xFFFFC94D)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun manrope(w: FontWeight) = Font(R.font.manrope, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))

val Manrope = FontFamily(
    manrope(FontWeight.Normal), manrope(FontWeight.Medium), manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold), manrope(FontWeight.ExtraBold),
)

private val base = TextStyle(fontFamily = Manrope, color = Nx.Text)

val NxType = Typography(
    displaySmall = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp),
    headlineMedium = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.6).sp),
    headlineSmall = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.4).sp),
    titleLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.3).sp),
    titleMedium = base.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = base.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = base.copy(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = base.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp, color = Nx.Muted),
    labelLarge = base.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = base.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.2.sp),
)

private val scheme = darkColorScheme(
    primary = Nx.Rose,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A1A2A),
    onPrimaryContainer = Nx.RoseSoft,
    secondary = Nx.RoseSoft,
    onSecondary = Nx.Bg,
    secondaryContainer = Color(0x29D0546B),
    onSecondaryContainer = Nx.Text,
    tertiary = Color(0xFF8FB8FF),
    background = Nx.Bg,
    onBackground = Nx.Text,
    surface = Nx.Bg,
    onSurface = Nx.Text,
    surfaceVariant = Nx.Bg3,
    onSurfaceVariant = Nx.Muted,
    surfaceContainerLowest = Nx.Bg,
    surfaceContainerLow = Color(0xFF110E1F),
    surfaceContainer = Nx.Bg2,
    surfaceContainerHigh = Nx.Bg3,
    surfaceContainerHighest = Color(0xFF231E40),
    outline = Nx.Line2,
    outlineVariant = Nx.Line,
    error = Nx.Err,
)

val NxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NocturnaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = NxType, shapes = NxShapes, content = content)
}
