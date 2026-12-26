package cc.skysparkle.alata.ui.components

import cc.skysparkle.alata.ui.theme.CardShape
import cc.skysparkle.alata.ui.theme.CoverShape
import cc.skysparkle.alata.ui.theme.IconShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.Game
import cc.skysparkle.alata.ui.theme.Nx

/* Блоки витрины по образцу Google Play */

/** Оценка: «4.4 ★» */
@Composable
fun RatingPill(rating: Double?, modifier: Modifier = Modifier) {
    if (rating == null) return
    Text(
        String.format(java.util.Locale.ROOT, "%.1f ★", rating), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Nx.Text, modifier = modifier,
    )
}

/** «Жанр • тег • тег», как подпись под приложением в Play */
@Composable
fun playSubtitle(g: Game): String {
    val lang = LocalConfiguration.current.locales[0].language
    val genre = genreName(g.genre).takeIf { g.genre != null && g.genre != "other" && it.isNotBlank() }
    return (listOfNotNull(genre) + g.tagNames.take(2).map { it.pick(lang) }).joinToString(" • ").ifBlank { g.developer.displayName }
}

/** Заголовок раздела: название, подпись и круглая стрелка справа */
@Composable
fun PlayHeader(title: String, subtitle: String? = null, onMore: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (onMore != null) Modifier.clickable(onClick = onMore) else Modifier).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 2.dp))
        }
        if (onMore != null) Box(Modifier.padding(start = 12.dp).size(38.dp).clip(Pill).background(Nx.Panel), contentAlignment = Alignment.Center) {
            Icon(Ph.ArrowForward, stringResource(R.string.see_all), tint = Nx.Text, modifier = Modifier.size(20.dp))
        }
    }
}

/** Строка приложения: значок, название, «жанр • теги», оценка */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayListItem(g: Game, modifier: Modifier = Modifier, rank: Int? = null, onHide: (() -> Unit)? = null, onClick: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().clip(CardShape)
                .combinedClickable(onClick = onClick, onLongClick = onHide?.let { { menu = true } }).padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // первому месту — лавровый венок
            if (rank != null) Box(Modifier.padding(end = 10.dp).size(34.dp), contentAlignment = Alignment.Center) {
                if (rank == 1) Image(painterResource(R.drawable.wreath), null, Modifier.fillMaxSize())
                Text("$rank", style = MaterialTheme.typography.titleSmall, color = if (rank == 1) Nx.Text else Nx.Muted)
            }
            Art(g.iconUrl ?: g.coverUrl, Modifier.size(56.dp), IconShape)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(g.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(playSubtitle(g), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                RatingPill(g.stats.rating, Modifier.padding(top = 4.dp))
            }
        }
        if (onHide != null) HideMenu(menu, { menu = false }, onHide)
    }
}



/** Большая карточка-событие: картинка с подписью и строка игры с кнопкой (как «Events happening now») */
@Composable
fun PlayFeatureRow(list: List<Game>, open: (String) -> Unit, action: String) {
    val w = (LocalConfiguration.current.screenWidthDp * .88f).coerceAtMost(560f).dp
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(list, key = { it.id }) { g ->
            val src = remember { MutableInteractionSource() }
            Column(
                Modifier.width(w).pressScale(src, .985f).clip(CardShape).background(Nx.Panel)
                    .clickable(interactionSource = src, indication = ripple()) { open(g.slug) },
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 8.4f)) {
                    Art(g.art, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .4f to Color.Transparent, 1f to Nx.Ink.copy(alpha = .86f))))
                    Text(
                        g.tagline.ifBlank { g.title }, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 14.dp),
                    )
                }
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Art(g.iconUrl ?: g.coverUrl, Modifier.size(52.dp), IconShape)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(g.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(g.developer.displayName, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        RatingPill(g.stats.rating, Modifier.padding(top = 3.dp))
                    }
                    Text(
                        action, style = MaterialTheme.typography.labelLarge, color = Nx.Text,
                        modifier = Modifier.clip(Pill).background(Nx.Soft).padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

/** Чип-ссылка со значком (ряд «Top charts · Premium · Kids» и жанры) */
@Composable
fun PlayChip(text: String, icon: ImageVector?, onClick: () -> Unit) {
    Row(
        Modifier.height(40.dp).clip(Pill).background(Nx.Panel)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, tint = Nx.AccentText, modifier = Modifier.padding(end = 8.dp).size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Плитка «Обзор игр»: название слева, значок справа */
@Composable
fun ExploreTile(text: String, icon: ImageVector, modifier: Modifier = Modifier, height: Dp = 64.dp, onClick: () -> Unit) {
    Row(
        modifier.height(height).clip(CoverShape).background(Nx.Panel).clickable(onClick = onClick).padding(start = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(icon, null, tint = Nx.AccentText, modifier = Modifier.padding(start = 6.dp).size(24.dp))
    }
}

@Composable
private fun HideMenu(open: Boolean, dismiss: () -> Unit, onHide: () -> Unit) {
    DropdownMenu(open, onDismissRequest = dismiss, containerColor = Nx.Panel) {
        DropdownMenuItem(text = { Text(stringResource(R.string.not_interested)) }, leadingIcon = { Icon(Ph.VisibilityOff, null) }, onClick = { dismiss(); onHide() })
    }
}
