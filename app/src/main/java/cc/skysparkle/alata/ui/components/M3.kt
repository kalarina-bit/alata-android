package cc.skysparkle.alata.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.ui.theme.FieldShape
import cc.skysparkle.alata.ui.theme.Figures
import cc.skysparkle.alata.ui.theme.MorphShape
import cc.skysparkle.alata.ui.theme.Nx
import cc.skysparkle.alata.ui.theme.ShapePoints
import cc.skysparkle.alata.ui.theme.springFast
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/* Material 3 Expressive, как на сайте: пилюли, у которых под пальцем собираются углы, живые фигуры и волна загрузки */

/** Скругление, которое меняется плавно. full — половина высоты, сколько бы её ни было */
private class CornerShape(private val rest: Dp, private val pressed: Dp, private val k: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val half = size.minDimension / 2
        val a = if (rest == Full) half else min(rest.toPx(), half)
        val r = (a + (min(pressed.toPx(), half) - a) * k).coerceIn(0f, half)
        Outline.Rounded(androidx.compose.ui.geometry.RoundRect(size.toRect(), androidx.compose.ui.geometry.CornerRadius(r)))
    }
    override fun equals(other: Any?) = other is CornerShape && other.rest == rest && other.pressed == pressed && other.k == k
    override fun hashCode() = (rest.hashCode() * 31 + pressed.hashCode()) * 31 + k.hashCode()
}

/** Полное скругление — пилюля */
val Full = 999.dp

/** Нажимаемая плашка: под пальцем углы собираются. rest — скругление в покое, pressed — под пальцем */
fun Modifier.tap(color: Color, rest: Dp = Full, pressed: Dp = 10.dp, enabled: Boolean = true, role: Role? = Role.Button, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val k by animateFloatAsState(if (down) 1f else 0f, springFast(), label = "corner")
    clip(CornerShape(rest, pressed, k)).background(color).clickable(src, ripple(), enabled = enabled, role = role, onClick = onClick)
}

enum class Tone { Accent, Tonal, Plain, Danger }

/** Кнопка: изумрудная, барвинковая или просто текст */
@Composable
fun Btn(
    onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.Accent, enabled: Boolean = true, height: Dp = 44.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val bg = when (tone) { Tone.Accent -> Nx.Accent; Tone.Tonal -> Nx.Sec; Tone.Danger -> Nx.Err.copy(alpha = .14f); Tone.Plain -> Color.Transparent }
    val fg = when (tone) { Tone.Accent -> Nx.OnAccent; Tone.Tonal -> Nx.OnSec; Tone.Danger -> Nx.Err; Tone.Plain -> Nx.AccentText }
    CompositionLocalProvider(LocalContentColor provides if (enabled) fg else Nx.Dim) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge.let { if (height >= 52.dp) it.copy(fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp)) else it }) {
            Row(
                modifier.defaultMinSize(minWidth = 48.dp, minHeight = height).tap(if (enabled) bg else if (tone == Tone.Plain) bg else Nx.Hi, pressed = height * .22f, enabled = enabled, onClick = onClick)
                    .padding(horizontal = if (tone == Tone.Plain) 14.dp else if (height >= 52.dp) 26.dp else 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, content = content,
            )
        }
    }
}

/** Маленькая кнопка с текстом */
@Composable
fun TextBtn(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Tonal, enabled: Boolean = true, height: Dp = 40.dp, onClick: () -> Unit) =
    Btn(onClick, modifier, tone, enabled, height) { Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }

/** Выбор одного из нескольких: выбранный — пилюля, остальные — со скромными углами */
@Composable
fun Choice(text: String, on: Boolean, modifier: Modifier = Modifier, icon: ImageVector? = null, onPanel: Boolean = false, onClick: () -> Unit) {
    val r by animateFloatAsState(if (on) 20f else 12f, springFast(), label = "chip")
    val bg by animateColorAsState(if (on) Nx.Sec else if (onPanel) Nx.Field else Nx.Panel, label = "chipbg")
    Row(
        modifier.height(40.dp).tap(bg, rest = r.dp, pressed = 8.dp, onClick = onClick).semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) Icon(icon, null, tint = if (on) Nx.OnSec else Nx.AccentText, modifier = Modifier.padding(end = 8.dp).size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.OnSec else Nx.Text, maxLines = 1)
    }
}

/** Переключатель из двух-трёх частей во всю ширину: части срастаются, выбранная — пилюля. tonal — для второго, менее важного выбора на том же экране */
@Composable
fun Segments(items: List<String>, selected: Int, modifier: Modifier = Modifier, tonal: Boolean = false, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        items.forEachIndexed { i, t ->
            val on = i == selected
            val k by animateFloatAsState(if (on) 1f else 0f, springFast(), label = "seg")
            val bg by animateColorAsState(if (!on) Nx.Hi else if (tonal) Nx.Sec else Nx.Accent, label = "segbg")
            val fg by animateColorAsState(if (!on) Nx.Text else if (tonal) Nx.OnSec else Nx.OnAccent, label = "segfg")
            val inner = (8 + 16 * k.coerceIn(0f, 1f)).dp
            val shape = androidx.compose.foundation.shape.RoundedCornerShape(if (i == 0) 24.dp else inner, if (i == items.lastIndex) 24.dp else inner, if (i == items.lastIndex) 24.dp else inner, if (i == 0) 24.dp else inner)
            Box(
                Modifier.weight(1f).height(48.dp).clip(shape).background(bg).clickable(role = Role.Tab) { onSelect(i) }
                    .semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on },
                contentAlignment = Alignment.Center,
            ) { Text(t, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp)) }
        }
    }
}

/* ---------- фигуры ---------- */

private val RAIL = listOf(Figures.Cookie12 to Figures.Clover, Figures.Clover to Figures.Cookie9, Figures.Penta to Figures.Sunny, Figures.Sunny to Figures.Square, Figures.Cookie7 to Figures.Cookie12)

/** Раздел на главной: значок в фигуре и подпись. Под пальцем фигура перетекает в соседнюю */
@Composable
fun FigureLink(text: String, icon: ImageVector, n: Int, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val k by animateFloatAsState(if (down) 1f else 0f, springFast(), label = "figure")
    val (a, b) = RAIL[n % RAIL.size]
    val (bg, fg) = when (n % 3) { 0 -> Nx.Sec to Nx.OnSec; 1 -> Nx.Ter to Nx.OnTer; else -> Nx.Pri to Nx.OnPri }
    Column(
        // при крупном шрифте в системе колонка шире, чтобы слова не рвались
        Modifier.width((84 * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).dp).clickable(src, indication = null, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(MorphShape(a, b, k)).background(bg), contentAlignment = Alignment.Center) { Icon(icon, null, tint = fg, modifier = Modifier.size(26.dp)) }
        Text(text, style = MaterialTheme.typography.labelMedium, color = Nx.Text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
    }
}

private val LOAD: List<ShapePoints> = listOf(Figures.Sunny, Figures.Cookie9, Figures.Penta, Figures.Oval, Figures.Clover, Figures.Cookie6, Figures.Circle)

/** Ожидание: фигура вращается и перетекает из одной в другую */
@Composable
fun ShapeLoader(modifier: Modifier = Modifier, size: Dp = 48.dp, color: Color = Nx.Accent) {
    val t = rememberInfiniteTransition(label = "load")
    val at by t.animateFloat(0f, LOAD.size.toFloat(), infiniteRepeatable(tween(650 * LOAD.size, easing = LinearEasing), RepeatMode.Restart), label = "step")
    val path = remember { Path() }
    Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val i = at.toInt().coerceIn(0, LOAD.lastIndex)
        // фигура держится и быстро перетекает в следующую
        val f = ((at - i - .45f) / .55f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        rotate(at / LOAD.size * 720f) { drawPath(MorphShape(LOAD[i], LOAD[(i + 1) % LOAD.size], f).path(this.size, path), color) }
    }
}

/** Ход загрузки волной: готовая часть — волна, остальное — ровная линия. progress = null — сколько осталось, неизвестно */
@Composable
fun WaveProgress(progress: Float?, modifier: Modifier = Modifier, color: Color = Nx.Accent, track: Color = Nx.Hi) {
    val t = rememberInfiniteTransition(label = "wave")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    val sweep by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart), label = "sweep")
    val p by animateFloatAsState(progress ?: 0f, tween(500), label = "p")
    val path = remember { Path() }
    Canvas(modifier.fillMaxWidth().height(14.dp).semantics { progressBarRangeInfo = if (progress == null) ProgressBarRangeInfo.Indeterminate else ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) }) {
        val w = 4.dp.toPx(); val cy = size.height / 2; val len = 34.dp.toPx(); val gap = 6.dp.toPx() + w
        val x0 = w / 2; val x1 = size.width - w / 2; val span = x1 - x0
        val from = if (progress == null) x0 + span * (sweep * 1.5f - .5f).coerceIn(0f, 1f) else x0
        val to = if (progress == null) x0 + span * (sweep * 1.5f).coerceIn(0f, 1f) else x0 + span * p.coerceIn(0f, 1f)
        // у начала и конца волна успокаивается
        val amp = 3.dp.toPx() * if (progress == null) 1f else (min(p, 1f - p) / .08f).coerceIn(0f, 1f)
        if (to + gap < x1) drawLine(track, Offset(to + gap, cy), Offset(x1, cy), w, StrokeCap.Round)
        if (from - gap > x0) drawLine(track, Offset(x0, cy), Offset(from - gap, cy), w, StrokeCap.Round)
        if (to > from) {
            path.reset()
            var x = from; var first = true
            val step = 2.dp.toPx()
            while (true) {
                val y = cy + amp * sin((x / len - phase) * 2 * PI).toFloat()
                if (first) path.moveTo(x, y) else path.lineTo(x, y)
                first = false
                if (x >= to) break
                x = min(x + step, to)
            }
            drawPath(path, color, style = Stroke(w, cap = StrokeCap.Round))
        }
    }
}

/** Цвета поля поиска: мягкая подложка без рамки, рамка — только когда печатают */
@Composable
fun fieldColors(container: Color = Nx.Panel) = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = container, focusedContainerColor = container, unfocusedBorderColor = Color.Transparent, focusedBorderColor = Nx.Accent, cursorColor = Nx.Accent,
    focusedPlaceholderColor = Nx.Muted, unfocusedPlaceholderColor = Nx.Muted,
)

/** Поле ввода: подпись внутри, вместо черты снизу — рамка у того поля, в котором печатают. container — чем залито */
@Composable
fun InputField(
    value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, label: String? = null, placeholder: String? = null, container: Color = Nx.Panel,
    support: String? = null, isError: Boolean = false, singleLine: Boolean = true, minLines: Int = 1, maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    trailing: (@Composable () -> Unit)? = null, visual: VisualTransformation = VisualTransformation.None, textStyle: TextStyle = LocalTextStyle.current,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val ring by animateColorAsState(if (isError) Nx.Err else if (focused) Nx.Accent else Color.Transparent, label = "ring")
    Column(modifier.fillMaxWidth()) {
        TextField(
            value, onChange, label = label?.let { { Text(it) } }, placeholder = placeholder?.let { { Text(it) } }, trailingIcon = trailing, isError = isError,
            singleLine = singleLine, minLines = minLines, maxLines = maxLines, visualTransformation = visual, textStyle = textStyle,
            keyboardOptions = keyboard, keyboardActions = actions, interactionSource = src, shape = FieldShape,
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = container, focusedContainerColor = container, errorContainerColor = container, disabledContainerColor = container,
                unfocusedIndicatorColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent,
                focusedLabelColor = Nx.AccentText, unfocusedLabelColor = Nx.Muted, cursorColor = Nx.Accent, focusedPlaceholderColor = Nx.Muted, unfocusedPlaceholderColor = Nx.Muted,
            ),
            modifier = Modifier.fillMaxWidth().border(2.dp, ring, FieldShape),
        )
        if (support != null) Text(support, style = MaterialTheme.typography.bodySmall, color = if (isError) Nx.Err else Nx.Muted, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp))
    }
}
