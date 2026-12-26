package cc.skysparkle.alata.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

val Context.prefs by preferencesDataStore("settings")

data class UserSettings(
    val server: String = Api.DEFAULT_SERVER,
    val apiKey: String = "",
    /** показывать игры 18+ — только после подтверждения возраста */
    val mature: Boolean = false,
    /** ключ входа в приложение (выдаёт сайт после «Разрешить») */
    val token: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    /** случайный id установки для рекомендаций гостю (не связан с аккаунтом и устройством) */
    val clientId: String = "",
    /** личные рекомендации по истории (можно выключить в настройках) */
    val personalized: Boolean = true,
    /** автообновление скачанных приложений: any — любая сеть, wifi — только Wi-Fi, off — не обновлять */
    val autoUpdate: String = "wifi",
    /** скачивание по кнопке: any — любая сеть, wifi — только Wi-Fi */
    val downloadNetwork: String = "any",
    /** уведомлять о доступных обновлениях */
    val updateNotify: Boolean = true,
    /** удалять скачанные APK после установки (уборка при запуске) */
    val autoCleanup: Boolean = true,
    /** чем ставить APK: system — системный установщик, shizuku или root — тихо */
    val installMode: String = "system",
    /** тихая установка только для текущего профиля (не рабочего/второго) */
    val currentUserOnly: Boolean = true,
    /** как часто проверять обновления в фоне, часов */
    val checkHours: Int = 6,
    /** оформление: system — как в телефоне, light, dark */
    val theme: String = "system",
    /** недавние поисковые запросы, новые сверху */
    val searches: List<String> = emptyList(),
) {
    val signedIn get() = token.isNotBlank()
}

class SettingsRepo(private val ctx: Context, scope: CoroutineScope) {
    private val kServer = stringPreferencesKey("server")
    private val kKey = stringPreferencesKey("api_key")
    private val kMature = booleanPreferencesKey("mature")
    private val kToken = stringPreferencesKey("token")
    private val kUser = stringPreferencesKey("username")
    private val kName = stringPreferencesKey("display_name")
    private val kAvatar = stringPreferencesKey("avatar_url")
    private val kClient = stringPreferencesKey("client_id")
    private val kPersonal = booleanPreferencesKey("personalized")
    private val kAuto = stringPreferencesKey("auto_update")
    private val kDlNet = stringPreferencesKey("download_network")
    private val kNotify = booleanPreferencesKey("update_notify")
    private val kSearches = stringPreferencesKey("searches")
    private val kCleanup = booleanPreferencesKey("auto_cleanup")
    private val kInstall = stringPreferencesKey("install_mode")
    private val kCurUser = booleanPreferencesKey("current_user_only")
    private val kCheckH = androidx.datastore.preferences.core.intPreferencesKey("check_hours")
    private val kTheme = stringPreferencesKey("theme")
    private val kPending = stringPreferencesKey("auto_install_ids")
    private val kAskedNotif = booleanPreferencesKey("asked_notifications")

    val state: StateFlow<UserSettings> = ctx.prefs.data.map {
        UserSettings(
            server = it[kServer]?.takeIf(String::isNotBlank) ?: Api.DEFAULT_SERVER,
            apiKey = it[kKey] ?: "",
            mature = it[kMature] ?: false,
            token = it[kToken] ?: "",
            username = it[kUser] ?: "",
            displayName = it[kName] ?: "",
            avatarUrl = it[kAvatar] ?: "",
            clientId = it[kClient] ?: "",
            personalized = it[kPersonal] ?: true,
            autoUpdate = it[kAuto]?.takeIf { v -> v in setOf("any", "wifi", "off") } ?: "wifi",
            downloadNetwork = it[kDlNet]?.takeIf { v -> v in setOf("any", "wifi") } ?: "any",
            updateNotify = it[kNotify] ?: true,
            autoCleanup = it[kCleanup] ?: true,
            installMode = it[kInstall]?.takeIf { v -> v in setOf("system", "shizuku", "root") } ?: "system",
            currentUserOnly = it[kCurUser] ?: true,
            checkHours = it[kCheckH]?.takeIf { h -> h in setOf(3, 6, 12, 24) } ?: 6,
            theme = it[kTheme]?.takeIf { v -> v in setOf("system", "light", "dark") } ?: "system",
            searches = it[kSearches]?.split('\n')?.filter(String::isNotBlank) ?: emptyList(),
        )
    }.stateIn(scope, SharingStarted.Eagerly, UserSettings())

    suspend fun setServer(v: String) = ctx.prefs.edit { it[kServer] = normalizeServer(v) }
    suspend fun setApiKey(v: String) = ctx.prefs.edit { it[kKey] = v.trim() }
    suspend fun setMature(v: Boolean) = ctx.prefs.edit { it[kMature] = v }
    suspend fun signIn(token: String, me: Me) = ctx.prefs.edit {
        it[kToken] = token; it[kUser] = me.username; it[kName] = me.displayName; it[kAvatar] = me.avatarUrl ?: ""
    }
    suspend fun signIn(token: String, u: AuthUser) = ctx.prefs.edit {
        it[kToken] = token; it[kUser] = u.username; it[kName] = u.displayName; it[kAvatar] = u.avatarUrl ?: ""
    }
    suspend fun setPersonalized(v: Boolean) = ctx.prefs.edit { it[kPersonal] = v }
    suspend fun setAutoUpdate(v: String) = ctx.prefs.edit { it[kAuto] = v }
    suspend fun setDownloadNetwork(v: String) = ctx.prefs.edit { it[kDlNet] = v }
    suspend fun setUpdateNotify(v: Boolean) = ctx.prefs.edit { it[kNotify] = v }
    suspend fun setAutoCleanup(v: Boolean) = ctx.prefs.edit { it[kCleanup] = v }
    suspend fun setInstallMode(v: String) = ctx.prefs.edit { it[kInstall] = v }
    suspend fun setCurrentUserOnly(v: Boolean) = ctx.prefs.edit { it[kCurUser] = v }
    suspend fun setTheme(v: String) = ctx.prefs.edit { it[kTheme] = v }
    suspend fun setCheckHours(v: Int) = ctx.prefs.edit { it[kCheckH] = v }

    /** История поиска: последние 10 запросов, без повторов */
    suspend fun addSearch(q: String) {
        val t = q.trim().take(80)
        if (t.isEmpty()) return
        ctx.prefs.edit { p ->
            val cur = p[kSearches]?.split('\n')?.filter(String::isNotBlank) ?: emptyList()
            p[kSearches] = (listOf(t) + cur.filterNot { it.equals(t, true) }).take(10).joinToString("\n")
        }
    }
    suspend fun removeSearch(q: String) = ctx.prefs.edit { p ->
        p[kSearches] = (p[kSearches]?.split('\n') ?: emptyList()).filterNot { it == q }.joinToString("\n")
    }
    suspend fun clearSearches() = ctx.prefs.edit { it.remove(kSearches) }

    /** Загрузки, которые после скачивания нужно поставить сами (автообновление и «Обновить всё») */
    suspend fun addPending(id: Long) = ctx.prefs.edit { p -> p[kPending] = ((p[kPending]?.split(',') ?: emptyList()) + id.toString()).filter(String::isNotBlank).takeLast(50).joinToString(",") }
    suspend fun takePending(id: Long): Boolean {
        var had = false
        ctx.prefs.edit { p ->
            val list = p[kPending]?.split(',')?.filter(String::isNotBlank) ?: emptyList()
            had = id.toString() in list
            p[kPending] = list.filterNot { it == id.toString() }.joinToString(",")
        }
        return had
    }
    /** Спросить разрешение на уведомления только один раз */
    suspend fun firstNotificationAsk(): Boolean {
        var first = false
        ctx.prefs.edit { p -> first = p[kAskedNotif] != true; p[kAskedNotif] = true }
        return first
    }
    /** id установки создаётся один раз; «Выключить рекомендации» гостя создаёт новый */
    suspend fun ensureClientId(reset: Boolean = false): String {
        var id = ""
        ctx.prefs.edit {
            id = it[kClient]?.takeIf { v -> v.isNotBlank() && !reset } ?: java.util.UUID.randomUUID().toString().replace("-", "")
            it[kClient] = id
        }
        return id
    }
    suspend fun signOut() = ctx.prefs.edit { it.remove(kToken); it.remove(kUser); it.remove(kName); it.remove(kAvatar) }

    companion object {
        fun normalizeServer(v: String): String {
            val t = v.trim().trimEnd('/')
            if (t.isEmpty()) return Api.DEFAULT_SERVER
            return if (t.startsWith("http://") || t.startsWith("https://")) t else "https://$t"
        }
    }
}
