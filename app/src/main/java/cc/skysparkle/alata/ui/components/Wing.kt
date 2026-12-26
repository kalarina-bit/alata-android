package cc.skysparkle.alata.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Region
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.Game
import cc.skysparkle.alata.ui.theme.Nx
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val WING_W = 1000f
private const val WING_H = 1156f
/** Ширина готовой картинки: с запасом для крыла в 230 dp на плотном экране */
private const val BMP_W = 720
/** Перья без игр — цветные, поэтому крыло красиво и при пустом каталоге */
private val COLORS = intArrayOf(0xFF5B4BD6.toInt(), 0xFF2F8F63.toInt(), 0xFFD9641E.toInt(), 0xFFC23A55.toInt(), 0xFF3B82D6.toInt(), 0xFFC79A2A.toInt())

private val paths: List<Path> by lazy { FEATHERS.map { PathParser.createPathFromPathData(it.d) } }
private val regions: List<Region> by lazy {
    val all = Region(0, 0, WING_W.toInt(), WING_H.toInt())
    paths.map { p -> Region().apply { setPath(p, all) } }
}

/** Готовые крылья («Игры» и «Приложения»), чтобы при возврате на вкладку не собирать их заново */
private val cache = LruCache<String, ImageBitmap>(2)
/** В снимках экранов подменяется, чтобы картинка была готова сразу */
internal var wingDispatcher: CoroutineDispatcher = Dispatchers.Default

/**
 * Обложки вписываются в контуры перьев, сверху ложатся тени из рендера: серый 50 % не меняет цвет, темнее — тень, светлее — блик.
 * Режим OVERLAY с тенью внизу и обложками сверху даёт то же, что hard-light на сайте, и есть во всех версиях Android.
 */
private fun drawWing(ctx: Context, covers: Map<Int, Bitmap>): ImageBitmap {
    val w = BMP_W; val h = (BMP_W * WING_H / WING_W).toInt(); val k = w / WING_W
    val feathers = createBitmap(w, h)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    Canvas(feathers).apply {
        scale(k, k)
        FEATHERS.forEachIndexed { i, f ->
            val b = covers[i]
            if (b == null) { paint.shader = null; paint.color = COLORS[i % COLORS.size] }
            else {
                val s = maxOf(f.width / b.width, f.height / b.height)
                val m = Matrix().apply { setScale(s, s); postTranslate(f.left + (f.width - b.width * s) / 2, f.top + (f.height - b.height * s) / 2) }
                paint.color = android.graphics.Color.BLACK
                paint.shader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
            }
            drawPath(paths[i], paint)
        }
    }
    val out = createBitmap(w, h)
    Canvas(out).apply {
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        val shade = BitmapFactory.decodeResource(ctx.resources, R.drawable.wing_shade, BitmapFactory.Options().apply { inScaled = false })
        drawBitmap(shade, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY); drawBitmap(feathers, 0f, 0f, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN); drawBitmap(feathers, 0f, 0f, p)
    }
    return out.asImageBitmap()
}

private suspend fun loadCovers(ctx: Context, slots: Map<Int, Game>): Map<Int, Bitmap> = coroutineScope {
    val loader = SingletonImageLoader.get(ctx)
    slots.map { (i, g) ->
        async {
            val r = withTimeoutOrNull(10_000) { loader.execute(ImageRequest.Builder(ctx).data(g.coverUrl).size(420).allowHardware(false).build()) }
            (r as? SuccessResult)?.image?.toBitmap()?.let { i to it }
        }
    }.awaitAll().filterNotNull().toMap()
}

/** Крыло, в котором каждое перо — игра из каталога. Нажатие на перо открывает игру */
@Composable
fun Wing(games: List<Game>, open: (String) -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val slots = remember(games) {
        games.filter { !it.coverUrl.isNullOrBlank() }.distinctBy { it.id }.take(FEATHERS.size).mapIndexed { n, g -> FEATHER_ORDER[n] to g }.toMap()
    }
    val key = remember(slots) { slots.entries.joinToString { "${it.key}:${it.value.coverUrl}" } }
    var image by remember(key) { mutableStateOf(cache.get(key)) }
    val unfold = remember { Animatable(if (cache.size() == 0) 0f else 1f) }
    LaunchedEffect(key) {
        if (image != null) return@LaunchedEffect
        withContext(wingDispatcher) {
            image = drawWing(ctx, emptyMap()) // пока обложки грузятся — цветные перья
            if (slots.isNotEmpty()) image = drawWing(ctx, loadCovers(ctx, slots))
        }
        image?.let { cache.put(key, it) }
    }
    LaunchedEffect(image != null) { if (image != null) unfold.animateTo(1f, tween(700, easing = CubicBezierEasing(.18f, .9f, .24f, 1f))) }
    var pressed by remember { mutableStateOf<Int?>(null) }
    val current by rememberUpdatedState(slots)
    val tap by rememberUpdatedState(open)
    // верхнее перо под пальцем: перья рисуются снизу вверх, поэтому ищем с конца
    fun hit(x: Float, y: Float, w: Int): Int? { val k = WING_W / w; return regions.indices.reversed().firstOrNull { regions[it].contains((x * k).toInt(), (y * k).toInt()) } }
    val label = stringResource(R.string.wing_label)
    Box(
        modifier.aspectRatio(WING_W / WING_H)
            .semantics {
                contentDescription = label
                customActions = slots.values.map { g -> CustomAccessibilityAction(g.title) { tap(g.slug); true } }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { o -> pressed = hit(o.x, o.y, size.width); tryAwaitRelease(); pressed = null },
                    onTap = { o -> hit(o.x, o.y, size.width)?.let { current[it] }?.let { tap(it.slug) } },
                )
            }
            .graphicsLayer {
                val v = unfold.value
                alpha = v; rotationZ = -16f * (1 - v); scaleX = .8f + .2f * v; scaleY = scaleX
                transformOrigin = TransformOrigin(.2265f, .905f) // корень крыла
            }
            .drawBehind {
                image?.let { drawImage(it, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium) }
                pressed?.takeIf { it in current }?.let { i ->
                    scale(size.width / WING_W, androidx.compose.ui.geometry.Offset.Zero) { drawPath(paths[i].asComposePath(), Nx.Text, style = Stroke(9f)) }
                }
            },
    )
}
