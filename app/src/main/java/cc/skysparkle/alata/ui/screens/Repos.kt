package cc.skysparkle.alata.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.RepoApp
import cc.skysparkle.alata.data.RepoInfo
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Art
import cc.skysparkle.alata.ui.components.bytes
import cc.skysparkle.alata.ui.openUrl
import cc.skysparkle.alata.ui.theme.Nx
import cc.skysparkle.alata.ui.theme.Ph
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/* Программы из репозиториев F-Droid, IzzyOnDroid, Guardian Project и Kali NetHunter.
   Индексы хранит сервер Alata, APK качаются прямо с серверов репозиториев. */

/** Карточки репозиториев для главной «Приложений» */
@Composable
fun RepoStrip(open: (String) -> Unit) {
    val app = LocalApp.current ?: return
    var repos by remember { mutableStateOf<List<RepoInfo>>(emptyList()) }
    LaunchedEffect(Unit) { runCatching { app.api.repos() }.onSuccess { repos = it.filter { r -> r.apps > 0 } } }
    if (repos.isEmpty()) return
    Column(Modifier.padding(top = 22.dp)) {
        Text(stringResource(R.string.repos), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
        Text(stringResource(R.string.repos_sub), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp))
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(repos, key = { it.key }) { r ->
                Column(
                    Modifier.width(150.dp).clip(RoundedCornerShape(20.dp)).background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(20.dp))
                        .clickable { open(r.key) }.padding(14.dp),
                ) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Nx.Bg3), contentAlignment = Alignment.Center) {
                        Icon(repoIcon(r.key), null, tint = Nx.Text, modifier = Modifier.size(20.dp))
                    }
                    Text(r.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                    Text(androidx.compose.ui.res.pluralStringResource(R.plurals.repo_apps_pl, r.apps, r.apps), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
                }
            }
        }
    }
}

private fun repoIcon(key: String) = when (key) { "nethunter" -> Ph.Terminal; "guardian" -> Ph.Shield; else -> Ph.Package }

/** Список программ репозиториев: поиск, фильтр по репозиторию, подгрузка при прокрутке */
@Composable
fun ReposScreen(startRepo: String, back: () -> Unit, openApp: (String, String) -> Unit) {
    val app = LocalApp.current!!
    var repos by remember { mutableStateOf<List<RepoInfo>>(emptyList()) }
    var repo by remember { mutableStateOf(startRepo) }
    var q by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<RepoApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var end by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    val state = rememberLazyListState()
    val ctx = LocalContext.current
    val libItems by app.library.items.collectAsState()
    var picks by remember { mutableStateOf<List<RepoApp>>(emptyList()) }
    LaunchedEffect(libItems.size) {
        val pkgs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            libItems.filter { it.slug.startsWith("repo:") }.mapNotNull { it.packageName }
                .filter { p -> runCatching { ctx.packageManager.getPackageInfo(p, 0) }.isSuccess }
        }
        picks = runCatching { app.api.repoRecommended(pkgs) }.getOrDefault(emptyList())
    }
    LaunchedEffect(repo, q) {
        delay(if (q.isBlank()) 0 else 350)
        loading = true; end = false; page = 0
        list = runCatching { app.api.repoApps(q, repo) }.getOrDefault(emptyList())
        end = list.size < 30; loading = false
        if (repos.isEmpty()) runCatching { app.api.repos() }.onSuccess { repos = it }
    }
    // подгрузка следующей страницы у конца списка
    LaunchedEffect(state, list.size) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }.distinctUntilChanged().collect { last ->
            if (!loading && !end && list.isNotEmpty() && last >= list.size - 4) {
                loading = true
                val more = runCatching { app.api.repoApps(q, repo, offset = list.size) }.getOrDefault(emptyList())
                list = (list + more).distinctBy { it.slug }; end = more.size < 30; loading = false; page++
            }
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.padding(start = 4.dp, top = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.IconButton(onClick = back) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
                Text(stringResource(R.string.repos), style = MaterialTheme.typography.headlineSmall)
            }
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(Nx.Bg3)
                    .border(1.dp, Nx.Line, RoundedCornerShape(24.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ph.Search, null, tint = Nx.Muted, modifier = Modifier.size(20.dp))
                Box(Modifier.padding(start = 10.dp).weight(1f)) {
                    if (q.isEmpty()) Text(stringResource(R.string.repo_search), color = Nx.Muted, style = MaterialTheme.typography.bodyLarge)
                    BasicTextField(q, { q = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = Nx.Text), cursorBrush = SolidColor(Nx.Rose2),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(), modifier = Modifier.fillMaxWidth())
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill(stringResource(R.string.all), repo.isEmpty()) { repo = "" }
                repos.forEach { r -> FilterPill("${r.name} · ${r.apps}", repo == r.key) { repo = r.key } }
            }
    LazyColumn(Modifier.fillMaxSize(), state = state) {
        if (q.isBlank() && picks.isNotEmpty()) item(key = "picks") {
            Text(stringResource(R.string.you_may_like), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 10.dp))
            RepoIconRow(picks) { openApp(it.repo, it.packageName) }
            Spacer(Modifier.height(12.dp))
        }
        items(list, key = { it.slug }) { a -> RepoRow(a) { openApp(a.repo, a.packageName) } }
        item {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                when {
                    loading -> CircularProgressIndicator(color = Nx.Rose2, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                    list.isEmpty() -> Text(stringResource(R.string.nothing_found), color = Nx.Muted)
                }
            }
            Spacer(Modifier.height(90.dp))
        }
    }
    }
}

@Composable
private fun RepoIconRow(list: List<RepoApp>, onClick: (RepoApp) -> Unit) {
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(list, key = { it.slug }) { a ->
            Column(Modifier.width(84.dp).clip(RoundedCornerShape(14.dp)).clickable { onClick(a) }.padding(2.dp)) {
                Art(a.iconUrl, Modifier.size(80.dp).border(1.dp, Nx.Line, RoundedCornerShape(20.dp)), RoundedCornerShape(20.dp), androidx.compose.ui.layout.ContentScale.Fit)
                Text(a.name, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun RepoRow(a: RepoApp, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Art(a.iconUrl, Modifier.size(56.dp).border(1.dp, Nx.Line, RoundedCornerShape(16.dp)), RoundedCornerShape(16.dp), androidx.compose.ui.layout.ContentScale.Fit)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(a.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (a.summary.isNotBlank()) Text(a.summary, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${a.repoName} · ${a.versionName}" + (if (a.size > 0) " · ${bytes(a.size)}" else ""), style = MaterialTheme.typography.labelSmall, color = Nx.Dim, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Страница программы из репозитория: установка, обновление, открыть, удалить */
@Composable
fun RepoAppScreen(repo: String, pkg: String, back: () -> Unit, openApp: (String, String) -> Unit = { _, _ -> }) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf<RepoApp?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(repo, pkg) { runCatching { app.api.repoApp(repo, pkg) }.onSuccess { a = it }.onFailure { error = true } }
    var similar by remember { mutableStateOf<List<RepoApp>>(emptyList()) }
    LaunchedEffect(repo, pkg) { similar = runCatching { app.api.repoSimilar(repo, pkg) }.getOrDefault(emptyList()) }
    val items by app.library.items.collectAsState()
    val ra = a
    if (ra == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (error) Text(stringResource(R.string.load_failed), color = Nx.Muted) else CircularProgressIndicator(color = Nx.Rose2)
        }
        return
    }
    val item = items.lastOrNull { it.slug == ra.slug }
    val progress by remember(item?.downloadId) { item?.let { app.library.progress(it) } ?: kotlinx.coroutines.flow.flowOf(null) }.collectAsState(null)
    // установленная версия — по самому пакету, даже если ставили не через Alata
    var tick by remember { mutableIntStateOf(0) }
    val have = remember(tick, items) {
        runCatching {
            val pi = ctx.packageManager.getPackageInfo(ra.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        }.getOrNull()
    }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    var autoInstall by remember { mutableStateOf(false) }
    fun install() {
        val it = item ?: return
        scope.launch {
            runCatching { app.library.installBundle(it) }.onFailure { e ->
                android.widget.Toast.makeText(ctx, ctx.getString(R.string.install_failed, e.message.orEmpty()), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { if (app.library.canInstall()) install() }
    val p = progress
    val downloaded = item != null && p != null && !p.running && !p.failed
    LaunchedEffect(downloaded, autoInstall) {
        if (autoInstall && downloaded) { autoInstall = false; if (app.library.canInstall()) install() else permission.launch(app.library.installPermissionIntent()) }
    }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item {
            androidx.compose.material3.IconButton(onClick = back, modifier = Modifier.padding(4.dp)) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Art(ra.iconUrl, Modifier.size(88.dp).border(1.dp, Nx.Line2, RoundedCornerShape(22.dp)), RoundedCornerShape(22.dp), androidx.compose.ui.layout.ContentScale.Fit)
                Column(Modifier.padding(start = 16.dp).weight(1f)) {
                    Text(ra.name, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), maxLines = 3)
                    Text(ra.repoName, style = MaterialTheme.typography.titleSmall, color = Nx.Muted)
                }
            }
            Row(Modifier.padding(top = 16.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(ra.versionName)
                if (ra.size > 0) Pill(bytes(ra.size))
                if (ra.license.isNotBlank()) Pill(ra.license)
                ra.antiFeatures.forEach { Pill(it) }
            }
            // кнопки: Установить / Обновить / Открыть + Удалить
            Row(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val installed = have != null
                val outdated = installed && ra.versionCode > (have ?: 0)
                when {
                    p != null && p.running -> Column(Modifier.weight(1f)) {
                        LinearProgressIndicator(progress = { p.fraction ?: 0f }, color = Nx.Rose2, trackColor = Nx.Line2, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape))
                        Text(stringResource(R.string.downloading), style = MaterialTheme.typography.bodySmall, color = Nx.Muted, modifier = Modifier.padding(top = 6.dp))
                    }
                    else -> {
                        if (installed) OutlinedButton(onClick = {
                            runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_DELETE, android.net.Uri.parse("package:${ra.packageName}"))) }
                        }, modifier = Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.uninstall), color = Nx.Text) }
                        val label = when { outdated -> R.string.update; installed -> R.string.open; else -> R.string.install }
                        Button(onClick = {
                            if (installed && !outdated) ctx.packageManager.getLaunchIntentForPackage(ra.packageName)?.let { ctx.startActivity(it) }
                            else if (downloaded && item?.version == ra.versionName) { if (app.library.canInstall()) install() else permission.launch(app.library.installPermissionIntent()) }
                            else { autoInstall = true; scope.launch { app.library.downloadRepo(ra) } }
                        }, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) { Text(stringResource(label)) }
                    }
                }
            }
        }
        if (ra.screenshots.isNotEmpty()) item {
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 22.dp)) {
                items(ra.screenshots) { s -> Art(s, Modifier.height(260.dp).aspectRatio(9f / 18f).border(1.dp, Nx.Line, RoundedCornerShape(16.dp)), RoundedCornerShape(16.dp)) }
            }
        }
        item {
            Column(Modifier.padding(20.dp)) {
                if (ra.summary.isNotBlank()) Text(ra.summary, style = MaterialTheme.typography.titleMedium)
                Text(plain(ra.description), style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f), modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ra.sourceUrl.isNotBlank()) OutlinedButton(onClick = { ctx.openUrl(ra.sourceUrl) }) { Text(stringResource(R.string.source_code), color = Nx.Text) }
                    if (ra.webUrl.isNotBlank()) OutlinedButton(onClick = { ctx.openUrl(ra.webUrl) }) { Text(stringResource(R.string.website), color = Nx.Text) }
                }
                Text(ra.packageName, style = MaterialTheme.typography.labelSmall, color = Nx.Dim, modifier = Modifier.padding(top = 16.dp))
            }
        }
        if (similar.isNotEmpty()) item {
            Text(stringResource(R.string.similar_apps), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 10.dp))
            RepoIconRow(similar) { openApp(it.repo, it.packageName) }
        }
        item { Spacer(Modifier.height(90.dp)) }
    }
}

@Composable
private fun Pill(t: String) = Text(t, style = MaterialTheme.typography.labelLarge, maxLines = 1,
    modifier = Modifier.clip(CircleShape).background(Nx.Bg3).border(1.dp, Nx.Line, CircleShape).padding(horizontal = 14.dp, vertical = 8.dp))

/** Описания в индексах бывают с HTML — показываем простым текстом */
private fun plain(s: String) = s.replace(Regex("<br\\s*/?>|</p>|</li>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<li>", RegexOption.IGNORE_CASE), "• ")
    .replace(Regex("<[^>]+>"), "").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
    .replace(Regex("\n{3,}"), "\n\n").trim()
