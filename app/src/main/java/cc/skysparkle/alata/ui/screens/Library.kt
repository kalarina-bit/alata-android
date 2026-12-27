package cc.skysparkle.alata.ui.screens

import cc.skysparkle.alata.ui.theme.IconShape
import cc.skysparkle.alata.ui.theme.TagShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.DownloadProgress
import cc.skysparkle.alata.data.LibraryItem
import cc.skysparkle.alata.data.Updates
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Art
import cc.skysparkle.alata.ui.components.bytes
import cc.skysparkle.alata.ui.theme.Nx
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

data class LibraryRow(val item: LibraryItem, val progress: DownloadProgress?, val installed: Boolean, val newVersion: String?)

class LibraryActions(
    val check: () -> Unit = {}, val open: (String) -> Unit = {}, val install: (LibraryRow) -> Unit = {}, val launch: (LibraryRow) -> Unit = {},
    val cancel: (LibraryRow) -> Unit = {}, val update: (LibraryRow) -> Unit = {}, val updateAll: () -> Unit = {},
    val delete: (List<LibraryRow>) -> Unit = {}, val enableWifiUpdates: () -> Unit = {},
)

/** «Управление приложениями», как в Play: вкладки «Обзор» и «Управление» */
@Composable
fun LibraryScreen(openGame: (String) -> Unit) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by app.library.items.collectAsState()
    val st by app.settings.state.collectAsState()
    var updates by remember { mutableStateOf<Map<String, cc.skysparkle.alata.data.Game>>(emptyMap()) }
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    // установили или удалили приложение — сразу пересчитываем «Открыть / Установить»
    val pkgTick = cc.skysparkle.alata.ui.components.rememberPackageTick()
    val rows = items.sortedByDescending { it.addedAt }.map { it ->
        val p = androidx.compose.runtime.key(it.downloadId) { remember(pkgTick) { app.library.progress(it) }.collectAsState(initial = null).value }
        // файл установленного приложения уборка удаляет, но само приложение на месте
        LibraryRow(it, p, (p?.ok == true || p?.gone == true) && pkgTick >= 0 && app.library.isInstalled(it), updates[it.slug]?.takeIf { g -> cc.skysparkle.alata.data.Updates.isOutdated(app, it, g) }?.let { g -> g.apkVersionName ?: g.version ?: "" })
    }
    fun check() = scope.launch {
        if (checking || items.isEmpty()) return@launch
        checking = true
        val slugs = items.map { it.slug }.filter { !it.startsWith("repo:") }.distinct()
        if (slugs.isNotEmpty()) runCatching { app.api.updates(slugs) }.onSuccess { list -> updates = list.associateBy { it.slug } }
        checking = false; checked = true
    }
    // как в Play: обновления проверяются сами при открытии
    LaunchedEffect(items.size) { check() }
    val needPermission = { if (!app.library.canInstall()) { ctx.startActivity(app.library.installPermissionIntent()); true } else false }
    LibraryContent(
        rows, checking, checked, st.autoUpdate == "off",
        LibraryActions(
            check = { check() },
            open = openGame,
            install = { r ->
                // файла уже нет — на странице приложения его можно скачать заново
                if (!app.library.hasFile(r.item)) openGame(r.item.slug)
                else if (!needPermission()) scope.launch {
                    runCatching { app.library.installBundle(r.item) }.onFailure { e ->
                        android.widget.Toast.makeText(ctx, ctx.getString(R.string.install_failed, e.message.orEmpty()), android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            },
            launch = { r -> app.library.launchIntent(r.item)?.let { ctx.startActivity(it) } },
            cancel = { r -> scope.launch { app.library.cancel(r.item) } },
            update = { r -> if (!needPermission()) scope.launch { runCatching { Updates.update(app, r.item) }; updates = updates - r.item.slug } },
            updateAll = {
                if (!needPermission()) scope.launch {
                    rows.filter { it.installed && it.newVersion != null }.forEach { r -> runCatching { Updates.update(app, r.item) } }
                    updates = emptyMap()
                }
            },
            delete = { sel ->
                scope.launch {
                    sel.forEach { r ->
                        // установленное — удаляет система (с подтверждением), скачанный файл убираем сами
                        if (r.installed) app.library.uninstallIntent(r.item)?.let { runCatching { ctx.startActivity(it) } }
                        app.library.remove(r.item)
                    }
                }
            },
            enableWifiUpdates = { scope.launch { app.settings.setAutoUpdate("wifi") } },
        ),
    )
}

@Composable
fun LibraryContent(rows: List<LibraryRow>, checking: Boolean, checked: Boolean, autoUpdateOff: Boolean, a: LibraryActions, startTab: Int = 0) {
    var tab by rememberSaveable { mutableStateOf(startTab) }
    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.manage_apps), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp))
        // вкладки с подчёркиванием
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            listOf(R.string.tab_overview, R.string.tab_manage).forEachIndexed { i, t ->
                Column(Modifier.clickable { tab = i }.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(t), style = MaterialTheme.typography.titleMedium, color = if (tab == i) Nx.Text else Nx.Muted, modifier = Modifier.padding(vertical = 12.dp))
                    Box(Modifier.height(3.dp).width(56.dp).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(if (tab == i) Nx.Accent else androidx.compose.ui.graphics.Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Nx.Line))
        if (tab == 0) Overview(rows, checking, checked, autoUpdateOff, a) else Manage(rows, a)
    }
}

/* ---------------- Обзор: обновления и загрузки ---------------- */
@Composable
private fun Overview(rows: List<LibraryRow>, checking: Boolean, checked: Boolean, autoUpdateOff: Boolean, a: LibraryActions) {
    val upd = rows.filter { it.installed && it.newVersion != null }
    val running = rows.filter { it.progress?.running == true }
    val ready = rows.filter { it.progress?.ok == true && !it.installed && it.newVersion == null }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        if (rows.isEmpty()) {
            item { EmptyLibrary() }
            return@LazyColumn
        }
        if (autoUpdateOff && rows.any { it.installed }) item {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.apps_can_stop), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.apps_can_stop_text), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 8.dp))
                    }
                    Icon(Ph.SystemUpdate, null, tint = Nx.AccentText, modifier = Modifier.padding(start = 12.dp).size(48.dp))
                }
                Text(
                    stringResource(R.string.turn_on_wifi_updates), style = MaterialTheme.typography.titleSmall, color = Nx.AccentText,
                    modifier = Modifier.padding(top = 12.dp).clip(TagShape).clickable(onClick = a.enableWifiUpdates).padding(vertical = 6.dp),
                )
                Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(1.dp).background(Nx.Line))
            }
        }
        // обновления
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (upd.isNotEmpty()) stringResource(R.string.updates_available_n, upd.size) else stringResource(R.string.no_updates),
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f),
                )
                if (upd.isNotEmpty()) PillButton(stringResource(R.string.update_all), filled = true, onClick = a.updateAll)
                else Row(Modifier.clip(CircleShape).clickable(enabled = !checking, onClick = a.check).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (checked && !checking) Ph.CheckCircle else Ph.Refresh, stringResource(R.string.check_updates), tint = Nx.Muted, modifier = Modifier.size(22.dp))
                }
            }
        }
        items(upd, key = { "u" + it.item.slug + it.item.fileId }) { r ->
            AppRow(r, sub = listOfNotNull(r.newVersion?.let { "v$it" }, bytes(r.item.size).ifBlank { null }).joinToString(" • "), onClick = { a.open(r.item.slug) }) {
                PillButton(stringResource(R.string.update), filled = false) { a.update(r) }
            }
        }
        if (running.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.downloading)) }
            items(running, key = { "d" + it.item.slug + it.item.fileId }) { r ->
                AppRow(r, sub = progressText(r.progress), progress = r.progress, onClick = { a.open(r.item.slug) }) {
                    TextButton(shape = Pill, onClick = { a.cancel(r) }) { Text(stringResource(R.string.cancel), color = Nx.Muted) }
                }
            }
        }
        if (ready.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.ready_to_install)) }
            items(ready, key = { "r" + it.item.slug + it.item.fileId }) { r ->
                AppRow(r, sub = bytes(r.item.size), onClick = { a.open(r.item.slug) }) {
                    PillButton(stringResource(R.string.install), filled = false) { a.install(r) }
                }
            }
        }
    }
}

/* ---------------- Управление: список с фильтрами и выбором ---------------- */
@Composable
private fun Manage(rows: List<LibraryRow>, a: LibraryActions) {
    var filter by rememberSaveable { mutableStateOf("all") }
    var byName by rememberSaveable { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    val key = { r: LibraryRow -> "${r.item.slug}:${r.item.fileId}" }
    val list = rows.filter {
        when (filter) { "updates" -> it.newVersion != null; "games" -> it.item.kind != "app"; "apps" -> it.item.kind == "app"; else -> true }
    }.let { l -> if (byName) l.sortedBy { it.item.title.lowercase() } else l }
    val fmt = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("all" to R.string.filter_all, "updates" to R.string.filter_updates, "games" to R.string.filter_games, "apps" to R.string.filter_apps)) { (k, l) ->
                        FilterPill(stringResource(l), filter == k) { filter = k }
                    }
                }
            }
            if (rows.isEmpty()) { item { EmptyLibrary() }; return@LazyColumn }
            item {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.apps_and_games_n, list.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Row(Modifier.clip(TagShape).clickable { byName = !byName }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (byName) R.string.sort_name else R.string.sort_recent), style = MaterialTheme.typography.labelLarge, color = Nx.Muted)
                        Icon(Ph.Sort, null, tint = Nx.Muted, modifier = Modifier.padding(start = 6.dp).size(20.dp))
                    }
                }
            }
            items(list, key = { "m" + key(it) }) { r ->
                val sub = listOfNotNull(bytes(r.item.size).ifBlank { null }, stringResource(R.string.added_on, fmt.format(Date(r.item.addedAt)))).joinToString(" • ")
                AppRow(r, sub = sub, onClick = { a.open(r.item.slug) }) {
                    Checkbox(key(r) in selected, { on -> if (on) selected += key(r) else selected -= key(r) },
                        colors = CheckboxDefaults.colors(checkedColor = Nx.Accent, checkmarkColor = Nx.OnAccent, uncheckedColor = Nx.Muted))
                }
            }
        }
        // панель действий для выбранного
        if (selected.isNotEmpty()) Row(
            Modifier.fillMaxWidth().background(Nx.Panel).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.selected_n, selected.size), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            PillButton(stringResource(R.string.delete), filled = true) {
                a.delete(rows.filter { key(it) in selected }); selected.clear()
            }
        }
    }
}

@Composable
private fun AppRow(r: LibraryRow, sub: String, progress: DownloadProgress? = null, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Art(r.item.iconUrl ?: r.item.coverUrl, Modifier.size(52.dp), IconShape)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(r.item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            trailing()
        }
        if (progress?.running == true) {
            val f = progress.fraction
            val pa by animateFloatAsState(f ?: 0f, tween(450), label = "p")
            if (f != null) LinearProgressIndicator(progress = { pa }, drawStopIndicator = {}, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(4.dp).clip(CircleShape), color = Nx.Accent, trackColor = Nx.Soft)
            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(4.dp).clip(CircleShape), color = Nx.Accent, trackColor = Nx.Soft)
        }
    }
}

private fun progressText(p: DownloadProgress?): String =
    if (p == null || p.total <= 0) "" else "${bytes(p.done)} / ${bytes(p.total)}"

@Composable
private fun SectionTitle(t: String) =
    Text(t, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp))

/** Кнопка: главная («Обновить всё») или спокойная («Обновить») */
@Composable
fun PillButton(text: String, filled: Boolean, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.labelLarge, color = if (filled) Nx.OnAccent else Nx.Text,
        modifier = Modifier.clip(Pill).then(if (filled) Modifier.background(Nx.Accent) else Modifier.background(Nx.Soft))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
private fun EmptyLibrary() {
    Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.feather), null, Modifier.height(84.dp))
        Text(stringResource(R.string.library_empty), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 12.dp))
    }
}

