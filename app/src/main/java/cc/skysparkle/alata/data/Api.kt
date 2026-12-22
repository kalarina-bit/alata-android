package cc.skysparkle.alata.data

import cc.skysparkle.alata.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val code: String, message: String, val status: Int = 0, val field: String? = null) : IOException(message)

/**
 * Клиент Alata API v1.
 * Без ключа сервер даёт 30 запросов в минуту с одного адреса, поэтому главная грузится одним запросом /home,
 * а ответы коротко кэшируются в памяти.
 */
class Api(
    private val http: OkHttpClient,
    private val config: () -> Config,
) {
    /** token — ключ входа в приложение (важнее ручного API-ключа из настроек) */
    /** track — человек включил рекомендации: только тогда сервер узнаёт о просмотрах и скачиваниях */
    data class Config(val server: String, val apiKey: String?, val mature: Boolean, val token: String? = null, val clientId: String? = null, val track: Boolean = false)

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }
    private val cache = object : LinkedHashMap<String, Pair<Long, String>>(64, .75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Pair<Long, String>>) = size > 60
    }

    val server: String get() = config().server.trimEnd('/')

    private fun url(path: String, vararg q: Pair<String, Any?>): HttpUrl {
        val b = "$server/api/v1$path".toHttpUrl().newBuilder()
        if (config().mature) b.addQueryParameter("mature", "1")
        q.forEach { (k, v) -> if (v != null && v.toString().isNotEmpty()) b.addQueryParameter(k, v.toString()) }
        return b.build()
    }

    private fun auth(): String? = config().token?.takeIf { it.isNotBlank() } ?: config().apiKey?.takeIf { it.isNotBlank() }?.trim()

    private fun send(u: HttpUrl, method: String = "GET", body: String? = null): String {
        val req = Request.Builder().url(u)
            .header("User-Agent", "AlataAndroid/${BuildConfig.VERSION_NAME}")
            .header("Accept", "application/json")
            .header("Accept-Language", lang())
            .apply { auth()?.let { header("Authorization", "Bearer $it") } }
            // случайный id установки: по нему сервер подбирает рекомендации, пока человек не вошёл
            .apply { config().clientId?.takeIf { it.isNotBlank() }?.let { header("X-Client-Id", it) } }
            .method(method, body?.toRequestBody("application/json".toMediaType()) ?: if (method == "GET") null else "{}".toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            val text = res.body.string()
            if (!res.isSuccessful) {
                val e = runCatching { json.decodeFromString(ApiError.serializer(), text).error }.getOrNull()
                throw ApiException(e?.code ?: "http_${res.code}", e?.message ?: "HTTP ${res.code}", res.code, e?.field)
            }
            return text
        }
    }

    private suspend fun <T> get(u: HttpUrl, ser: KSerializer<T>, ttlMs: Long = 60_000): Envelope<T> = withContext(Dispatchers.IO) {
        val key = u.toString() + "|" + (auth()?.take(12) ?: "")
        val now = System.currentTimeMillis()
        val body = synchronized(cache) { cache[key]?.takeIf { now - it.first < ttlMs }?.second } ?: send(u).also { t -> synchronized(cache) { cache[key] = now to t } }
        json.decodeFromString(Envelope.serializer(ser), body)
    }

    /** Изменяющий запрос: после него кэш сбрасывается, чтобы цифры обновились */
    private suspend fun <T> write(method: String, u: HttpUrl, body: String, ser: KSerializer<T>): T = withContext(Dispatchers.IO) {
        val text = send(u, method, body)
        clearCache()
        json.decodeFromString(Envelope.serializer(ser), text).data
    }

    private fun obj(vararg kv: Pair<String, Any?>) = kotlinx.serialization.json.buildJsonObject {
        kv.forEach { (k, v) ->
            when (v) {
                is Boolean -> put(k, kotlinx.serialization.json.JsonPrimitive(v))
                is Number -> put(k, kotlinx.serialization.json.JsonPrimitive(v))
                is List<*> -> put(k, kotlinx.serialization.json.JsonArray(v.map { kotlinx.serialization.json.JsonPrimitive(it.toString()) }))
                null -> {}
                else -> put(k, kotlinx.serialization.json.JsonPrimitive(v.toString()))
            }
        }
    }.toString()

    fun clearCache() = synchronized(cache) { cache.clear() }

    suspend fun home(kind: String = "game") = get(url("/home", "kind" to kind.takeIf { it == "app" }), Home.serializer()).data
    suspend fun game(slug: String) = get(url("/games/$slug", "track" to if (config().track) null else 0), GameDetail.serializer(), 30_000).data
    suspend fun developer(username: String) = get(url("/developers/$username"), Developer.serializer()).data
    suspend fun genres(all: Boolean = false, kind: String = "game") = get(url("/genres", "all" to if (all) 1 else null, "kind" to kind.takeIf { it == "app" }), ListSerializer(Genre.serializer()), 300_000).data
    suspend fun tags() = get(url("/tags"), ListSerializer(TagGroup.serializer()), 600_000).data
    suspend fun top(chart: String, genre: String = "", kind: String = "game") = get(url("/top", "chart" to chart, "genre" to genre, "kind" to kind.takeIf { it == "app" }), ListSerializer(Game.serializer()), 120_000).data
    suspend fun similar(slug: String) = get(url("/games/$slug/similar"), ListSerializer(Game.serializer()), 300_000).data
    suspend fun myRatings() = get(url("/me/ratings"), ListSerializer(MyRating.serializer()), 0).data
    suspend fun recommendations() = get(url("/recommendations"), Recommendations.serializer(), 0).data

    /** Первый запуск: выбранные жанры становятся стартовой историей подборки */
    suspend fun interests(genres: List<String>, kind: String) = withContext(Dispatchers.IO) {
        if (!config().track) return@withContext
        runCatching { send(url("/interests"), "POST", obj("genres" to genres, "kind" to kind, "mature" to config().mature)) }
        clearCache()
    }

    /** Сигнал для рекомендаций: view, install, uninstall, hide (не интересно), unhide. Ошибки не важны. */
    suspend fun event(slug: String, kind: String) = withContext(Dispatchers.IO) {
        if (!config().track) return@withContext
        runCatching { send(url("/events"), "POST", obj("game" to slug, "kind" to kind)) }
        if (kind != "view") clearCache()
    }

    /* ---------- вход и регистрация без WebView ---------- */
    suspend fun challenge() = get(url("/auth/challenge"), Challenge.serializer(), 0).data
    suspend fun login(login: String, password: String, device: String) =
        write("POST", url("/auth/login"), obj("login" to login, "password" to password, "device" to device), AuthResult.serializer())
    suspend fun register(username: String, email: String, password: String, developer: Boolean, challenge: String, nonce: Long, device: String) =
        write("POST", url("/auth/register"), obj("username" to username, "email" to email, "password" to password, "developer" to developer,
            "accept_terms" to true, "challenge" to challenge, "nonce" to nonce.toString(), "device" to device, "lang" to lang()), RegisterResult.serializer())
    /** Код из письма: аккаунт создаётся только после подтверждения почты */
    suspend fun verify(email: String, code: String, device: String) =
        write("POST", url("/auth/verify"), obj("email" to email, "code" to code, "device" to device), AuthResult.serializer())
    suspend fun resend(email: String) = write("POST", url("/auth/resend"), obj("email" to email, "lang" to lang()), ResendResult.serializer())
    private fun lang() = when (java.util.Locale.getDefault().language) { "ru" -> "ru"; "de" -> "de"; else -> "en" }
    suspend fun setRecommendations(enabled: Boolean) = withContext(Dispatchers.IO) { send(url("/me/recommendations"), "PUT", obj("enabled" to enabled)); clearCache() }
    suspend fun clearHistory() = withContext(Dispatchers.IO) { send(url("/me/history"), "DELETE"); clearCache() }
    suspend fun labels() = get(url("/labels"), ListSerializer(Label.serializer()), 3_600_000).data
    suspend fun devlogs(page: Int) = get(url("/devlogs", "page" to page, "per_page" to 20), ListSerializer(Devlog.serializer())).data
    suspend fun devlog(id: Int) = get(url("/devlogs/$id"), Devlog.serializer()).data
    suspend fun gameDevlogs(slug: String) = get(url("/games/$slug/devlogs", "per_page" to 20), ListSerializer(Devlog.serializer())).data

    data class Query(
        val q: String = "",
        val sort: String = "updated",
        val genre: String = "",
        val platform: String = "",
        val without: Set<String> = emptySet(),
        val tags: Set<String> = emptySet(),
        /** "" — всё, "game" — игры, "app" — приложения */
        val kind: String = "",
    )

    suspend fun games(query: Query, page: Int): Envelope<List<Game>> = get(
        url("/games", "q" to query.q.trim(), "sort" to query.sort, "genre" to query.genre, "platform" to query.platform,
            "without" to query.without.joinToString(","), "tag" to query.tags.joinToString(","), "kind" to query.kind, "page" to page, "per_page" to 24),
        ListSerializer(Game.serializer()),
    )

    /* ---------- аккаунт и соцфункции ---------- */
    suspend fun me() = get(url("/me"), Me.serializer(), 0).data
    suspend fun viewer(slug: String) = get(url("/games/$slug/viewer"), Viewer.serializer(), 0).data
    suspend fun rate(slug: String, stars: Int) = write("PUT", url("/games/$slug/rating"), obj("stars" to stars), RatingResult.serializer())
    suspend fun review(slug: String, stars: Int, text: String, device: String) =
        write("PUT", url("/games/$slug/rating"), obj("stars" to stars, "review" to text, "device" to device), RatingResult.serializer())
    suspend fun reviews(slug: String, sort: String = "helpful", page: Int = 1) =
        get(url("/games/$slug/reviews", "sort" to sort, "page" to page), ListSerializer(Review.serializer()), 0).data
    suspend fun helpful(slug: String, username: String, helpful: Boolean?) = withContext(Dispatchers.IO) {
        send(url("/games/$slug/reviews/$username/helpful"), "PUT", if (helpful == null) "{\"helpful\":null}" else obj("helpful" to helpful)); clearCache()
    }
    suspend fun beta(slug: String, join: Boolean) = write("PUT", url("/games/$slug/beta"), obj("join" to join), BetaResult.serializer())
    suspend fun prereg(slug: String, on: Boolean) = write("PUT", url("/games/$slug/prereg"), obj("on" to on), PreregResult.serializer())
    suspend fun events(kind: String = "") = get(url("/events", "kind" to kind), ListSerializer(GameEvent.serializer()), 60_000).data
    /* проверка публикаций */
    suspend fun submissions() = get(url("/reviews"), ListSerializer(Submission.serializer()), 0).data
    suspend fun submission(id: Int) = get(url("/reviews/$id"), Submission.serializer(), 0).data
    suspend fun test(id: Int, works: Boolean, device: String, note: String) =
        write("POST", url("/reviews/$id/test"), obj("works" to works, "device" to device, "note" to note), TestResult.serializer())
    suspend fun like(slug: String, liked: Boolean) = write("PUT", url("/games/$slug/like"), obj("liked" to liked), LikeResult.serializer())
    suspend fun comments(slug: String, page: Int) = get(url("/games/$slug/comments", "page" to page, "per_page" to 20), ListSerializer(Comment.serializer()), 0)
    suspend fun postComment(slug: String, body: String, parent: Int? = null) = write("POST", url("/games/$slug/comments"), obj("body" to body, "parent_id" to parent), Comment.serializer())
    suspend fun deleteComment(id: Int) = withContext(Dispatchers.IO) { send(url("/comments/$id"), "DELETE"); clearCache() }
    suspend fun devViewer(username: String) = get(url("/developers/$username/viewer"), DevViewer.serializer(), 0).data
    suspend fun follow(username: String, following: Boolean) = write("PUT", url("/developers/$username/follow"), obj("following" to following), FollowResult.serializer())
    suspend fun revoke() = withContext(Dispatchers.IO) { runCatching { send(url("/auth/revoke"), "POST") }; clearCache() }

    /** Свежая версия приложения на сайте; null — если файла нет */
    suspend fun repos(): List<RepoInfo> = get(url("/repos"), ListSerializer(RepoInfo.serializer()), 10 * 60_000).data
    suspend fun repoApps(q: String = "", repo: String = "", offset: Int = 0, sort: String = ""): List<RepoApp> =
        get(url("/repos/apps", "q" to q, "repo" to repo, "offset" to offset.takeIf { it > 0 }, "sort" to sort, "lang" to lang()), ListSerializer(RepoApp.serializer()), 5 * 60_000).data
    suspend fun repoApp(repo: String, pkg: String): RepoApp = get(url("/repos/apps/$repo/$pkg", "lang" to lang()), RepoApp.serializer(), 5 * 60_000).data
    suspend fun repoSimilar(repo: String, pkg: String): List<RepoApp> =
        get(url("/repos/apps/$repo/$pkg/similar", "lang" to lang()), ListSerializer(RepoApp.serializer()), 30 * 60_000).data
    suspend fun repoRecommended(pkgs: List<String>): List<RepoApp> =
        if (pkgs.isEmpty()) emptyList() else get(url("/repos/recommended", "packages" to pkgs.joinToString(","), "lang" to lang()), ListSerializer(RepoApp.serializer()), 30 * 60_000).data
    suspend fun repoUpdates(pkgs: List<String>): List<RepoApp> =
        if (pkgs.isEmpty()) emptyList() else get(url("/repos/updates", "packages" to pkgs.joinToString(",")), ListSerializer(RepoApp.serializer()), 0).data

    /** Билет привязки игры к магазину (ответ сервера как есть) и ключ, которым он подписан */
    fun licenseTicketRaw(pkg: String): String = send(url("/license/$pkg"))
    fun licenseKeyRaw(): String = send(url("/license/key"))

    suspend fun appRelease(): AppRelease? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("$server/assets/downloads/android.json").header("User-Agent", "AlataAndroid/${BuildConfig.VERSION_NAME}").build()
            http.newCall(req).execute().use { r -> if (r.isSuccessful) json.decodeFromString(AppRelease.serializer(), r.body.string()) else null }
        }.getOrNull()
    }

    /** Для библиотеки: что обновилось из списка игр */
    suspend fun updates(slugs: Collection<String>) = get(
        url("/updates", "since" to "2000-01-01T00:00:00Z", "games" to slugs.joinToString(",")),
        ListSerializer(Game.serializer()), 0,
    ).data

    companion object {
        fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        val DEFAULT_SERVER: String = BuildConfig.DEFAULT_SERVER
    }
}
