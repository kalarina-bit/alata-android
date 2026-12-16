package cc.skysparkle.nocturna.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarHalf
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.ApiException
import cc.skysparkle.nocturna.data.Game
import cc.skysparkle.nocturna.ui.theme.Nx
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
fun Art(url: String?, modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(14.dp), contentScale: ContentScale = ContentScale.Crop) {
    Box(modifier.clip(shape).background(Brush.linearGradient(listOf(Nx.Bg3, Color(0xFF241C3F))))) {
        if (!url.isNullOrBlank()) AsyncImage(model = url, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onMore: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (onMore != null) {
            Row(
                Modifier.clip(CircleShape).clickable(onClick = onMore).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.see_all), style = MaterialTheme.typography.labelLarge, color = Nx.Muted)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Nx.Muted, modifier = Modifier.size(18.dp))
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
                r >= i -> Icons.Rounded.Star
                r >= i - 0.5 -> Icons.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            }
            Icon(icon, null, tint = if (r >= i - 0.5) Nx.Star else Nx.Dim, modifier = Modifier.size(size))
        }
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = Nx.Text, bg: Color = Color(0xB30D0B17), border: Color = Nx.Line2) {
    Text(
        text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = color, maxLines = 1,
        modifier = modifier.clip(CircleShape).background(bg).border(1.dp, border, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun PlatformIcons(platforms: List<String>, tint: Color = Nx.Muted, size: Dp = 13.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        platforms.mapNotNull { platformBrand(it) }.forEach { Icon(painterResource(it.icon), null, tint = tint, modifier = Modifier.size(size)) }
    }
}

/* ---------------- карточки игр ---------------- */

/** Карточка как на сайте: обложка 16:9, движок, 18+, название, разработчик · версия, рейтинг/лайки, платформы */
@Composable
fun GameCard(g: Game, modifier: Modifier = Modifier, width: Dp? = null, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Column(
        (if (width != null) modifier.width(width) else modifier.fillMaxWidth())
            .pressScale(src).clip(RoundedCornerShape(16.dp)).clickable(interactionSource = src, indication = ripple(), onClick = onClick).padding(bottom = 6.dp),
    ) {
        Box {
            Art(g.coverUrl, Modifier.fillMaxWidth().aspectRatio(16f / 9f).border(1.dp, Nx.Line, RoundedCornerShape(14.dp)))
            Row(Modifier.padding(8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                g.engineName?.takeIf { it.isNotBlank() && g.engine != "other" }?.let { Pill(it) }
                Spacer(Modifier.weight(1f))
                if (g.mature) Pill(stringResource(R.string.mature), color = Nx.RoseSoft, border = Nx.Rose.copy(alpha = .5f))
            }
        }
        Text(g.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp, top = 9.dp))
        Text(
            listOfNotNull(g.developer.displayName.ifBlank { null }, g.version?.let { "v$it" }).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp),
        )
        Row(Modifier.padding(start = 2.dp, top = 6.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (g.stats.rating != null) Stars(g.stats.rating, 12.dp) else {
                Icon(Icons.Rounded.Favorite, null, tint = Nx.Dim, modifier = Modifier.size(12.dp))
                Text(" ${compact(g.stats.likes)}", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(10.dp))
            Icon(Icons.Rounded.Download, null, tint = Nx.Dim, modifier = Modifier.size(12.dp))
            Text(" ${compact(g.stats.downloads)}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.weight(1f))
            PlatformIcons(g.platforms, tint = Nx.Dim, size = 12.dp)
        }
    }
}

/** Строка списка (вкладки, каталог в виде списка): маленькая обложка, название, жанр · движок, теги */
@Composable
fun GameRow(g: Game, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().pressScale(src, .98f).clip(RoundedCornerShape(14.dp)).clickable(interactionSource = src, indication = ripple(), onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Art(g.coverUrl, Modifier.size(64.dp).border(1.dp, Nx.Line, RoundedCornerShape(16.dp)), RoundedCornerShape(16.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(g.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(genreName(g.genre), g.engineName.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            if (g.tags.isNotEmpty()) Text(
                g.tags.take(3).joinToString("  ") { "#$it" }, style = MaterialTheme.typography.bodySmall, color = Nx.RoseSoft.copy(alpha = .85f),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
            )
        }
        trailing?.invoke()
    }
}

/* ---------------- состояния загрузки ---------------- */

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Nx.Rose2, strokeWidth = 3.dp) }
}

@Composable
fun ErrorBox(e: Throwable, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Column(modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.CloudOff, null, tint = Nx.Dim, modifier = Modifier.size(44.dp))
        Text(errorText(e), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
fun Empty(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, fontWeight = FontWeight.Medium)
    }
}
