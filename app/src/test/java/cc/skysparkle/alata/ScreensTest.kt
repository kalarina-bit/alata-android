package cc.skysparkle.alata

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import cc.skysparkle.alata.data.Developer
import cc.skysparkle.alata.data.Devlog
import cc.skysparkle.alata.data.DownloadProgress
import cc.skysparkle.alata.data.Envelope
import cc.skysparkle.alata.data.Game
import cc.skysparkle.alata.data.GameDetail
import cc.skysparkle.alata.data.GameFile
import cc.skysparkle.alata.data.Genre
import cc.skysparkle.alata.data.Home
import cc.skysparkle.alata.data.Label
import cc.skysparkle.alata.data.LibraryItem
import cc.skysparkle.alata.data.UserSettings
import cc.skysparkle.alata.data.Api
import cc.skysparkle.alata.ui.screens.BrowseContent
import cc.skysparkle.alata.ui.screens.DeveloperContent
import cc.skysparkle.alata.ui.screens.DevlogsContent
import cc.skysparkle.alata.ui.screens.DiscoverActions
import cc.skysparkle.alata.ui.screens.DiscoverContent
import cc.skysparkle.alata.ui.screens.GameActions
import cc.skysparkle.alata.ui.screens.GameContent
import cc.skysparkle.alata.ui.screens.InstallActions
import cc.skysparkle.alata.ui.screens.InstallState
import cc.skysparkle.alata.ui.screens.LibraryContent
import cc.skysparkle.alata.ui.screens.LibraryRow
import cc.skysparkle.alata.ui.screens.SettingsActions
import cc.skysparkle.alata.ui.screens.SettingsContent
import cc.skysparkle.alata.ui.theme.AlataTheme
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ImageResult
import coil3.request.SuccessResult
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.net.URL

/**
 * Снимки экранов на настоящих ответах API (app/src/test/resources/fixtures).
 * Картинки берутся с локального сервера Alata, если он запущен (http://localhost:3000); иначе остаются подложки.
 * Запуск: ./gradlew recordRoborazziDebug — PNG появятся в app/build/outputs/roborazzi.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h890dp-xxhdpi", application = android.app.Application::class)
class ScreensTest {
    @get:Rule val rule = createComposeRule()
    /** ALATA_TEST_NIGHT=1 — те же снимки в тёмной теме */
    private val night = System.getenv("ALATA_TEST_NIGHT") == "1"

    companion object {
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }
        private val bitmaps = HashMap<String, android.graphics.Bitmap?>()

        fun <T> fixture(name: String, ser: KSerializer<T>): T =
            json.decodeFromString(Envelope.serializer(ser), ScreensTest::class.java.getResource("/fixtures/$name.json")!!.readText()).data

    }

    @OptIn(ExperimentalCoilApi::class)
    @org.junit.Before fun images() {
        run {
            // картинки отдаём сразу из памяти, чтобы снимок не опережал загрузку
            val loader = ImageLoader.Builder(ApplicationProvider.getApplicationContext())
                .coroutineContext(Dispatchers.Unconfined)
                .components {
                    add(Interceptor { chain ->
                        val url = chain.request.data.toString()
                        val bmp = bitmaps.getOrPut(url) {
                            runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()
                        }
                        if (bmp != null) SuccessResult(bmp.asImage(), chain.request, DataSource.MEMORY) as ImageResult else chain.proceed()
                    })
                }.build()
            SingletonImageLoader.setUnsafe(loader)
        }
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent { AlataTheme(night) { androidx.compose.material3.Surface(color = cc.skysparkle.alata.ui.theme.Nx.Bg) { Box(Modifier.fillMaxSize().statusBarsPadding()) { content() } } } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private val noop = DiscoverActions({}, {}, { _, _ -> }, {}, {}, {}, {})
    private val labels by lazy { fixture("labels", ListSerializer(Label.serializer())) }

    @Test fun discover() = shot("01_discover") { DiscoverContent(fixture("home_mature_1", Home.serializer()), noop) }

    /** Главная вместе с нижней панелью */
    @Test fun homeWithNav() = shot("00_home") {
        androidx.compose.material3.Scaffold(containerColor = cc.skysparkle.alata.ui.theme.Nx.Bg, bottomBar = { cc.skysparkle.alata.ui.BottomNav("discover") {} }) { pad ->
            Box(Modifier.padding(pad)) { DiscoverContent(fixture("home_v8", Home.serializer()), noop, avatar = null, name = "Alex", signedIn = true) }
        }
    }

    @Test fun explore() = shot("20_search_explore") {
        BrowseContent(Api.Query(), {}, emptyList(), null, false, null,
            fixture("genres_all_mature_1", ListSerializer(Genre.serializer())), labels, false, {}, {}, {},
            fixture("tags_mature_1", ListSerializer(cc.skysparkle.alata.data.TagGroup.serializer())),
            fixture("app_categories", ListSerializer(Genre.serializer())),
            recent = listOf("visual novel", "cyberpunk", "Moonlit"))
    }

    @Test fun top() = shot("21_top") {
        cc.skysparkle.alata.ui.screens.TopContent("popular", {}, fixture("top_mature_1", ListSerializer(Game.serializer())), null, {}, {}, {})
    }

    @Test fun signIn() = shot("22_sign_in") { cc.skysparkle.alata.ui.screens.AuthScreen(register = false) {} }

    @Test fun signUp() = shot("23_sign_up") { cc.skysparkle.alata.ui.screens.AuthScreen(register = true) {} }

    @Test fun discoverScrolled() {
        rule.setContent { AlataTheme(night) { androidx.compose.material3.Surface(color = cc.skysparkle.alata.ui.theme.Nx.Bg) { DiscoverContent(fixture("home_mature_1", Home.serializer()), noop) } } }
        rule.waitForIdle()
        rule.scrollListTo(4)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/02_discover_lower.png")
    }

    private fun moonlitWithApk(): GameDetail {
        val g = fixture("games_moonlit-academy", GameDetail.serializer())
        val ash = fixture("games_ashen-crown", GameDetail.serializer())
        val apk = GameFile(id = 99, label = "Android v0.7.3", filename = "moonlit-0.7.3.apk", platform = "android", size = 412_000_000, publicDownloadUrl = "", isApk = true)
        return g.copy(files = listOf(apk) + g.files, screenshots = g.screenshots + ash.screenshots, platforms = g.platforms)
    }

    private val ga = GameActions({}, {}, {}, {})
    private val ia = InstallActions({}, {}, {}, {})

    @Test fun game() = shot("03_game") { GameContent(moonlitWithApk(), labels, InstallState.Idle, ia, ga) }

    @Test fun gameSimilar() {
        val similar = fixture("similar_moonlit", ListSerializer(Game.serializer()))
        rule.setContent { AlataTheme(night) { androidx.compose.material3.Surface(color = cc.skysparkle.alata.ui.theme.Nx.Bg) {
            GameContent(moonlitWithApk(), labels, InstallState.Idle, ia, ga, similar = similar)
        } } }
        rule.waitForIdle()
        rule.scrollListTo(11)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/24_game_tags_similar.png")
    }

    @Test fun gameDownloading() = shot("04_game_downloading") { GameContent(moonlitWithApk(), labels, InstallState.Downloading(.42f), ia, ga) }

    @Test fun gameLower() {
        rule.setContent { AlataTheme(night) { androidx.compose.material3.Surface(color = cc.skysparkle.alata.ui.theme.Nx.Bg) { GameContent(moonlitWithApk(), labels, InstallState.Ready(installed = true, outdated = false), ia, ga) } } }
        rule.waitForIdle()
        rule.scrollListTo(7)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/05_game_lower.png")
    }

    /** Слегка прокрученная страница: фото шапки уходит в фон плавно, без резкой границы над заголовком */
    @Test fun gameHeaderScrolled() {
        rule.setContent { AlataTheme(night) { androidx.compose.material3.Surface(color = cc.skysparkle.alata.ui.theme.Nx.Bg) { GameContent(moonlitWithApk(), labels, InstallState.Idle, ia, ga) } } }
        rule.waitForIdle()
        rule.onRoot().performTouchInput { swipeUp(startY = centerY, endY = centerY - 260f, durationMillis = 400) }
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/19_game_header_scrolled.png")
    }

    @Test fun gamePc() = shot("06_game_pc_only") { GameContent(fixture("games_ashen-crown", GameDetail.serializer()), labels, InstallState.NoApk, ia, ga) }

    /** поиск из нескольких слов: плашка «Понял запрос: …» над результатами */
    @Test fun browseUnderstood() = shot("07b_browse_understood") {
        val list = fixture("games_per_page_24_mature_1", ListSerializer(Game.serializer()))
        val genres = fixture("genres_mature_1", ListSerializer(Genre.serializer()))
        BrowseContent(Api.Query(q = "новелла про вампиров без хоррора"), {}, list.take(4), 4, false, null, genres, labels, false, {}, {}, {},
            fixture("tags_mature_1", ListSerializer(cc.skysparkle.alata.data.TagGroup.serializer())),
            intent = cc.skysparkle.alata.data.SearchIntent(ok = true, genre = "visual_novel", tags = listOf("vampires"), withoutTags = listOf("horror")))
    }

    @Test fun browse() = shot("07_browse") {
        val list = fixture("games_per_page_24_mature_1", ListSerializer(Game.serializer()))
        val genres = fixture("genres_mature_1", ListSerializer(Genre.serializer()))
        BrowseContent(Api.Query(sort = "rating"), {}, list, list.size, false, null, genres, labels, false, {}, {}, {})
    }

    @Test fun developer() = shot("08_developer") { DeveloperContent(fixture("developers_EmberHollow", Developer.serializer()), {}, {}) }

    @Test fun devlogs() = shot("09_devlogs") { DevlogsContent(fixture("devlogs_mature_1", ListSerializer(Devlog.serializer())), {}) }
    @Test fun devlogPost() = shot("09b_devlog_post") { cc.skysparkle.alata.ui.screens.DevlogContent(fixture("devlog_1", Devlog.serializer()), {}, {}) }

    private fun libRows(): List<cc.skysparkle.alata.ui.screens.LibraryRow> {
        val list = fixture("games_per_page_24_mature_1", ListSerializer(Game.serializer()))
        fun row(g: Game, p: DownloadProgress, installed: Boolean, nv: String?) =
            LibraryRow(LibraryItem(g.slug, g.title, g.coverUrl, g.version, 1, "Android", "${g.slug}.apk", "android", 1, 380_000_000, iconUrl = g.iconUrl, kind = g.kind), p, installed, nv)
        return listOf(
            row(list[0], DownloadProgress(8, 380_000_000, 380_000_000), true, "1.5"),
            row(list[1], DownloadProgress(2, 150_000_000, 380_000_000), false, null),
            row(list[2], DownloadProgress(8, 380_000_000, 380_000_000), true, "0.8"),
            row(list[3], DownloadProgress(8, 380_000_000, 380_000_000), false, null),
        )
    }

    @Test fun library() = shot("10_library") { LibraryContent(libRows(), checking = false, checked = true, autoUpdateOff = true, a = cc.skysparkle.alata.ui.screens.LibraryActions()) }

    @Test fun libraryManage() = shot("29_library_manage") { LibraryContent(libRows(), checking = false, checked = true, autoUpdateOff = false, a = cc.skysparkle.alata.ui.screens.LibraryActions(), startTab = 1) }

    @Test fun notifications() = shot("30_notifications") {
        val logs = fixture("devlogs_mature_1", ListSerializer(Devlog.serializer()))
        cc.skysparkle.alata.ui.screens.NotificationsContent(
            listOf(cc.skysparkle.alata.ui.screens.Notice.UpdatesReady(2, listOf("Moonlit Academy", "Neon Vices"))) + logs.map { cc.skysparkle.alata.ui.screens.Notice.News(it) },
            showBanner = true, back = {},
        )
    }

    @Test fun reviews() = shot("31_reviews") {
        cc.skysparkle.alata.ui.screens.ReviewsContent(true, libRows().map { it.item }, emptyList(), back = {})
    }

    @Test fun skeleton() = shot("14_loading") { cc.skysparkle.alata.ui.components.SkeletonGame() }

    @Test fun settings() = shot("11_settings") { SettingsContent(UserSettings(mature = true), SettingsActions({}, {}, {}, {})) }

    @Test fun settingsOpen() = shot("25_settings_open") { SettingsContent(UserSettings(mature = true, personalized = true), SettingsActions({}, {}, {}, {}), open = setOf("network", "recs")) }

    @Test fun account() = shot("26_account") {
        cc.skysparkle.alata.ui.screens.AccountContent(UserSettings(), cc.skysparkle.alata.ui.screens.AccountActions({}, {}, {}, {}, {}, {}, {}))
    }

    @Test fun accountSignedIn() = shot("27_account_signed_in") {
        cc.skysparkle.alata.ui.screens.AccountContent(UserSettings(token = "nk_x", username = "nightowl", displayName = "Night Owl", personalized = true),
            cc.skysparkle.alata.ui.screens.AccountActions({}, {}, {}, {}, {}, {}, {}))
    }

    @Test fun apps() = shot("28_apps") { DiscoverContent(fixture("home_apps", Home.serializer()), noop, kind = "app") }

    @Test fun settingsSignedIn() = shot("15_settings_account") {
        SettingsContent(UserSettings(mature = true, token = "nk_x", username = "nightowl", displayName = "Night Owl"), SettingsActions({}, {}, {}, {}))
    }

    @Test fun gameSocial() {
        val comments = listOf(
            cc.skysparkle.alata.data.Comment(1, body = "The new route is beautiful. Mira deserved it!", createdAt = "2026-12-16T08:00:00Z",
                user = cc.skysparkle.alata.data.CommentUser("nightowl", "Night Owl"), canDelete = true,
                replies = listOf(cc.skysparkle.alata.data.Comment(2, 1, "Thank you! More soon.", "2026-12-16T09:00:00Z", cc.skysparkle.alata.data.CommentUser("velvetdev", "velvetdev", developer = true)))),
            cc.skysparkle.alata.data.Comment(3, body = "Saves from 0.6 load fine for me.", createdAt = "2026-12-15T20:00:00Z", user = cc.skysparkle.alata.data.CommentUser("ren", "Ren")),
        )
        val social = cc.skysparkle.alata.ui.components.SocialState(signedIn = true, liked = true, likes = 182, myRating = 4, comments = comments, commentsTotal = 2)
        rule.setContent { AlataTheme(night) { androidx.compose.material3.Surface(color = cc.skysparkle.alata.ui.theme.Nx.Bg) {
            GameContent(moonlitWithApk(), labels, InstallState.Idle, ia, ga, social, cc.skysparkle.alata.ui.components.SocialActions())
        } } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/16_game_like_rate.png")
        rule.scrollListTo(11)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/17_game_comments.png")
    }

    /* ---- 1.5.0 ---- */
    @Test fun discoverV8() = shot("32_home_events") { DiscoverContent(fixture("home_v8", Home.serializer()), noop) }

    private fun starCourier() = fixture("games_star-courier", GameDetail.serializer())
    private fun extras(g: GameDetail) = cc.skysparkle.alata.ui.screens.GameExtrasState(g.topReviews, g.prereg.me, g.prereg.count, g.testingInfo.me)

    @Test fun gameComingSoon() = shot("33_game_prereg_beta") {
        val g = starCourier()
        GameContent(g, labels, InstallState.NoApk, ia, ga, cc.skysparkle.alata.ui.components.SocialState(signedIn = true, likes = 0, myRating = 4), ex = extras(g))
    }

    @Test fun gameReviews() = shot("34_game_reviews") {
        val g = starCourier()
        cc.skysparkle.alata.ui.screens.RatingsSection(g, g.topReviews, 4, "Great little courier game.", canWrite = true, signedIn = true,
            post = { _, _ -> }, vote = { _, _ -> }, login = {}, modifier = Modifier.padding(top = 16.dp))
    }

    @Test fun aboutDialog() = shot("35_about_dialog") { cc.skysparkle.alata.ui.screens.AboutDialog(starCourier()) {} }

    @Test fun reviewQueue() = shot("36_review_queue") {
        cc.skysparkle.alata.ui.screens.SubmissionsContent(fixture("reviews_queue", ListSerializer(cc.skysparkle.alata.data.Submission.serializer())), null, {}, {}, {})
    }

    @Test fun reviewDetail() = shot("37_review_detail") {
        cc.skysparkle.alata.ui.screens.SubmissionContent(fixture("review_detail", cc.skysparkle.alata.data.Submission.serializer()), true, false, null, {}, {}, {}, { _, _, _ -> }, {})
    }

    @Test fun verifyCode() = shot("38_verify_code") {
        androidx.compose.foundation.layout.Column(Modifier.padding(24.dp)) { cc.skysparkle.alata.ui.screens.VerifyForm(null, "alice@example.com", {}, {}) }
    }

    @Test @org.robolectric.annotation.Config(qualifiers = "w1000dp-h600dp-land-mdpi")
    fun discoverTablet() = shot("39_home_tablet") {
        val h = fixture("home_v8", Home.serializer())
        androidx.compose.foundation.layout.Column {
            cc.skysparkle.alata.ui.components.ItchRow((h.fresh + h.updated).distinctBy { it.id }, {})
            cc.skysparkle.alata.ui.components.ItchRow((h.fresh + h.android).distinctBy { it.id }, {}, ranked = true)
        }
    }

    /* ---- 1.13.0: маленький экран, крупный шрифт, планшет ---- */
    @Composable private fun home(tab: String = "discover") = androidx.compose.material3.Scaffold(containerColor = cc.skysparkle.alata.ui.theme.Nx.Bg, bottomBar = { cc.skysparkle.alata.ui.BottomNav(tab) {} }) { pad ->
        Box(Modifier.padding(pad)) { DiscoverContent(fixture("home_v8", Home.serializer()), noop, name = "Александра", signedIn = true) }
    }

    @Test @Config(qualifiers = "ru-w320dp-h568dp-xhdpi")
    fun homeSmall() = shot("40_home_small_ru") { home() }

    @Test @Config(qualifiers = "ru-w360dp-h720dp-xhdpi")
    fun homeBigFont() { org.robolectric.RuntimeEnvironment.setFontScale(1.5f); shot("41_home_big_font_ru") { home() } }

    @Test @Config(qualifiers = "ru-w1000dp-h700dp-land-hdpi")
    fun homeTablet() = shot("42_home_tablet_ru") { DiscoverContent(fixture("home_v8", Home.serializer()), noop, name = "Александра", signedIn = true) }

    @Test @Config(qualifiers = "ru-w320dp-h568dp-xhdpi")
    fun gameSmall() = shot("43_game_small_ru") { GameContent(moonlitWithApk(), labels, InstallState.Ready(installed = true, outdated = true), ia, ga) }

    @Test @Config(qualifiers = "ru-w320dp-h568dp-xhdpi")
    fun librarySmall() = shot("44_library_small_ru") { LibraryContent(libRows(), checking = false, checked = true, autoUpdateOff = true, a = cc.skysparkle.alata.ui.screens.LibraryActions()) }

    @Test @Config(qualifiers = "de-w320dp-h568dp-xhdpi")
    fun signUpSmall() = shot("45_sign_up_small_de") { cc.skysparkle.alata.ui.screens.AuthScreen(register = true) {} }

    @Test @Config(qualifiers = "ru-w360dp-h720dp-xhdpi")
    fun settingsGeneral() = shot("46_settings_general_ru") { SettingsContent(UserSettings(), SettingsActions({}, {}, {}, {}), open = setOf("general", "storage", "install")) }

    @Test fun loader() = shot("47_loader") { cc.skysparkle.alata.ui.components.Loading() }
}
