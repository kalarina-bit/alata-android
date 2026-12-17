package cc.skysparkle.nocturna.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.ApiException
import cc.skysparkle.nocturna.data.Devlog
import cc.skysparkle.nocturna.data.LibraryItem
import cc.skysparkle.nocturna.data.MyRating
import cc.skysparkle.nocturna.data.Updates
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.Empty
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.ago
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

/* Экраны из меню аккаунта по образцу Play: «Уведомления» и «Отзывы» */

@Composable
private fun TopTitle(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 6.dp))
    }
}

/* ======================= Уведомления ======================= */

/** Пункт ленты уведомлений */
sealed interface Notice {
    data class UpdatesReady(val count: Int, val titles: List<String>) : Notice
    data class News(val devlog: Devlog) : Notice
}

@Composable
fun NotificationsScreen(back: () -> Unit, openGame: (String) -> Unit, openDevlog: (Int) -> Unit, openLibrary: () -> Unit) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by app.library.items.collectAsState()
    var notices by remember { mutableStateOf<List<Notice>?>(null) }
    var granted by remember { mutableStateOf(Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
    var dismissed by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(items.size) {
        val installed = items.filter { app.library.isInstalled(it) }
        val remote = runCatching { app.api.updates(installed.map { it.slug }.distinct()) }.getOrDefault(emptyList()).associateBy { it.slug }
        val upd = installed.filter { i -> remote[i.slug]?.version?.let { it.isNotBlank() && it != i.version } == true }
        val slugs = items.map { it.slug }.toSet()
        // новости игр из библиотеки: свежие девлоги
        val news = runCatching { app.api.devlogs(1) }.getOrDefault(emptyList()).filter { it.game.slug in slugs }.take(20)
        notices = listOfNotNull(upd.takeIf { it.isNotEmpty() }?.let { Notice.UpdatesReady(it.size, it.map(LibraryItem::title)) }) + news.map { Notice.News(it) }
    }
    NotificationsContent(
        notices, showBanner = !granted && !dismissed, back = back,
        enable = {
            if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            else ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        },
        dismiss = { dismissed = true },
        updateAll = {
            if (!app.library.canInstall()) ctx.startActivity(app.library.installPermissionIntent())
            else scope.launch { Updates.check(app, auto = true) ; openLibrary() }
        },
        openDevlog = openDevlog,
    )
}

@Composable
fun NotificationsContent(
    notices: List<Notice>?, showBanner: Boolean, back: () -> Unit, enable: () -> Unit = {}, dismiss: () -> Unit = {},
    updateAll: () -> Unit = {}, openDevlog: (Int) -> Unit = {},
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopTitle(stringResource(R.string.notifications_title), back)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (showBanner) item {
                Column(Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg3).padding(20.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Nx.Rose), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Notifications, null, tint = Nx.Bg, modifier = Modifier.size(24.dp))
                        }
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(stringResource(R.string.get_updates_faster), style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(R.string.get_updates_faster_text), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End) {
                        Text(stringResource(R.string.not_now), style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(CircleShape).clickable(onClick = dismiss).padding(horizontal = 14.dp, vertical = 10.dp))
                        Text(stringResource(R.string.get_notified), style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(CircleShape).clickable(onClick = enable).padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
            }
            when {
                notices == null -> item { Box(Modifier.fillMaxWidth().height(200.dp)) { Loading() } }
                notices.isEmpty() -> item { Empty(stringResource(R.string.no_notifications)) }
                else -> items(notices) { n ->
                    when (n) {
                        is Notice.UpdatesReady -> Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Nx.Bg3), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.SystemUpdate, null, tint = Nx.Text, modifier = Modifier.size(24.dp))
                            }
                            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                                Text(pluralStringResource(R.plurals.updates_available, n.count, n.count), style = MaterialTheme.typography.titleMedium)
                                Text(n.titles.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.update_all), style = MaterialTheme.typography.titleSmall, color = Nx.Text,
                                    modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = updateAll).padding(vertical = 6.dp))
                            }
                        }
                        is Notice.News -> Row(Modifier.fillMaxWidth().clickable { openDevlog(n.devlog.id) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
                            Art(n.devlog.game.coverUrl, Modifier.size(44.dp), RoundedCornerShape(12.dp))
                            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                                Text(stringResource(R.string.new_in, n.devlog.game.title), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(n.devlog.title, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(ago(n.devlog.createdAt), style = MaterialTheme.typography.bodySmall, color = Nx.Dim, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ======================= Отзывы ======================= */

@Composable
fun ReviewsScreen(back: () -> Unit, openGame: (String) -> Unit, login: () -> Unit) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by app.settings.state.collectAsState()
    val items by app.library.items.collectAsState()
    var posted by remember { mutableStateOf<List<MyRating>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(st.token, reload) {
        posted = if (st.signedIn) runCatching { app.api.myRatings() }.getOrDefault(emptyList()) else emptyList()
    }
    val unreviewed = items.distinctBy { it.slug }.filter { i -> posted?.none { it.game.slug == i.slug } ?: true }
    val tooNew = stringResource(R.string.rate_too_new)
    ReviewsContent(
        st.signedIn, unreviewed, posted, back, openGame, login,
        rate = { slug, stars ->
            scope.launch {
                runCatching { app.api.rate(slug, stars) }
                    .onSuccess { reload++ }
                    .onFailure { e -> android.widget.Toast.makeText(ctx, if ((e as? ApiException)?.code == "account_too_new") tooNew else e.message, android.widget.Toast.LENGTH_LONG).show() }
            }
        },
    )
}

@Composable
fun ReviewsContent(
    signedIn: Boolean, unreviewed: List<LibraryItem>, posted: List<MyRating>?, back: () -> Unit,
    openGame: (String) -> Unit = {}, login: () -> Unit = {}, rate: (String, Int) -> Unit = { _, _ -> }, startTab: Int = 0,
) {
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    val picked = remember { mutableStateMapOf<String, Int>() }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopTitle(stringResource(R.string.reviews), back)
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            listOf(R.string.tab_unreviewed, R.string.tab_posted).forEachIndexed { i, t ->
                Column(Modifier.clickable { tab = i }.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(t), style = MaterialTheme.typography.titleMedium, color = if (tab == i) Nx.Text else Nx.Muted, modifier = Modifier.padding(vertical = 12.dp))
                    Box(Modifier.height(3.dp).width(64.dp).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(if (tab == i) Nx.Text else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Nx.Line))
        if (!signedIn) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.sign_in_reviews), style = MaterialTheme.typography.bodyLarge, color = Nx.Muted)
                Box(Modifier.padding(top = 16.dp)) { PillButton(stringResource(R.string.sign_in), filled = true, onClick = login) }
            }
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (tab == 0) {
                if (unreviewed.isEmpty()) item { Empty(stringResource(R.string.no_reviews)) }
                items(unreviewed, key = { "u" + it.slug }) { i ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                        Row(Modifier.clickable { openGame(i.slug) }, verticalAlignment = Alignment.CenterVertically) {
                            Art(i.iconUrl ?: i.coverUrl, Modifier.size(52.dp).border(1.dp, Nx.Line, RoundedCornerShape(13.dp)), RoundedCornerShape(13.dp))
                            Column(Modifier.padding(start = 16.dp)) {
                                Text(i.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${stringResource(R.string.public_review)} • ${stringResource(R.string.from_library)}", style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (n in 1..5) {
                                val on = n <= (picked[i.slug] ?: 0)
                                Icon(if (on) Icons.Rounded.Star else Icons.Rounded.StarOutline, "$n", tint = if (on) Nx.Star else Nx.Muted,
                                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable { picked[i.slug] = n; rate(i.slug, n) }.padding(4.dp))
                            }
                        }
                        Text(stringResource(R.string.write_review), style = MaterialTheme.typography.titleSmall, color = Nx.Text,
                            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { openGame(i.slug) }.padding(vertical = 6.dp))
                    }
                }
            } else {
                when {
                    posted == null -> item { Box(Modifier.fillMaxWidth().height(200.dp)) { Loading() } }
                    posted.isEmpty() -> item { Empty(stringResource(R.string.no_reviews)) }
                    else -> items(posted, key = { "p" + it.game.id }) { r ->
                        Column(Modifier.fillMaxWidth().clickable { openGame(r.game.slug) }.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Art(r.game.iconUrl ?: r.game.coverUrl, Modifier.size(52.dp).border(1.dp, Nx.Line, RoundedCornerShape(13.dp)), RoundedCornerShape(13.dp))
                                Column(Modifier.padding(start = 16.dp)) {
                                    Text(r.game.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(stringResource(R.string.public_review), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                                }
                            }
                            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                for (n in 1..5) Icon(if (n <= r.stars) Icons.Rounded.Star else Icons.Rounded.StarOutline, null, tint = if (n <= r.stars) Nx.Star else Nx.Dim, modifier = Modifier.size(16.dp))
                                Text("  " + ago(r.ratedAt), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                            }
                            r.comment?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp), maxLines = 4, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
    }
}
