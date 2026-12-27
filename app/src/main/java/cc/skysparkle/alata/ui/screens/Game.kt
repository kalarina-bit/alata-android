package cc.skysparkle.alata.ui.screens

import cc.skysparkle.alata.ui.theme.CardShape
import cc.skysparkle.alata.ui.theme.CoverShape
import cc.skysparkle.alata.ui.theme.TagShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import cc.skysparkle.alata.data.ApiException
import cc.skysparkle.alata.ui.components.CommentsSection
import cc.skysparkle.alata.ui.components.RateCard
import cc.skysparkle.alata.ui.components.LikeButton
import cc.skysparkle.alata.ui.components.SocialActions
import cc.skysparkle.alata.ui.components.SocialState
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.DownloadProgress
import cc.skysparkle.alata.data.GameDetail
import cc.skysparkle.alata.data.GameFile
import cc.skysparkle.alata.data.Label
import cc.skysparkle.alata.data.LibraryItem
import cc.skysparkle.alata.ui.Load
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Art
import cc.skysparkle.alata.ui.components.ErrorBox
import cc.skysparkle.alata.ui.components.Loading
import cc.skysparkle.alata.ui.components.PlatformIcons
import cc.skysparkle.alata.ui.components.Stars
import cc.skysparkle.alata.ui.components.ago
import cc.skysparkle.alata.ui.components.brandOf
import cc.skysparkle.alata.ui.components.bytes
import cc.skysparkle.alata.ui.components.compact
import cc.skysparkle.alata.ui.components.genreName
import cc.skysparkle.alata.ui.components.platformBrand
import cc.skysparkle.alata.ui.components.statusName
import cc.skysparkle.alata.ui.openUrl
import cc.skysparkle.alata.ui.rememberLoad
import cc.skysparkle.alata.ui.shareText
import cc.skysparkle.alata.ui.theme.Nx
import kotlinx.coroutines.launch

class GameActions(
    val back: () -> Unit,
    val openDeveloper: (String) -> Unit,
    val openDevlog: (Int) -> Unit,
    val openTag: (String) -> Unit,
    val login: () -> Unit = {},
    val openSimilar: (String) -> Unit = {},
    /** жанр → каталог этого жанра (kind: "app" для категорий приложений) */
    val openGenre: (String, String) -> Unit = { _, _ -> },
    /** метка → каталог игр с этой меткой */
    val openLabel: (String) -> Unit = {},
    /** «18+» → каталог игр 18+ */
    val openAdult: () -> Unit = {},
)

/** Состояние кнопки установки — отдельно от экрана, чтобы его можно было подставить в тестах */
sealed interface InstallState {
    data object NoApk : InstallState
    data object Idle : InstallState
    data class Downloading(val progress: Float?) : InstallState
    data class Ready(val installed: Boolean, val outdated: Boolean) : InstallState
    data object Failed : InstallState
}

class InstallActions(val download: () -> Unit, val cancel: () -> Unit, val install: () -> Unit, val launch: () -> Unit, val uninstall: () -> Unit = {})

/** Отзывы, тестирование, предрегистрация — состояние отдельно, чтобы подставлять в тестах */
data class GameExtrasState(
    val reviews: List<cc.skysparkle.alata.data.Review> = emptyList(),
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
    val vote: (cc.skysparkle.alata.data.Review, Boolean?) -> Unit = { _, _ -> },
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
        Load.Loading -> cc.skysparkle.alata.ui.components.SkeletonGame()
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
            // key: иначе на миг остаётся «готово» от прошлой загрузки, и установщик берёт файл, которого ещё нет
            val progress: DownloadProgress? = androidx.compose.runtime.key(item?.downloadId) { progressFlow?.collectAsState(initial = null)?.value }
            var askPermission by remember { mutableStateOf(false) }
            // после возврата из установщика и по системному событию «пакет установлен/удалён» — заново проверяем
            val resumes = cc.skysparkle.alata.ui.components.rememberPackageTick()
            // приложение может стоять и без загрузки через Alata (или файл уже убран уборкой):
            // смотрим на сам пакет в системе — тогда сразу «Открыть» и «Удалить»
            val pkg = apk?.apk?.packageName ?: item?.let { app.library.apkPackage(it) }
            val sysInfo = remember(pkg, resumes) { pkg?.let { p -> runCatching { ctx.packageManager.getPackageInfo(p, 0) }.getOrNull() } }
            // есть ли на сервере версия новее установленной (без versionCode — сравниваем номер версии загрузки)
            val newer = sysInfo != null && (apk?.apk?.versionCode?.let { it > androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(sysInfo) }
                ?: (item != null && item.version != g.version))
            // файл могла убрать уборка, пока страница открыта
            var fileCheck by remember(slug) { mutableIntStateOf(0) }
            val hasFile = remember(item, progress, resumes, fileCheck) { item != null && progress?.ok == true && app.library.hasFile(item) }
            val updateReady = newer && item != null && hasFile && item.version == g.version
            val state = when {
                apk == null -> if (sysInfo != null) InstallState.Ready(installed = true, outdated = false) else InstallState.NoApk
                item != null && progress != null && progress.running -> InstallState.Downloading(progress.fraction)
                sysInfo != null -> InstallState.Ready(installed = true, outdated = newer)
                item == null -> InstallState.Idle
                progress == null || progress.running -> InstallState.Downloading(progress?.fraction)
                progress.failed -> InstallState.Failed
                !hasFile -> InstallState.Idle
                else -> { resumes; InstallState.Ready(installed = app.library.isInstalled(item), outdated = false) }
            }
            val curItem by rememberUpdatedState(item)
            fun startInstaller() {
                val it = curItem ?: return
                // APKS/XAPK ставим по частям через PackageInstaller, обычный APK — системным установщиком
                // и APK, и APKS/XAPK — через PackageInstaller: потом Alata сможет обновлять приложение сама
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
            // нажали «Установить» — после скачивания установщик откроется сам, как в магазине.
            // Помним номер именно этой загрузки: по прошлой ставить нельзя, её файла может уже не быть
            var autoInstall by remember(slug) { mutableLongStateOf(-1L) }
            LaunchedEffect(autoInstall, item?.downloadId, progress?.status) {
                if (autoInstall < 0 || item?.downloadId != autoInstall || progress == null || progress.running) return@LaunchedEffect
                autoInstall = -1L
                if (progress.ok && (sysInfo == null || newer)) installNow()
            }
            fun fetch() {
                val f = apk ?: return
                scope.launch {
                    runCatching { app.library.download(g, f) }.onSuccess { autoInstall = it.downloadId; app.api.event(g.slug, "install") }.onFailure { e ->
                        android.widget.Toast.makeText(ctx, ctx.getString(R.string.install_failed, e.message.orEmpty()), android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
            val install = InstallActions(
                // «Обновить»: новая версия уже скачана — сразу ставим, иначе скачиваем
                download = { if (updateReady && app.library.hasFile(item!!)) installNow() else fetch() },
                cancel = { autoInstall = -1L; item?.let { scope.launch { app.library.cancel(it) } } },
                install = { if (item != null && app.library.hasFile(item)) installNow() else { fileCheck++; fetch() } },
                launch = { pkg?.let { p -> ctx.packageManager.getLaunchIntentForPackage(p) }?.let { runCatching { ctx.startActivity(it) } } },
                // удаление — системным окном Android
                uninstall = { pkg?.let { p -> runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_DELETE, android.net.Uri.parse("package:$p"))) } } },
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
                confirmButton = { TextButton(shape = Pill, onClick = { askPermission = false; runCatching { permission.launch(app.library.installPermissionIntent()) } }) { Text(stringResource(R.string.open_settings)) } },
                dismissButton = { TextButton(shape = Pill, onClick = { askPermission = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

/** Список, который запоминает номер элемента с ключом-строкой (для прокрутки к разделу) */
private class MarkScope(private val real: androidx.compose.foundation.lazy.LazyListScope, private val marks: MutableMap<String, Int>) :
    androidx.compose.foundation.lazy.LazyListScope by real {
    private var n = 0
    override fun item(key: Any?, contentType: Any?, content: @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Unit) {
        if (key is String) marks[key] = n
        n++
        real.item(key, contentType, content)
    }
    override fun items(
        count: Int, key: ((index: Int) -> Any)?, contentType: (index: Int) -> Any?,
        itemContent: @Composable androidx.compose.foundation.lazy.LazyItemScope.(index: Int) -> Unit,
    ) {
        n += count
        real.items(count, key, contentType, itemContent)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameContent(
    g: GameDetail, labels: List<Label>, install: InstallState, ia: InstallActions, a: GameActions,
    social: SocialState = SocialState(likes = g.stats.likes), sa: SocialActions = SocialActions(),
    similar: List<cc.skysparkle.alata.data.Game> = emptyList(),
    ex: GameExtrasState = GameExtrasState(g.topReviews, g.prereg.me, g.prereg.count, g.testingInfo.me),
    ea: GameExtrasActions = GameExtrasActions(),
) {
    var aboutOpen by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val lang = LocalConfiguration.current.locales[0].language
    var viewer by remember { mutableStateOf<Int?>(null) }
    val shots = remember(g) { g.phoneScreenshots + g.screenshots }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val marks = remember { mutableMapOf<String, Int>() }
    // нажали на оценку — к разделу «Оценки и отзывы»
    val toRatings: () -> Unit = { marks["ratings"]?.let { i -> scope.launch { list.animateScrollToItem(i) } } }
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
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Nx.Bg.copy(alpha = .72f), .26f to Color.Transparent, .5f to Color.Transparent, .8f to Nx.Bg.copy(alpha = .75f), 1f to Nx.Bg)))
                }
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp)) {
                    RoundIcon(Ph.ArrowBack, stringResource(R.string.back), a.back)
                    Spacer(Modifier.weight(1f))
                    LikeButton(social.liked, sa.like)
                    Spacer(Modifier.width(8.dp))
                    RoundIcon(Ph.Share, stringResource(R.string.share_link)) { ctx.shareText("${g.title} — ${g.url}") }
                }
            }
        }
        if (M) item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                // как в макете: крупный значок, рядом название и студия
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Art(g.iconUrl ?: g.coverUrl, Modifier.padding(end = 16.dp).size(88.dp).border(3.dp, Nx.Bg, CardShape), shape = CardShape)
                    Column(Modifier.weight(1f)) {
                        Text(g.title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), maxLines = 3)
                        Text(
                            g.developer.displayName, style = MaterialTheme.typography.titleSmall, color = Nx.Muted,
                            modifier = Modifier.padding(top = 2.dp).clip(CircleShape).clickable { a.openDeveloper(g.developer.username) }.padding(vertical = 4.dp),
                        )
                    }
                }
                if (g.tagline.isNotBlank()) Text(g.tagline, style = MaterialTheme.typography.bodyLarge, color = Nx.Muted, modifier = Modifier.padding(top = 4.dp))
            }
        }
        /* ---- цифры — «таблетками», как в макете ---- */
        if (M) item {
            Row(Modifier.padding(top = 16.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatPill(Ph.Star, (g.stats.rating?.let { String.format(java.util.Locale.ROOT, "%.1f", it) } ?: "—") +
                    if (g.stats.ratings > 0) " · " + pluralStringResource(R.plurals.ratings, g.stats.ratings, g.stats.ratings) else "", onClick = toRatings)
                StatPill(Ph.Download, compact(g.stats.downloads))
                g.apk?.size?.let { StatPill(Ph.Database, bytes(it)) }
                if (g.genre != null && g.genre != "other") StatPill(genreIcon(g.genre), genreName(g.genre)) { a.openGenre(g.genre, g.kind) }
                if (g.mature) StatPill(null, "18+", onClick = a.openAdult)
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
        if (S && g.labels.isNotEmpty()) item { LabelsPanel(g.labels, labels, lang, a.openLabel) }
        /* ---- скриншоты ---- */
        if (M && shots.isNotEmpty()) item {
            Column(Modifier.padding(top = 26.dp)) {
                SubTitle(stringResource(R.string.screenshots))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    itemsIndexed(shots) { i, u ->
                        // скриншоты с телефона — вертикальные, как в магазине приложений
                        if (i < g.phoneScreenshots.size) Art(u, Modifier.width(132.dp).aspectRatio(9f / 19.5f).clickable { viewer = i }, shape = CardShape)
                        else Art(u, Modifier.width(260.dp).aspectRatio(16f / 9f).clickable { viewer = i })
                    }
                }
            }
        }
        /* ---- описание ---- */
        if (M) item { About(g) { aboutOpen = true } }
        if (M && g.changelog.isNotBlank()) item {
            Column(
                Modifier.padding(horizontal = 20.dp).padding(top = 24.dp).fillMaxWidth().clip(CardShape).background(Nx.Panel).padding(18.dp),
            ) {
                Text(stringResource(R.string.changelog), style = MaterialTheme.typography.titleLarge)
                g.version?.let { Text(stringResource(R.string.version) + " " + it, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 2.dp)) }
                Text(g.changelog, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .85f), maxLines = 6, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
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
                        Icon(Ph.OpenInNew, null, tint = Nx.Dim, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        /* ---- оценки и отзывы ---- */
        if (M) item(key = "ratings") {
            RatingsSection(g, ex.reviews, social.myRating, social.myReview, social.signedIn && !social.own && social.canRate, social.signedIn, ea.review, ea.vote, sa.login,
                Modifier.padding(top = 24.dp), rate = { if (!social.own) RateCard(social, sa, Modifier.padding(horizontal = 20.dp).padding(bottom = 6.dp)) })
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
                            Modifier.clip(Pill).background(Nx.Panel).clickable { ctx.openUrl(l.url) }.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(16.dp))
                            else Icon(Ph.Link, null, tint = Nx.Muted, modifier = Modifier.size(16.dp))
                            Text(l.label.ifBlank { l.url.removePrefix("https://") }, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp), maxLines = 1)
                        }
                    }
                }
            }
        }
        if (S && g.tagNames.isNotEmpty()) item {
            Column(Modifier.padding(top = 18.dp)) {
                SubTitle(stringResource(R.string.tags))
                FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    g.tagNames.forEach { t ->
                        Text(t.pick(lang), style = MaterialTheme.typography.labelMedium, color = Nx.Text,
                            modifier = Modifier.clip(Pill).background(Nx.Panel).clickable { a.openTag(t.key) }.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }
        if (M && g.moreByDeveloper.isNotEmpty()) item {
            Column(Modifier.padding(top = 18.dp)) {
                SubTitle(stringResource(R.string.more_by, g.developer.displayName))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                    items(g.moreByDeveloper, key = { it.id }) { sg -> cc.skysparkle.alata.ui.components.GameCard(sg, width = 156.dp) { a.openSimilar(sg.slug) } }
                }
            }
        }
        if (M && similar.isNotEmpty()) item {
            Column(Modifier.padding(top = 18.dp)) {
                SubTitle(stringResource(R.string.similar_games))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                    items(similar, key = { it.id }) { sg -> cc.skysparkle.alata.ui.components.GameCard(sg, width = 156.dp) { a.openSimilar(sg.slug) } }
                }
            }
        }
        if (M) item { CommentsSection(social, sa, Modifier.padding(top = 24.dp)) }
    }
    if (!wide) LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 32.dp)) { MarkScope(this, marks).gameItems(M = true, S = true) }
    else Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = list, contentPadding = PaddingValues(bottom = 32.dp)) { MarkScope(this, marks).gameItems(M = true, S = false) }
        Box(Modifier.fillMaxHeight().width(1.dp).background(Nx.Line))
        LazyColumn(Modifier.width(400.dp).fillMaxHeight(), contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
            item { Spacer(Modifier.statusBarsPadding()) }
            gameItems(M = false, S = true)
        }
    }
    viewer?.let { start -> ScreenshotViewer(shots, start) { viewer = null } }
    if (aboutOpen) AboutDialog(g, listOfNotNull(
        g.genre?.takeIf { it != "other" && it != "other_app" }?.let { stringResource(R.string.genre) to genreName(it) },
        g.engineName?.let { stringResource(R.string.engine) to it },
        statusName(g.status).ifBlank { null }?.let { stringResource(R.string.status) to it },
    )) { aboutOpen = false }
}

/* ---------------- части экрана ---------------- */


@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, colors = IconButtonDefaults.iconButtonColors(containerColor = Nx.Scrim)) { Icon(icon, desc, tint = Color.White) }
}

@Composable
private fun Chip(t: String) {
    Text(t, style = MaterialTheme.typography.labelMedium, color = Nx.Text.copy(alpha = .9f),
        modifier = Modifier.clip(Pill).background(Nx.Soft).border(1.dp, Nx.Line, Pill).padding(horizontal = 10.dp, vertical = 5.dp))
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
private fun StatPill(icon: ImageVector?, text: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.clip(Pill).background(Nx.Panel).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, tint = if (icon == Ph.Star) Nx.Star else Nx.AccentText, modifier = Modifier.padding(end = 6.dp).size(16.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
                    Button(shape = Pill, onClick = { ctx.openUrl(g.url) }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Accent, contentColor = Nx.OnAccent)) {
                        Icon(Ph.Language, null, modifier = Modifier.size(18.dp)); Text("  " + stringResource(R.string.in_browser))
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().clip(CardShape).background(Nx.Panel).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.not_for_android), style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedButton(shape = Pill, onClick = { ctx.shareText("${g.title} — ${g.url}") }) { Text(stringResource(R.string.share_link), color = Nx.Text) }
                    }
                }
            }
            InstallState.Idle, InstallState.Failed -> {
                Button(shape = Pill, onClick = ia.download, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Accent, contentColor = Nx.OnAccent)) {
                    Icon(Ph.Download, null, modifier = Modifier.size(18.dp)); Text("  " + stringResource(R.string.install) + (g.apk?.size?.let { " · " + bytes(it) } ?: ""))
                }
                if (s == InstallState.Failed) Text(stringResource(R.string.download_failed), color = Nx.Err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
            is InstallState.Downloading -> Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.downloading) + (s.progress?.let { "  ${(it * 100).toInt()}%" } ?: ""), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(shape = Pill, onClick = ia.cancel) { Text(stringResource(R.string.cancel), color = Nx.Muted) }
                }
                val p by animateFloatAsState(s.progress ?: 0f, tween(450), label = "progress")
                if (s.progress != null) LinearProgressIndicator(progress = { p }, drawStopIndicator = {}, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Nx.Accent, trackColor = Nx.Soft)
                else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Nx.Accent, trackColor = Nx.Soft)
            }
            is InstallState.Ready -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // как в магазине: «Удалить» слева, главное действие справа
                if (s.installed) OutlinedButton(shape = Pill, onClick = ia.uninstall, modifier = Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.uninstall), color = Nx.Text) }
                when {
                    s.outdated -> Button(shape = Pill, onClick = ia.download, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Accent, contentColor = Nx.OnAccent)) { Text(stringResource(R.string.update)) }
                    s.installed -> Button(shape = Pill, onClick = ia.launch, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Accent, contentColor = Nx.OnAccent)) { Text(stringResource(R.string.open)) }
                    else -> Button(shape = Pill, onClick = ia.install, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Accent, contentColor = Nx.OnAccent)) { Text(stringResource(R.string.install)) }
                }
            }
        }
        }
    }
}

/** Метки: сначала то, на что стоит обратить внимание, потом плюсы */
@Composable
private fun LabelsPanel(keys: List<String>, all: List<Label>, lang: String, open: (String) -> Unit) {
    val byKey = all.associateBy { it.key }
    val list = keys.mapNotNull { k -> byKey[k] } // неизвестные (устаревшие) метки не показываем
    if (list.isEmpty()) return
    val minus = list.filter { it.kind != "good" }.sortedBy { if (it.kind == "bad") 0 else 1 }
    val plus = list.filter { it.kind == "good" }
    // при открытии страницы свёрнуто: только значки; по нажатию — названия и пояснения
    var expanded by rememberSaveable(keys) { mutableStateOf(false) }
    Column(
        Modifier.padding(horizontal = 20.dp).padding(top = 18.dp).fillMaxWidth().clip(CardShape)
            .background(Nx.Panel).animateContentSize(),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.labels), style = MaterialTheme.typography.titleSmall)
            Text(" · ${list.size}", style = MaterialTheme.typography.titleSmall, color = Nx.Muted)
            if (!expanded) Row(Modifier.weight(1f).padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                (minus + plus).take(8).forEach { LabelIcon(it, 16) }
            } else Spacer(Modifier.weight(1f))
            Icon(Ph.ExpandMore, stringResource(if (expanded) R.string.collapse else R.string.expand), tint = Nx.Muted,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = if (expanded) 180f else 0f })
        }
        if (expanded) Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
            (minus + plus).forEach { l ->
                Row(
                    Modifier.fillMaxWidth().clip(TagShape).clickable { open(l.key) }.padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LabelIcon(l, 18)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(l.name.pick(lang).ifBlank { l.key }, style = MaterialTheme.typography.titleSmall, color = if (l.kind == "good") Nx.Muted else Nx.Text)
                        if (l.kind != "good" && l.description.pick(lang).isNotBlank())
                            Text(l.description.pick(lang), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
                    }
                    Icon(Ph.Search, stringResource(R.string.show_games_with_label), tint = Nx.Dim, modifier = Modifier.size(16.dp))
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
        Modifier.clip(Pill).background(c.copy(alpha = .1f)).border(1.dp, c.copy(alpha = .35f), Pill).padding(horizontal = 10.dp, vertical = 6.dp),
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

/** Описание в оформлении автора: страница сайта /g/<игра>/frame во встроенном окне, высота — по содержимому */
@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DesignedAbout(g: GameDetail) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var heightPx by remember(g.slug) { mutableIntStateOf(0) }
    var more by remember(g.slug) { mutableStateOf(false) }
    val mature = app?.settings?.state?.collectAsState()?.value?.mature == true
    val url = remember(g.page.frameUrl, mature) { g.page.frameUrl + (if (mature) "?mature=1" else "") }
    val full = with(density) { (heightPx / density.density).dp }
    val shown = if (more || heightPx < 900) full else 420.dp
    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { c ->
                android.webkit.WebView(c).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    isVerticalScrollBarEnabled = false
                    settings.javaScriptEnabled = true // только для высоты и ссылок; содержимое очищено сервером
                    settings.allowFileAccess = false
                    settings.domStorageEnabled = false
                    addJavascriptInterface(object {
                        @android.webkit.JavascriptInterface fun height(h: Int) { post { heightPx = (h * resources.displayMetrics.density).toInt() } }
                        @android.webkit.JavascriptInterface fun open(u: String) { post { runCatching { ctx.openUrl(u) } } }
                    }, "AlataFrame")
                    webViewClient = object : android.webkit.WebViewClient() {
                        // всё, кроме самой страницы оформления, открываем в браузере
                        override fun shouldOverrideUrlLoading(v: android.webkit.WebView, r: android.webkit.WebResourceRequest): Boolean {
                            if (r.url.toString().startsWith(g.page.frameUrl)) return false
                            runCatching { ctx.openUrl(r.url.toString()) }; return true
                        }
                    }
                    loadUrl(url, mapOf("Accept-Language" to java.util.Locale.getDefault().language))
                }
            },
            // страница оформления всегда тёмная: в светлой теме даём ей свою подложку
            modifier = Modifier.fillMaxWidth().height(if (heightPx == 0) 160.dp else shown).clip(CardShape).then(if (Nx.isDark) Modifier else Modifier.background(Nx.Ink)),
        )
        if (heightPx >= 900) Text(
            stringResource(if (more) R.string.show_less else R.string.show_more), style = MaterialTheme.typography.labelLarge, color = Nx.AccentText,
            modifier = Modifier.clip(CircleShape).clickable { more = !more }.padding(8.dp),
        )
    }
}

@Composable
private fun About(g: GameDetail, openDetails: () -> Unit) {
    var more by remember { mutableStateOf(false) }
    val text = remember(g.descriptionHtml, Nx.isDark) {
        if (g.descriptionHtml.isNotBlank()) AnnotatedString.fromHtml(
            g.descriptionHtml.replace(Regex("<img[^>]*>"), ""),
            linkStyles = TextLinkStyles(style = SpanStyle(color = Nx.AccentText)),
        ) else AnnotatedString(g.descriptionText)
    }
    Column(Modifier.padding(top = 26.dp)) {
        ArrowTitle(stringResource(if (g.kind == "app") R.string.about_app else R.string.about_game), openDetails)
        // автор оформил страницу (свой HTML, CSS, цвета, фон) — показываем описание так же, как на сайте
        if (g.page.custom && g.page.frameUrl.isNotBlank()) { DesignedAbout(g); return@Column }
        if (text.isEmpty()) return@Column
        Text(
            text, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .88f),
            maxLines = if (more) Int.MAX_VALUE else 7, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp).animateContentSize(),
        )
        Text(
            stringResource(if (more) R.string.show_less else R.string.show_more), style = MaterialTheme.typography.labelLarge, color = Nx.AccentText,
            modifier = Modifier.padding(horizontal = 12.dp).clip(Pill).clickable { more = !more }.padding(8.dp),
        )
    }
}

@Composable
private fun Files(files: List<GameFile>) {
    val ctx = LocalContext.current
    Column(Modifier.padding(top = 22.dp)) {
        SubTitle(stringResource(R.string.files))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).clip(CardShape).background(Nx.Panel)) {
            files.forEachIndexed { i, f ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Nx.Line))
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = f.available) { ctx.openUrl(if (f.external) f.externalUrl ?: f.publicDownloadUrl else f.publicDownloadUrl) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val b = platformBrand(f.platform)
                    Box(Modifier.size(38.dp).clip(Pill).background(Nx.Soft), contentAlignment = Alignment.Center) {
                        if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (f.channel != "stable") Text(stringResource(if (f.channel == "beta") R.string.channel_beta else R.string.channel_alpha), style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 6.dp).clip(Pill).border(1.dp, Nx.Line2, Pill).padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                        Text(
                            if (f.external) stringResource(R.string.external_file) else listOf(bytes(f.size), f.filename.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        vtText(f)?.let { (t, bad) -> Text(t, style = MaterialTheme.typography.labelMedium, color = if (bad) Nx.Err else Nx.Text, modifier = Modifier.padding(top = 3.dp)) }
                    }
                    Icon(if (!f.available) Ph.Lock else if (f.external) Ph.OpenInNew else Ph.Download, null, tint = Nx.Muted, modifier = Modifier.size(18.dp))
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
                    Modifier.fillMaxWidth().clip(CoverShape).background(Nx.Panel).clickable { ctx.openUrl(s.url) }.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (b != null) Icon(painterResource(b.icon), null, tint = Nx.Text, modifier = Modifier.size(18.dp))
                    else Icon(Ph.Favorite, null, tint = Nx.Text, modifier = Modifier.size(18.dp))
                    Text(SUPPORT_NAMES[s.kind] ?: host, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 12.dp))
                    Icon(Ph.OpenInNew, null, tint = Nx.Dim, modifier = Modifier.size(16.dp))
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
                IconButton(onClick = close) { Icon(Ph.Close, stringResource(R.string.close)) }
            }
        }
    }
}
