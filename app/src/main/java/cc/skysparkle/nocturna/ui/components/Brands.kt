package cc.skysparkle.nocturna.ui.components

import androidx.compose.ui.graphics.Color
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.ui.theme.Nx

/* Сгенерировано из public/icons/brands сайта (simple-icons, CC0). Тёмные цвета осветлены, как на сайте. */
data class Brand(val icon: Int, val color: Color)

val BRANDS: Map<String, Brand> = mapOf(
    "android" to Brand(R.drawable.brand_android, Color(0xFF3DDC84)),
    "apple" to Brand(R.drawable.brand_apple, Color(0xFFECE8F5)),
    "artstation" to Brand(R.drawable.brand_artstation, Color(0xFF13AFF0)),
    "bluesky" to Brand(R.drawable.brand_bluesky, Color(0xFF1185FE)),
    "boosty" to Brand(R.drawable.brand_boosty, Color(0xFFF15F2C)),
    "buymeacoffee" to Brand(R.drawable.brand_buymeacoffee, Color(0xFFFFDD00)),
    "deviantart" to Brand(R.drawable.brand_deviantart, Color(0xFF05CC47)),
    "discord" to Brand(R.drawable.brand_discord, Color(0xFF5865F2)),
    "dmm" to Brand(R.drawable.brand_dmm, Color(0xFFECE8F5)),
    "epicgames" to Brand(R.drawable.brand_epicgames, Color(0xFFECE8F5)),
    "f95zone" to Brand(R.drawable.brand_f95zone, Color(0xFFC14B4B)),
    "facebook" to Brand(R.drawable.brand_facebook, Color(0xFF0866FF)),
    "fantia" to Brand(R.drawable.brand_fantia, Color(0xFFF04891)),
    "gamejolt" to Brand(R.drawable.brand_gamejolt, Color(0xFFCCFF00)),
    "gamemaker" to Brand(R.drawable.brand_gamemaker, Color(0xFFECE8F5)),
    "github" to Brand(R.drawable.brand_github, Color(0xFFECE8F5)),
    "godotengine" to Brand(R.drawable.brand_godotengine, Color(0xFF478CBF)),
    "gogdotcom" to Brand(R.drawable.brand_gogdotcom, Color(0xFFECE8F5)),
    "googleplay" to Brand(R.drawable.brand_googleplay, Color(0xFFECE8F5)),
    "gumroad" to Brand(R.drawable.brand_gumroad, Color(0xFFFF90E8)),
    "html5" to Brand(R.drawable.brand_html5, Color(0xFFE34F26)),
    "instagram" to Brand(R.drawable.brand_instagram, Color(0xFFECE8F5)),
    "itchdotio" to Brand(R.drawable.brand_itchdotio, Color(0xFFFA5C5C)),
    "kofi" to Brand(R.drawable.brand_kofi, Color(0xFFFF6433)),
    "paypal" to Brand(R.drawable.brand_paypal, Color(0xFF2F6FE0)),
    "liberapay" to Brand(R.drawable.brand_liberapay, Color(0xFFF6C915)),
    "opencollective" to Brand(R.drawable.brand_opencollective, Color(0xFF7FADF2)),
    "githubsponsors" to Brand(R.drawable.brand_githubsponsors, Color(0xFFEA4AAA)),
    "linktree" to Brand(R.drawable.brand_linktree, Color(0xFF43E55E)),
    "linux" to Brand(R.drawable.brand_linux, Color(0xFFFCC624)),
    "mastodon" to Brand(R.drawable.brand_mastodon, Color(0xFF6364FF)),
    "newgrounds" to Brand(R.drawable.brand_newgrounds, Color(0xFFFDA238)),
    "nutaku" to Brand(R.drawable.brand_nutaku, Color(0xFFE53155)),
    "patreon" to Brand(R.drawable.brand_patreon, Color(0xFFECE8F5)),
    "pixiv" to Brand(R.drawable.brand_pixiv, Color(0xFF0096FA)),
    "reddit" to Brand(R.drawable.brand_reddit, Color(0xFFFF4500)),
    "renpy" to Brand(R.drawable.brand_renpy, Color(0xFFFF7F7F)),
    "steam" to Brand(R.drawable.brand_steam, Color(0xFFECE8F5)),
    "subscribestar" to Brand(R.drawable.brand_subscribestar, Color(0xFF009688)),
    "telegram" to Brand(R.drawable.brand_telegram, Color(0xFF26A5E4)),
    "threads" to Brand(R.drawable.brand_threads, Color(0xFFECE8F5)),
    "tiktok" to Brand(R.drawable.brand_tiktok, Color(0xFFECE8F5)),
    "tumblr" to Brand(R.drawable.brand_tumblr, Color(0xFFECE8F5)),
    "twitch" to Brand(R.drawable.brand_twitch, Color(0xFF9146FF)),
    "unity" to Brand(R.drawable.brand_unity, Color(0xFFFFFFFF)),
    "unrealengine" to Brand(R.drawable.brand_unrealengine, Color(0xFFECE8F5)),
    "vk" to Brand(R.drawable.brand_vk, Color(0xFF0077FF)),
    "windows" to Brand(R.drawable.brand_windows, Color(0xFF00A4EF)),
    "x" to Brand(R.drawable.brand_x, Color(0xFFECE8F5)),
    "youtube" to Brand(R.drawable.brand_youtube, Color(0xFFECE8F5)),
)

private val RULES = listOf(
    Regex("(^|\\.)patreon\\.com$") to "patreon",
    Regex("(^|\\.)boosty\\.to$") to "boosty",
    Regex("(^|\\.)subscribestar\\.(com|adult)$") to "subscribestar",
    Regex("(^|\\.)fanbox\\.cc$|(^|\\.)pixiv\\.net$") to "pixiv",
    Regex("(^|\\.)fantia\\.jp$") to "fantia",
    Regex("(^|\\.)dmm\\.(co\\.jp|com)$|(^|\\.)fanza\\.(com|jp)$") to "dmm",
    Regex("(^|\\.)nutaku\\.(net|com)$") to "nutaku",
    Regex("(^|\\.)f95zone\\.(to|com)$") to "f95zone",
    Regex("(^|\\.)ko-fi\\.com$") to "kofi",
    Regex("(^|\\.)paypal\\.(me|com)$") to "paypal",
    Regex("(^|\\.)liberapay\\.com$") to "liberapay",
    Regex("(^|\\.)opencollective\\.com$") to "opencollective",
    Regex("(^|\\.)buymeacoffee\\.com$") to "buymeacoffee",
    Regex("(^|\\.)gumroad\\.com$") to "gumroad",
    Regex("(^|\\.)itch\\.io$") to "itchdotio",
    Regex("(^|\\.)steam(community|powered)\\.com$") to "steam",
    Regex("(^|\\.)epicgames\\.com$") to "epicgames",
    Regex("(^|\\.)gog\\.com$") to "gogdotcom",
    Regex("(^|\\.)gamejolt\\.com$") to "gamejolt",
    Regex("(^|\\.)newgrounds\\.com$") to "newgrounds",
    Regex("(^|\\.)play\\.google\\.com$") to "googleplay",
    Regex("(^|\\.)discord\\.(gg|com)$") to "discord",
    Regex("(^|\\.)(twitter|x)\\.com$") to "x",
    Regex("(^|\\.)bsky\\.app$") to "bluesky",
    Regex("(^|\\.)threads\\.(net|com)$") to "threads",
    Regex("(^|\\.)t\\.me$|(^|\\.)telegram\\.(me|org)$") to "telegram",
    Regex("(^|\\.)vk\\.(com|ru)$") to "vk",
    Regex("(^|\\.)youtube\\.com$|(^|\\.)youtu\\.be$") to "youtube",
    Regex("(^|\\.)twitch\\.tv$") to "twitch",
    Regex("(^|\\.)tiktok\\.com$") to "tiktok",
    Regex("(^|\\.)instagram\\.com$") to "instagram",
    Regex("(^|\\.)facebook\\.com$") to "facebook",
    Regex("(^|\\.)reddit\\.com$") to "reddit",
    Regex("(^|\\.)tumblr\\.com$") to "tumblr",
    Regex("(^|\\.)deviantart\\.com$") to "deviantart",
    Regex("(^|\\.)artstation\\.com$") to "artstation",
    Regex("(^|\\.)linktr\\.ee$") to "linktree",
    Regex("(^|\\.)github\\.com$") to "github",
    Regex("^(mastodon\\.social|mstdn\\.[a-z]+|.*\\.social)$") to "mastodon",
)

/** Площадка по адресу ссылки — те же правила, что linkKind() на сайте */
fun brandOf(url: String): Brand? {
    val host = runCatching { java.net.URI(url).host?.removePrefix("www.")?.lowercase() }.getOrNull() ?: return null
    val kind = RULES.firstOrNull { it.first.containsMatchIn(host) }?.second ?: return null
    return BRANDS[kind]
}

fun platformBrand(p: String): Brand? = when (p) {
    "windows" -> BRANDS["windows"]
    "linux" -> BRANDS["linux"]
    "mac" -> BRANDS["apple"]
    "android" -> BRANDS["android"]
    "web" -> BRANDS["html5"]
    else -> null
}
