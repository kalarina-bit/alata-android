package cc.skysparkle.alata.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/* Модели ответа Alata API v1 (см. /api-docs на сайте). Поля, которых нет, получают значения по умолчанию. */

@Serializable
data class Envelope<T>(val data: T, val meta: Meta? = null)

@Serializable
data class Meta(val page: Int = 1, @SerialName("per_page") val perPage: Int = 24, val total: Int? = null)

@Serializable
data class ApiError(val error: ErrorBody? = null) {
    @Serializable data class ErrorBody(val code: String = "", val message: String = "", val field: String? = null)
}

@Serializable
data class DevRef(val username: String = "", @SerialName("display_name") val displayName: String = "", val url: String = "")

@Serializable
data class Stats(val downloads: Int = 0, val likes: Int = 0, val rating: Double? = null, val ratings: Int = 0)

@Serializable
data class Game(
    val id: Int,
    val slug: String,
    val url: String = "",
    val title: String,
    val tagline: String = "",
    val version: String? = null,
    val status: String? = null,
    val engine: String? = null,
    @SerialName("engine_name") val engineName: String? = null,
    val kind: String = "game",
    val genre: String? = null,
    @SerialName("genre_name") val genreLabel: Localized? = null,
    val platforms: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    @SerialName("tag_names") val tagNames: List<TagName> = emptyList(),
    val labels: List<String> = emptyList(),
    @SerialName("screenshot_url") val screenshotUrl: String? = null,
    @SerialName("cover_url") val coverUrl: String = "",
    @SerialName("icon_url") val iconUrl: String? = null,
    @SerialName("playable_in_browser") val playableInBrowser: Boolean = false,
    val mature: Boolean = false,
    val developer: DevRef = DevRef(),
    val stats: Stats = Stats(),
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("cover_animation_url") val coverAnimationUrl: String? = null,
    /** «Скоро выйдет»: вместо скачивания — предрегистрация */
    @SerialName("coming_soon") val comingSoon: Boolean = false,
    @SerialName("release_date") val releaseDate: String? = null,
    val testing: String = "off",
    /** «Новинка для вас»: свежая игра в подборке, похожая на то, что нравится */
    val explore: Boolean = false,
    /** Текущая релизная сборка для Android (только в ответе /updates) */
    @SerialName("apk_file_id") val apkFileId: Int? = null,
    @SerialName("apk_version_code") val apkVersionCode: Long? = null,
    @SerialName("apk_version_name") val apkVersionName: String? = null,
) {
    /** Картинка пошире для баннеров: первый скриншот, иначе обложка */
    val art: String get() = screenshotUrl ?: coverUrl
}

@Serializable
data class GameFile(
    val id: Int,
    val label: String = "",
    val filename: String? = null,
    val platform: String = "",
    val size: Long? = null,
    val external: Boolean = false,
    @SerialName("external_url") val externalUrl: String? = null,
    @SerialName("browser_playable") val browserPlayable: Boolean = false,
    val downloads: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("public_download_url") val publicDownloadUrl: String = "",
    @SerialName("is_apk") val isApk: Boolean = false,
    /** apk, apks или xapk — наборы split-APK ставятся через PackageInstaller */
    @SerialName("android_format") val androidFormat: String? = null,
    val apk: ApkMeta? = null,
    val virustotal: VirusTotal? = null,
    val available: Boolean = true,
    /** stable — релиз, beta — бета-тест, alpha — «в разработке» (только тестерам) */
    val channel: String = "stable",
    /** Скачивание с ключом: нужно для бета-сборок */
    @SerialName("download_url") val downloadUrl: String = "",
    /** SHA-256 файла — сверяем перед установкой */
    val sha256: String? = null,
)

/** Что сервер прочитал внутри APK/APKS/XAPK */
@Serializable
data class ApkMeta(@SerialName("package") val packageName: String? = null, @SerialName("version_name") val versionName: String? = null, @SerialName("version_code") val versionCode: Long? = null)

/** Результат проверки файла на VirusTotal (делает сервер) */
@Serializable
data class VirusTotal(val status: String = "", val malicious: Int? = null, val engines: Int? = null, @SerialName("report_url") val reportUrl: String? = null)

/** Ссылка «поддержать разработчика»: PayPal, Ko-fi, Patreon… */
@Serializable
data class SupportLink(val kind: String? = null, val url: String)

@Serializable
data class Link(val url: String, val label: String = "")

@Serializable
data class DevlogRef(val id: Int, val title: String = "", val version: String? = null, @SerialName("created_at") val createdAt: String? = null, val url: String = "")

@Serializable
data class Play(val url: String, val width: Int = 960, val height: Int = 600)

@Serializable
data class GameDetail(
    val id: Int,
    val slug: String,
    val url: String = "",
    val title: String,
    val tagline: String = "",
    val version: String? = null,
    val status: String? = null,
    val engine: String? = null,
    @SerialName("engine_name") val engineName: String? = null,
    val kind: String = "game",
    val genre: String? = null,
    @SerialName("genre_name") val genreLabel: Localized? = null,
    val platforms: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    @SerialName("tag_names") val tagNames: List<TagName> = emptyList(),
    val labels: List<String> = emptyList(),
    @SerialName("cover_url") val coverUrl: String = "",
    @SerialName("icon_url") val iconUrl: String? = null,
    @SerialName("playable_in_browser") val playableInBrowser: Boolean = false,
    val mature: Boolean = false,
    val developer: DevRef = DevRef(),
    val stats: Stats = Stats(),
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("description_html") val descriptionHtml: String = "",
    @SerialName("description_text") val descriptionText: String = "",
    /** Оформление страницы с сайта (цвета, фон, шрифт, HTML и CSS автора) */
    val page: PageDesign = PageDesign(),
    val changelog: String = "",
    val languages: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val links: List<Link> = emptyList(),
    val screenshots: List<String> = emptyList(),
    @SerialName("phone_screenshots") val phoneScreenshots: List<String> = emptyList(),
    val support: List<SupportLink> = emptyList(),
    val files: List<GameFile> = emptyList(),
    val play: Play? = null,
    @SerialName("latest_devlogs") val latestDevlogs: List<DevlogRef> = emptyList(),
    @SerialName("cover_animation_url") val coverAnimationUrl: String? = null,
    @SerialName("coming_soon") val comingSoon: Boolean = false,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("ratings_histogram") val histogram: List<StarCount> = emptyList(),
    @SerialName("top_reviews") val topReviews: List<Review> = emptyList(),
    @SerialName("more_by_developer") val moreByDeveloper: List<Game> = emptyList(),
    val events: List<GameEvent> = emptyList(),
    val about: About = About(),
    @SerialName("testing") val testingInfo: TestingInfo = TestingInfo(),
    val prereg: PreregInfo = PreregInfo(),
) {
    /** Установка — только релизная сборка; бета — отдельной кнопкой у тестеров */
    val apk: GameFile? get() = stable.firstOrNull { it.isApk && it.available } ?: stable.firstOrNull { it.platform == "android" && !it.external && it.available }
    val stable: List<GameFile> get() = files.filter { it.channel == "stable" }
    val betaApk: GameFile? get() = files.firstOrNull { it.channel != "stable" && it.isApk && it.available }
}

@Serializable
data class StarCount(val stars: Int, val count: Int = 0)

@Serializable
data class ReviewUser(val username: String = "", @SerialName("display_name") val displayName: String = "", @SerialName("avatar_url") val avatarUrl: String? = null)

@Serializable
data class ReviewReply(val text: String = "", val date: String? = null)

/** Отзыв как в Google Play: звёзды, текст, «полезно», ответ разработчика */
@Serializable
data class Review(
    val user: ReviewUser = ReviewUser(),
    val stars: Int = 0,
    val text: String = "",
    val device: String? = null,
    val date: String? = null,
    val helpful: Int = 0,
    @SerialName("my_vote") val myVote: Boolean? = null,
    val reply: ReviewReply? = null,
)

/** «Об этой игре»: версия, обновление, размер, требования */
@Serializable
data class About(
    val version: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("released_at") val releasedAt: String? = null,
    val downloads: Int = 0,
    val size: Long? = null,
    @SerialName("min_sdk") val minSdk: Int? = null,
    val languages: List<String> = emptyList(),
    val developer: String = "",
)

@Serializable
data class TestingInfo(val mode: String = "off", val note: String = "", val testers: Int = 0, val limit: Int = 0, val me: String? = null)

@Serializable
data class PreregInfo(val on: Boolean = false, @SerialName("release_date") val releaseDate: String? = null, val count: Int = 0, val me: Boolean = false)

@Serializable
data class EventGame(val slug: String, val title: String = "", val kind: String = "game", @SerialName("icon_url") val iconUrl: String? = null, @SerialName("cover_url") val coverUrl: String = "", val rating: Double? = null)

/** Событие с постером и подсветкой */
@Serializable
data class GameEvent(
    val id: Int,
    val kind: String = "event",
    val title: String = "",
    val text: String = "",
    val glow: String = "none",
    @SerialName("glow_color") val glowColor: String = "#ffffff",
    @SerialName("starts_at") val startsAt: String? = null,
    @SerialName("ends_at") val endsAt: String? = null,
    val live: Boolean = true,
    @SerialName("poster_url") val posterUrl: String? = null,
    val url: String? = null,
    val game: EventGame = EventGame(""),
)

/** Платное размещение — всегда с пометкой «Спонсорское» */
@Serializable
data class Promoted(val id: Int, val product: String = "", @SerialName("banner_url") val bannerUrl: String? = null, val game: Game)

@Serializable
data class BetaResult(val status: String? = null)

@Serializable
data class PreregResult(val preregistered: Boolean = false)

/** Заявка на публикацию (проверка сообществом) */
@Serializable
data class Submission(
    val id: Int,
    val status: String = "open",
    val round: Int = 1,
    val note: String = "",
    @SerialName("tests_ok") val testsOk: Int = 0,
    @SerialName("tests_needed") val testsNeeded: Int = 1,
    val url: String = "",
    val game: Game,
    val mine: Boolean = false,
    val own: Boolean = false,
    val files: List<GameFile> = emptyList(),
    @SerialName("my_test") val myTest: MyTest? = null,
    val checks: List<Check> = emptyList(),
)

@Serializable
data class MyTest(val verdict: String = "ok", val device: String = "", val body: String = "")

@Serializable
data class Check(val kind: String = "test", val verdict: String = "ok", val device: String = "", val text: String = "", val round: Int = 1, val date: String? = null, val user: String = "")

@Serializable
data class TestResult(val verdict: String = "ok")

/** Регистрация: либо сразу ключ, либо «подтвердите почту» */
@Serializable
data class RegisterResult(val status: String? = null, val email: String? = null, val token: String? = null, val user: AuthUser? = null)

@Serializable
data class ResendResult(val status: String = "")

@Serializable
data class Genre(val key: String, val games: Int = 0, @SerialName("art_url") val artUrl: String? = null, val name: Localized = Localized(), val icon: String = "")

/** Тег из словаря сайта: ключ и название на двух языках */
@Serializable
data class TagName(val key: String, val en: String = "", val ru: String = "", val de: String = "") {
    fun pick(lang: String) = when {
        lang == "ru" && ru.isNotBlank() -> ru
        lang == "de" && de.isNotBlank() -> de
        else -> en.ifBlank { key }
    }
}

@Serializable
data class TagItem(val key: String, val name: Localized = Localized(), val games: Int = 0)

@Serializable
data class TagGroup(val key: String, val name: Localized = Localized(), val tags: List<TagItem> = emptyList())

/** Ряд «Похоже на …»: игра-основа и похожие на неё */
@Serializable
data class SeedRef(val slug: String, val title: String = "")

@Serializable
data class BecauseRow(val seed: SeedRef, val games: List<Game> = emptyList())

@Serializable
data class Recommendations(
    val personal: Boolean = false,
    @SerialName("for_you") val forYou: List<Game> = emptyList(),
    val because: List<BecauseRow> = emptyList(),
    @SerialName("top_charts") val topCharts: List<Game> = emptyList(),
)

/* ---------- вход и регистрация в приложении ---------- */
@Serializable
data class Challenge(val challenge: String, val bits: Int = 18)

@Serializable
data class AuthUser(
    val username: String,
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val role: String = "user",
    val personalized: Boolean = true,
)

@Serializable
data class AuthResult(val token: String, val user: AuthUser)

@Serializable
data class DevlogGame(val slug: String, val title: String = "", val tagline: String = "", @SerialName("cover_url") val coverUrl: String = "", @SerialName("art_url") val artUrl: String? = null)

@Serializable
data class DevlogAuthor(val username: String = "", @SerialName("display_name") val displayName: String = "", @SerialName("avatar_url") val avatarUrl: String? = null)

@Serializable
data class Devlog(
    val id: Int,
    val title: String = "",
    val version: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val excerpt: String = "",
    val points: List<String> = emptyList(),
    val url: String = "",
    val game: DevlogGame = DevlogGame(""),
    val author: DevlogAuthor? = null,
    @SerialName("body_html") val bodyHtml: String? = null,
    /** соседние записи той же игры, как «Предыдущая / Следующая» на itch.io */
    val prev: DevlogRef? = null,
    val next: DevlogRef? = null,
    val more: List<DevlogRef> = emptyList(),
)

@Serializable
data class Home(
    val featured: List<Game> = emptyList(),
    val fresh: List<Game> = emptyList(),
    val updated: List<Game> = emptyList(),
    @SerialName("top_rated") val topRated: List<Game> = emptyList(),
    val android: List<Game> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val devlogs: List<Devlog> = emptyList(),
    /** true — подборка построена по истории человека, false — просто популярное */
    val personal: Boolean = false,
    @SerialName("for_you") val forYou: List<Game> = emptyList(),
    val because: List<BecauseRow> = emptyList(),
    @SerialName("top_charts") val topCharts: List<Game> = emptyList(),
    @SerialName("hidden_gems") val hiddenGems: List<Game> = emptyList(),
    val rising: List<Game> = emptyList(),
    val events: List<GameEvent> = emptyList(),
    @SerialName("game_of_week") val gameOfWeek: Promoted? = null,
    val banner: Promoted? = null,
    @SerialName("coming_soon") val comingSoon: List<Game> = emptyList(),
)

@Serializable
data class Developer(
    val username: String,
    @SerialName("display_name") val displayName: String = "",
    val url: String = "",
    @SerialName("bio_markdown") val bio: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    val accent: String? = null,
    val links: List<Link> = emptyList(),
    val followers: Int = 0,
    @SerialName("joined_at") val joinedAt: String? = null,
    val games: List<Game> = emptyList(),
)

@Serializable
data class Label(val key: String, val kind: String = "warn", val name: Localized = Localized(), val description: Localized = Localized())

@Serializable
data class Localized(val en: String = "", val ru: String = "", val de: String = "") {
    fun pick(lang: String) = when {
        lang == "ru" && ru.isNotBlank() -> ru
        lang == "de" && de.isNotBlank() -> de
        else -> en
    }
}

@Serializable
data class Me(
    val username: String,
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val role: String = "user",
    @SerialName("can_rate") val canRate: Boolean = false,
    val url: String = "",
    val personalized: Boolean = true,
)

@Serializable
data class Viewer(val rating: Int = 0, val review: String = "", val liked: Boolean = false, val following: Boolean = false, val own: Boolean = false, @SerialName("can_rate") val canRate: Boolean = false)

@Serializable
data class RatingResult(val rating: Int = 0, val review: String = "", val average: Double? = null, val ratings: Int = 0)

@Serializable
data class LikeResult(val liked: Boolean = false, val likes: Int = 0)

@Serializable
data class FollowResult(val following: Boolean = false, val followers: Int = 0)

@Serializable
data class CommentUser(val username: String = "", @SerialName("display_name") val displayName: String = "", @SerialName("avatar_url") val avatarUrl: String? = null, val developer: Boolean = false)

@Serializable
data class Comment(
    val id: Int,
    @SerialName("parent_id") val parentId: Int? = null,
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    val user: CommentUser = CommentUser(),
    @SerialName("can_delete") val canDelete: Boolean = false,
    val replies: List<Comment> = emptyList(),
)

@Serializable
data class DevViewer(val following: Boolean = false, val own: Boolean = false)

/** Сведения о свежей версии приложения на сайте (/assets/downloads/android.json) */

/** Моя оценка (экран «Отзывы») */
@Serializable
data class MyRating(val game: Game, val stars: Int = 0, @SerialName("rated_at") val ratedAt: String? = null, val comment: String? = null)


/* ---------- репозитории F-Droid / IzzyOnDroid / Guardian Project / Kali NetHunter ---------- */

/** Как автор оформил страницу игры на сайте. custom — показываем описание через страницу сайта (frame_url) */
@Serializable
data class PageDesign(
    val custom: Boolean = false,
    @SerialName("frame_url") val frameUrl: String = "",
    val bg: String? = null,
    val panel: String? = null,
    val text: String? = null,
    val link: String? = null,
    val button: String? = null,
    @SerialName("button_text") val buttonText: String? = null,
)

/** понятый поисковый запрос (GET /search/understand) */
@Serializable
data class SearchIntent(
    val ok: Boolean = false,
    val genre: String? = null,
    val tags: List<String> = emptyList(),
    @SerialName("without_tags") val withoutTags: List<String> = emptyList(),
    val adult: Boolean = false,
    val completed: Boolean = false,
    val kind: String? = null,
    @SerialName("no_ads") val noAds: Boolean = false,
    val keywords: String = "",
)
