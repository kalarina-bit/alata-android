package cc.skysparkle.nocturna.ui.screens

import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Developer
import cc.skysparkle.nocturna.ui.Load
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.GameCard
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.brandOf
import cc.skysparkle.nocturna.ui.components.compact
import cc.skysparkle.nocturna.ui.openUrl
import cc.skysparkle.nocturna.ui.rememberLoad
import cc.skysparkle.nocturna.ui.theme.Nx

@Composable
fun DeveloperScreen(username: String, back: () -> Unit, openGame: (String) -> Unit, login: () -> Unit = {}) {
    val app = LocalApp.current!!
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val st by app.settings.state.collectAsState()
    val load = rememberLoad(username, st.mature) { app.api.developer(username) }
    var following by remember(username, st.token) { mutableStateOf(false) }
    var own by remember(username, st.token) { mutableStateOf(false) }
    var followers by remember(username) { mutableStateOf<Int?>(null) }
    LaunchedEffect(username, st.token) { if (st.signedIn) runCatching { app.api.devViewer(username) }.onSuccess { following = it.following; own = it.own } }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.nocturna.ui.components.SkeletonList()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> DeveloperContent(
            s.value.copy(followers = followers ?: s.value.followers), back, openGame,
            following = following, own = own,
            onFollow = {
                if (!st.signedIn) login() else {
                    val want = !following; following = want
                    scope.launch { runCatching { app.api.follow(username, want) }.onSuccess { following = it.following; followers = it.followers }.onFailure { following = !want } }
                }
            },
        )
    }
}

/** Растянуть элемент на ширину экрана поверх отступов сетки */
fun Modifier.fullBleed(side: androidx.compose.ui.unit.Dp) = this.layout { m, c ->
    val px = side.roundToPx()
    val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * px, maxWidth = c.maxWidth + 2 * px))
    layout(c.maxWidth, p.height) { p.place(-px, 0) }
}

/** Убираем markdown-разметку для короткого описания */
private fun plain(md: String?) = md.orEmpty().lines().joinToString("\n") { it.replace(Regex("^#+\\s*"), "").replace(Regex("^[-*+]\\s+"), "• ") }
    .replace(Regex("\\*\\*|__|`"), "").trim()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperContent(d: Developer, back: () -> Unit, openGame: (String) -> Unit, following: Boolean = false, own: Boolean = false, onFollow: () -> Unit = {}) {
    val ctx = LocalContext.current
    LazyVerticalGrid(
        GridCells.Adaptive(160.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Box(Modifier.fullBleed(16.dp)) {
                    Art(d.bannerUrl, Modifier.fillMaxWidth().aspectRatio(16f / 7f), RoundedCornerShape(0.dp))
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Nx.Bg))))
                    IconButton(onClick = back, modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(Nx.Bg.copy(alpha = .6f))) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                }
                Row(Modifier.offset(y = (-36).dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
                    Art(d.avatarUrl, Modifier.size(84.dp).border(3.dp, Nx.Bg, CircleShape), CircleShape.let { RoundedCornerShape(50) })
                    Column(Modifier.padding(start = 14.dp, bottom = 4.dp)) {
                        Text(d.displayName.ifBlank { d.username }, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("@${d.username} · ${compact(d.followers)} ${stringResource(R.string.followers).lowercase()}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (!own) {
                    val bg by animateColorAsState(if (following) Nx.Panel2 else Nx.Rose, label = "fol")
                    Button(
                        onClick = onFollow, colors = ButtonDefaults.buttonColors(containerColor = bg),
                        modifier = Modifier.offset(y = (-24).dp).padding(horizontal = 4.dp).fillMaxWidth().height(46.dp),
                    ) {
                        Icon(if (following) Icons.Rounded.Check else Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                        Text("  " + stringResource(if (following) R.string.following else R.string.follow))
                    }
                }
                if (!d.bio.isNullOrBlank()) Text(plain(d.bio), style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f), modifier = Modifier.offset(y = (-20).dp).padding(horizontal = 4.dp))
                if (d.links.isNotEmpty()) FlowRow(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.links.forEach { l ->
                        val b = brandOf(l.url)
                        Row(
                            Modifier.clip(CircleShape).background(Nx.Bg2).border(1.dp, Nx.Line, CircleShape).clickable { ctx.openUrl(l.url) }.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(15.dp))
                            else Icon(Icons.Rounded.Link, null, tint = Nx.Muted, modifier = Modifier.size(15.dp))
                            Text(l.label.ifBlank { l.url }, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 7.dp), maxLines = 1)
                        }
                    }
                }
                Text(stringResource(R.string.games), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 22.dp, bottom = 4.dp, start = 4.dp))
            }
        }
        items(d.games, key = { it.id }) { g -> GameCard(g) { openGame(g.slug) } }
    }
}
