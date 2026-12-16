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

    /** Вход как в приложении: регистрация на сайте → «Разрешить» → ключ; затем соцфункции и выход */
    @Test fun signInAndSocial() = runBlocking {
        assumeTrue("server not running", up)
        val jar = object : okhttp3.CookieJar {
            val store = mutableListOf<okhttp3.Cookie>()
            override fun saveFromResponse(url: okhttp3.HttpUrl, cookies: List<okhttp3.Cookie>) { store += cookies }
            override fun loadForRequest(url: okhttp3.HttpUrl) = store.toList()
        }
        val web = okhttp3.OkHttpClient.Builder().cookieJar(jar).followRedirects(false).build()
        val user = "apptest" + (System.currentTimeMillis() % 1_000_000)
        val state = "state_" + "x".repeat(20)
        fun post(path: String, vararg f: Pair<String, String>) = web.newCall(okhttp3.Request.Builder().url("$server$path").header("Origin", server)
            .post(okhttp3.FormBody.Builder().apply { f.forEach { add(it.first, it.second) } }.build()).build()).execute()
        post("/register", "type" to "user", "username" to user, "email" to "$user@example.com", "password" to "password123", "adult" to "1", "next" to "/app/authorize?state=$state").use {
            assertTrue("register → ${it.code} ${it.header("location")}", it.header("location")?.contains("/app/authorize") == true)
        }
        val page = post("/app/authorize", "state" to state).use { it.body.string() }
        val token = java.net.URLDecoder.decode(Regex("token=([^\"&]+)").find(page)!!.groupValues[1], "UTF-8")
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
        assertTrue(runCatching { api.me() }.isFailure)
        println("OK social: $user")
    }

    @Test fun matureHiddenByDefault() = runBlocking {
        assumeTrue("server not running", up)
        val api = Api(Api.defaultHttp()) { Api.Config(server, null, mature = false) }
        assertTrue(api.home().fresh.none { it.mature })
    }
}
