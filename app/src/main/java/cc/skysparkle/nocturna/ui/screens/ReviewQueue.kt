package cc.skysparkle.nocturna.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.ApiException
import cc.skysparkle.nocturna.data.GameDetail
import cc.skysparkle.nocturna.data.GameFile
import cc.skysparkle.nocturna.data.Submission
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.Empty
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.ago
import cc.skysparkle.nocturna.ui.components.bytes
import cc.skysparkle.nocturna.ui.openUrl
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

/*
 * Проверка новых публикаций: игрок скачивает сборку, запускает и подтверждает,
 * что она работает. Без хотя бы одного такого подтверждения модератор не сможет опубликовать игру.
 */

@Composable
private fun Top(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
fun SubmissionsScreen(back: () -> Unit, open: (Int) -> Unit) {
    val app = LocalApp.current!!
    var list by remember { mutableStateOf<List<Submission>?>(null) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) { runCatching { app.api.submissions() }.onSuccess { list = it; error = null }.onFailure { error = it } }
    SubmissionsContent(list, error, { reload++ }, back, open, docs = { app.api.server + "/review/docs" })
}

@Composable
fun SubmissionsContent(list: List<Submission>?, error: Throwable?, retry: () -> Unit, back: () -> Unit, open: (Int) -> Unit, docs: () -> String = { "" }) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(Nx.Bg).statusBarsPadding()) {
        Top(stringResource(R.string.review_queue), back)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Text(stringResource(R.string.review_intro), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                    Text(stringResource(R.string.review_guide), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft,
                        modifier = Modifier.padding(top = 4.dp).clip(CircleShape).clickable { ctx.openUrl(docs()) }.padding(vertical = 6.dp))
                }
            }
            when {
                error != null && list == null -> item { ErrorBox(error, onRetry = retry) }
                list == null -> item { Loading(Modifier.padding(32.dp)) }
                list.isEmpty() -> item { Empty(stringResource(R.string.review_empty)) }
                else -> items(list, key = { it.id }) { s -> SubmissionRow(s) { open(s.id) } }
            }
        }
    }
}

@Composable
private fun SubmissionRow(s: Submission, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Art(s.game.iconUrl ?: s.game.coverUrl, Modifier.size(56.dp), RoundedCornerShape(14.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(s.game.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${s.game.developer.displayName} · ${ago(s.game.updatedAt)}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
            Progress(s, Modifier.padding(top = 4.dp))
        }
        if (s.status == "changes") StatusPill(stringResource(R.string.changes_requested))
    }
}

@Composable
private fun Progress(s: Submission, modifier: Modifier = Modifier) {
    val ok = s.testsOk >= s.testsNeeded
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (ok) Nx.Text else Nx.Dim, modifier = Modifier.size(14.dp))
        Text(" " + stringResource(R.string.tested_n, s.testsOk, s.testsNeeded), style = MaterialTheme.typography.labelSmall, color = if (ok) Nx.Text else Nx.Muted)
    }
}

@Composable
private fun StatusPill(t: String) = Text(t, style = MaterialTheme.typography.labelSmall, modifier = Modifier.clip(CircleShape).border(1.dp, Nx.Line2, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp))

@Composable
fun SubmissionScreen(id: Int, back: () -> Unit, login: () -> Unit) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by app.settings.state.collectAsState()
    var sub by remember { mutableStateOf<Submission?>(null) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id, reload, st.token) { runCatching { app.api.submission(id) }.onSuccess { sub = it; error = null }.onFailure { error = it } }
    val thanks = stringResource(R.string.review_thanks)
    val started = stringResource(R.string.review_download_started)
    val describe = stringResource(R.string.review_describe)
    when {
        sub == null && error != null -> Column(Modifier.statusBarsPadding()) { Top(stringResource(R.string.review_queue), back); ErrorBox(error!!) { reload++ } }
        sub == null -> Column(Modifier.statusBarsPadding()) { Top(stringResource(R.string.review_queue), back); Loading(Modifier.padding(32.dp)) }
        else -> SubmissionContent(
            sub!!, st.signedIn, busy, message, back, login,
            download = { f ->
                if (!st.signedIn) login()
                else if (f.external) ctx.openUrl(f.externalUrl ?: f.publicDownloadUrl)
                else scope.launch {
                    val g = sub!!.game
                    runCatching {
                        app.library.download(GameDetail(id = g.id, slug = g.slug, title = g.title, coverUrl = g.coverUrl, iconUrl = g.iconUrl, kind = g.kind, version = g.version), f, auth = true)
                    }.onSuccess { message = started }.onFailure { message = it.message }
                }
            },
            submit = { works, device, note ->
                if (!works && note.isBlank()) message = describe
                else {
                    busy = true
                    scope.launch {
                        runCatching { app.api.test(id, works, device, note) }
                            .onSuccess { message = thanks; reload++ }
                            .onFailure { message = (it as? ApiException)?.message ?: it.message }
                        busy = false
                    }
                }
            },
            openWeb = { ctx.openUrl(sub!!.url) },
        )
    }
}

@Composable
fun SubmissionContent(
    s: Submission, signedIn: Boolean, busy: Boolean, message: String?, back: () -> Unit, login: () -> Unit,
    download: (GameFile) -> Unit, submit: (works: Boolean, device: String, note: String) -> Unit, openWeb: () -> Unit,
) {
    var works by remember(s.myTest) { mutableStateOf(s.myTest?.verdict != "issues") }
    var device by remember(s.myTest) { mutableStateOf(s.myTest?.device?.ifBlank { null } ?: "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}") }
    var note by remember(s.myTest) { mutableStateOf(s.myTest?.body.orEmpty()) }
    val fieldColors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Nx.Bg2, focusedContainerColor = Nx.Bg2, unfocusedBorderColor = Nx.Line2, focusedBorderColor = Nx.Rose2, cursorColor = Nx.Rose2)
    LazyColumn(Modifier.fillMaxSize().background(Nx.Bg).statusBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { Top(stringResource(R.string.review_title), back) }
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Art(s.game.iconUrl ?: s.game.coverUrl, Modifier.size(64.dp), RoundedCornerShape(16.dp))
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(s.game.title, style = MaterialTheme.typography.titleLarge)
                    Text(s.game.developer.displayName, style = MaterialTheme.typography.bodySmall)
                    Progress(s, Modifier.padding(top = 4.dp))
                }
            }
            if (s.game.tagline.isNotBlank()) Text(s.game.tagline, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            if (s.note.isNotBlank()) Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Nx.Bg2).padding(14.dp)) {
                Text(stringResource(R.string.author_note), style = MaterialTheme.typography.labelMedium)
                Text(s.note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item { Text(stringResource(R.string.builds_to_test), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp)) }
        items(s.files, key = { it.id }) { f ->
            Row(Modifier.fillMaxWidth().clickable { download(f) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (f.channel != "stable") Text(stringResource(if (f.channel == "beta") R.string.channel_beta else R.string.channel_alpha), style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 6.dp).clip(CircleShape).border(1.dp, Nx.Line2, CircleShape).padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                    Text(listOf(f.platform, if (f.external) stringResource(R.string.external_file) else bytes(f.size)).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                }
                Icon(if (f.external) Icons.AutoMirrored.Rounded.OpenInNew else Icons.Rounded.Download, null, tint = Nx.Muted)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.i_tried_it), style = MaterialTheme.typography.titleMedium)
                if (!signedIn) {
                    Text(stringResource(R.string.review_sign_in), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = login) { Text(stringResource(R.string.sign_in), color = Nx.Text) }
                } else if (s.own) Text(stringResource(R.string.review_own), style = MaterialTheme.typography.bodySmall)
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Choice(stringResource(R.string.works), Icons.Rounded.ThumbUp, works, Modifier.weight(1f)) { works = true }
                        Choice(stringResource(R.string.has_problems), Icons.Rounded.BugReport, !works, Modifier.weight(1f)) { works = false }
                    }
                    OutlinedTextField(device, { device = it.take(80) }, label = { Text(stringResource(R.string.device_os)) }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it.take(2000) }, label = { Text(stringResource(if (works) R.string.what_checked else R.string.what_wrong)) }, minLines = 2, shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { submit(works, device.trim(), note.trim()) }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
                        Text(stringResource(if (s.myTest != null) R.string.update else R.string.confirm))
                    }
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Nx.Muted) }
            }
        }
        if (s.checks.isNotEmpty()) {
            item { Text(stringResource(R.string.checks), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp)) }
            items(s.checks.size) { i ->
                val k = s.checks[i]
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(k.user, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.size(8.dp))
                        StatusPill(stringResource(when {
                            k.kind == "test" && k.verdict == "ok" -> R.string.works
                            k.kind == "test" -> R.string.has_problems
                            k.verdict == "ok" -> R.string.approves
                            else -> R.string.remarks
                        }))
                    }
                    Text(listOf(k.device, ago(k.date)).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
                    if (k.text.isNotBlank()) Text(k.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        item {
            Text(stringResource(R.string.open_discussion), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp).clip(CircleShape).clickable(onClick = openWeb).padding(8.dp))
        }
    }
}

@Composable
private fun Choice(t: String, icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, modifier: Modifier, click: () -> Unit) {
    Row(
        modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Nx.Panel2 else Nx.Bg2).border(1.dp, if (on) Nx.Rose2 else Nx.Line2, RoundedCornerShape(14.dp)).clickable(onClick = click),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (on) Nx.Text else Nx.Muted, modifier = Modifier.size(18.dp))
        Text("  $t", style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Text else Nx.Muted)
        Box(Modifier)
    }
}
