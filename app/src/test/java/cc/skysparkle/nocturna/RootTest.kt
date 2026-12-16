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
}
