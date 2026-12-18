package cc.skysparkle.nocturna

import cc.skysparkle.nocturna.data.Api
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Assert.assertTrue
import org.junit.Test

/** Проверка клиента на живом сервере Nocturna (NOCTURNA_TEST_SERVER, по умолчанию http://localhost:3000); без сервера тест пропускается */
class ApiTest {
    private val server = System.getenv("NOCTURNA_TEST_SERVER") ?: "http://localhost:3000"
    private val up = runCatching { java.net.URL("$server/healthz").openConnection().apply { connectTimeout = 1500 }.getInputStream().close(); true }.getOrDefault(false)

    @Test fun endpoints() = runBlocking {
        assumeTrue("server not running", up)
        val api = Api(Api.defaultHttp()) { Api.Config(server, null, mature = true) }
        val home = api.home()
        assertTrue(home.featured.isNotEmpty() && home.genres.isNotEmpty())
        val g = api.game(home.featured.first().slug)
        assertTrue(g.title.isNotBlank())
        val page = api.games(Api.Query(sort = "rating"), 1)
        assertTrue(page.data.isNotEmpty() && (page.meta?.total ?: 0) > 0)
        assertTrue(api.games(Api.Query(q = "zzzz-none"), 1).data.isEmpty())
        val dev = api.developer(g.developer.username)
        assertTrue(dev.games.isNotEmpty())
        val logs = api.devlogs(1)
        if (logs.isNotEmpty()) assertTrue(api.devlog(logs.first().id).bodyHtml != null)
        assertTrue(api.labels().size >= 10)
        assertTrue(api.updates(listOf(g.slug)).any { it.slug == g.slug })
        println("OK: featured=${home.featured.size} games=${page.meta?.total} dev=${dev.username} devlogs=${logs.size}")
    }

    /** Регистрация и вход прямо в приложении (без WebView): защита от ботов, ключ, соцфункции, выход */
    @Test fun signInAndSocial() = runBlocking {
        assumeTrue("server not running", up)
        val user = "apptest" + (System.currentTimeMillis() % 1_000_000)
        val guest = Api(Api.defaultHttp()) { Api.Config(server, null, mature = true) }
        val ch = guest.challenge()
        val nonce = cc.skysparkle.nocturna.ui.screens.solveChallenge(ch.challenge, ch.bits)
        val reg = guest.register(user, "$user@example.com", "password123", developer = false, challenge = ch.challenge, nonce = nonce, device = "Robolectric")
        if (reg.token != null) assertTrue(reg.user!!.username == user && reg.token!!.startsWith("nk_"))
        else {
            // почта подтверждается кодом: без него аккаунта нет. Локальный сервер пишет письма в лог.
            assertTrue(reg.status == "verify")
            val noUser = runCatching { guest.login(user, "password123", "x") }.exceptionOrNull() as? cc.skysparkle.nocturna.data.ApiException
            assertTrue("no account before confirmation", noUser?.code == "wrong_credentials")
            val bad = runCatching { guest.verify("$user@example.com", "000000", "x") }.exceptionOrNull() as? cc.skysparkle.nocturna.data.ApiException
            assertTrue(bad?.code == "bad_code")
            val code = java.io.File("/tmp/srv.log").readLines().last { it.contains("to=$user@example.com") }.let { Regex("(?:code|кода?|подтверждения): (\\d{6})").find(it)!!.groupValues[1] }
            val ok = guest.verify("$user@example.com", code, "Robolectric")
            assertTrue(ok.user.username == user && ok.token.startsWith("nk_"))
        }
        // тот же вызов второй раз не принимается
        val reused = runCatching { guest.register(user + "x", "${user}x@example.com", "password123", false, ch.challenge, nonce, "x") }.exceptionOrNull() as? cc.skysparkle.nocturna.data.ApiException
        assertTrue("challenge reuse rejected: ${reused?.code}", reused?.code == "challenge_used")
        val wrong = runCatching { guest.login(user, "nope-nope", "x") }.exceptionOrNull() as? cc.skysparkle.nocturna.data.ApiException
        assertTrue(wrong?.code == "wrong_credentials")
        val token = guest.login(user, "password123", "Robolectric").token
        val api = Api(Api.defaultHttp()) { Api.Config(server, null, mature = true, token = token) }
        assertTrue(api.me().username == user)
        assertTrue(api.like("ashen-crown", true).liked)
        val c = api.postComment("ashen-crown", "Lovely game from the app test")
        assertTrue(api.comments("ashen-crown", 1).data.any { it.id == c.id && it.canDelete })
        api.deleteComment(c.id)
        assertTrue(api.follow("EmberHollow", true).following)
        val tooNew = runCatching { api.rate("ashen-crown", 5) }.exceptionOrNull() as? cc.skysparkle.nocturna.data.ApiException
        assertTrue("new accounts can't rate", tooNew?.code == "account_too_new")
        api.revoke()
        api.revoke()
        assertTrue(runCatching { api.me() }.isFailure)
        println("OK social: $user")
    }

    /** Рекомендации гостю по X-Client-Id: скачал игру → подборка становится личной */
    @Test fun recommendations() = runBlocking {
        assumeTrue("server not running", up)
        val id = "testclient" + System.currentTimeMillis()
        val api = Api(Api.defaultHttp()) { Api.Config(server, null, mature = true, clientId = id, track = true) }
        assertTrue(!api.recommendations().personal)
        api.event("moonlit-academy", "install")
        val r = api.recommendations()
        assertTrue("personal after install", r.personal && r.forYou.none { it.slug == "moonlit-academy" })
        assertTrue(api.genres(all = true).size >= 20 && api.tags().isNotEmpty() && api.top("popular").isNotEmpty())
        println("OK recs: ${r.forYou.map { it.slug }} because=${r.because.map { it.seed.slug }}")
    }

    @Test fun matureHiddenByDefault() = runBlocking {
        assumeTrue("server not running", up)
        val api = Api(Api.defaultHttp()) { Api.Config(server, null, mature = false) }
        assertTrue(api.home().fresh.none { it.mature })
    }
}
