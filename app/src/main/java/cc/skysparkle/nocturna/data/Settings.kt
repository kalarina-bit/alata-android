package cc.skysparkle.nocturna.data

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
    /** рекомендации по истории: выключены, пока человек сам не включит (приложение ничего не сообщает о просмотрах без согласия) */
    val personalized: Boolean = false,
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
            personalized = it[kPersonal] ?: false,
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
