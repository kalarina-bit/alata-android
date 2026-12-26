package cc.skysparkle.alata.ui.components

import cc.skysparkle.alata.ui.theme.CardShape
import cc.skysparkle.alata.ui.theme.CoverShape
import cc.skysparkle.alata.ui.theme.IconShape
import cc.skysparkle.alata.ui.theme.TagShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalConfiguration

import androidx.compose.runtime.remember
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.ApiException
import cc.skysparkle.alata.data.Game
import cc.skysparkle.alata.ui.theme.Nx
import java.time.Instant
import kotlin.math.roundToInt

/* ---------------- форматирование ---------------- */

fun parseIso(s: String?): Long? = s?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }

fun ago(s: String?): String = parseIso(s)?.let {
    DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
} ?: ""

fun bytes(n: Long?): String {
    if (n == null || n <= 0) return ""
    val u = listOf("B", "KB", "MB", "GB")
    var v = n.toDouble(); var i = 0
    while (v >= 1024 && i < u.lastIndex) { v /= 1024; i++ }
    return if (i == 0) "$n B" else String.format(java.util.Locale.ROOT, if (v < 10) "%.1f %s" else "%.0f %s", v, u[i])
}

fun compact(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.ROOT, "%.1fM", n / 1e6)
    n >= 10_000 -> "${n / 1000}k"
    n >= 1_000 -> String.format(java.util.Locale.ROOT, "%.1fk", n / 1e3)
    else -> n.toString()
}

@Composable
fun genreName(key: String?): String = when (key) {
    null, "" -> ""
    "visual_novel" -> stringResource(R.string.g_visual_novel)
    "rpg" -> stringResource(R.string.g_rpg)
    "sandbox" -> stringResource(R.string.g_sandbox)
    "simulation" -> stringResource(R.string.g_simulation)
    "dating_sim" -> stringResource(R.string.g_dating_sim)
    "adventure" -> stringResource(R.string.g_adventure)
    "action" -> stringResource(R.string.g_action)
    "puzzle" -> stringResource(R.string.g_puzzle)
    "strategy" -> stringResource(R.string.g_strategy)
    "card" -> stringResource(R.string.g_card)
    "platformer" -> stringResource(R.string.g_platformer)
    "management" -> stringResource(R.string.g_management)
    "kinetic_novel" -> stringResource(R.string.g_kinetic_novel)
    "board" -> stringResource(R.string.g_board)
    "arcade" -> stringResource(R.string.g_arcade)
    "shooter" -> stringResource(R.string.g_shooter)
    "fighting" -> stringResource(R.string.g_fighting)
    "rhythm" -> stringResource(R.string.g_rhythm)
    "interactive_fiction" -> stringResource(R.string.g_interactive_fiction)
    "casual" -> stringResource(R.string.g_casual)
    "idle" -> stringResource(R.string.g_idle)
    "racing" -> stringResource(R.string.g_racing)
    "tools" -> stringResource(R.string.c_tools)
    "productivity" -> stringResource(R.string.c_productivity)
    "communication" -> stringResource(R.string.c_communication)
    "social" -> stringResource(R.string.c_social)
    "entertainment" -> stringResource(R.string.c_entertainment)
    "video" -> stringResource(R.string.c_video)
    "music_audio" -> stringResource(R.string.c_music_audio)
    "photography" -> stringResource(R.string.c_photography)
    "art_design" -> stringResource(R.string.c_art_design)
    "personalization" -> stringResource(R.string.c_personalization)
    "education" -> stringResource(R.string.c_education)
    "books" -> stringResource(R.string.c_books)
    "news" -> stringResource(R.string.c_news)
    "lifestyle" -> stringResource(R.string.c_lifestyle)
    "health" -> stringResource(R.string.c_health)
    "finance" -> stringResource(R.string.c_finance)
    "travel" -> stringResource(R.string.c_travel)
    else -> stringResource(R.string.g_other)
}

@Composable
fun statusName(key: String?): String = when (key) {
    "in_dev" -> stringResource(R.string.status_in_dev)
    "completed" -> stringResource(R.string.status_completed)
    "on_hold" -> stringResource(R.string.status_on_hold)
    "abandoned" -> stringResource(R.string.status_abandoned)
    else -> ""
}

@Composable
fun errorText(e: Throwable): String = when {
    e is ApiException && e.status == 429 -> stringResource(R.string.error_rate)
    e is ApiException && e.status == 404 -> e.message ?: ""
    else -> stringResource(R.string.error_network)
}

/* ---------------- базовые элементы ---------------- */

/** Картинка с тёмной подложкой, пока грузится */
@Composable
fun Art(url: String?, modifier: Modifier = Modifier, shape: RoundedCornerShape = CardShape, contentScale: ContentScale = ContentScale.Crop) {
    Box(modifier.clip(shape).background(Nx.Soft)) {
        if (!url.isNullOrBlank()) AsyncImage(model = url, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onMore: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (onMore != null) {
            Row(
                Modifier.clip(Pill).clickable(onClick = onMore).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.see_all), style = MaterialTheme.typography.labelLarge, color = Nx.Muted)
                Icon(Ph.KeyboardArrowRight, null, tint = Nx.Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun Stars(rating: Double?, size: Dp = 13.dp) {
    if (rating == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        val r = (rating * 2).roundToInt() / 2.0
        for (i in 1..5) {
            val icon = when {
                r >= i -> Ph.Star
                r >= i - 0.5 -> Ph.StarHalf
                else -> Ph.StarOutline
            }
            Icon(icon, null, tint = if (r >= i - 0.5) Nx.Star else Nx.Dim, modifier = Modifier.size(size))
        }
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = Color.White, bg: Color = Nx.Scrim, border: Color = Color.Transparent) {
    Text(
        text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = color, maxLines = 1,
        modifier = modifier.clip(Pill).background(bg).border(1.dp, border, Pill).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun PlatformIcons(platforms: List<String>, tint: Color = Nx.Muted, size: Dp = 13.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        platforms.mapNotNull { platformBrand(it) }.forEach { Icon(painterResource(it.icon), null, tint = tint, modifier = Modifier.size(size)) }
    }
}

/* ---------------- карточки игр ---------------- */

/** Подпись карточки как в Google Play: жанр · оценка (или скачивания) */
@Composable
fun cardMeta(g: Game): String {
    val genre = genreName(g.genre).takeIf { g.genre != null && g.genre != "other" && it.isNotBlank() }
    val score = g.stats.rating?.let { String.format(java.util.Locale.ROOT, "%.1f ★", it) } ?: g.stats.downloads.takeIf { it > 0 }?.let { "${compact(it)} ↓" }
    return listOfNotNull(genre ?: g.developer.displayName.ifBlank { null }, score).joinToString(" · ")
}

/**
 * Ячейка как на itch.io: обложка 315×250, название, короткое описание, автор, жанр и оценка.
 * rank — место в топе (номер на обложке); onHide — долгое нажатие открывает «Не интересно».
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCard(g: Game, modifier: Modifier = Modifier, width: Dp? = null, wide: Boolean = false, rank: Int? = null, onHide: (() -> Unit)? = null, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    var menu by remember { mutableStateOf(false) }
    Column(
        (if (width != null) modifier.width(width) else modifier.fillMaxWidth())
            .pressScale(src).clip(CoverShape)
            .combinedClickable(interactionSource = src, indication = ripple(), onClick = onClick, onLongClick = onHide?.let { { menu = true } })
            .padding(bottom = 6.dp),
    ) {
        Box {
            Art(if (wide) g.art else g.coverUrl, Modifier.fillMaxWidth().aspectRatio(if (wide) 16f / 9f else 315f / 250f), CoverShape)
            Row(Modifier.align(Alignment.TopStart).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (rank != null) Badge("$rank", Nx.Ink)
                if (g.explore) Badge(stringResource(R.string.new_for_you), Nx.Info)
                if (g.comingSoon) Badge(stringResource(R.string.coming_soon), Nx.Scrim)
            }
            if (onHide != null) DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = Nx.Panel) {
                DropdownMenuItem(text = { Text(stringResource(R.string.not_interested)) }, leadingIcon = { Icon(Ph.VisibilityOff, null) }, onClick = { menu = false; onHide() })
            }
        }
        Text(g.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        if (g.tagline.isNotBlank()) Text(g.tagline, style = MaterialTheme.typography.bodySmall, color = Nx.Text.copy(alpha = .8f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        Text(g.developer.displayName.ifBlank { g.developer.username }, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        val genre = genreName(g.genre).takeIf { g.genre != null && g.genre != "other" && it.isNotBlank() }
        val score = g.stats.rating?.let { String.format(java.util.Locale.ROOT, "%.1f ★", it) } ?: g.stats.downloads.takeIf { it > 0 }?.let { "${compact(it)} ↓" }
        if (genre != null || score != null) Row(Modifier.fillMaxWidth().padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(genre.orEmpty(), style = MaterialTheme.typography.labelMedium, color = Nx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (score != null) Text(score, style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = Nx.Text)
        }
    }
}

@Composable
private fun Badge(t: String, bg: Color) {
    Text(t, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1,
        modifier = Modifier.background(bg, TagShape).padding(horizontal = 7.dp, vertical = 3.dp))
}

/** Ряд ячеек itch.io, листается вбок (для разделов главной) */
@Composable
fun ItchRow(list: List<Game>, open: (String) -> Unit, ranked: Boolean = false, onHide: ((Game) -> Unit)? = null) {
    val w = if (LocalConfiguration.current.screenWidthDp >= 600) 200.dp else 168.dp
    androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(list, key = { _, g -> g.id }) { i, g ->
            GameCard(g, width = w, rank = if (ranked) i + 1 else null, onHide = onHide?.let { { it(g) } }) { open(g.slug) }
        }
    }
}

/** Строка списка: значок, название, жанр · движок, теги из словаря */
@Composable
fun GameRow(g: Game, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val lang = LocalConfiguration.current.locales[0].language
    Row(
        modifier.fillMaxWidth().pressScale(src, .98f).clip(CardShape).clickable(interactionSource = src, indication = ripple(), onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Art(g.iconUrl ?: g.coverUrl, Modifier.size(64.dp), IconShape)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(g.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(genreName(g.genre), g.engineName.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            if (g.tagNames.isNotEmpty()) Text(
                g.tagNames.take(3).joinToString(" · ") { it.pick(lang) }, style = MaterialTheme.typography.bodySmall, color = Nx.Dim,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
            )
        }
        trailing?.invoke()
    }
}

/** Строка топ-чарта: место, значок, название, автор, жанр · оценка */
@Composable
fun RankRow(g: Game, n: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().pressScale(src, .98f).clip(CardShape).clickable(interactionSource = src, indication = ripple(), onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$n", style = MaterialTheme.typography.titleSmall, color = Nx.Muted, modifier = Modifier.width(26.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Art(g.iconUrl ?: g.coverUrl, Modifier.padding(start = 6.dp).size(56.dp), IconShape)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(g.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(g.developer.displayName, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val genre = genreName(g.genre).takeIf { g.genre != null && g.genre != "other" }
            val score = g.stats.rating?.let { String.format(java.util.Locale.ROOT, "%.1f ★", it) } ?: g.stats.downloads.takeIf { it > 0 }?.let { "${compact(it)} ↓" }
            val meta = listOfNotNull(genre, score).joinToString(" · ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 1)
        }
    }
}

/* ---------------- состояния загрузки ---------------- */

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Nx.Accent, strokeWidth = 3.dp) }
}

@Composable
fun ErrorBox(e: Throwable, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Column(modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Ph.CloudOff, null, tint = Nx.Dim, modifier = Modifier.size(44.dp))
        Text(errorText(e), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(shape = Pill, onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
fun Empty(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        androidx.compose.foundation.Image(painterResource(R.drawable.feather), null, Modifier.height(76.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, fontWeight = FontWeight.Medium)
    }
}
