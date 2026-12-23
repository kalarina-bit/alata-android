package cc.skysparkle.alata.ui.screens

import androidx.compose.foundation.shape.CircleShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.Devlog
import cc.skysparkle.alata.ui.Load
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Art
import cc.skysparkle.alata.ui.components.Empty
import cc.skysparkle.alata.ui.components.ErrorBox
import cc.skysparkle.alata.ui.components.Loading
import cc.skysparkle.alata.ui.components.ago
import cc.skysparkle.alata.ui.rememberLoad
import cc.skysparkle.alata.ui.theme.Nx

@Composable
fun DevlogsScreen(openDevlog: (Int) -> Unit) {
    val app = LocalApp.current!!
    val signedIn = app.settings.state.value.signedIn
    var following by rememberSaveable { mutableStateOf(false) }
    val load = rememberLoad(app.settings.state.value.mature, following) { app.api.devlogs(1, following) }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.alata.ui.components.SkeletonList()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DevlogsContent(s.value, openDevlog, following = following, onTab = if (signedIn) { f -> following = f } else null)
    }
}

/** Лента девлогов как на itch.io: превью слева, заголовок, «запись для игры от автора · когда», отрывок */
@Composable
fun DevlogsContent(list: List<Devlog>, openDevlog: (Int) -> Unit, following: Boolean = false, onTab: ((Boolean) -> Unit)? = null) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item {
            Column(Modifier.padding(top = 20.dp, bottom = 8.dp)) {
                Text(stringResource(R.string.devlogs), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.devlogs_sub), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 2.dp))
                if (onTab != null) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabPill(stringResource(R.string.latest), !following) { onTab(false) }
                    TabPill(stringResource(R.string.from_followed), following) { onTab(true) }
                }
            }
        }
        if (list.isEmpty()) item { Empty(stringResource(if (following) R.string.no_followed_posts else R.string.no_posts)) }
        items(list, key = { it.id }) { d -> DevlogRow(d, Modifier.animateItem()) { openDevlog(d.id) } }
    }
}

@Composable
private fun TabPill(t: String, on: Boolean, click: () -> Unit) {
    Text(t, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Text else Nx.Muted,
        modifier = Modifier.clip(Pill).background(if (on) Nx.Bg3 else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.dp, if (on) Nx.Line2 else androidx.compose.ui.graphics.Color.Transparent, Pill).clickable(onClick = click).padding(horizontal = 12.dp, vertical = 8.dp))
}

@Composable
private fun DevlogRow(d: Devlog, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(4.dp)).background(Nx.Bg2)
            .border(1.dp, Nx.Line, RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(12.dp),
    ) {
        Art(d.game.artUrl ?: d.game.coverUrl, Modifier.width(112.dp).aspectRatio(315f / 250f).border(1.dp, Nx.Line, RoundedCornerShape(3.dp)), RoundedCornerShape(3.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(d.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Black), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(byLine(d), style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            val ex = d.points.takeIf { it.isNotEmpty() }?.joinToString(" • ") ?: d.excerpt
            if (ex.isNotBlank()) Text(ex, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** «Запись для Игры от Автора · 3 дня назад · v1.2» */
@Composable
private fun byLine(d: Devlog): AnnotatedString {
    val forGame = stringResource(R.string.devlog_for)
    val by = stringResource(R.string.devlog_by)
    return androidx.compose.ui.text.buildAnnotatedString {
        append("$forGame ")
        pushStyle(SpanStyle(color = Nx.Rose, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)); append(d.game.title); pop()
        d.author?.let { a -> append(" $by "); pushStyle(SpanStyle(color = Nx.Rose, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)); append(a.displayName.ifBlank { a.username }); pop() }
        append(" · " + ago(d.createdAt))
        d.version?.let { append(" · v$it") }
    }
}

@Composable
fun DevlogScreen(id: Int, back: () -> Unit, openGame: (String) -> Unit, openDevlog: (Int) -> Unit = {}) {
    val app = LocalApp.current!!
    val load = rememberLoad(id) { app.api.devlog(id) }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.alata.ui.components.SkeletonList()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DevlogContent(s.value, back, openGame, openDevlog)
    }
}

/** Запись девлога как на itch.io: заголовок, автор и дата, текст, «Скачать игру», предыдущая/следующая, другие записи */
@Composable
fun DevlogContent(d: Devlog, back: () -> Unit, openGame: (String) -> Unit, openDevlog: (Int) -> Unit = {}) {
    val body = remember(d.bodyHtml) { AnnotatedString.fromHtml(d.bodyHtml.orEmpty(), linkStyles = TextLinkStyles(SpanStyle(color = Nx.Rose))) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
                Text(
                    d.game.title, style = MaterialTheme.typography.titleMedium, color = Nx.Rose, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).clip(Pill).clickable { openGame(d.game.slug) }.padding(horizontal = 6.dp, vertical = 8.dp),
                )
                Text(stringResource(R.string.devlogs), style = MaterialTheme.typography.labelLarge, color = Nx.Muted, modifier = Modifier.padding(end = 12.dp))
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(d.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    d.author?.let { a -> cc.skysparkle.alata.ui.components.Avatar(a.avatarUrl, a.displayName.ifBlank { a.username }, 28.dp); Spacer(Modifier.width(10.dp)) }
                    Text(byLine(d), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
                }
                Text(body, style = MaterialTheme.typography.bodyLarge, color = Nx.Text.copy(alpha = .92f), modifier = Modifier.padding(top = 18.dp))
            }
        }
        // «Скачать игру» — как блок «Get Game» под записью на itch.io
        item {
            Row(
                Modifier.padding(horizontal = 20.dp).padding(top = 24.dp).fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Nx.Bg2)
                    .border(1.dp, Nx.Line, RoundedCornerShape(4.dp)).clickable { openGame(d.game.slug) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Art(d.game.coverUrl, Modifier.width(84.dp).aspectRatio(315f / 250f), RoundedCornerShape(3.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.get_game, d.game.title), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (d.game.tagline.isNotBlank()) Text(d.game.tagline, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Button(shape = Pill, onClick = { openGame(d.game.slug) }, colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.OnRose)) {
                    Text(stringResource(R.string.open))
                }
            }
        }
        if (d.prev != null || d.next != null) item {
            Row(Modifier.padding(horizontal = 20.dp).padding(top = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeighbourCard(d.prev, stringResource(R.string.prev_post), false, Modifier.weight(1f), openDevlog)
                NeighbourCard(d.next, stringResource(R.string.next_post), true, Modifier.weight(1f), openDevlog)
            }
        }
        val others = d.more.filter { it.id != d.prev?.id && it.id != d.next?.id }
        if (others.isNotEmpty()) {
            item { Text(stringResource(R.string.more_posts), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp)) }
            items(others, key = { "m" + it.id }) { r ->
                Row(Modifier.fillMaxWidth().clickable { openDevlog(r.id) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.title, style = MaterialTheme.typography.bodyLarge, color = Nx.Rose, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(ago(r.createdAt), style = MaterialTheme.typography.bodySmall, color = Nx.Muted, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun NeighbourCard(r: cc.skysparkle.alata.data.DevlogRef?, label: String, end: Boolean, modifier: Modifier, open: (Int) -> Unit) {
    if (r == null) { Spacer(modifier); return }
    Column(
        modifier.clip(RoundedCornerShape(4.dp)).border(1.dp, Nx.Line, RoundedCornerShape(4.dp)).clickable { open(r.id) }.padding(12.dp),
        horizontalAlignment = if (end) Alignment.End else Alignment.Start,
    ) {
        Text(if (end) "$label →" else "← $label", style = MaterialTheme.typography.labelMedium, color = Nx.Muted)
        Text(r.title, style = MaterialTheme.typography.titleSmall, color = Nx.Rose, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}
