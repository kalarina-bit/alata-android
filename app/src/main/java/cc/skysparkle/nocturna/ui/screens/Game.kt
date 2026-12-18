package cc.skysparkle.nocturna.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import cc.skysparkle.nocturna.data.ApiException
import cc.skysparkle.nocturna.ui.components.CommentsSection
import cc.skysparkle.nocturna.ui.components.RateCard
import cc.skysparkle.nocturna.ui.components.LikeButton
import cc.skysparkle.nocturna.ui.components.SocialActions
import cc.skysparkle.nocturna.ui.components.SocialState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.DownloadProgress
import cc.skysparkle.nocturna.data.GameDetail
import cc.skysparkle.nocturna.data.GameFile
import cc.skysparkle.nocturna.data.Label
import cc.skysparkle.nocturna.data.LibraryItem
import cc.skysparkle.nocturna.ui.Load
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.ErrorBox
import cc.skysparkle.nocturna.ui.components.Loading
import cc.skysparkle.nocturna.ui.components.PlatformIcons
import cc.skysparkle.nocturna.ui.components.Stars
import cc.skysparkle.nocturna.ui.components.ago
import cc.skysparkle.nocturna.ui.components.brandOf
import cc.skysparkle.nocturna.ui.components.bytes
import cc.skysparkle.nocturna.ui.components.compact
import cc.skysparkle.nocturna.ui.components.genreName
import cc.skysparkle.nocturna.ui.components.platformBrand
import cc.skysparkle.nocturna.ui.components.statusName
import cc.skysparkle.nocturna.ui.openUrl
import cc.skysparkle.nocturna.ui.rememberLoad
import cc.skysparkle.nocturna.ui.shareText
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

class GameActions(
    val back: () -> Unit,
    val openDeveloper: (String) -> Unit,
    val openDevlog: (Int) -> Unit,
    val openTag: (String) -> Unit,
    val login: () -> Unit = {},
    val openSimilar: (String) -> Unit = {},
)

/** Состояние кнопки установки — отдельно от экрана, чтобы его можно было подставить в тестах */
sealed interface InstallState {
    data object NoApk : InstallState
    data object Idle : InstallState
    data class Downloading(val progress: Float?) : InstallState
    data class Ready(val installed: Boolean, val outdated: Boolean) : InstallState
    data object Failed : InstallState
}

class InstallActions(val download: () -> Unit, val cancel: () -> Unit, val install: () -> Unit, val launch: () -> Unit)

/** Отзывы, тестирование, предрегистрация — состояние отдельно, чтобы подставлять в тестах */
data class GameExtrasState(
    val reviews: List<cc.skysparkle.nocturna.data.Review> = emptyList(),
    val preregistered: Boolean = false,
    val preregCount: Int = 0,
    val tester: String? = null,
    val usingBeta: Boolean = false,
)

class GameExtrasActions(
    val prereg: () -> Unit = {},
    val join: () -> Unit = {},
    val leave: () -> Unit = {},
    val switchBeta: (Boolean) -> Unit = {},
    val review: (Int, String) -> Unit = { _, _ -> },
    val vote: (cc.skysparkle.nocturna.data.Review, Boolean?) -> Unit = { _, _ -> },
)

@Composable
fun GameScreen(slug: String, a: GameActions) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val mature = app.settings.state.value.mature
    val load = rememberLoad(slug, mature) { app.api.game(slug) }
    val labels = rememberLoad(Unit) { app.api.labels() }
    val similar = rememberLoad(slug, mature) { app.api.similar(slug) }
    when (val s = load.state) {
        Load.Loading -> cc.skysparkle.nocturna.ui.components.SkeletonGame()
        is Load.Err -> ErrorBox(s.error) { load.reload() }
        is Load.Ok -> {
            val g = s.value
            val items by app.library.items.collectAsState()
            // тестер может поставить бета-версию вместо релиза
            var usingBeta by remember(slug) { mutableStateOf(g.betaApk?.let { b -> items.any { it.slug == g.slug && it.fileId == b.id } } ?: false) }
            var extras by remember(slug) { mutableStateOf(GameExtrasState(g.topReviews, g.prereg.me, g.prereg.count, g.testingInfo.me, usingBeta)) }
            val apk = if (usingBeta && extras.tester == "active") g.betaApk ?: g.apk else g.apk
            val item: LibraryItem? = apk?.let { f -> items.firstOrNull { it.slug == g.slug && it.fileId == f.id } }
            // один поток прогресса на загрузку (раньше он пересоздавался при каждой перерисовке)
            val progressFlow = remember(item?.downloadId) { item?.let { app.library.progress(it) } }
            val progress: DownloadProgress? = progressFlow?.collectAsState(initial = null)?.value
            var askPermission by remember { mutableStateOf(false) }
            // после возврата из установщика или настроек заново проверяем, установлено ли приложение
            var resumes by remember { mutableIntStateOf(0) }
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            DisposableEffect(lifecycle) {
                val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumes++ }
                lifecycle.addObserver(obs)
                onDispose { lifecycle.removeObserver(obs) }
            }
            val state = when {
                apk == null -> InstallState.NoApk
                item == null -> InstallState.Idle
                progress == null || progress.running -> InstallState.Downloading(progress?.fraction)
                progress.failed -> InstallState.Failed
                else -> { resumes; InstallState.Ready(installed = app.library.isInstalled(item), outdated = item.version != g.version) }
            }
            val curItem by rememberUpdatedState(item)
            fun startInstaller() {
                val it = curItem ?: return
                // APKS/XAPK ставим по частям через PackageInstaller, обычный APK — системным установщиком
                // и APK, и APKS/XAPK — через PackageInstaller: потом Nocturna сможет обновлять приложение сама
                scope.launch {
                    runCatching { app.library.installBundle(it) }.onFailure { e ->
                        android.widget.Toast.makeText(ctx, ctx.getString(R.string.install_failed, e.message.orEmpty()), android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
            // разрешение «Установка из этого источника»: вернулись из настроек — сразу ставим, без второго нажатия
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                if (app.library.canInstall()) startInstaller()
            }
            fun installNow() { if (!app.library.canInstall()) askPermission = true else startInstaller() }
            // нажали «Установить» — после скачивания установщик откроется сам, как в магазине
            var autoInstall by remember(slug) { mutableStateOf(false) }
            LaunchedEffect(state, autoInstall) {
                if (autoInstall && state is InstallState.Ready) { autoInstall = false; if (!state.installed || state.outdated) installNow() }
                if (state is InstallState.Failed) autoInstall = false
            }
            val install = InstallActions(
                download = { autoInstall = true; scope.launch { app.library.download(g, apk!!); app.api.event(g.slug, "install") } },
                cancel = { autoInstall = false; item?.let { scope.launch { app.library.cancel(it) } } },
                install = { installNow() },
                launch = { item?.let { app.library.launchIntent(it) }?.let { ctx.startActivity(it) } },
            )
            val st by app.settings.state.collectAsState()
            var social by remember(slug, st.token) { mutableStateOf(SocialState(signedIn = st.signedIn, likes = g.stats.likes, commentsLoading = true)) }
            var cPage by remember(slug) { mutableIntStateOf(1) }
            val tooFast = stringResource(R.string.error_too_fast)
            val tooNew = stringResource(R.string.rate_too_new)
            fun msg(e: Throwable) = when ((e as? ApiException)?.code) {
                "account_too_new" -> tooNew
                "too_fast", "rate_limited" -> tooFast
                else -> e.message
            }
            LaunchedEffect(slug, st.token, cPage) {
                runCatching { app.api.comments(slug, cPage) }.onSuccess { r ->
                    social = social.copy(comments = if (cPage == 1) r.data else social.comments + r.data, commentsTotal = r.meta?.total ?: r.data.size, commentsLoading = false)
                }.onFailure { social = social.copy(commentsLoading = false) }
                if (st.signedIn && cPage == 1) runCatching { app.api.viewer(slug) }.onSuccess { v ->
                    social = social.copy(liked = v.liked, myRating = v.rating, myReview = v.review, canRate = v.canRate, own = v.own)
                }
            }
            val sa = SocialActions(
                like = {
                    if (!st.signedIn) a.login() else {
                        val want = !social.liked
                        social = social.copy(liked = want, likes = social.likes + if (want) 1 else -1)  // сразу, не дожидаясь сервера
                        scope.launch { runCatching { app.api.like(slug, want) }.onSuccess { social = social.copy(liked = it.liked, likes = it.likes) }.onFailure { social = social.copy(liked = !want, message = msg(it)) } }
                    }
                },
                rate = { stars ->
                    val old = social.myRating
                    social = social.copy(myRating = stars, message = null)
                    scope.launch { runCatching { app.api.rate(slug, stars) }.onFailure { social = social.copy(myRating = old, message = msg(it)) } }
                },
                comment = { text, parent ->
                    scope.launch {
                        runCatching { app.api.postComment(slug, text, parent) }.onSuccess { c ->
                            social = if (c.parentId == null) social.copy(comments = listOf(c) + social.comments, commentsTotal = social.commentsTotal + 1, message = null)
                            else social.copy(comments = social.comments.map { if (it.id == c.parentId) it.copy(replies = it.replies + c) else it }, message = null)
                        }.onFailure { social = social.copy(message = msg(it)) }
                    }
                },
                delete = { id ->
                    scope.launch {
                        runCatching { app.api.deleteComment(id) }.onSuccess {
                            social = social.copy(
                                comments = social.comments.filter { it.id != id }.map { it.copy(replies = it.replies.filter { r -> r.id != id }) },
                                commentsTotal = social.commentsTotal - if (social.comments.any { it.id == id }) 1 else 0,
                            )
                        }
                    }
                },
                moreComments = { social = social.copy(commentsLoading = true); cPage++ },
                login = a.login,
            )
            val reviewSaved = stringResource(R.string.review_saved)
            val ea = GameExtrasActions(
                prereg = {
                    if (!st.signedIn) a.login() else {
                        val want = !extras.preregistered
                        extras = extras.copy(preregistered = want, preregCount = extras.preregCount + if (want) 1 else -1)
                        scope.launch { runCatching { app.api.prereg(slug, want) }.onFailure { extras = extras.copy(preregistered = !want); social = social.copy(message = msg(it)) } }
                    }
                },
                join = {
                    if (!st.signedIn) a.login() else scope.launch {
                        runCatching { app.api.beta(slug, true) }.onSuccess { extras = extras.copy(tester = it.status) }.onFailure { social = social.copy(message = msg(it)) }
                    }
                },
                leave = { scope.launch { runCatching { app.api.beta(slug, false) }.onSuccess { extras = extras.copy(tester = null, usingBeta = false); usingBeta = false } } },
                switchBeta = { b -> usingBeta = b; extras = extras.copy(usingBeta = b) },
                review = { stars, text ->
                    scope.launch {
                        runCatching { app.api.review(slug, stars, text, android.os.Build.MODEL.take(60)) }.onSuccess {
                            social = social.copy(myRating = it.rating, myReview = it.review, message = reviewSaved)
                            runCatching { app.api.reviews(slug) }.onSuccess { r -> extras = extras.copy(reviews = r.take(6)) }
                        }.onFailure { social = social.copy(message = msg(it)) }
                    }
                },
                vote = { r, v ->
                    extras = extras.copy(reviews = extras.reviews.map {
                        if (it.user.username != r.user.username) it
                        else it.copy(myVote = v, helpful = it.helpful + (if (v == true) 1 else 0) - (if (r.myVote == true) 1 else 0))
                    })
                    scope.launch { runCatching { app.api.helpful(slug, r.user.username, v) } }
                },
            )
            GameContent(g, (labels.state as? Load.Ok)?.value ?: emptyList(), state, install, a, social, sa, (similar.state as? Load.Ok)?.value ?: emptyList(), extras, ea)
            if (askPermission) AlertDialog(
                onDismissRequest = { askPermission = false },
                title = { Text(stringResource(R.string.install_permission)) },
                text = { Text(stringResource(R.string.install_permission_text)) },
                confirmButton = { TextButton(onClick = { askPermission = false; runCatching { permission.launch(app.library.installPermissionIntent()) } }) { Text(stringResource(R.string.open_settings)) } },
                dismissButton = { TextButton(onClick = { askPermission = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameContent(
    g: GameDetail, labels: List<Label>, install: InstallState, ia: InstallActions, a: GameActions,
    social: SocialState = SocialState(likes = g.stats.likes), sa: SocialActions = SocialActions(),
    similar: List<cc.skysparkle.nocturna.data.Game> = emptyList(),
    ex: GameExtrasState = GameExtrasState(g.topReviews, g.prereg.me, g.prereg.count, g.testingInfo.me),
    ea: GameExtrasActions = GameExtrasActions(),
) {
    var aboutOpen by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val lang = LocalConfiguration.current.locales[0].language
    var viewer by remember { mutableStateOf<Int?>(null) }
    val shots = remember(g) { g.phoneScreenshots + g.screenshots }
    val list = rememberLazyListState()
    // планшет: слева медиа, описание и отзывы, справа установка, файлы и информация
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    fun androidx.compose.foundation.lazy.LazyListScope.gameItems(M: Boolean, S: Boolean) {
        /* ---- шапка ---- */
        if (M) item {
            Box(Modifier.fillMaxWidth().aspectRatio(if (wide) 2.2f else 16f / 10f).clipToBounds()) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        if (list.firstVisibleItemIndex == 0) {
                            val y = list.firstVisibleItemScrollOffset.toFloat()
                            translationY = y * .5f; alpha = (1f - y / (size.height * 1.2f)).coerceIn(0f, 1f)
                        }
                    },
                ) {
                    Art(g.screenshots.firstOrNull() ?: g.coverUrl, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                    // тень: сверху под кнопками и плавный уход фото в фон снизу
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xA6050505), .28f to Color.Transparent, .5f to Color.Transparent, .78f to Nx.Bg.copy(alpha = .75f), 1f to Nx.Bg)))
                }
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp)) {
                    RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), a.back)
                    Spacer(Modifier.weight(1f))
                    LikeButton(social.liked, sa.like)
                    Spacer(Modifier.width(8.dp))
                    RoundIcon(Icons.Rounded.Share, stringResource(R.string.share_link)) { ctx.shareText("${g.title} — ${g.url}") }
                }
            }
        }
        if (M) item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    g.iconUrl?.let { Art(it, Modifier.padding(end = 14.dp).size(60.dp).border(1.dp, Nx.Line2, RoundedCornerShape(15.dp)), shape = RoundedCornerShape(15.dp)) }
                    Text(g.title, style = MaterialTheme.typography.displaySmall)
                }
                Text(
                    stringResource(R.string.by_dev, g.developer.displayName), style = MaterialTheme.typography.titleSmall, color = Nx.RoseSoft,
                    modifier = Modifier.padding(top = 4.dp).clip(CircleShape).clickable { a.openDeveloper(g.developer.username) }.padding(vertical = 4.dp),
                )
                if (g.tagline.isNotBlank()) Text(g.tagline, style = MaterialTheme.typography.bodyLarge, color = Nx.Muted, modifier = Modifier.padding(top = 4.dp))
                // как «Есть реклама · Покупки в приложении» в Google Play: только минусы, мелко
                val bad = g.labels.mapNotNull { k -> labels.firstOrNull { it.key == k && it.kind == "bad" } }
                if (bad.isNotEmpty()) Text(bad.joinToString(" · ") { it.name.pick(lang).ifBlank { it.key } }, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, modifier = Modifier.padding(top = 6.dp))
            }
        }
        /* ---- цифры, как у Aurora/Play ---- */
        if (M) item {
            Row(Modifier.padding(top = 18.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                StatCell(
                    top = { Row(verticalAlignment = Alignment.CenterVertically) { Text(g.stats.rating?.let { String.format(java.util.Locale.ROOT, "%.1f", it) } ?: "—", style = MaterialTheme.typography.titleMedium); Icon(Icons.Rounded.Star, null, tint = Nx.Star, modifier = Modifier.size(15.dp).padding(start = 2.dp)) } },
                    label = if (g.stats.ratings > 0) pluralStringResource(R.plurals.ratings, g.stats.ratings, g.stats.ratings) else stringResource(R.string.no_rating),
                )
                StatDivider()
                StatCell({ Text(compact(g.stats.downloads), style = MaterialTheme.typography.titleMedium) }, stringResource(R.string.downloads))
                if (g.genre != null && g.genre != "other") {
                    StatDivider()
                    StatCell({ Icon(genreIcon(g.genre), null, tint = Nx.Text, modifier = Modifier.size(20.dp)) }, genreName(g.genre))
                }
                if (g.mature) {
                    StatDivider()
                    StatCell({ Text("18+", style = MaterialTheme.typography.labelLarge, modifier = Modifier.border(1.5.dp, Nx.Text, RoundedCornerShape(5.dp)).padding(horizontal = 5.dp)) }, stringResource(R.string.adults))
                }
                g.apk?.size?.let { StatDivider(); StatCell({ Text(bytes(it), style = MaterialTheme.typography.titleMedium) }, stringResource(R.string.size)) }
            }
        }
        /* ---- события игры ---- */
        if (M && g.events.isNotEmpty()) item {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { g.events.forEach { EventBanner(it) } }
        }
        /* ---- главное действие: «Скоро выйдет» — предрегистрация, иначе установка ---- */
        if (S) { if (g.comingSoon && install == InstallState.NoApk) item { PreregBlock(g, ex.preregistered, ex.preregCount, ea.prereg, Modifier.padding(horizontal = 20.dp).padding(top = 20.dp)) }
        else item { ActionBlock(g, install, ia) } }
        if (S && ex.usingBeta && ex.tester == "active" && g.betaApk != null) item {
            Text(stringResource(R.string.beta_installing), style = MaterialTheme.typography.bodySmall, color = Nx.Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        if (S && g.testingInfo.mode != "off") item {
            TestingCard(g.copy(testingInfo = g.testingInfo.copy(me = ex.tester)), social.signedIn, ex.usingBeta, ea.join, ea.leave, ea.switchBeta, sa.login,
                Modifier.padding(horizontal = 20.dp).padding(top = 14.dp))
        }
        /* ---- метки (как панель приватности у Neo Store) ---- */
        if (S && g.labels.isNotEmpty()) item { LabelsPanel(g.labels, labels, lang) }
        if (S) item { RateCard(social, sa, Modifier.padding(horizontal = 20.dp).padding(top = 14.dp)) }
        /* ---- скриншоты ---- */
        if (M && shots.isNotEmpty()) item {
            Column(Modifier.padding(top = 26.dp)) {
                SubTitle(stringResource(R.string.screenshots))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    itemsIndexed(shots) { i, u ->
                        // скриншоты с телефона — вертикальные, как в магазине приложений
                        if (i < g.phoneScreenshots.size) Art(u, Modifier.width(132.dp).aspectRatio(9f / 19.5f).border(1.dp, Nx.Line2, RoundedCornerShape(18.dp)).clickable { viewer = i }, shape = RoundedCornerShape(18.dp))
                        else Art(u, Modifier.width(260.dp).aspectRatio(16f / 9f).border(1.dp, Nx.Line, RoundedCornerShape(14.dp)).clickable { viewer = i })
                    }
                }
            }
        }
        /* ---- описание ---- */
        if (M) item { About(g) { aboutOpen = true } }
        if (M && g.changelog.isNotBlank()) item {
            Column(Modifier.padding(top = 26.dp)) {
                SubTitle(stringResource(R.string.changelog) + (g.version?.let { " · v$it" } ?: ""))
                Text(
                    g.changelog, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Nx.Bg2).padding(16.dp),
                )
            }
        }
        if (M && g.latestDevlogs.isNotEmpty()) item {
            Column(Modifier.padding(top = 22.dp)) {
                SubTitle(stringResource(R.string.devlogs))
                g.latestDevlogs.forEach { d ->
                    Row(Modifier.fillMaxWidth().clickable { a.openDevlog(d.id) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(d.version?.let { "v$it" }, ago(d.createdAt)).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = Nx.Dim, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        /* ---- оценки и отзывы ---- */
        if (M) item {
            RatingsSection(g, ex.reviews, social.myRating, social.myReview, social.signedIn && !social.own && social.canRate, social.signedIn, ea.review, ea.vote, sa.login,
                Modifier.padding(top = 24.dp))
        }
        if (S && g.files.isNotEmpty()) item { Files(g.files) }
        if (S && g.support.isNotEmpty()) item { Support(g) }
        if (S && g.links.isNotEmpty()) item {
            Column(Modifier.padding(top = 24.dp)) {
                SubTitle(stringResource(R.string.links))
                FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    g.links.forEach { l ->
                        val b = brandOf(l.url)
                        Row(
                            Modifier.clip(CircleShape).background(Nx.Bg2).border(1.dp, Nx.Line, CircleShape).clickable { ctx.openUrl(l.url) }.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Rounded.Link, null, tint = Nx.Muted, modifier = Modifier.size(16.dp))
                            Text(l.label.ifBlank { l.url.removePrefix("https://") }, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp), maxLines = 1)
                        }
                    }
                }
            }
        }
        if (S) item { Info(g) }
        if (S && g.tagNames.isNotEmpty()) item {
            Column(Modifier.padding(top = 18.dp)) {
                SubTitle(stringResource(R.string.tags))
                FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    g.tagNames.forEach { t ->
                        Text(t.pick(lang), style = MaterialTheme.typography.labelMedium, color = Nx.Text,
                            modifier = Modifier.clip(CircleShape).border(1.dp, Nx.Line2, CircleShape).clickable { a.openTag(t.key) }.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }
        if (M && g.moreByDeveloper.isNotEmpty()) item {
            Column(Modifier.padding(top = 18.dp)) {
                SubTitle(stringResource(R.string.more_by, g.developer.displayName))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                    items(g.moreByDeveloper, key = { it.id }) { sg -> cc.skysparkle.nocturna.ui.components.GameCard(sg, width = 156.dp) { a.openSimilar(sg.slug) } }
                }
            }
        }
        if (M && similar.isNotEmpty()) item {
            Column(Modifier.padding(top = 18.dp)) {
                SubTitle(stringResource(R.string.similar_games))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                    items(similar, key = { it.id }) { sg -> cc.skysparkle.nocturna.ui.components.GameCard(sg, width = 156.dp) { a.openSimilar(sg.slug) } }
                }
            }
        }
        if (M) item { CommentsSection(social, sa, Modifier.padding(top = 24.dp)) }
    }
    if (!wide) LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 32.dp)) { gameItems(M = true, S = true) }
    else Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = list, contentPadding = PaddingValues(bottom = 32.dp)) { gameItems(M = true, S = false) }
        Box(Modifier.fillMaxHeight().width(1.dp).background(Nx.Line))
        LazyColumn(Modifier.width(400.dp).fillMaxHeight(), contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
            item { Spacer(Modifier.statusBarsPadding()) }
            gameItems(M = false, S = true)
        }
    }
    viewer?.let { start -> ScreenshotViewer(shots, start) { viewer = null } }
    if (aboutOpen) AboutDialog(g) { aboutOpen = false }
}

/* ---------------- части экрана ---------------- */


@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x99050505))) { Icon(icon, desc, tint = Nx.Text) }
}

@Composable
private fun Chip(t: String) {
    Text(t, style = MaterialTheme.typography.labelMedium, color = Nx.Text.copy(alpha = .9f),
        modifier = Modifier.clip(CircleShape).background(Nx.Panel2).border(1.dp, Nx.Line, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp))
}

@Composable
private fun SubTitle(t: String) = Text(t, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))

@Composable
private fun StatCell(top: @Composable () -> Unit, label: String) {
    Column(Modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        top()
        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

@Composable
private fun StatDivider() = Box(Modifier.padding(horizontal = 14.dp).width(1.dp).height(26.dp).background(Nx.Line2))

@Composable
private fun ActionBlock(g: GameDetail, s: InstallState, ia: InstallActions) {
    val ctx = LocalContext.current
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp)) {
        AnimatedContent(
            targetState = s,
            contentKey = { it::class },
            transitionSpec = { (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = .96f)) togetherWith fadeOut(tween(150)) using SizeTransform(clip = false) },
            label = "install",
        ) { s ->
        when (s) {
            InstallState.NoApk -> {
                if (g.play != null || g.playableInBrowser) {
                    Button(onClick = { ctx.openUrl(g.url) }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
                        Icon(Icons.Rounded.Language, null, modifier = Modifier.size(18.dp)); Text("  " + stringResource(R.string.in_browser))
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(16.dp)).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.not_for_android), style = MaterialTheme.typography.titleSmall)
                            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.available_on) + "  ", style = MaterialTheme.typography.bodySmall)
                                PlatformIcons(g.platforms, tint = Nx.Text, size = 15.dp)
                            }
                        }
                        OutlinedButton(onClick = { ctx.shareText("${g.title} — ${g.url}") }) { Text(stringResource(R.string.share_link), color = Nx.Text) }
                    }
                }
            }
            InstallState.Idle, InstallState.Failed -> {
                Button(onClick = ia.download, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp)); Text("  " + stringResource(R.string.install) + (g.apk?.size?.let { " · " + bytes(it) } ?: ""))
                }
                if (s == InstallState.Failed) Text(stringResource(R.string.download_failed), color = Nx.Err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
            is InstallState.Downloading -> Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.downloading) + (s.progress?.let { "  ${(it * 100).toInt()}%" } ?: ""), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = ia.cancel) { Text(stringResource(R.string.cancel), color = Nx.Muted) }
                }
                val p by animateFloatAsState(s.progress ?: 0f, tween(450), label = "progress")
                if (s.progress != null) LinearProgressIndicator(progress = { p }, drawStopIndicator = {}, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Nx.Rose2, trackColor = Nx.Panel2)
                else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Nx.Rose2, trackColor = Nx.Panel2)
            }
            is InstallState.Ready -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    s.outdated -> Button(onClick = ia.download, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) { Text(stringResource(R.string.update)) }
                    s.installed -> Button(onClick = ia.launch, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) { Text(stringResource(R.string.open)) }
                    else -> Button(onClick = ia.install, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) { Text(stringResource(R.string.install)) }
                }
                if (s.installed && !s.outdated) OutlinedButton(onClick = ia.install, modifier = Modifier.height(52.dp)) { Text(stringResource(R.string.installed), color = Nx.Muted) }
            }
        }
        }
    }
}

/** Метки: сначала то, на что стоит обратить внимание, потом плюсы */
@Composable
private fun LabelsPanel(keys: List<String>, all: List<Label>, lang: String) {
    val byKey = all.associateBy { it.key }
    val list = keys.mapNotNull { k -> byKey[k] } // неизвестные (устаревшие) метки не показываем
    if (list.isEmpty()) return
    val minus = list.filter { it.kind != "good" }.sortedBy { if (it.kind == "bad") 0 else 1 }
    val plus = list.filter { it.kind == "good" }
    // значок, название и пояснение; плюсы — одной строкой внизу
    Column(
        Modifier.padding(horizontal = 20.dp).padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(18.dp)).padding(16.dp),
    ) {
        Text(stringResource(R.string.labels), style = MaterialTheme.typography.titleSmall)
        minus.forEach { l ->
            Row(Modifier.padding(top = 12.dp)) {
                LabelIcon(l, 18)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(l.name.pick(lang).ifBlank { l.key }, style = MaterialTheme.typography.titleSmall)
                    Text(l.description.pick(lang), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
                }
            }
        }
        if (plus.isNotEmpty()) FlowRow(
            Modifier.padding(top = if (minus.isEmpty()) 10.dp else 14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            plus.forEach { l ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LabelIcon(l, 15)
                    Text(l.name.pick(lang).ifBlank { l.key }, style = MaterialTheme.typography.bodySmall, color = Nx.Muted, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

private fun labelColor(kind: String) = when (kind) { "bad" -> Nx.Text; else -> Nx.Muted }

@Composable
private fun LabelIcon(l: Label, size: Int) {
    val id = afIcon(l.key)
    if (id != 0) Icon(painterResource(id), null, tint = labelColor(l.kind), modifier = Modifier.size(size.dp))
}

@Composable
private fun LabelChip(l: Label, lang: String) {
    val c = labelColor(l.kind)
    Row(
        Modifier.clip(CircleShape).background(c.copy(alpha = .1f)).border(1.dp, c.copy(alpha = .35f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LabelIcon(l, 14)
        Text(l.name.pick(lang).ifBlank { l.key }, style = MaterialTheme.typography.labelMedium, color = c, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
    }
}

private fun afIcon(key: String): Int = when (key) {
    "account" -> R.drawable.af_account; "ads" -> R.drawable.af_ads; "ai" -> R.drawable.af_ai; "antivirus" -> R.drawable.af_antivirus
    "crypto" -> R.drawable.af_crypto; "drm" -> R.drawable.af_drm; "iap" -> R.drawable.af_iap; "no_ads" -> R.drawable.af_no_ads
    "offline" -> R.drawable.af_offline; "online" -> R.drawable.af_online; "open_source" -> R.drawable.af_open_source
    "paywall" -> R.drawable.af_paywall; "third_party" -> R.drawable.af_third_party; "tracking" -> R.drawable.af_tracking
    "translations" -> R.drawable.af_translations; else -> 0
}

@Composable
private fun About(g: GameDetail, openDetails: () -> Unit) {
    var more by remember { mutableStateOf(false) }
    val text = remember(g.descriptionHtml) {
        if (g.descriptionHtml.isNotBlank()) AnnotatedString.fromHtml(
            g.descriptionHtml.replace(Regex("<img[^>]*>"), ""),
            linkStyles = TextLinkStyles(style = SpanStyle(color = Nx.RoseSoft)),
        ) else AnnotatedString(g.descriptionText)
    }
    Column(Modifier.padding(top = 26.dp)) {
        ArrowTitle(stringResource(if (g.kind == "app") R.string.about_app else R.string.about_game), openDetails)
        if (text.isEmpty()) return@Column
        Text(
            text, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .88f),
            maxLines = if (more) Int.MAX_VALUE else 7, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp).animateContentSize(),
        )
        Text(
            stringResource(if (more) R.string.show_less else R.string.show_more), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft,
            modifier = Modifier.padding(horizontal = 12.dp).clip(CircleShape).clickable { more = !more }.padding(8.dp),
        )
    }
}

@Composable
private fun Files(files: List<GameFile>) {
    val ctx = LocalContext.current
    Column(Modifier.padding(top = 22.dp)) {
        SubTitle(stringResource(R.string.files))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).clip(RoundedCornerShape(16.dp)).background(Nx.Bg2)) {
            files.forEachIndexed { i, f ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Nx.Line))
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = f.available) { ctx.openUrl(if (f.external) f.externalUrl ?: f.publicDownloadUrl else f.publicDownloadUrl) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val b = platformBrand(f.platform)
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Nx.Panel2), contentAlignment = Alignment.Center) {
                        if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (f.channel != "stable") Text(stringResource(if (f.channel == "beta") R.string.channel_beta else R.string.channel_alpha), style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 6.dp).clip(CircleShape).border(1.dp, Nx.Line2, CircleShape).padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                        Text(
                            if (f.external) stringResource(R.string.external_file) else listOf(bytes(f.size), f.filename.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        vtText(f)?.let { (t, bad) -> Text(t, style = MaterialTheme.typography.labelMedium, color = if (bad) Nx.Err else Nx.Text, modifier = Modifier.padding(top = 3.dp)) }
                    }
                    Icon(if (!f.available) Icons.Rounded.Lock else if (f.external) Icons.AutoMirrored.Rounded.OpenInNew else Icons.Rounded.Download, null, tint = Nx.Muted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Строка о проверке антивирусом: текст и «плохо ли» */
@Composable
private fun vtText(f: GameFile): Pair<String, Boolean>? {
    val v = f.virustotal ?: return null
    val n = "${v.malicious ?: 0}/${v.engines ?: 0}"
    return when (v.status) {
        "clean" -> stringResource(R.string.vt_clean, n) to false
        "flagged" -> stringResource(R.string.vt_flagged, n) to false
        "malicious" -> stringResource(if (f.available) R.string.vt_allowed else R.string.vt_blocked) to true
        "queued", "scanning" -> stringResource(R.string.vt_waiting) to false
        else -> null
    }
}

/** Поддержать разработчика: деньги идут напрямую ему */
@Composable
private fun Support(g: GameDetail) {
    val ctx = LocalContext.current
    Column(Modifier.padding(top = 24.dp)) {
        SubTitle(stringResource(R.string.support_dev))
        Text(stringResource(R.string.support_direct, g.developer.displayName), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            g.support.forEach { s ->
                val b = brandOf(s.url)
                val host = runCatching { java.net.URI(s.url).host?.removePrefix("www.") }.getOrNull() ?: s.url
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, Nx.Line2, RoundedCornerShape(14.dp)).clickable { ctx.openUrl(s.url) }.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(18.dp))
                    else Icon(Icons.Rounded.Favorite, null, tint = Nx.Text, modifier = Modifier.size(18.dp))
                    Text(SUPPORT_NAMES[s.kind] ?: host, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 12.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = Nx.Dim, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private val SUPPORT_NAMES = mapOf(
    "paypal" to "PayPal", "kofi" to "Ko-fi", "patreon" to "Patreon", "boosty" to "Boosty", "buymeacoffee" to "Buy Me a Coffee",
    "liberapay" to "Liberapay", "opencollective" to "Open Collective", "githubsponsors" to "GitHub Sponsors", "subscribestar" to "SubscribeStar",
    "pixiv" to "pixivFANBOX", "fantia" to "Fantia", "gumroad" to "Gumroad", "stripe" to "Stripe",
)

@Composable
private fun Info(g: GameDetail) {
    val rows = listOfNotNull(
        g.genre?.let { stringResource(R.string.genre) to genreName(it) },
        g.engineName?.let { stringResource(R.string.engine) to it },
        statusName(g.status).ifBlank { null }?.let { stringResource(R.string.status) to it },
        g.version?.let { stringResource(R.string.version) to it },
        g.publishedAt?.let { stringResource(R.string.released) to ago(it) },
        g.updatedAt?.let { stringResource(R.string.updated_at) to ago(it) },
        g.languages.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.languages) to it.joinToString(", ") { l -> l.uppercase() } },
    )
    Column(Modifier.padding(top = 22.dp)) {
        SubTitle(stringResource(R.string.info))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).clip(RoundedCornerShape(16.dp)).background(Nx.Bg2).padding(horizontal = 16.dp, vertical = 6.dp)) {
            rows.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                    Text(k, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.weight(1f))
                    Text(v, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Скриншоты на весь экран с перелистыванием */
@Composable
fun ScreenshotViewer(urls: List<String>, start: Int, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState(initialPage = start) { urls.size }
        Box(Modifier.fillMaxSize().background(Color(0xF2000000))) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
                AsyncImage(urls[i], null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().clickable(onClick = close))
            }
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${pager.currentPage + 1} / ${urls.size}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 12.dp).weight(1f))
                IconButton(onClick = close) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
            }
        }
    }
}
