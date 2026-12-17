package cc.skysparkle.nocturna.ui.screens

import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import cc.skysparkle.nocturna.ui.components.ExploreTile
import cc.skysparkle.nocturna.ui.components.PlayListItem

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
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
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Api
import cc.skysparkle.nocturna.data.Game
import cc.skysparkle.nocturna.data.Genre
import cc.skysparkle.nocturna.data.Label
import cc.skysparkle.nocturna.ui.Load
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Empty
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.GameCard
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.genreName
import cc.skysparkle.nocturna.ui.rememberLoad
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.flow.distinctUntilChanged

data class BrowseInit(val q: String = "", val sort: String = "updated", val genre: String = "", val platform: String = "", val focusSearch: Boolean = false, val tag: String = "", val kind: String = "")

@Composable
fun BrowseScreen(init: BrowseInit, openGame: (String) -> Unit) {
    val app = LocalApp.current!!
    val scope = rememberCoroutineScope()
    val mature = app.settings.state.value.mature
    var query by remember(init) { mutableStateOf(Api.Query(init.q, init.sort, init.genre, init.platform, tags = setOfNotNull(init.tag.ifBlank { null }), kind = init.kind)) }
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
    BrowseContent(
        query = query, onQuery = { query = it },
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
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowseContent(
    query: Api.Query, onQuery: (Api.Query) -> Unit,
    games: List<Game>, total: Int?, loading: Boolean, error: Throwable?,
    genres: List<Genre>, labels: List<Label>, focusSearch: Boolean,
    loadMore: () -> Unit, retry: () -> Unit, openGame: (String) -> Unit,
    tagGroups: List<cc.skysparkle.nocturna.data.TagGroup> = emptyList(),
    appCategories: List<Genre> = emptyList(),
    recent: List<String> = emptyList(),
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
                        if (explore) Icon(Icons.Rounded.Search, null)
                        else IconButton(onClick = { text = ""; kb?.hide(); onQuery(Api.Query()) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                    },
                    trailingIcon = {
                        Row {
                            if (text.isNotEmpty()) IconButton(onClick = { text = ""; onQuery(query.copy(q = "")) }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                            IconButton(onClick = { sheet = true }) { Icon(Icons.Rounded.Tune, stringResource(R.string.filters)) }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { kb?.hide(); onSearched(text); onQuery(query.copy(q = text)) }),
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Nx.Bg2, focusedContainerColor = Nx.Bg2, unfocusedBorderColor = Nx.Line, focusedBorderColor = Nx.Rose2),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                // быстрые фильтры: сортировка, Android, жанры
                if (!explore) Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sorts().forEach { (k, label) -> FilterPill(label, query.sort == k) { onQuery(query.copy(sort = k)) } }
                    Box(Modifier.size(1.dp, 30.dp).background(Nx.Line))
                    FilterPill(stringResource(R.string.android_only), query.platform == "android", icon = R.drawable.brand_android) {
                        onQuery(query.copy(platform = if (query.platform == "android") "" else "android"))
                    }
                    query.tags.forEach { t ->
                        val name = tagGroups.flatMap { it.tags }.firstOrNull { it.key == t }?.name?.pick(lang) ?: t
                        FilterPill("$name  ✕", true) { onQuery(query.copy(tags = query.tags - t)) }
                    }
                    (if (query.kind == "app") appCategories else genres).filter { it.games > 0 || it.key == query.genre }.forEach { g -> FilterPill(genreName(g.key), query.genre == g.key) { onQuery(query.copy(genre = if (query.genre == g.key) "" else g.key)) } }
                }
                if (!explore && total != null) Text(stringResource(R.string.results_n, total), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
            }
        }
        if (explore) {
            // недавние запросы, как в Play: нажатие — искать снова, стрелка — подставить в поле
            if (recent.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.recent_searches), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)) }
                items(recent.take(6), key = { "r-$it" }, span = { GridItemSpan(maxLineSpan) }) { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { text = r; kb?.hide(); onSearched(r); onQuery(query.copy(q = r)) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(Nx.Bg3), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.History, null, tint = Nx.Text, modifier = Modifier.size(22.dp))
                        }
                        Text(r, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp))
                        IconButton(onClick = { text = r; runCatching { focus.requestFocus() } }) { Icon(Icons.Rounded.NorthWest, stringResource(R.string.search_hint), tint = Nx.Muted) }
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
                    ExploreTile(t.name.pick(lang), Icons.Rounded.Search, Modifier.fillMaxWidth(), height = 72.dp) { onQuery(query.copy(tags = setOf(t.key))) }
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
        items(games, key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { g -> PlayListItem(g) { openGame(g.slug) } }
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
            TextButton(onClick = { onQuery(Api.Query(q = query.q)) }) { Text(stringResource(R.string.clear), color = Nx.RoseSoft) }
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
            .border(1.dp, if (on) Nx.Rose2.copy(alpha = .5f) else Nx.Line2, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, tint = if (on) Nx.Text else Nx.Muted, modifier = Modifier.size(14.dp).padding(end = 0.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Text else Nx.Muted, modifier = Modifier.padding(start = if (icon != null) 6.dp else 0.dp))
    }
}
