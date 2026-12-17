package cc.skysparkle.nocturna.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Devlog
import cc.skysparkle.nocturna.data.Game
import cc.skysparkle.nocturna.data.Genre
import cc.skysparkle.nocturna.data.Home
import cc.skysparkle.nocturna.data.TagGroup
import cc.skysparkle.nocturna.ui.Load
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.Empty
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.GameCard
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.RankRow
import cc.skysparkle.nocturna.ui.components.ago
import cc.skysparkle.nocturna.ui.components.genreName
import cc.skysparkle.nocturna.ui.components.pressScale
import cc.skysparkle.nocturna.ui.rememberLoad
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

class DiscoverActions(
    val openGame: (String) -> Unit,
    val openGenre: (String) -> Unit,
    val openBrowse: (sort: String, platform: String) -> Unit,
    val openDevlog: (Int) -> Unit,
    val openDevlogs: () -> Unit,
    val openSearch: () -> Unit,
    val openSettings: () -> Unit,
    val openAccount: () -> Unit = openSettings,
    val openTag: (String) -> Unit = {},
)

/** Вкладки витрины, как в Google Play: Для вас · Топ-чарты · Новое · Жанры */
enum class StoreTab { ForYou, Top, Genres }

@Composable
fun DiscoverScreen(a: DiscoverActions) {
    val app = LocalApp.current!!
    val st = app.settings.state.value
    var tab by rememberSaveable { mutableStateOf(StoreTab.ForYou) }
    Column(Modifier.fillMaxSize()) {
        StoreHeader(a, st.avatarUrl.ifBlank { null }, st.displayName.ifBlank { st.username }, st.signedIn, tab) { tab = it }
        AnimatedContent(tab, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, label = "storeTab") { t ->
            when (t) {
                StoreTab.ForYou -> ForYouTab(a)
                StoreTab.Top -> TopTab(a)
                StoreTab.Genres -> GenresTab(a)
            }
        }
    }
}

/** Включить/выключить рекомендации: на сервере для аккаунта, у гостя — новый id установки при выключении */
suspend fun enableRecs(app: cc.skysparkle.nocturna.NocturnaApp, on: Boolean) {
    if (app.settings.state.value.signedIn) runCatching { app.api.setRecommendations(on) }
    else if (!on) app.settings.ensureClientId(reset = true)
    app.settings.setPersonalized(on)
    app.api.clearCache()
}

@Composable
private fun ForYouTab(a: DiscoverActions) {
    val app = LocalApp.current!!
    val st = app.settings.state.value
    val load = rememberLoad(st.mature, st.token, st.personalized) { app.api.home() }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.nocturna.ui.components.SkeletonDiscover()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> {
            val scope = rememberCoroutineScope()
            DiscoverContent(s.value, a, onHide = { g -> scope.launch { app.api.event(g.slug, "hide") } },
                askRecs = !st.personalized, enableRecs = { scope.launch { enableRecs(app, true) } })
        }
    }
}

/** Содержимое «Для вас»; onHide — «Не интересно» в персональной подборке */
@Composable
fun DiscoverContent(h: Home, a: DiscoverActions, onHide: (Game) -> Unit = {}, askRecs: Boolean = false, enableRecs: () -> Unit = {}) {
    val hidden = remember(h) { mutableStateListOf<Int>() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        if (askRecs) item(key = "ask-recs") { RecsPrompt(enableRecs) }
        if (h.featured.isEmpty() && h.fresh.isEmpty()) {
            item { Empty(stringResource(R.string.empty_games)) }
            return@LazyColumn
        }
        if (h.featured.isNotEmpty()) item {
            Shelf(stringResource(R.string.editors_choice), h.featured, a.openGame, wide = true) { a.openBrowse("rating", "") }
        }
        val recs = h.forYou.filter { it.id !in hidden }
        if (recs.isNotEmpty()) item {
            Shelf(
                stringResource(if (h.personal) R.string.recommended_for_you else R.string.popular_now), recs, a.openGame,
                onHide = if (h.personal) { g -> hidden += g.id; onHide(g) } else null,
            )
        }
        h.because.forEach { b ->
            item(key = "because-${b.seed.slug}") { Shelf(stringResource(R.string.because_you_liked, b.seed.title), b.games, a.openGame) { a.openGame(b.seed.slug) } }
        }
        if (h.topCharts.size >= 3) item { ChartPreview(h.topCharts, a.openGame) }
        if (h.genres.isNotEmpty()) item { GenreChips(h.genres, a.openGenre) }
        if (h.fresh.isNotEmpty()) item { Shelf(stringResource(R.string.new_games), h.fresh, a.openGame) { a.openBrowse("new", "") } }
        if (h.updated.isNotEmpty()) item { Shelf(stringResource(R.string.recently_updated), h.updated, a.openGame) { a.openBrowse("updated", "") } }
        if (h.android.isNotEmpty()) item { Shelf(stringResource(R.string.for_android), h.android, a.openGame) { a.openBrowse("updated", "android") } }
        if (h.devlogs.isNotEmpty()) item { Devlogs(h.devlogs, a) }
    }
}

/** Шапка витрины: логотип, поиск, аккаунт и вкладки */
@Composable
fun StoreHeader(a: DiscoverActions, avatar: String?, name: String, signedIn: Boolean, tab: StoreTab, onTab: (StoreTab) -> Unit) {
    TopBar(a, avatar, name, signedIn)
    StoreTabs(tab, onTab = onTab, onNew = { a.openBrowse("new", "") })
}

/** Приглашение включить личные рекомендации (по умолчанию выключены) */
@Composable
private fun RecsPrompt(enable: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp).padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = Nx.Text, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(stringResource(R.string.recs_prompt_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.recs_prompt_text), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
        }
        Text(
            stringResource(R.string.turn_on), style = MaterialTheme.typography.labelLarge, color = Nx.Bg,
            modifier = Modifier.clip(CircleShape).background(Nx.Rose).clickable(onClick = enable).padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun TopBar(a: DiscoverActions, avatar: String?, name: String, signedIn: Boolean) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_moon), null, tint = Nx.Rose2, modifier = Modifier.size(22.dp))
        Text("Nocturna", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp).weight(1f))
        IconButton(onClick = a.openSearch) { Icon(Icons.Rounded.Search, stringResource(R.string.search_hint), tint = Nx.Text) }
        Box(
            Modifier.padding(start = 4.dp).size(38.dp).clip(CircleShape).border(1.dp, if (signedIn) Nx.Rose2 else Nx.Line2, CircleShape).clickable(onClick = a.openAccount),
            contentAlignment = Alignment.Center,
        ) {
            if (signedIn) cc.skysparkle.nocturna.ui.components.Avatar(avatar, name, 34.dp)
            else Icon(Icons.Rounded.Person, stringResource(R.string.account), tint = Nx.Muted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun StoreTabs(tab: StoreTab, onTab: (StoreTab) -> Unit, onNew: () -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item { TabChip(stringResource(R.string.tab_for_you), tab == StoreTab.ForYou) { onTab(StoreTab.ForYou) } }
        item { TabChip(stringResource(R.string.tab_top), tab == StoreTab.Top) { onTab(StoreTab.Top) } }
        item { TabChip(stringResource(R.string.tab_new), false, onNew) }
        item { TabChip(stringResource(R.string.tab_genres), tab == StoreTab.Genres) { onTab(StoreTab.Genres) } }
    }
}

@Composable
fun TabChip(t: String, on: Boolean, onClick: () -> Unit) {
    Text(
        t, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Bg else Nx.Muted,
        modifier = Modifier.clip(CircleShape).background(if (on) Nx.Rose else Color.Transparent)
            .border(1.dp, if (on) Nx.Rose else Nx.Line, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Заголовок ряда: название со стрелкой (нажатие — «все»), как в Google Play */
@Composable
private fun RowTitle(title: String, note: String? = null, more: (() -> Unit)?) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).then(if (more != null) Modifier.clickable(onClick = more) else Modifier).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (more != null) Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Nx.Muted, modifier = Modifier.padding(start = 8.dp).size(18.dp))
        }
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = Nx.Dim)
    }
}

@Composable
private fun Shelf(
    title: String, list: List<Game>, open: (String) -> Unit, wide: Boolean = false, note: String? = null,
    onHide: ((Game) -> Unit)? = null, more: (() -> Unit)? = null,
) {
    Column(Modifier.padding(top = 22.dp)) {
        RowTitle(title, note, more)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(list, key = { it.id }) { g ->
                GameCard(g, width = if (wide) 290.dp else 156.dp, wide = wide, onHide = onHide?.let { { it(g) } }, modifier = Modifier.animateItem()) { open(g.slug) }
            }
        }
    }
}

/** Топ-чарт: колонки по три строки, листаются вбок */
@Composable
private fun ChartPreview(list: List<Game>, open: (String) -> Unit) {
    val w = (LocalConfiguration.current.screenWidthDp * .86f).dp
    Column(Modifier.padding(top = 22.dp)) {
        RowTitle(stringResource(R.string.top_charts), more = null)
        LazyRow(contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.padding(top = 6.dp)) {
            itemsIndexed(list.chunked(3)) { col, chunk ->
                Column(Modifier.width(w)) { chunk.forEachIndexed { i, g -> RankRow(g, col * 3 + i + 1) { open(g.slug) } } }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreChips(list: List<Genre>, open: (String) -> Unit) {
    Column(Modifier.padding(top = 22.dp)) {
        RowTitle(stringResource(R.string.genres), more = null)
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(list, key = { it.key }) { g ->
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, Nx.Line2, RoundedCornerShape(12.dp)).clickable { open(g.key) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(genreIcon(g.key), null, tint = Nx.Muted, modifier = Modifier.size(18.dp))
                    Text(genreName(g.key), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun Devlogs(logs: List<Devlog>, a: DiscoverActions) {
    Column(Modifier.padding(top = 22.dp)) {
        RowTitle(stringResource(R.string.latest_update), more = a.openDevlogs)
        Spacer(Modifier.height(6.dp))
        logs.take(4).forEach { l ->
            Row(
                Modifier.fillMaxWidth().clickable { a.openDevlog(l.id) }.padding(horizontal = 20.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Art(l.game.coverUrl, Modifier.size(52.dp), RoundedCornerShape(12.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    Text(l.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(l.game.title, l.version?.let { "v$it" }, ago(l.createdAt)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 1)
                }
            }
        }
    }
}

/* ---------------- Топ-чарты ---------------- */
@Composable
private fun TopTab(a: DiscoverActions) {
    val app = LocalApp.current!!
    val mature = app.settings.state.value.mature
    var chart by rememberSaveable { mutableStateOf("popular") }
    val load = rememberLoad(chart, mature) { app.api.top(chart) }
    val charts = listOf(
        "popular" to stringResource(R.string.chart_popular), "rated" to stringResource(R.string.chart_rated),
        "downloads" to stringResource(R.string.chart_downloads), "new" to stringResource(R.string.chart_new),
    )
    Column(Modifier.fillMaxSize()) {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(charts) { (k, l) -> FilterPill(l, chart == k) { chart = k } }
        }
        when (val s = load.state) {
            Load.Loading -> Loading()
            is Load.Err -> ErrorBox(s.error) { load.reload() }
            is Load.Ok -> if (s.value.isEmpty()) Empty(stringResource(R.string.nothing_found)) else
                LazyColumn(contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 24.dp)) {
                    itemsIndexed(s.value, key = { _, g -> g.id }) { i, g -> RankRow(g, i + 1) { a.openGame(g.slug) } }
                }
        }
    }
}

/* ---------------- Жанры и теги ---------------- */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenresTab(a: DiscoverActions) {
    val app = LocalApp.current!!
    val mature = app.settings.state.value.mature
    val genres = rememberLoad(mature) { app.api.genres(all = true) }
    val tags = rememberLoad(mature) { app.api.tags() }
    when (val s = genres.state) {
        Load.Loading -> Loading()
        is Load.Err -> ErrorBox(s.error) { genres.reload() }
        is Load.Ok -> GenresContent(s.value, (tags.state as? Load.Ok)?.value ?: emptyList(), a)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenresContent(genres: List<Genre>, tags: List<TagGroup>, a: DiscoverActions) {
    val lang = LocalConfiguration.current.locales[0].language
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // жанры с играми — плитками, остальные — компактно, чтобы не занимать экран пустотой
        items(genres.filter { it.games > 0 }.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { g -> GenreTile(g, Modifier.weight(1f)) { a.openGenre(g.key) } }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        val rest = genres.filter { it.games == 0 }
        if (rest.isNotEmpty()) item(key = "rest") {
            FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rest.forEach { g ->
                    Row(
                        Modifier.clip(CircleShape).border(1.dp, Nx.Line, CircleShape).clickable { a.openGenre(g.key) }.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(genreIcon(g.key), null, tint = Nx.Dim, modifier = Modifier.size(15.dp))
                        Text(genreName(g.key), style = MaterialTheme.typography.labelMedium, color = Nx.Muted, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
        tags.forEach { grp ->
            item(key = "tg-${grp.key}") {
                Column(Modifier.padding(top = 14.dp)) {
                    Text(grp.name.pick(lang).uppercase(), style = MaterialTheme.typography.labelMedium, color = Nx.Muted)
                    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        grp.tags.forEach { t -> FilterPill(t.name.pick(lang) + if (t.games > 0) "  ${t.games}" else "", false) { a.openTag(t.key) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreTile(g: Genre, modifier: Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        modifier.aspectRatio(16f / 10f).pressScale(src).clip(RoundedCornerShape(16.dp)).border(1.dp, Nx.Line, RoundedCornerShape(16.dp))
            .clickable(interactionSource = src, indication = ripple(), onClick = onClick),
    ) {
        if (g.artUrl != null) Art(g.artUrl, Modifier.fillMaxSize(), RoundedCornerShape(16.dp))
        else Box(Modifier.fillMaxSize().background(Nx.Bg2))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33050505), Color(0xD9050505)))))
        Box(Modifier.padding(12.dp).size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x26FFFFFF)), contentAlignment = Alignment.Center) {
            Icon(genreIcon(g.key), null, tint = Nx.Text, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(genreName(g.key), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${g.games}", style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
        }
    }
}

/** Значки жанров — те же, что на сайте (Material-аналоги значков Lucide) */
fun genreIcon(key: String): ImageVector = when (key) {
    "visual_novel" -> Icons.AutoMirrored.Rounded.MenuBook
    "dating_sim" -> Icons.Rounded.Favorite
    "rpg" -> Icons.Rounded.Shield
    "adventure" -> Icons.Rounded.Explore
    "action" -> Icons.Rounded.Bolt
    "sandbox" -> Icons.Rounded.Inventory2
    "simulation" -> Icons.Rounded.Tune
    "management" -> Icons.Rounded.Work
    "strategy" -> Icons.Rounded.EmojiEvents
    "puzzle" -> Icons.Rounded.Extension
    "card" -> Icons.Rounded.Style
    "board" -> Icons.Rounded.Casino
    "platformer" -> Icons.AutoMirrored.Rounded.DirectionsRun
    "arcade" -> Icons.Rounded.SportsEsports
    "shooter" -> Icons.Rounded.GpsFixed
    "fighting" -> Icons.Rounded.SportsMma
    "rhythm" -> Icons.Rounded.MusicNote
    "interactive_fiction" -> Icons.AutoMirrored.Rounded.Notes
    "casual" -> Icons.Rounded.SentimentSatisfied
    "idle" -> Icons.Rounded.Timer
    "racing" -> Icons.Rounded.DirectionsCar
    else -> Icons.Rounded.Category
}
