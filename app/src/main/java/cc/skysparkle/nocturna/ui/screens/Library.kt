package cc.skysparkle.nocturna.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.DownloadProgress
import cc.skysparkle.nocturna.data.LibraryItem
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.bytes
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

/** Строка библиотеки для отрисовки: всё, что нужно показать, без обращений к системе */
data class LibraryRow(val item: LibraryItem, val progress: DownloadProgress?, val installed: Boolean, val newVersion: String?)

@Composable
fun LibraryScreen(openGame: (String) -> Unit) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by app.library.items.collectAsState()
    var updates by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    val rows = items.sortedByDescending { it.addedAt }.map { it ->
        val p = app.library.progress(it).collectAsState(initial = null).value
        LibraryRow(it, p, p?.ok == true && app.library.isInstalled(it), updates[it.slug]?.takeIf { v -> v != it.version })
    }
    LibraryContent(
        rows, checking, checked,
        check = {
            scope.launch {
                checking = true
                runCatching { app.api.updates(items.map { it.slug }.distinct()) }.onSuccess { list -> updates = list.associate { it.slug to (it.version ?: "") } }
                checking = false; checked = true
            }
        },
        open = openGame,
        install = { r ->
            if (r.item.filename.endsWith(".apk", true) || r.item.isBundle) {
                if (!app.library.canInstall()) ctx.startActivity(app.library.installPermissionIntent())
                else if (r.item.isBundle) scope.launch {
                    runCatching { app.library.installBundle(r.item) }.onFailure { e ->
                        android.widget.Toast.makeText(ctx, ctx.getString(R.string.install_failed, e.message.orEmpty()), android.widget.Toast.LENGTH_LONG).show()
                    }
                }
                else runCatching { ctx.startActivity(app.library.installIntent(r.item)) }
            }
        },
        launch = { r -> app.library.launchIntent(r.item)?.let { ctx.startActivity(it) } },
        remove = { r -> scope.launch { app.library.cancel(r.item) } },
    )
}

@Composable
fun LibraryContent(
    rows: List<LibraryRow>, checking: Boolean, checked: Boolean,
    check: () -> Unit, open: (String) -> Unit, install: (LibraryRow) -> Unit, launch: (LibraryRow) -> Unit, remove: (LibraryRow) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.nav_library), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                if (rows.isNotEmpty()) TextButton(onClick = check, enabled = !checking) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp)); Text("  " + stringResource(R.string.check_updates))
                }
            }
        }
        if (rows.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Inventory2, null, tint = Nx.Dim, modifier = Modifier.size(44.dp))
                Text(stringResource(R.string.library_empty), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 12.dp))
            }
        }
        val upd = rows.filter { it.newVersion != null }
        if (upd.isNotEmpty()) item { Text(stringResource(R.string.library_updates), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
        items(upd, key = { "u" + it.item.slug + it.item.fileId }) { r -> Box(Modifier.animateItem()) { Row(r, open, install, launch, remove) } }
        if (checked && upd.isEmpty() && rows.isNotEmpty()) item {
            Text(stringResource(R.string.up_to_date), style = MaterialTheme.typography.bodySmall, color = Nx.Ok, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }
        val rest = rows.filter { it.newVersion == null }
        if (rest.isNotEmpty()) item { Text(stringResource(R.string.library_downloaded), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
        items(rest, key = { it.item.slug + it.item.fileId }) { r -> Box(Modifier.animateItem()) { Row(r, open, install, launch, remove) } }
    }
}

@Composable
private fun Row(r: LibraryRow, open: (String) -> Unit, install: (LibraryRow) -> Unit, launch: (LibraryRow) -> Unit, remove: (LibraryRow) -> Unit) {
    val p = r.progress
    Column(Modifier.fillMaxWidth().clickable { open(r.item.slug) }.padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Art(r.item.coverUrl, Modifier.width(96.dp).aspectRatio(16f / 9f), RoundedCornerShape(10.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(r.item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(r.item.version?.let { "v$it" }, r.newVersion?.let { "→ v$it" }, bytes(p?.total?.takeIf { it > 0 } ?: r.item.size).ifBlank { null }).joinToString(" "),
                    style = MaterialTheme.typography.bodySmall, color = if (r.newVersion != null) Nx.RoseSoft else Nx.Muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                p?.running == true -> TextButton(onClick = { remove(r) }) { Text(stringResource(R.string.cancel), color = Nx.Muted) }
                r.newVersion != null -> FilledTonalButton(onClick = { open(r.item.slug) }) { Text(stringResource(R.string.update)) }
                r.installed -> FilledTonalButton(onClick = { launch(r) }) { Text(stringResource(R.string.open)) }
                p?.ok == true && (r.item.filename.endsWith(".apk", true) || r.item.isBundle) -> FilledTonalButton(onClick = { install(r) }) { Text(stringResource(R.string.install)) }
                p?.failed == true -> Text(stringResource(R.string.download_failed), style = MaterialTheme.typography.bodySmall, color = Nx.Err)
            }
            if (p?.running != true) IconButton(onClick = { remove(r) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.remove), tint = Nx.Dim) }
        }
        if (p?.running == true) {
            val f = p.fraction
            val pa by animateFloatAsState(f ?: 0f, tween(450), label = "p")
            if (f != null) LinearProgressIndicator(progress = { pa }, drawStopIndicator = {}, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(4.dp).clip(CircleShape), color = Nx.Rose2, trackColor = Nx.Panel2)
            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(4.dp).clip(CircleShape), color = Nx.Rose2, trackColor = Nx.Panel2)
        }
    }
}
