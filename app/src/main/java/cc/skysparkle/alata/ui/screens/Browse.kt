package cc.skysparkle.alata.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.ui.text.withStyle
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

import cc.skysparkle.alata.ui.components.ExploreTile

import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.Api
import cc.skysparkle.alata.data.Game
import cc.skysparkle.alata.data.Genre
import cc.skysparkle.alata.data.Label
import cc.skysparkle.alata.ui.Load
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Empty
import cc.skysparkle.alata.ui.components.ErrorBox
import cc.skysparkle.alata.ui.components.GameCard
import cc.skysparkle.alata.ui.components.Loading
import cc.skysparkle.alata.ui.components.genreName
import cc.skysparkle.alata.ui.rememberLoad
import cc.skysparkle.alata.ui.theme.Nx
import kotlinx.coroutines.flow.distinctUntilChanged

data class BrowseInit(val q: String = "", val sort: String = "updated", val genre: String = "", val platform: String = "", val focusSearch: Boolean = false, val tag: String = "", val kind: String = "", val label: String = "", val adult: Boolean = false)

@Composable
fun BrowseScreen(init: BrowseInit, openGame: (String) -> Unit, back: (() -> Unit)? = null) {
    val app = LocalApp.current!!
    val scope = rememberCoroutineScope()
    val mature = app.settings.state.value.mature
    var query by remember(init) { mutableStateOf(Api.Query(init.q, init.sort, init.genre, init.platform, tags = setOfNotNull(init.tag.ifBlank { null }), kind = init.kind, with = setOfNotNull(init.label.ifBlank { null }), adult = init.adult)) }
    val appCats = rememberLoad(mature) { app.api.genres(all = true, kind = "app") }
    val tagGroups = rememberLoad(mature) { app.api.tags() }
    val genres = rememberLoad(mature) { app.api.genres(all = true) }
    val labels = rememberLoad(Unit) { app.api.labels() }
    // постраничная загрузка
    val games = remember(query, mature) { mutableStateListOf<Game>() }
    var page by remember(query, mature) { mutableIntStateOf(1) }
    var total by remember(query, mature) { mutableStateOf<Int?>(null) }
    var error by remember(query, mature) { mutableStateOf<Throwable?>(null) }
    var loading by remember(query, mature) { mutableStateOf(true) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(query, mature, page, retry) {
        loading = true; error = null
        try {
            val r = app.api.games(query, page)
            if (page == 1) games.clear()
            games += r.data.filter { g -> games.none { it.id == g.id } }
            total = r.meta?.total
        } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; error = e }
        loading = false
    }
    // как сайт понял запрос из нескольких слов («новелла про вампиров без хоррора») — предлагаем фильтры
    var intent by remember(query.q) { mutableStateOf<cc.skysparkle.alata.data.SearchIntent?>(null) }
    LaunchedEffect(query.q) {
        intent = null
        if (query.q.trim().split(Regex("\\s+")).size >= 2) intent = runCatching { app.api.understand(query.q) }.getOrNull()?.takeIf { it.ok }
    }
    BrowseContent(
        query = query, onQuery = { query = it },
        intent = intent,
        games = games, total = total, loading = loading, error = error,
        genres = (genres.state as? Load.Ok)?.value ?: emptyList(),
        labels = (labels.state as? Load.Ok)?.value ?: emptyList(),
        tagGroups = (tagGroups.state as? Load.Ok)?.value ?: emptyList(),
        appCategories = (appCats.state as? Load.Ok)?.value ?: emptyList(),
        recent = app.settings.state.collectAsState().value.searches,
        onSearched = { q -> scope.launch { app.settings.addSearch(q) } },
        focusSearch = init.focusSearch,
        loadMore = { if (!loading && error == null && (total ?: 0) > games.size) page++ },
        retry = { retry++ },
        openGame = openGame,
        back = back,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowseContent(
    query: Api.Query, onQuery: (Api.Query) -> Unit,
    games: List<Game>, total: Int?, loading: Boolean, error: Throwable?,
    genres: List<Genre>, labels: List<Label>, focusSearch: Boolean,
    loadMore: () -> Unit, retry: () -> Unit, openGame: (String) -> Unit,
    tagGroups: List<cc.skysparkle.alata.data.TagGroup> = emptyList(),
    appCategories: List<Genre> = emptyList(),
    recent: List<String> = emptyList(),
    back: (() -> Unit)? = null,
    intent: cc.skysparkle.alata.data.SearchIntent? = null,
    onSearched: (String) -> Unit = {},
) {
    var text by remember(query.q) { mutableStateOf(query.q) }
    val explore = query == Api.Query()
    var sheet by remember { mutableStateOf(false) }
    val kb = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val grid = rememberLazyGridState()
    val lang = LocalConfiguration.current.locales[0].language
    LaunchedEffect(focusSearch) { if (focusSearch) runCatching { focus.requestFocus() } }
    // подгрузка следующей страницы у конца списка
    val nearEnd by remember { derivedStateOf { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= grid.layoutInfo.totalItemsCount - 6 } ?: false } }
    LaunchedEffect(grid) { snapshotFlow { nearEnd }.distinctUntilChanged().collect { if (it) loadMore() } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp), state = grid, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(top = 12.dp)) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = {
                        // как в Play: из результатов стрелкой назад — к обзору жанров
                        // открыто со страницы игры (жанр, метка, 18+) — стрелка возвращает туда же
                        if (back != null) IconButton(onClick = { kb?.hide(); back() }) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
                        else if (explore) Icon(Ph.Search, null)
                        else IconButton(onClick = { text = ""; kb?.hide(); onQuery(Api.Query()) }) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
                    },
                    trailingIcon = {
                        Row {
                            if (text.isNotEmpty()) IconButton(onClick = { text = ""; onQuery(query.copy(q = "")) }) { Icon(Ph.Close, stringResource(R.string.clear)) }
                            IconButton(onClick = { sheet = true }) { Icon(Ph.Tune, stringResource(R.string.filters)) }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { kb?.hide(); onSearched(text); onQuery(query.copy(q = text)) }),
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Nx.Bg2, focusedContainerColor = Nx.Bg2, unfocusedBorderColor = Nx.Line, focusedBorderColor = Nx.Rose2),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                // понятый запрос: одно нажатие — и фильтры стоят
                if (!explore && intent != null) {
                    val tagName = { t: String -> tagGroups.flatMap { it.tags }.firstOrNull { it.key == t }?.name?.pick(lang) ?: t }
                    val parts = buildList {
                        intent.genre?.let { add(genreName(it)) }
                        intent.tags.forEach { add(tagName(it)) }
                        intent.withoutTags.forEach { add(stringResource(R.string.without_x, tagName(it))) }
                        if (intent.completed) add(stringResource(R.string.completed_only))
                        if (intent.adult) add("18+")
                        if (intent.noAds) add(stringResource(R.string.no_ads))
                        if (intent.keywords.isNotBlank()) add("«${intent.keywords}»")
                    }
                    val applied = query.genre == (intent.genre ?: "") && query.tags == intent.tags.toSet() && query.withoutTags == intent.withoutTags.toSet()
                    if (parts.isNotEmpty() && !applied) Surface(
                        onClick = {
                            onQuery(query.copy(
                                q = intent.keywords, genre = intent.genre ?: "", tags = intent.tags.take(5).toSet(), withoutTags = intent.withoutTags.toSet(),
                                status = if (intent.completed) "completed" else query.status, adult = intent.adult || query.adult,
                                kind = intent.kind ?: query.kind, without = if (intent.noAds) query.without + "ads" else query.without,
                            ))
                        },
                        shape = RoundedCornerShape(6.dp), color = Nx.Panel2, border = BorderStroke(1.dp, Nx.Line),
                        modifier = Modifier.padding(top = 10.dp).fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Ph.AutoAwesome, null, Modifier.size(18.dp), tint = Nx.Rose)
                            Spacer(Modifier.width(8.dp))
                            val prefix = stringResource(R.string.understood_as)
                            Text(
                                androidx.compose.ui.text.buildAnnotatedString {
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = Nx.Muted)) { append("$prefix ") }
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = Nx.Text, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(parts.joinToString(" · ")) }
                                },
                                Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                            )
                            Icon(Ph.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Nx.Muted)
                        }
                    }
                }
                // быстрые фильтры: сортировка, жанры
                if (!explore) Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // сначала то, по чему открыли каталог (жанр, метка, тег, 18+), — сразу видно и снимается одним нажатием
                    if (query.genre.isNotBlank()) FilterPill(genreName(query.genre) + "  ✕", true) { onQuery(query.copy(genre = "")) }
                    query.tags.forEach { t ->
                        val name = tagGroups.flatMap { it.tags }.firstOrNull { it.key == t }?.name?.pick(lang) ?: t
                        FilterPill("$name  ✕", true) { onQuery(query.copy(tags = query.tags - t)) }
                    }
                    if (query.adult) FilterPill("18+  ✕", true) { onQuery(query.copy(adult = false)) }
                    query.withoutTags.forEach { t ->
                        val name = tagGroups.flatMap { it.tags }.firstOrNull { it.key == t }?.name?.pick(lang) ?: t
                        FilterPill(stringResource(R.string.without_x, name) + "  ✕", true) { onQuery(query.copy(withoutTags = query.withoutTags - t)) }
                    }
                    if (query.status == "completed") FilterPill(stringResource(R.string.completed_only) + "  ✕", true) { onQuery(query.copy(status = "")) }
                    // метка, по которой открыли каталог со страницы игры
                    query.with.forEach { k ->
                        val name = labels.firstOrNull { it.key == k }?.name?.pick(lang)?.ifBlank { null } ?: k
                        FilterPill("$name  ✕", true) { onQuery(query.copy(with = query.with - k)) }
                    }
                    sorts().forEach { (k, label) -> FilterPill(label, query.sort == k) { onQuery(query.copy(sort = k)) } }
                    (if (query.kind == "app") appCategories else genres).filter { it.games > 0 && it.key != query.genre }.forEach { g -> FilterPill(genreName(g.key), false) { onQuery(query.copy(genre = g.key)) } }
                }
                if (!explore && total != null) Text(androidx.compose.ui.res.pluralStringResource(R.plurals.results_pl, total, total), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
            }
        }
        if (explore) {
            // недавние запросы, как в Play: нажатие — искать снова, стрелка — подставить в поле
            if (recent.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.recent_searches), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)) }
                items(recent.take(6), key = { "r-$it" }, span = { GridItemSpan(maxLineSpan) }) { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { text = r; kb?.hide(); onSearched(r); onQuery(query.copy(q = r)) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(Nx.Bg3), contentAlignment = Alignment.Center) {
                            Icon(Ph.History, null, tint = Nx.Text, modifier = Modifier.size(22.dp))
                        }
                        Text(r, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp))
                        IconButton(onClick = { text = r; runCatching { focus.requestFocus() } }) { Icon(Ph.NorthWest, stringResource(R.string.search_hint), tint = Nx.Muted) }
                    }
                }
            }
            // «Обзор игр»: жанры плитками, ниже — популярные теги и все теги
            item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.explore_games), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)) }
            items(genres.filter { it.key != "other" }.sortedByDescending { it.games }, key = { "g-" + it.key }) { g ->
                ExploreTile(genreName(g.key), genreIcon(g.key), Modifier.fillMaxWidth()) { onQuery(query.copy(genre = g.key)) }
            }
            if (appCategories.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.explore_apps), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 18.dp, bottom = 2.dp)) }
                items(appCategories.sortedByDescending { it.games }, key = { "a-" + it.key }) { g ->
                    ExploreTile(genreName(g.key), genreIcon(g.key), Modifier.fillMaxWidth()) { onQuery(query.copy(genre = g.key, kind = "app")) }
                }
            }
            val popular = tagGroups.flatMap { it.tags }.filter { it.games > 0 }.sortedByDescending { it.games }.take(8)
            if (popular.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.you_might_like), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 18.dp, bottom = 2.dp)) }
                items(popular, key = { "t-" + it.key }) { t ->
                    ExploreTile(t.name.pick(lang), Ph.Search, Modifier.fillMaxWidth(), height = 72.dp) { onQuery(query.copy(tags = setOf(t.key))) }
                }
            }
            if (tagGroups.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 18.dp)) {
                    Text(stringResource(R.string.all_tags), style = MaterialTheme.typography.titleLarge)
                    tagGroups.forEach { grp ->
                        Text(grp.name.pick(lang).uppercase(), style = MaterialTheme.typography.labelMedium, color = Nx.Muted, modifier = Modifier.padding(top = 14.dp))
                        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            grp.tags.forEach { t -> FilterPill(t.name.pick(lang), false) { onQuery(query.copy(tags = setOf(t.key))) } }
                        }
                    }
                }
            }
        } else {
        // результаты — списком, как поиск в Play
        // результаты — сеткой ячеек, как каталог itch.io
        items(games, key = { it.id }) { g -> cc.skysparkle.alata.ui.components.GameCard(g) { openGame(g.slug) } }
        item(span = { GridItemSpan(maxLineSpan) }) {
            when {
                error != null && games.isEmpty() -> Box(Modifier.padding(top = 40.dp)) { ErrorBox(error, onRetry = retry) }
                loading -> Box(Modifier.fillMaxWidth().padding(24.dp)) { Loading() }
                games.isEmpty() -> Empty(stringResource(R.string.nothing_found))
            }
        }
        }
    }

    if (sheet) ModalBottomSheet(onDismissRequest = { sheet = false }, containerColor = Nx.Bg2) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text(stringResource(R.string.sort), style = MaterialTheme.typography.titleMedium)
            FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sorts().forEach { (k, label) -> FilterPill(label, query.sort == k) { onQuery(query.copy(sort = k)) } }
            }
            Text(stringResource(R.string.genre), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill(stringResource(R.string.any_genre), query.genre.isEmpty()) { onQuery(query.copy(genre = "")) }
                genres.forEach { g -> FilterPill(genreName(g.key), query.genre == g.key) { onQuery(query.copy(genre = g.key)) } }
            }
            tagGroups.forEach { grp ->
                Text(grp.name.pick(lang), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    grp.tags.forEach { t ->
                        val on = t.key in query.tags
                        FilterPill(t.name.pick(lang), on) { onQuery(query.copy(tags = if (on) query.tags - t.key else (query.tags + t.key).take(5).toSet())) }
                    }
                }
            }
            if (labels.isNotEmpty()) {
                Text(stringResource(R.string.hide_with), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    labels.filter { it.kind != "good" }.forEach { l ->
                        val on = l.key in query.without
                        FilterPill(l.name.pick(lang), on) { onQuery(query.copy(without = if (on) query.without - l.key else query.without + l.key)) }
                    }
                }
            }
            TextButton(shape = Pill, onClick = { onQuery(Api.Query(q = query.q)) }) { Text(stringResource(R.string.clear), color = Nx.RoseSoft) }
        }
    }
}

@Composable
private fun sorts() = listOf(
    "updated" to stringResource(R.string.sort_updated),
    "new" to stringResource(R.string.sort_new),
    "rating" to stringResource(R.string.sort_rating),
    "downloads" to stringResource(R.string.sort_downloads),
)

@Composable
fun FilterPill(text: String, on: Boolean, icon: Int? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape)
            .background(if (on) Nx.Rose.copy(alpha = .18f) else Color.Transparent)
            .border(1.dp, if (on) Nx.Rose2.copy(alpha = .5f) else Nx.Line2, Pill)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, tint = if (on) Nx.Text else Nx.Muted, modifier = Modifier.size(14.dp).padding(end = 0.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Text else Nx.Muted, modifier = Modifier.padding(start = if (icon != null) 6.dp else 0.dp))
    }
}
