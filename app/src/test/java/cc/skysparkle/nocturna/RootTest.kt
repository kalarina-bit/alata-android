package cc.skysparkle.nocturna

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.NocturnaRoot
import cc.skysparkle.nocturna.ui.theme.NocturnaTheme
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
@Config(sdk = [35], qualifiers = "w400dp-h890dp-xxhdpi", application = NocturnaApp::class)
class RootTest {
    @get:Rule val rule = createComposeRule()
    private val server = System.getenv("NOCTURNA_TEST_SERVER") ?: "http://localhost:3000"
    private val up = runCatching { java.net.URL("$server/healthz").openStream().close(); true }.getOrDefault(false)

    @Test fun bottomBarOnGamePage() {
        assumeTrue(up)
        val app = ApplicationProvider.getApplicationContext<NocturnaApp>()
        runBlocking { app.settings.setServer(server); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.server == server }
        rule.setContent {
            CompositionLocalProvider(LocalApp provides app) { NocturnaTheme { NocturnaRoot("$server/g/moonlit-academy".toUri()) } }
        }
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("by velvetdev")).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        // нижнее меню на месте
        rule.onAllNodes(hasContentDescription("Library")).fetchSemanticsNodes().let { check(it.isNotEmpty()) { "no bottom bar on game page" } }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/12_game_with_nav.png")
        // переход во вкладку прямо со страницы игры
        rule.onAllNodes(hasContentDescription("Devlogs"))[0].performClick()
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("v0.7.2 Public Release")).fetchSemanticsNodes().isNotEmpty() }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/13_tab_from_game.png")
    }

    /** Девлоги → игра → нажатие на подсвеченную «Девлоги» возвращает к списку; Обзор → игра → другая вкладка → Обзор без старой игры */
    @Test fun tabsFromInnerScreens() {
        assumeTrue(up)
        val app = ApplicationProvider.getApplicationContext<NocturnaApp>()
        runBlocking { app.settings.setServer(server); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.server == server }
        rule.setContent {
            CompositionLocalProvider(LocalApp provides app) { NocturnaTheme { NocturnaRoot(null) } }
        }
        fun waitText(t: String) = rule.waitUntil(20_000) { rule.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        fun gone(t: String) = rule.onAllNodes(hasText(t)).fetchSemanticsNodes().isEmpty()
        fun tab(name: String) { rule.onAllNodes(hasContentDescription(name))[0].performClick(); rule.mainClock.advanceTimeBy(800); rule.waitForIdle() }
        // 1. Девлоги → пост → игра → «Девлоги»
        tab("Devlogs")
        waitText("v0.7.2 Public Release")
        rule.onAllNodes(hasText("v0.7.2 Public Release"))[0].performClick()
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        waitText("Open game")
        rule.onAllNodes(hasText("Open game"))[0].performClick()
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        waitText("by velvetdev")
        tab("Devlogs")
        waitText("v0.7.2 Public Release")
        check(gone("by velvetdev")) { "highlighted tab did not leave the game page" }
        // 2. Обзор → игра → Библиотека → Обзор: игра не должна вернуться
        tab("Discover")
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("Find your next night")).fetchSemanticsNodes().isNotEmpty() }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/18_nav_back_to_discover.png")
        // 3. Девлоги → Обзор → Настройки: подсвечен «Обзор», а не «Девлоги»
        tab("Devlogs"); waitText("v0.7.2 Public Release")
        tab("Discover"); rule.waitUntil(20_000) { rule.onAllNodes(hasText("Find your next night")).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasContentDescription("Account"))[0].performClick()
        rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()
        waitText("Show 18+ games")
        check(rule.onAllNodes(hasText("Discover")).fetchSemanticsNodes().isNotEmpty()) { "Discover is not highlighted on Settings" }
        check(gone("Devlogs")) { "Devlogs is still highlighted on Settings" }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/20_settings_nav.png")
    }
}
