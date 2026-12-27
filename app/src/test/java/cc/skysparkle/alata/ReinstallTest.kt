package cc.skysparkle.alata

import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import cc.skysparkle.alata.data.LibraryItem
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.screens.GameActions
import cc.skysparkle.alata.ui.screens.GameScreen
import cc.skysparkle.alata.ui.theme.AlataTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowDownloadManager
import org.robolectric.shadows.ShadowToast
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Как в настоящем Android: новая загрузка сначала ждёт очереди (в Robolectric у неё нет состояния) */
@Implements(DownloadManager::class)
class PendingDownloads : ShadowDownloadManager() {
    @Implementation override fun enqueue(request: DownloadManager.Request): Long =
        super.enqueue(request).also { shadowOf(getRequest(it)).setStatus(DownloadManager.STATUS_PENDING) }
}

/**
 * Уборка удаляет APK установленного приложения, а запись в библиотеке остаётся.
 * После удаления приложения «Установить» и «Обновить» должны скачать файл заново, а не искать стёртый.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w400dp-h890dp-xxhdpi", application = AlataApp::class, shadows = [PendingDownloads::class])
class ReinstallTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<AlataApp>()
    private val dm get() = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val slug = "moonlit-academy"
    private val pkg = "com.example.moonlit"
    private lateinit var socket: ServerSocket

    /** Маленький сервер с одной игрой: у неё есть APK версии 2 */
    @Before fun setUp() {
        val raw = javaClass.classLoader!!.getResourceAsStream("fixtures/games_$slug.json")!!.reader().readText()
        val root = Json.parseToJsonElement(raw).jsonObject
        val data = root["data"]!!.jsonObject
        socket = ServerSocket(0)
        val apk = Json.parseToJsonElement(
            """{"id":99,"label":"Android","filename":"moonlit.apk","platform":"android","size":3,"is_apk":true,"android_format":"apk",
               "public_download_url":"http://localhost:${socket.localPort}/f/99","apk":{"package":"$pkg","version_code":2}}""",
        )
        val body = JsonObject(root + ("data" to JsonObject(data + ("files" to JsonArray(listOf(apk) + (data["files"]?.jsonArray ?: emptyList())))))).toString()
        thread(isDaemon = true) {
            while (!socket.isClosed) runCatching {
                socket.accept().use { s ->
                    val r = s.getInputStream().bufferedReader()
                    val path = r.readLine().orEmpty().split(' ').getOrElse(1) { "" }
                    while (!r.readLine().isNullOrEmpty()) Unit
                    val ok = path.substringBefore('?') == "/api/v1/games/$slug"
                    val b = (if (ok) body else """{"data":[]}""").toByteArray()
                    s.getOutputStream().run { write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(b); flush() }
                }
            }
        }
        runBlocking { app.settings.setServer("http://localhost:${socket.localPort}"); app.settings.setMature(true) }
        rule.waitUntil(5_000) { app.settings.state.value.let { it.server.endsWith(":${socket.localPort}") && it.mature } }
        shadowOf(app.packageManager).setCanRequestPackageInstalls(true)
        ShadowToast.reset()
    }

    @After fun tearDown() = socket.close()

    /** Скачали версию из файла [fileId], потом уборка стёрла сам файл */
    private fun downloadedThenCleaned(fileId: Int): LibraryItem = runBlocking {
        val g = app.api.game(slug)
        val item = app.library.download(g, g.files.first { it.id == 99 }.copy(id = fileId))
        shadowOf(shadowOf(dm).getRequest(item.downloadId)).setStatus(DownloadManager.STATUS_SUCCESSFUL)
        app.library.fileOf(item).run { parentFile!!.mkdirs(); writeText("apk") }
        assertTrue(app.library.progress(item).first { !it.running }.ok)
        assertTrue(app.library.fileOf(item).delete())
        assertTrue(app.library.progress(item).first { !it.running }.gone)
        item
    }

    private fun open() {
        rule.setContent { CompositionLocalProvider(LocalApp provides app) { AlataTheme { GameScreen(slug, GameActions({}, {}, {}, {})) } } }
    }

    private fun tap(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasText(text, substring = true))[0].performClick()
    }

    /** Новая загрузка началась, дошла до конца, и система получила файл на установку */
    private fun finishNewDownload(old: LibraryItem) {
        rule.waitUntil(10_000) { app.library.items.value.any { it.slug == slug && it.downloadId != old.downloadId } }
        val item = app.library.items.value.first { it.slug == slug && it.downloadId != old.downloadId }
        rule.waitForIdle()
        assertNull("the installer started before the file was downloaded", ShadowToast.getTextOfLatestToast())
        assertEquals(0, app.packageManager.packageInstaller.allSessions.size)
        app.library.fileOf(item).run { parentFile!!.mkdirs(); writeText("new") }
        shadowOf(shadowOf(dm).getRequest(item.downloadId)).setStatus(DownloadManager.STATUS_SUCCESSFUL)
        rule.waitUntil(10_000) { app.packageManager.packageInstaller.allSessions.isNotEmpty() || ShadowToast.getTextOfLatestToast() != null }
        assertNull(ShadowToast.getTextOfLatestToast())
    }

    @Test fun installAfterCleanup() {
        val old = downloadedThenCleaned(99)
        open()
        tap("Install")
        finishNewDownload(old)
    }

    @Test fun updateAfterCleanup() {
        val old = downloadedThenCleaned(98)
        shadowOf(app.packageManager).installPackage(PackageInfo().apply { packageName = pkg; longVersionCode = 1; applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = pkg } })
        open()
        tap("Update")
        finishNewDownload(old)
    }

    /** Если файл пропал в последний момент, вместо пути к файлу — понятное сообщение */
    @Test fun missingFileMessage() {
        val item = downloadedThenCleaned(99)
        val e = runCatching { runBlocking { app.library.installBundle(item) } }.exceptionOrNull()
        assertEquals(app.getString(R.string.file_gone), e?.message)
        assertEquals(0, app.packageManager.packageInstaller.allSessions.size)
    }
}
