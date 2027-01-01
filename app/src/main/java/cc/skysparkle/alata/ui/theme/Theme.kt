package cc.skysparkle.alata.ui.theme

import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.alata.R

/** Палитра приложения — та же, что на сайте: лиловый рассвет днём, ночной баклажан вечером, изумруд для действий, барвинок и коралл с обложки */
class Palette(
    val dark: Boolean,
    val bg: Color, val panel: Color, val soft: Color, val line: Color, val line2: Color,
    val text: Color, val muted: Color, val dim: Color,
    val accent: Color, val accentText: Color, val accentSoft: Color, val onAccent: Color,
    val ok: Color, val warn: Color, val err: Color, val star: Color, val info: Color,
    val sec: Color, val onSec: Color, val ter: Color, val onTer: Color, val pri: Color, val onPri: Color, val hi: Color, val field: Color,
)

private val Light = Palette(
    dark = false,
    bg = Color(0xFFECEAF6), panel = Color(0xFFFFFFFF), soft = Color(0xFFE0DCF0), line = Color(0xFFDAD6EB), line2 = Color(0xFFC6C0DE),
    text = Color(0xFF1B1436), muted = Color(0xFF5E577C), dim = Color(0xFF7D7699),
    accent = Color(0xFF0A7A4E), accentText = Color(0xFF07663F), accentSoft = Color(0xFFD3EEDF), onAccent = Color.White,
    ok = Color(0xFF0A7A4E), warn = Color(0xFF7A5200), err = Color(0xFFC22A45), star = Color(0xFFB97A00), info = Color(0xFF5B4BD6),
    sec = Color(0xFFDBE0FF), onSec = Color(0xFF262F6B), ter = Color(0xFFFFDAD3), onTer = Color(0xFF6A2016), pri = Color(0xFFC3EFD6), onPri = Color(0xFF00391F),
    hi = Color(0xFFDEDAF0), field = Color(0xFFF1EFF9),
)

private val Dark = Palette(
    dark = true,
    bg = Color(0xFF110D20), panel = Color(0xFF1C1733), soft = Color(0xFF2B244D), line = Color(0xFF30294F), line2 = Color(0xFF443B6B),
    text = Color(0xFFF0EDFA), muted = Color(0xFFA9A1C6), dim = Color(0xFF857CA6),
    accent = Color(0xFF4FE0A0), accentText = Color(0xFF7FEDBC), accentSoft = Color(0xFF173E36), onAccent = Color(0xFF06251A),
    ok = Color(0xFF7FEDBC), warn = Color(0xFFF5CF82), err = Color(0xFFFF8095), star = Color(0xFFFFC24A), info = Color(0xFF6E5DE0),
    sec = Color(0xFF333C78), onSec = Color(0xFFDFE3FF), ter = Color(0xFF6D3027), onTer = Color(0xFFFFDAD3), pri = Color(0xFF10503A), onPri = Color(0xFFB5F5D3),
    hi = Color(0xFF2C2550), field = Color(0xFF241D41),
)

/** Цвета текущей темы. Меняются вместе с темой, поэтому читать их нужно при рисовании, а не запоминать */
object Nx {
    private var p by mutableStateOf(Dark)
    internal fun use(palette: Palette) { if (p !== palette) p = palette }

    val isDark get() = p.dark
    val Bg get() = p.bg
    /** Карточки и списки */
    val Panel get() = p.panel
    /** Спокойные кнопки, поля поиска, круги под значками */
    val Soft get() = p.soft
    val Line get() = p.line
    val Line2 get() = p.line2
    val Text get() = p.text
    val Muted get() = p.muted
    val Dim get() = p.dim
    /** Главное действие и выбранное */
    val Accent get() = p.accent
    /** Ссылки и текстовые кнопки */
    val AccentText get() = p.accentText
    /** Подложка выбранного */
    val AccentSoft get() = p.accentSoft
    /** Текст и значки на Accent */
    val OnAccent get() = p.onAccent
    val Ok get() = p.ok
    val Warn get() = p.warn
    val Err get() = p.err
    /** Только для звёзд оценки */
    val Star get() = p.star
    /** Плашка «Новинка для вас» */
    val Info get() = p.info
    /** Барвинок: вторые кнопки, выбранные вкладки и чипы */
    val Sec get() = p.sec
    val OnSec get() = p.onSec
    /** Коралл и светлый изумруд — фигуры на главной */
    val Ter get() = p.ter
    val OnTer get() = p.onTer
    val Pri get() = p.pri
    val OnPri get() = p.onPri
    /** Нижняя панель, плашки поверх фона */
    val Hi get() = p.hi
    /** Поля ввода внутри карточек */
    val Field get() = p.field

    /** Поверх картинок цвета не зависят от темы: подложка тёмная, текст белый */
    val Ink = Color(0xFF110D20)
    val Scrim = Color(0xB3110D20)
}

/** Карточки, баннеры, скриншоты */
val CardShape = RoundedCornerShape(24.dp)
/** Обложки в сетке и рядах */
val CoverShape = RoundedCornerShape(20.dp)
/** Значки приложений */
val IconShape = RoundedCornerShape(16.dp)
/** Кнопки, выбранные чипы, строка поиска */
val Pill = RoundedCornerShape(percent = 50)
/** Поля ввода */
val FieldShape = RoundedCornerShape(16.dp)
/** Чипы, пока не выбраны */
val ChipShape = RoundedCornerShape(12.dp)
/** Маленькие пометки */
val TagShape = RoundedCornerShape(8.dp)

/** Строка в группе: у крайних большие углы, между соседями — маленькие */
fun groupShape(first: Boolean, last: Boolean, big: Dp = 24.dp, small: Dp = 6.dp) =
    RoundedCornerShape(if (first) big else small, if (first) big else small, if (last) big else small, if (last) big else small)

/** Google Sans: латиница и кириллица */
val GoogleSans = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal), Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_medium, FontWeight.SemiBold), Font(R.font.google_sans_bold, FontWeight.Bold),
    Font(R.font.google_sans_bold, FontWeight.ExtraBold),
)

/** Только буквы вывески «Alata» */
val LogoFont = FontFamily(Font(R.font.logo, FontWeight.ExtraBold))

/** Пружины Material 3 Expressive: быстрая — для нажатий, обычная — для перемещений */
fun <T> springFast() = spring<T>(dampingRatio = .6f, stiffness = 800f)
fun <T> springMove() = spring<T>(dampingRatio = .8f, stiffness = 380f)

// цвет текста не задаём: его берут из LocalContentColor (на залитых кнопках он другой)
private val base = TextStyle(fontFamily = GoogleSans)
private val head = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.Bold)

private fun type(muted: Color) = Typography(
    displayMedium = head.copy(fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1).sp),
    displaySmall = head.copy(fontSize = 36.sp, lineHeight = 38.sp, letterSpacing = (-.8).sp),
    headlineMedium = head.copy(fontSize = 30.sp, lineHeight = 35.sp, letterSpacing = (-.6).sp),
    headlineSmall = head.copy(fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-.4).sp),
    titleLarge = head.copy(fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = (-.2).sp),
    titleMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    titleSmall = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = base.copy(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = base.copy(fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp, color = muted),
    labelLarge = base.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = base.copy(fontWeight = FontWeight.Medium, fontSize = 12.5.sp, lineHeight = 16.sp),
    labelSmall = base.copy(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 15.sp),
)

private fun scheme(c: Palette) = (if (c.dark) darkColorScheme() else lightColorScheme()).copy(
    primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.pri, onPrimaryContainer = c.onPri,
    secondary = c.onSec, onSecondary = c.sec, secondaryContainer = c.sec, onSecondaryContainer = c.onSec,
    tertiary = c.onTer, onTertiary = c.ter, tertiaryContainer = c.ter, onTertiaryContainer = c.onTer,
    background = c.bg, onBackground = c.text, surface = c.bg, onSurface = c.text, surfaceVariant = c.soft, onSurfaceVariant = c.muted,
    surfaceTint = c.accent, inverseSurface = c.text, inverseOnSurface = c.bg,
    surfaceContainerLowest = c.bg, surfaceContainerLow = c.panel, surfaceContainer = c.panel, surfaceContainerHigh = c.panel, surfaceContainerHighest = c.soft,
    outline = c.line2, outlineVariant = c.line, error = c.err, onError = if (c.dark) c.bg else Color.White,
)

private val shapes = Shapes(extraSmall = TagShape, small = ChipShape, medium = FieldShape, large = CardShape, extraLarge = RoundedCornerShape(28.dp))

/** mode: system — как в телефоне, light, dark */
@Composable
fun isDarkTheme(mode: String): Boolean = when (mode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }

@Composable
fun AlataTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) Dark else Light
    Nx.use(c)
    MaterialTheme(colorScheme = remember(c) { scheme(c) }, typography = remember(c) { type(c.muted) }, shapes = shapes, content = content)
}
