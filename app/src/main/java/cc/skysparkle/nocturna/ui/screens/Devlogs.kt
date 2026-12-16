package cc.skysparkle.nocturna.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Devlog
import cc.skysparkle.nocturna.ui.Load
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.Empty
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.ago
import cc.skysparkle.nocturna.ui.rememberLoad
import cc.skysparkle.nocturna.ui.theme.Nx

@Composable
fun DevlogsScreen(openDevlog: (Int) -> Unit) {
    val app = LocalApp.current!!
    val load = rememberLoad(app.settings.state.value.mature) { app.api.devlogs(1) }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.nocturna.ui.components.SkeletonList()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DevlogsContent(s.value, openDevlog)
    }
}

@Composable
fun DevlogsContent(list: List<Devlog>, openDevlog: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(stringResource(R.string.devlogs), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)) }
        if (list.isEmpty()) item { Empty(stringResource(R.string.empty_games)) }
        items(list, key = { it.id }) { d ->
            Column(Modifier.animateItem().fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(18.dp)).clickable { openDevlog(d.id) }) {
                Art(d.game.artUrl ?: d.game.coverUrl, Modifier.fillMaxWidth().aspectRatio(21f / 9f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                Column(Modifier.padding(16.dp)) {
                    Text(listOfNotNull(d.game.title, d.version?.let { "v$it" }, ago(d.createdAt)).joinToString(" · ").uppercase(), style = MaterialTheme.typography.labelSmall, color = Nx.RoseSoft)
                    Text(d.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
                    if (d.points.isNotEmpty()) d.points.take(3).forEach { p ->
                        Row(Modifier.padding(top = 6.dp)) {
                            Icon(Icons.Rounded.Check, null, tint = Nx.Rose2, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                            Text(p, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(start = 8.dp))
                        }
                    } else if (d.excerpt.isNotBlank()) Text(d.excerpt, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 3, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
fun DevlogScreen(id: Int, back: () -> Unit, openGame: (String) -> Unit) {
    val app = LocalApp.current!!
    val load = rememberLoad(id) { app.api.devlog(id) }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.nocturna.ui.components.SkeletonList()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DevlogContent(s.value, back, openGame)
    }
}

@Composable
fun DevlogContent(d: Devlog, back: () -> Unit, openGame: (String) -> Unit) {
    val body = remember(d.bodyHtml) { AnnotatedString.fromHtml(d.bodyHtml.orEmpty(), linkStyles = TextLinkStyles(SpanStyle(color = Nx.RoseSoft))) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Box {
                Art(d.game.artUrl ?: d.game.coverUrl, Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(0.dp))
                IconButton(onClick = back, modifier = Modifier.statusBarsPadding().padding(8.dp).clip(RoundedCornerShape(50)).background(Nx.Bg.copy(alpha = .6f))) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                }
            }
        }
        item {
            Column(Modifier.padding(20.dp)) {
                Text(listOfNotNull(d.game.title, d.version?.let { "v$it" }, ago(d.createdAt)).joinToString(" · ").uppercase(), style = MaterialTheme.typography.labelSmall, color = Nx.RoseSoft)
                Text(d.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 6.dp))
                Text(body, style = MaterialTheme.typography.bodyLarge, color = Nx.Text.copy(alpha = .9f), modifier = Modifier.padding(top = 16.dp))
                OutlinedButton(onClick = { openGame(d.game.slug) }, modifier = Modifier.padding(top = 20.dp)) { Text(stringResource(R.string.open_game), color = Nx.Text) }
            }
        }
    }
}
