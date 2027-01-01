package cc.skysparkle.alata

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.hasText
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.AlataRoot
import cc.skysparkle.alata.ui.theme.AlataTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Всё приложение целиком против локального сервера: нижнее меню видно и на странице игры */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h890dp-xxhdpi", application = AlataApp::class)
class RootTest {
    @get:Rule val rule = createComposeRule()
    private val server = System.getenv("ALATA_TEST_SERVER") ?: "http://localhost:3000"
    private val up = runCatching { java.net.URL("$server/healthz").openStream().close(); true }.getOrDefault(false)

    /** Вкладка нижней или боковой панели: у каждой видна подпись */
    private fun navTab(name: String) = hasText(name) and androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab)

    @Test fun bottomBarOnGamePage() {
        assumeTrue(up)
        val app = ApplicationProvider.getApplicationContext<AlataApp>()
        runBlocking { app.settings.setServer(server); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.server == server }
        rule.setContent {
            CompositionLocalProvider(LocalApp provides app) { AlataTheme { AlataRoot("$server/g/moonlit-academy".toUri()) } }
        }
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("velvetdev")).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        // нижнее меню на месте
        rule.onAllNodes(navTab("Library")).fetchSemanticsNodes().let { check(it.isNotEmpty()) { "no bottom bar on game page" } }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/12_game_with_nav.png")
        // переход во вкладку прямо со страницы игры
        rule.onAllNodes(navTab("Search"))[0].performClick()
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("Explore games")).fetchSemanticsNodes().isNotEmpty() }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/13_tab_from_game.png")
    }

    /** Игры → игра → «Поиск» → «Игры» без старой игры; аватар → меню → настройки */
    @Test fun tabsFromInnerScreens() {
        assumeTrue(up)
        val app = ApplicationProvider.getApplicationContext<AlataApp>()
        runBlocking { app.settings.setServer(server); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.server == server }
        rule.setContent {
            CompositionLocalProvider(LocalApp provides app) { AlataTheme { AlataRoot(null) } }
        }
        fun waitText(t: String) = rule.waitUntil(20_000) { rule.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        fun gone(t: String) = rule.onAllNodes(hasText(t)).fetchSemanticsNodes().isEmpty()
        fun tab(name: String) { rule.onAllNodes(navTab(name))[0].performClick(); rule.mainClock.advanceTimeBy(800); rule.waitForIdle() }
        // 1. Игры → игра → «Поиск»: страница игры закрывается
        tab("Games")
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("Top charts")).fetchSemanticsNodes().isNotEmpty() }
        // главная стала выше (приветствие и поиск) — докручиваем до игры
        rule.waitUntil(20_000) { rule.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasText("Ashen Crown"))
        rule.onAllNodes(hasText("Ashen Crown"))[0].performClick()
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        rule.waitUntil(20_000) { rule.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isNotEmpty() } // открылась страница игры
        tab("Search")
        waitText("Explore games")
        check(rule.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isEmpty()) { "highlighted tab did not leave the game page" }
        // 2. обратно в «Игры»: игра не должна вернуться
        tab("Games")
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        // главная возвращается на то же место списка, где её оставили
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("Ashen Crown")).fetchSemanticsNodes().isNotEmpty() && rule.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isEmpty() }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/18_nav_back_to_discover.png")
        // 3. Аватар → меню аккаунта → Настройки (аватар — в шапке списка, наверху)
        rule.onAllNodes(hasScrollToNodeAction())[0].performScrollToIndex(0)
        rule.waitForIdle()
        rule.onAllNodes(hasContentDescription("Account"))[0].performClick()
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        waitText("Help & feedback")
        rule.onAllNodes(hasText("Settings"))[0].performClick()
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        waitText("General")
        rule.onAllNodes(hasText("Age and content"))[0].performClick()
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        waitText("Show 18+ games")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/20_settings_nav.png")
    }

    /** Планшет: вкладки сбоку, страница игры в две колонки */
    @Test @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun tabletLayout() {
        assumeTrue(up)
        val app = ApplicationProvider.getApplicationContext<AlataApp>()
        runBlocking { app.settings.setServer(server); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.server == server }
        rule.setContent {
            CompositionLocalProvider(LocalApp provides app) { AlataTheme { AlataRoot("$server/g/star-courier".toUri()) } }
        }
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("devalice")).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
        rule.onAllNodes(navTab("Library")).fetchSemanticsNodes().let { check(it.isNotEmpty()) { "no side nav" } }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/40_tablet_game.png")
        rule.onAllNodes(navTab("Games"))[0].performClick()
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("Top charts")).fetchSemanticsNodes().isNotEmpty() && rule.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isEmpty() }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/41_tablet_home.png")
    }

    /** Репозитории F-Droid-формата: список и страница программы (данные — с локального сервера) */

    /** Игра → жанр / 18+ → стрелка «Назад» в поиске (и системная «Назад») возвращает на страницу игры */
    @Test fun genreFromGameGoesBack() {
        assumeTrue(up)
        val app = ApplicationProvider.getApplicationContext<AlataApp>()
        runBlocking { app.settings.setServer(server); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.server == server }
        var dispatcher: androidx.activity.OnBackPressedDispatcher? = null
        rule.setContent {
            dispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            CompositionLocalProvider(LocalApp provides app) { AlataTheme { AlataRoot("$server/g/moonlit-academy".toUri()) } }
        }
        fun settle() { rule.mainClock.advanceTimeBy(1000); rule.waitForIdle() }
        fun onGame() = rule.waitUntil(20_000) { rule.onAllNodes(hasText("velvetdev")).fetchSemanticsNodes().isNotEmpty() }
        val count = androidx.compose.ui.test.SemanticsMatcher("results count") { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.any { Regex("^\\d+ games?$").matches(it.text) } == true }
        fun inResults() = rule.waitUntil(20_000) { rule.onAllNodes(count).fetchSemanticsNodes().isNotEmpty() }
        onGame(); settle()
        // жанр
        rule.onAllNodes(hasText("Visual novel"))[0].performClick(); settle()
        inResults()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/44_genre_from_game.png")
        rule.onAllNodes(hasContentDescription("Back"))[0].performClick(); settle()
        onGame()
        check(rule.onAllNodes(hasText("Moonlit Academy")).fetchSemanticsNodes().isNotEmpty()) { "arrow did not return to game" }
        // 18+ и системная кнопка «Назад»
        rule.onAllNodes(hasText("18+"))[0].performClick(); settle()
        inResults()
        rule.runOnIdle { dispatcher!!.onBackPressed() }; settle()
        onGame()
        check(rule.onAllNodes(hasText("Moonlit Academy")).fetchSemanticsNodes().isNotEmpty()) { "system back did not return to game" }
    }
}
