package cc.skysparkle.alata.ui.theme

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.alata.R

/* Цвета — в стиле тёмных страниц itch.io (как тёмная тема сайта): фон #1e1e1e, панели #282828,
   рамки #3a3a3a, текст #e6e6e6, акцент — красный itch.io #fa5c5c */
object Nx {
    val Bg = Color(0xFF1E1E1E)
    val Bg2 = Color(0xFF282828)
    val Bg3 = Color(0xFF323232)
    val Panel = Color(0xFF282828)
    val Panel2 = Color(0xFF323232)
    val Line = Color(0xFF3A3A3A)
    val Line2 = Color(0xFF474747)
    val Text = Color(0xFFE6E6E6)
    val Muted = Color(0xFF959595)
    val Dim = Color(0xFF6E6E6E)
    val Rose = Color(0xFFFA5C5C)
    val Rose2 = Color(0xFFFF7676)
    val RoseSoft = Color(0xFFFF9E9E)
    /** Текст и значки на красном */
    val OnRose = Color.White
    val Ok = Color(0xFF8FD6AD)
    val Warn = Color(0xFFF0D58A)
    val Err = Color(0xFFFF6B6B)
    val Star = Color(0xFFFFC14D)
    /** Плашка «Новинка для вас» */
    val Info = Color(0xFF34A0F2)
}

/** Почти квадратные углы, как на itch.io */
val Pill = RoundedCornerShape(4.dp)

private fun lato(res: Int, w: FontWeight) = Font(res, weight = w)

/** Lato 2 (латиница и кириллица) — шрифт itch.io */
val Lato = FontFamily(
    lato(R.font.lato_regular, FontWeight.Normal), lato(R.font.lato_regular, FontWeight.Medium),
    lato(R.font.lato_bold, FontWeight.SemiBold), lato(R.font.lato_bold, FontWeight.Bold),
    lato(R.font.lato_black, FontWeight.ExtraBold), lato(R.font.lato_black, FontWeight.Black),
)

// цвет текста не задаём: его берут из LocalContentColor (на светлых кнопках он тёмный)
private val base = TextStyle(fontFamily = Lato)

val NxType = Typography(
    displaySmall = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 38.sp),
    headlineMedium = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 32.sp),
    headlineSmall = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = base.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = base.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = base.copy(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = base.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp, color = Nx.Muted),
    labelLarge = base.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = base.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp),
)

private val scheme = darkColorScheme(
    primary = Nx.Rose,
    onPrimary = Nx.OnRose,
    primaryContainer = Color(0xFF3D2427),
    onPrimaryContainer = Nx.RoseSoft,
    secondary = Nx.RoseSoft,
    onSecondary = Nx.Bg,
    secondaryContainer = Color(0xFF3D2427),
    onSecondaryContainer = Nx.Text,
    tertiary = Color(0xFFBDBDBD),
    background = Nx.Bg,
    onBackground = Nx.Text,
    surface = Nx.Bg,
    onSurface = Nx.Text,
    surfaceVariant = Nx.Bg3,
    onSurfaceVariant = Nx.Muted,
    surfaceContainerLowest = Color(0xFF191919),
    surfaceContainerLow = Color(0xFF232323),
    surfaceContainer = Nx.Bg2,
    surfaceContainerHigh = Nx.Bg3,
    surfaceContainerHighest = Color(0xFF3A3A3A),
    outline = Nx.Line2,
    outlineVariant = Nx.Line,
    error = Nx.Err,
)

val NxShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Composable
fun AlataTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = NxType, shapes = NxShapes, content = content)
}
