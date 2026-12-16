package cc.skysparkle.nocturna.ui.screens

import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Person
import cc.skysparkle.nocturna.ui.components.pressScale
import kotlin.math.absoluteValue
import androidx.compose.ui.util.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Devlog
import cc.skysparkle.nocturna.data.Game
import cc.skysparkle.nocturna.data.Genre
import cc.skysparkle.nocturna.data.Home
import cc.skysparkle.nocturna.ui.Load
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.Empty
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.GameCard
import cc.skysparkle.nocturna.ui.components.GameRow
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.SectionHeader
import cc.skysparkle.nocturna.ui.components.Stars
import cc.skysparkle.nocturna.ui.components.ago
import cc.skysparkle.nocturna.ui.components.genreName
import cc.skysparkle.nocturna.ui.rememberLoad
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.delay

class DiscoverActions(
    val openGame: (String) -> Unit,
    val openGenre: (String) -> Unit,
    val openBrowse: (sort: String, platform: String) -> Unit,
    val openDevlog: (Int) -> Unit,
    val openDevlogs: () -> Unit,
    val openSearch: () -> Unit,
    val openSettings: () -> Unit,
    val openAccount: () -> Unit = openSettings,
)

@Composable
fun DiscoverScreen(a: DiscoverActions) {
    val app = LocalApp.current!!
    val mature = app.settings.state.value.mature
    val load = rememberLoad(mature) { app.api.home() }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.nocturna.ui.components.SkeletonDiscover()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> app.settings.state.value.let { st -> DiscoverContent(s.value, a, st.avatarUrl.ifBlank { null }, st.displayName.ifBlank { st.username }, st.signedIn) }
    }
}

@Composable
fun DiscoverContent(h: Home, a: DiscoverActions, avatar: String? = null, name: String = "", signedIn: Boolean = false) {
    val tUpdated = stringResource(R.string.updated)
    val tTop = stringResource(R.string.top_rated)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { TopBar(a, avatar, name, signedIn) }
        item { Hello(h, a) }
        if (h.featured.isEmpty() && h.fresh.isEmpty()) {
            item { Empty(stringResource(R.string.empty_games)) }
            return@LazyColumn
        }
        if (h.featured.isNotEmpty()) item { Featured(h.featured, a.openGame) }
        if (h.fresh.isNotEmpty()) item { Shelf(stringResource(R.string.fresh), h.fresh, a.openGame) { a.openBrowse("new", "") } }
        val trending = (h.topRated + h.fresh + h.updated).distinctBy { it.id }.sortedByDescending { it.stats.downloads + it.stats.likes * 3 }.take(10)
        if (trending.size >= 3) item { Portraits(stringResource(R.string.trending), trending, a.openGame) { a.openBrowse("downloads", "") } }
        if (h.android.isNotEmpty()) item { Shelf(stringResource(R.string.for_android), h.android, a.openGame) { a.openBrowse("updated", "android") } }
        val tabs = listOf(
            Triple(tUpdated, h.updated, "updated"),
            Triple(tTop, h.topRated, "rating"),
        ).filter { it.second.isNotEmpty() }
        if (tabs.isNotEmpty()) item { TabbedList(tabs, a) }
        if (h.devlogs.isNotEmpty()) item { LatestUpdate(h.devlogs, a) }
    }
}

@Composable
private fun TopBar(a: DiscoverActions, avatar: String?, name: String, signedIn: Boolean) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_moon), null, tint = Nx.Rose2, modifier = Modifier.size(22.dp))
        Text("Nocturna", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp).weight(1f))
        // аватар справа, как в макете: вход/аккаунт и настройки
        Box(
            Modifier.size(40.dp).clip(CircleShape).border(1.5.dp, if (signedIn) Nx.Rose2 else Nx.Line2, CircleShape).clickable(onClick = a.openAccount),
            contentAlignment = Alignment.Center,
        ) {
            if (signedIn) cc.skysparkle.nocturna.ui.components.Avatar(avatar, name, 36.dp)
            else Icon(Icons.Rounded.Person, stringResource(R.string.account), tint = Nx.Muted, modifier = Modifier.size(22.dp))
        }
    }
}

/** Приветствие с поиском и чипами жанров (по мотивам Gamehaven / Epic mobile) */
@Composable
private fun Hello(h: Home, a: DiscoverActions) {
    Column(Modifier.padding(top = 6.dp)) {
        Text(stringResource(R.string.hello), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 20.dp))
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp).fillMaxWidth().height(52.dp).clip(CircleShape)
                .background(Nx.Bg2).border(1.dp, Nx.Line, CircleShape).clickable(onClick = a.openSearch).padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Nx.Muted, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge, color = Nx.Muted, modifier = Modifier.padding(start = 12.dp).weight(1f))
            Box(Modifier.size(40.dp).clip(CircleShape).background(Nx.Rose.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Tune, stringResource(R.string.filters), tint = Nx.RoseSoft, modifier = Modifier.size(18.dp))
            }
        }
        if (h.genres.isNotEmpty()) LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Chip(stringResource(R.string.all), true) { a.openBrowse("updated", "") } }
            items(h.genres, key = { it.key }) { g -> Chip(genreName(g.key), false) { a.openGenre(g.key) } }
        }
    }
}

@Composable
private fun Chip(t: String, on: Boolean, onClick: () -> Unit) {
    Text(
        t, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Bg else Nx.Text,
        modifier = Modifier.clip(CircleShape).background(if (on) Nx.RoseSoft else Nx.Bg2).border(1.dp, if (on) Nx.RoseSoft else Nx.Line, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
    )
}

/** Высокие вертикальные карточки («Tournaments» в макете Epic) */
@Composable
private fun Portraits(title: String, list: List<Game>, open: (String) -> Unit, more: () -> Unit) {
    Column(Modifier.padding(top = 28.dp)) {
        SectionHeader(title, onMore = more)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(list, key = { it.id }) { g ->
                val src = remember { MutableInteractionSource() }
                Box(
                    Modifier.width(150.dp).aspectRatio(3f / 4.2f).pressScale(src).clip(RoundedCornerShape(22.dp))
                        .border(1.dp, Nx.Line, RoundedCornerShape(22.dp)).clickable(interactionSource = src, indication = ripple()) { open(g.slug) },
                ) {
                    Art(g.coverUrl, Modifier.fillMaxSize(), RoundedCornerShape(22.dp))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .45f to Color.Transparent, 1f to Color(0xEE050505))))
                    Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        Text(g.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (g.stats.rating != null) {
                                Icon(Icons.Rounded.Star, null, tint = Nx.Star, modifier = Modifier.size(12.dp))
                                Text(" " + String.format(java.util.Locale.ROOT, "%.1f", g.stats.rating), style = MaterialTheme.typography.bodySmall, color = Nx.Text)
                            } else Text(genreName(g.genre), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Большая витрина: листается сама, как слайдер на сайте */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Featured(list: List<Game>, open: (String) -> Unit) {
    val pager = rememberPagerState { list.size }
    LaunchedEffect(pager, list.size) {
        if (list.size < 2) return@LaunchedEffect
        while (true) {
            delay(6500)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % list.size)
        }
    }
    Column(Modifier.padding(top = 8.dp)) {
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 12.dp) { i ->
            val g = list[i]
            val src = remember { MutableInteractionSource() }
            Box(
                Modifier.fillMaxWidth().aspectRatio(4f / 3.4f)
                    .graphicsLayer {
                        val off = ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        val k = lerp(1f, .9f, off); scaleX = k; scaleY = k; alpha = lerp(1f, .55f, off)
                    }
                    .pressScale(src, .98f).clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Nx.Line, RoundedCornerShape(24.dp)).clickable(interactionSource = src, indication = ripple()) { open(g.slug) },
            ) {
                Art(g.art, Modifier.fillMaxSize(), RoundedCornerShape(24.dp))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .35f to Color.Transparent, 1f to Color(0xF2050505))))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    Text(stringResource(R.string.top_pick).uppercase(), style = MaterialTheme.typography.labelSmall, color = Nx.RoseSoft)
                    Text(g.title, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    if (g.tagline.isNotBlank()) Text(g.tagline, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Stars(g.stats.rating)
                        Text(
                            listOf(genreName(g.genre), g.developer.displayName).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = Nx.Text.copy(alpha = .75f), maxLines = 1,
                            modifier = Modifier.padding(start = if (g.stats.rating != null) 8.dp else 0.dp),
                        )
                    }
                }
            }
        }
        if (list.size > 1) Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center) {
            repeat(list.size) { i ->
                val on = i == pager.currentPage
                val w by animateDpAsState(if (on) 22.dp else 8.dp, spring(dampingRatio = .7f, stiffness = 500f), label = "dot")
                val c by animateColorAsState(if (on) Nx.Rose2 else Nx.Line2, label = "dotc")
                Box(Modifier.padding(horizontal = 3.dp).height(4.dp).width(w).clip(CircleShape).background(c))
            }
        }
    }
}

@Composable
private fun Shelf(title: String, list: List<Game>, open: (String) -> Unit, more: () -> Unit) {
    Column(Modifier.padding(top = 28.dp)) {
        SectionHeader(title, onMore = more)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(list, key = { it.id }) { g -> GameCard(g, width = 232.dp) { open(g.slug) } }
        }
    }
}

/** Вкладки со списком, как у Steam: «Обновлённые / Лучшие» */
@Composable
private fun TabbedList(tabs: List<Triple<String, List<Game>, String>>, a: DiscoverActions) {
    var sel by remember { mutableIntStateOf(0) }
    Column(Modifier.padding(top = 30.dp)) {
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { i, t ->
                val on = i == sel
                val bg by animateColorAsState(if (on) Nx.Rose.copy(alpha = .16f) else Color.Transparent, label = "tabbg")
                val bd by animateColorAsState(if (on) Nx.Rose2.copy(alpha = .4f) else Nx.Line, label = "tabbd")
                Text(
                    t.first, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Text else Nx.Muted,
                    modifier = Modifier.clip(CircleShape)
                        .background(bg)
                        .border(1.dp, bd, CircleShape)
                        .clickable { sel = i }.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
        AnimatedContent(
            targetState = sel.coerceAtMost(tabs.lastIndex),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 * dir }) togetherWith (fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { -it / 6 * dir }) using SizeTransform(clip = false)
            },
            label = "tabs",
        ) { idx ->
        val (_, list, sort) = tabs[idx]
        Column(Modifier.padding(top = 8.dp)) {
            list.take(5).forEach { g ->
                GameRow(g, onClick = { a.openGame(g.slug) }, trailing = {
                    Text(
                        if (sort == "rating" && g.stats.rating != null) "★ " + String.format(java.util.Locale.ROOT, "%.1f", g.stats.rating) else g.version?.let { "v$it" } ?: ago(g.updatedAt),
                        style = MaterialTheme.typography.labelMedium, color = Nx.Text,
                        modifier = Modifier.clip(CircleShape).background(Nx.Panel2).border(1.dp, Nx.Line, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                })
            }
            Text(
                stringResource(R.string.see_all) + " ›", style = MaterialTheme.typography.labelLarge, color = Nx.Muted,
                modifier = Modifier.padding(horizontal = 12.dp).clip(CircleShape).clickable { a.openBrowse(sort, "") }.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
        }
    }
}

/** Плитки жанров с артом, как у GOG */
@Composable
private fun Genres(list: List<Genre>, open: (String) -> Unit) {
    Column(Modifier.padding(top = 26.dp)) {
        SectionHeader(stringResource(R.string.genres))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(list, key = { it.key }) { g ->
                val src = remember { MutableInteractionSource() }
                Box(
                    Modifier.width(170.dp).aspectRatio(16f / 8f).pressScale(src).clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Nx.Line, RoundedCornerShape(16.dp)).clickable(interactionSource = src, indication = ripple()) { open(g.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    Art(g.artUrl, Modifier.fillMaxSize(), RoundedCornerShape(16.dp))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x40050505), Color(0xC0050505)))))
                    Text(genreName(g.key).uppercase(), style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp))
                }
            }
        }
    }
}

/** Последний девлог крупно: картинка + пункты списка изменений */
@Composable
private fun LatestUpdate(logs: List<Devlog>, a: DiscoverActions) {
    val d = logs.first()
    Column(Modifier.padding(top = 30.dp)) {
        SectionHeader(stringResource(R.string.latest_update), onMore = a.openDevlogs)
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(22.dp)),
        ) {
            Art(d.game.artUrl ?: d.game.coverUrl, Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            Column(Modifier.padding(20.dp)) {
                Text(
                    (listOfNotNull(d.version?.let { "v$it" }, d.game.title).joinToString(" · ")).uppercase(),
                    style = MaterialTheme.typography.labelSmall, color = Nx.RoseSoft,
                )
                Text(d.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 6.dp))
                if (d.points.isNotEmpty()) Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.points.take(4).forEach { p ->
                        Row {
                            Icon(Icons.Rounded.Check, null, tint = Nx.Rose2, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                            Text(p, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f), modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                } else if (d.excerpt.isNotBlank()) Text(d.excerpt, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 4, modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { a.openDevlog(d.id) }, colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) { Text(stringResource(R.string.read_devlog)) }
                    OutlinedButton(onClick = { a.openGame(d.game.slug) }) { Text(stringResource(R.string.open_game), color = Nx.Text) }
                }
                Text(ago(d.createdAt), style = MaterialTheme.typography.bodySmall, color = Nx.Dim, modifier = Modifier.padding(top = 10.dp))
            }
        }
        logs.drop(1).take(3).forEach { l ->
            Row(
                Modifier.fillMaxWidth().clickable { a.openDevlog(l.id) }.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Art(l.game.coverUrl, Modifier.width(72.dp).aspectRatio(16f / 9f), RoundedCornerShape(8.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    Text(l.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(l.game.title, l.version?.let { "v$it" }, ago(l.createdAt)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
