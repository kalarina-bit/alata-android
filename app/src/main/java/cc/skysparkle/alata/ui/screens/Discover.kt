package cc.skysparkle.alata.ui.screens

import cc.skysparkle.alata.ui.theme.CardShape
import cc.skysparkle.alata.ui.theme.IconShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.pluralStringResource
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.Devlog
import cc.skysparkle.alata.data.Game
import cc.skysparkle.alata.data.Genre
import cc.skysparkle.alata.data.Home
import cc.skysparkle.alata.data.TagGroup
import cc.skysparkle.alata.ui.Load
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Art
import cc.skysparkle.alata.ui.components.Empty
import cc.skysparkle.alata.ui.components.ErrorBox
import cc.skysparkle.alata.ui.components.Loading
import cc.skysparkle.alata.ui.components.ago
import cc.skysparkle.alata.ui.components.genreName
import cc.skysparkle.alata.ui.rememberLoad
import cc.skysparkle.alata.ui.theme.Nx
import kotlinx.coroutines.launch
import cc.skysparkle.alata.ui.components.Logo
import cc.skysparkle.alata.ui.components.PlayChip
import cc.skysparkle.alata.ui.components.Wing
import cc.skysparkle.alata.ui.components.ItchRow
import cc.skysparkle.alata.ui.components.PlayFeatureRow
import cc.skysparkle.alata.ui.components.PlayHeader
import cc.skysparkle.alata.ui.components.PlayListItem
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
suspend fun enableRecs(app: cc.skysparkle.alata.AlataApp, on: Boolean) {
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
        Load.Loading -> Column { TopBar(a, st.avatarUrl.ifBlank { null }, st.displayName.ifBlank { st.username }, st.signedIn, kind); cc.skysparkle.alata.ui.components.SkeletonDiscover() }
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DiscoverContent(
            s.value, a, onHide = { g -> scope.launch { app.api.event(g.slug, "hide") } },
            askRecs = !st.personalized, enableRecs = { scope.launch { enableRecs(app, true) } },
            onInterests = { gs -> scope.launch { app.api.interests(gs, kind); load.reload() } },
            avatar = st.avatarUrl.ifBlank { null }, name = st.displayName.ifBlank { st.username }, signedIn = st.signedIn, kind = kind,
        )
    }
}

@Composable
fun DiscoverContent(
    h: Home, a: DiscoverActions, onHide: (Game) -> Unit = {}, askRecs: Boolean = false, enableRecs: () -> Unit = {},
    onInterests: (List<String>) -> Unit = {},
    avatar: String? = null, name: String = "", signedIn: Boolean = false, kind: String = "game",
) {
    val hidden = remember(h) { mutableStateListOf<Int>() }
    val open = a.openGame
    // на крыле — сначала игра недели и выбор редакции, затем подборка, популярное и новинки
    val wing = remember(h) { (listOfNotNull(h.gameOfWeek?.game) + h.featured + h.forYou + h.topCharts + h.fresh + h.updated).distinctBy { it.id } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "top") { TopBar(a, avatar, name, signedIn, kind, wing) }
        item(key = "chips") { ShortcutChips(h.genres, a) }
        item(key = "updates") { UpdatesCard() }
        if (h.featured.isEmpty() && h.fresh.isEmpty()) {
            item { Empty(stringResource(if (kind == "app") R.string.empty_apps else R.string.empty_games)) }
            return@LazyColumn
        }
        h.gameOfWeek?.let { p -> item(key = "week") { WeekCard(p, Modifier.padding(horizontal = 20.dp).padding(top = 18.dp)) { open(p.game.slug) } } }
        if (askRecs) item(key = "ask-recs") { RecsPrompt(enableRecs) }
        else if (!h.personal && h.genres.size >= 3) item(key = "interests") { InterestPicker(h.genres, onInterests) }
        if (h.events.isNotEmpty()) item(key = "events") {
            Section(stringResource(R.string.events_now)) { EventsRow(h.events) { e -> open(e.game.slug) } }
        }
        if (h.featured.isNotEmpty()) item(key = "featured") {
            Section(stringResource(R.string.editors_choice)) { PlayFeatureRow(h.featured, open, stringResource(R.string.open)) }
        }
        val recs = h.forYou.filter { it.id !in hidden }
        if (recs.isNotEmpty()) item(key = "recs") {
            if (h.personal) Section(stringResource(R.string.recommended_for_you)) { ItchRow(recs, open, onHide = { g -> hidden += g.id; onHide(g) }) }
            else Section(stringResource(R.string.popular_now), more = a.openTop) { ItchRow(recs, open) }
        }
        h.banner?.let { p -> item(key = "banner") { BannerCard(p, Modifier.padding(horizontal = 20.dp).padding(top = 22.dp)) { open(p.game.slug) } } }
        if (h.comingSoon.isNotEmpty()) item(key = "soon") { Section(stringResource(R.string.coming_soon_prereg)) { ItchRow(h.comingSoon, open) } }
        h.because.forEach { b ->
            item(key = "because-${b.seed.slug}") {
                Section(stringResource(R.string.because_you_liked, b.seed.title), more = { open(b.seed.slug) }) { ItchRow(b.games, open) }
            }
        }
        if (h.personal && h.topCharts.size >= 3) item(key = "charts") {
            Section(stringResource(R.string.top_charts), more = a.openTop) { ItchRow(h.topCharts, open, ranked = true) }
        }
        // одна и та же игра не повторяется в соседних разделах: показываем её там, где она встретилась первой
        val seen = (h.featured + recs + h.because.flatMap { it.games } + (if (h.personal) h.topCharts else emptyList())).map { it.id }.toMutableSet()
        fun fresh(list: List<cc.skysparkle.alata.data.Game>) = list.filter { seen.add(it.id) }
        val riseList = fresh(h.rising)
        val gemList = fresh(h.hiddenGems)
        if (riseList.size >= 3) item(key = "rising") { Section(stringResource(R.string.rising)) { ItchRow(riseList, open) } }
        if (gemList.size >= 3) item(key = "gems") { Section(stringResource(R.string.hidden_gems)) { ItchRow(gemList, open) } }
        val newList = fresh(h.fresh)
        val updList = fresh(h.updated)
        if (newList.isNotEmpty()) item(key = "fresh") { Section(stringResource(if (kind == "app") R.string.new_apps else R.string.new_games), more = { a.openBrowse("new", "") }) { ItchRow(newList, open) } }
        if (updList.isNotEmpty()) item(key = "updated") { Section(stringResource(R.string.recently_updated), more = { a.openBrowse("updated", "") }) { ItchRow(updList, open) } }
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
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { PlayChip(stringResource(R.string.top_charts), Ph.Leaderboard, a.openTop) }
        item { PlayChip(stringResource(R.string.review_queue), Ph.VerifiedUser, a.openReview) }
        items(genres.filter { it.key != "other" }, key = { it.key }) { g -> PlayChip(genreName(g.key), genreIcon(g.key)) { a.openGenre(g.key) } }
    }
}

/** Приглашение включить личные рекомендации (по умолчанию выключены) */
/** Без истории: человек отмечает интересные жанры — так подборка появляется сразу */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InterestPicker(genres: List<cc.skysparkle.alata.data.Genre>, done: (List<String>) -> Unit) {
    val lang = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    val picked = remember { mutableStateListOf<String>() }
    Column(
        Modifier.padding(horizontal = 20.dp).padding(top = 14.dp).fillMaxWidth().clip(CardShape)
            .background(Nx.Panel).padding(16.dp),
    ) {
        Text(stringResource(R.string.interests_title), style = MaterialTheme.typography.titleMedium)
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            genres.take(12).forEach { g ->
                FilterPill(g.name.pick(lang).ifBlank { g.key }, g.key in picked) { if (g.key in picked) picked -= g.key else picked += g.key }
            }
        }
        Text(
            stringResource(R.string.interests_go), style = MaterialTheme.typography.labelLarge, color = if (picked.isEmpty()) Nx.Muted else Nx.OnAccent,
            modifier = Modifier.padding(top = 14.dp).clip(Pill).background(if (picked.isEmpty()) Nx.Soft else Nx.Accent)
                .clickable(enabled = picked.isNotEmpty()) { done(picked.toList()) }.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun RecsPrompt(enable: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 20.dp).padding(top = 10.dp).fillMaxWidth().clip(CardShape)
            .background(Nx.Panel).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ph.AutoAwesome, null, tint = Nx.Text, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(stringResource(R.string.recs_prompt_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.recs_prompt_text), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
        }
        Text(
            stringResource(R.string.turn_on), style = MaterialTheme.typography.labelLarge, color = Nx.OnAccent,
            modifier = Modifier.clip(Pill).background(Nx.Accent).clickable(onClick = enable).padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun TopBar(a: DiscoverActions, avatar: String?, name: String, signedIn: Boolean, kind: String = "game", wing: List<Game> = emptyList()) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo()
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Nx.Panel).then(if (signedIn) Modifier.border(1.5.dp, Nx.Accent, CircleShape) else Modifier).clickable(onClick = a.openAccount),
                contentAlignment = Alignment.Center,
            ) {
                if (signedIn) cc.skysparkle.alata.ui.components.Avatar(avatar, name, 36.dp)
                else Icon(Ph.Person, stringResource(R.string.account), tint = Nx.Text, modifier = Modifier.size(20.dp))
            }
        }
        Hero(greeting(name.takeIf { signedIn }), stringResource(if (kind == "app") R.string.hello_apps else R.string.hello_games), wing, a.openGame)
        Row(
            Modifier.padding(top = 10.dp).fillMaxWidth().height(50.dp).clip(Pill).background(Nx.Panel)
                .border(1.dp, Nx.Line, Pill).clickable(onClick = a.openSearch).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ph.Search, null, tint = Nx.Muted, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.search_hint), color = Nx.Muted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

/** Приветствие и крыло: каждое перо — игра, нажатие открывает её */
@Composable
private fun Hero(title: String, sub: String, wing: List<Game>, open: (String) -> Unit) {
    val measurer = rememberTextMeasurer()
    val big = MaterialTheme.typography.headlineMedium
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 560.dp
        val wingW = if (wide) 250.dp else (maxWidth * .54f).coerceAtMost(200.dp)
        // самое длинное слово должно поместиться целиком — иначе уменьшаем заголовок
        val room = with(LocalDensity.current) { (maxWidth - wingW).toPx() }
        val word = remember(title, big) { title.split(' ').maxOf { measurer.measure(it, big, softWrap = false).size.width } }
        val k = (room / (word + 1)).coerceIn(.55f, 1f)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (wide) 48.dp else 0.dp)) {
            Column(Modifier.weight(1f, fill = !wide)) {
                Text(title, style = big.copy(fontSize = big.fontSize * k, lineHeight = big.lineHeight * k), maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text(sub, color = Nx.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            }
            Wing(wing, open, Modifier.width(wingW))
        }
    }
}

/** «3 обновления готовы · Обновить все» — только когда есть что обновлять */
@Composable
private fun UpdatesCard() {
    val app = LocalApp.current ?: return
    val items by app.library.items.collectAsState()
    var outdated by remember { mutableStateOf<List<cc.skysparkle.alata.data.LibraryItem>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(items.size) {
        val installed = items.filter { app.library.isInstalled(it) }
        if (installed.isEmpty()) { outdated = emptyList(); return@LaunchedEffect }
        runCatching { app.api.updates(installed.map { it.slug }.distinct()).associateBy { it.slug } }.onSuccess { remote ->
            outdated = installed.filter { i -> remote[i.slug]?.let { cc.skysparkle.alata.data.Updates.isOutdated(app, i, it) } == true }.distinctBy { it.slug }
        }
    }
    if (outdated.isEmpty()) return
    Row(
        Modifier.padding(horizontal = 20.dp).padding(top = 16.dp).fillMaxWidth().clip(CardShape).background(Nx.Panel).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width((40 + 18 * (outdated.size.coerceAtMost(3) - 1)).dp).height(40.dp)) {
            outdated.take(3).forEachIndexed { i, it ->
                Art(it.iconUrl?.ifBlank { null } ?: it.coverUrl, Modifier.padding(start = (18 * i).dp).size(40.dp).border(2.dp, Nx.Panel, IconShape), IconShape)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(pluralStringResource(R.plurals.updates_ready, outdated.size, outdated.size), style = MaterialTheme.typography.titleSmall)
            Text(outdated.take(2).joinToString { it.title } + if (outdated.size > 2) " +${outdated.size - 2}" else "", style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 1)
        }
        Text(
            stringResource(R.string.update_all), style = MaterialTheme.typography.labelLarge, color = Nx.OnAccent,
            modifier = Modifier.clip(Pill).background(Nx.Accent).clickable {
                val list = outdated; outdated = emptyList()
                scope.launch { list.forEach { runCatching { cc.skysparkle.alata.data.Updates.update(app, it) } } }
            }.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

/** «Добрый вечер, Алекс» — по часам телефона */
@Composable
private fun greeting(name: String?): String {
    val h = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val base = stringResource(when { h < 5 -> R.string.hello_night; h < 12 -> R.string.hello_morning; h < 18 -> R.string.hello_day; else -> R.string.hello_evening })
    return if (name.isNullOrBlank()) base else "$base, $name"
}

@Composable
private fun Devlogs(logs: List<Devlog>, a: DiscoverActions) {
    Section(stringResource(R.string.latest_update), more = a.openDevlogs) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            logs.take(3).forEach { l ->
                Row(
                    Modifier.fillMaxWidth().clip(CardShape).clickable { a.openDevlog(l.id) }.padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Art(l.game.coverUrl, Modifier.size(64.dp), IconShape)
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
            IconButton(onClick = back) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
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
    "visual_novel" -> Ph.MenuBook
    "dating_sim" -> Ph.Favorite
    "rpg" -> Ph.Shield
    "adventure" -> Ph.Explore
    "action" -> Ph.Bolt
    "sandbox" -> Ph.Inventory2
    "simulation" -> Ph.Tune
    "management" -> Ph.Work
    "strategy" -> Ph.EmojiEvents
    "puzzle" -> Ph.Extension
    "card" -> Ph.Style
    "board" -> Ph.Casino
    "platformer" -> Ph.DirectionsRun
    "arcade" -> Ph.SportsEsports
    "shooter" -> Ph.GpsFixed
    "fighting" -> Ph.SportsMma
    "rhythm" -> Ph.MusicNote
    "interactive_fiction" -> Ph.Notes
    "casual" -> Ph.SentimentSatisfied
    "idle" -> Ph.Timer
    "racing" -> Ph.DirectionsCar
    "tools" -> Ph.Build
    "productivity" -> Ph.Checklist
    "communication" -> Ph.ChatBubble
    "social" -> Ph.Groups
    "entertainment" -> Ph.Movie
    "video" -> Ph.VideoLibrary
    "music_audio" -> Ph.Headphones
    "photography" -> Ph.PhotoCamera
    "art_design" -> Ph.Palette
    "personalization" -> Ph.Brush
    "education" -> Ph.School
    "news" -> Ph.Newspaper
    "lifestyle" -> Ph.LocalCafe
    "health" -> Ph.FitnessCenter
    "finance" -> Ph.AccountBalanceWallet
    "travel" -> Ph.Map
    "books" -> Ph.AutoStories
    else -> Ph.Category
}
