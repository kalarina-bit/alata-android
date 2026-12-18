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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Map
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
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import cc.skysparkle.nocturna.ui.components.PlayChip
import cc.skysparkle.nocturna.ui.components.PlayColumns
import cc.skysparkle.nocturna.ui.components.PlayFeatureRow
import cc.skysparkle.nocturna.ui.components.PlayHeader
import cc.skysparkle.nocturna.ui.components.PlayIconRow
import cc.skysparkle.nocturna.ui.components.PlayListItem
import androidx.compose.foundation.layout.statusBarsPadding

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
    val openTop: () -> Unit = {},
    /** Проверка новых публикаций */
    val openReview: () -> Unit = {},
)

/** Включить/выключить рекомендации: на сервере для аккаунта, у гостя — новый id установки при выключении */
suspend fun enableRecs(app: cc.skysparkle.nocturna.NocturnaApp, on: Boolean) {
    if (app.settings.state.value.signedIn) runCatching { app.api.setRecommendations(on) }
    else if (!on) app.settings.ensureClientId(reset = true)
    app.settings.setPersonalized(on)
    app.api.clearCache()
}

/** Вкладка «Игры» — витрина как в Google Play */
@Composable
fun DiscoverScreen(a: DiscoverActions, kind: String = "game") {
    val app = LocalApp.current!!
    val st = app.settings.state.value
    val load = rememberLoad(st.mature, st.token, st.personalized, kind) { app.api.home(kind) }
    val scope = rememberCoroutineScope()
    when (val s = load.state) {
        Load.Loading -> Column { TopBar(a, st.avatarUrl.ifBlank { null }, st.displayName.ifBlank { st.username }, st.signedIn); cc.skysparkle.nocturna.ui.components.SkeletonDiscover() }
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DiscoverContent(
            s.value, a, onHide = { g -> scope.launch { app.api.event(g.slug, "hide") } },
            askRecs = !st.personalized, enableRecs = { scope.launch { enableRecs(app, true) } },
            avatar = st.avatarUrl.ifBlank { null }, name = st.displayName.ifBlank { st.username }, signedIn = st.signedIn, kind = kind,
        )
    }
}

@Composable
fun DiscoverContent(
    h: Home, a: DiscoverActions, onHide: (Game) -> Unit = {}, askRecs: Boolean = false, enableRecs: () -> Unit = {},
    avatar: String? = null, name: String = "", signedIn: Boolean = false, kind: String = "game",
) {
    val hidden = remember(h) { mutableStateListOf<Int>() }
    val open = a.openGame
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "top") { TopBar(a, avatar, name, signedIn) }
        item(key = "chips") { ShortcutChips(h.genres, a) }
        if (h.featured.isEmpty() && h.fresh.isEmpty()) {
            item { Empty(stringResource(if (kind == "app") R.string.empty_apps else R.string.empty_games)) }
            return@LazyColumn
        }
        h.gameOfWeek?.let { p -> item(key = "week") { WeekCard(p, Modifier.padding(horizontal = 20.dp).padding(top = 18.dp)) { open(p.game.slug) } } }
        if (askRecs) item(key = "ask-recs") { RecsPrompt(enableRecs) }
        if (h.events.isNotEmpty()) item(key = "events") {
            Section(stringResource(R.string.events_now)) { EventsRow(h.events) { e -> open(e.game.slug) } }
        }
        if (h.featured.isNotEmpty()) item(key = "featured") {
            Section(stringResource(R.string.editors_choice)) { PlayFeatureRow(h.featured, open, stringResource(R.string.open)) }
        }
        val recs = h.forYou.filter { it.id !in hidden }
        if (recs.isNotEmpty()) item(key = "recs") {
            if (h.personal) Section(stringResource(R.string.recommended_for_you)) { PlayIconRow(recs, open) { g -> hidden += g.id; onHide(g) } }
            else Section(stringResource(R.string.popular_now), more = a.openTop) { PlayColumns(recs, open) }
        }
        h.banner?.let { p -> item(key = "banner") { BannerCard(p, Modifier.padding(horizontal = 20.dp).padding(top = 22.dp)) { open(p.game.slug) } } }
        if (h.comingSoon.isNotEmpty()) item(key = "soon") { Section(stringResource(R.string.coming_soon_prereg)) { PlayIconRow(h.comingSoon, open) } }
        h.because.forEach { b ->
            item(key = "because-${b.seed.slug}") {
                Section(stringResource(R.string.because_you_liked, b.seed.title), more = { open(b.seed.slug) }) { PlayColumns(b.games, open) }
            }
        }
        if (h.personal && h.topCharts.size >= 3) item(key = "charts") {
            Section(stringResource(R.string.top_charts), more = a.openTop) { PlayColumns(h.topCharts, open, ranked = true) }
        }
        // одна и та же игра не повторяется в соседних разделах: показываем её там, где она встретилась первой
        val seen = (h.featured + recs + h.because.flatMap { it.games } + (if (h.personal) h.topCharts else emptyList())).map { it.id }.toMutableSet()
        fun fresh(list: List<cc.skysparkle.nocturna.data.Game>) = list.filter { seen.add(it.id) }
        val newList = fresh(h.fresh)
        val updList = fresh(h.updated)
        val androidList = fresh(h.android)
        if (newList.isNotEmpty()) item(key = "fresh") { Section(stringResource(if (kind == "app") R.string.new_apps else R.string.new_games), more = { a.openBrowse("new", "") }) { PlayColumns(newList, open) } }
        if (updList.isNotEmpty()) item(key = "updated") { Section(stringResource(R.string.recently_updated), more = { a.openBrowse("updated", "") }) { PlayColumns(updList, open) } }
        if (androidList.isNotEmpty()) item(key = "android") { Section(stringResource(R.string.for_android), more = { a.openBrowse("updated", "android") }) { PlayIconRow(androidList, open) } }
    }
}

@Composable
private fun Section(title: String, subtitle: String? = null, more: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 22.dp)) {
        PlayHeader(title, subtitle, more)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

/** Ряд чипов под шапкой: топ-чарты, новинки, обновлённые, Android и жанры */
@Composable
private fun ShortcutChips(genres: List<Genre>, a: DiscoverActions) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { PlayChip(stringResource(R.string.top_charts), Icons.Rounded.Leaderboard, a.openTop) }
        item { PlayChip(stringResource(R.string.review_queue), Icons.Rounded.VerifiedUser, a.openReview) }
        items(genres.filter { it.key != "other" }, key = { it.key }) { g -> PlayChip(genreName(g.key), genreIcon(g.key)) { a.openGenre(g.key) } }
    }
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
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_moon), null, tint = Nx.Rose2, modifier = Modifier.size(24.dp))
        Text("Nocturna", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp).weight(1f))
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
private fun Devlogs(logs: List<Devlog>, a: DiscoverActions) {
    Section(stringResource(R.string.latest_update), more = a.openDevlogs) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            logs.take(3).forEach { l ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { a.openDevlog(l.id) }.padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Art(l.game.coverUrl, Modifier.size(64.dp), RoundedCornerShape(16.dp))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(l.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(l.game.title, l.version?.let { "v$it" }, ago(l.createdAt)).joinToString(" • "), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 1)
                    }
                }
            }
        }
    }
}

/* ---------------- Топ-чарты: отдельный экран ---------------- */
@Composable
fun TopScreen(back: () -> Unit, openGame: (String) -> Unit, kind: String = "game") {
    val app = LocalApp.current!!
    val mature = app.settings.state.value.mature
    var chart by rememberSaveable { mutableStateOf("popular") }
    val load = rememberLoad(chart, mature, kind) { app.api.top(chart, kind = kind) }
    TopContent(chart, { chart = it }, (load.state as? Load.Ok)?.value, (load.state as? Load.Err)?.error, { load.reload() }, back, openGame)
}

@Composable
fun TopContent(chart: String, onChart: (String) -> Unit, list: List<Game>?, error: Throwable?, retry: () -> Unit, back: () -> Unit, openGame: (String) -> Unit) {
    val charts = listOf(
        "popular" to stringResource(R.string.chart_popular), "rated" to stringResource(R.string.chart_rated),
        "downloads" to stringResource(R.string.chart_downloads), "new" to stringResource(R.string.chart_new),
    )
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.top_charts), style = MaterialTheme.typography.titleLarge)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(charts) { (k, l) -> FilterPill(l, chart == k) { onChart(k) } }
        }
        when {
            error != null -> ErrorBox(error, onRetry = retry)
            list == null -> Loading()
            list.isEmpty() -> Empty(stringResource(R.string.nothing_found))
            else -> LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 6.dp, bottom = 24.dp)) {
                itemsIndexed(list, key = { _, g -> g.id }) { i, g -> PlayListItem(g, rank = i + 1) { openGame(g.slug) } }
            }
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
    "tools" -> Icons.Rounded.Build
    "productivity" -> Icons.Rounded.Checklist
    "communication" -> Icons.Rounded.ChatBubble
    "social" -> Icons.Rounded.Groups
    "entertainment" -> Icons.Rounded.Movie
    "video" -> Icons.Rounded.VideoLibrary
    "music_audio" -> Icons.Rounded.Headphones
    "photography" -> Icons.Rounded.PhotoCamera
    "art_design" -> Icons.Rounded.Palette
    "personalization" -> Icons.Rounded.Brush
    "education" -> Icons.Rounded.School
    "news" -> Icons.Rounded.Newspaper
    "lifestyle" -> Icons.Rounded.LocalCafe
    "health" -> Icons.Rounded.FitnessCenter
    "finance" -> Icons.Rounded.AccountBalanceWallet
    "travel" -> Icons.Rounded.Map
    "books" -> Icons.Rounded.AutoStories
    else -> Icons.Rounded.Category
}
