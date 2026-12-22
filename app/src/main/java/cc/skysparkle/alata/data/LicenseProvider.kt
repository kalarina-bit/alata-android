package cc.skysparkle.alata.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import cc.skysparkle.alata.AlataApp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Билеты для игр с библиотекой Alata (sdk/ в этом репозитории).
 * Игра спрашивает content://cc.skysparkle.alata.license/ticket — отвечаем только ей самой (по вызывающему пакету):
 * status = ok | not_in_store | not_from_store | offline. Билет подписан сервером и хранится 14 дней.
 */
class LicenseProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
        val out = MatrixCursor(arrayOf("status", "payload", "sig", "exp", "store_version"))
        val pkg = callingPackage
        val status = if (pkg == null) "offline" else runCatching { status(pkg) }.getOrDefault("offline")
        val t = pkg?.let { cached(it) }
        out.addRow(arrayOf<Any>(status, t?.payload ?: "", t?.sig ?: "", t?.exp ?: 0L, cc.skysparkle.alata.BuildConfig.VERSION_NAME))
        return out
    }

    private data class Ticket(val payload: String, val sig: String, val exp: Long)
    private val prefs get() = context!!.getSharedPreferences("licenses", 0)
    private val json = Json { ignoreUnknownKeys = true }

    private fun cached(pkg: String): Ticket? {
        val p = prefs.getString("t:$pkg", null) ?: return null
        val (a, b, c) = p.split("|").takeIf { it.size == 3 } ?: return null
        return Ticket(a, b, c.toLongOrNull() ?: 0)
    }

    private fun status(pkg: String): String {
        val ctx = context ?: return "offline"
        // игру должен был поставить магазин
        val installer = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 30) ctx.packageManager.getInstallSourceInfo(pkg).installingPackageName
            else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(pkg)
        }.getOrNull()
        if (installer != ctx.packageName && installer != "cc.skysparkle.nocturna") return "not_from_store"
        val now = System.currentTimeMillis() / 1000
        cached(pkg)?.let { if (it.exp > now + 86400 && verify(it, pkg)) return "ok" }
        // свежий билет с сервера (провайдер отвечает в фоновом потоке — сеть здесь можно)
        val app = ctx.applicationContext as AlataApp
        return try {
            val body = json.parseToJsonElement(app.api.licenseTicketRaw(pkg)).jsonObject["data"]!!.jsonObject
            val t = Ticket(body["payload"]!!.jsonPrimitive.content, body["sig"]!!.jsonPrimitive.content, body["exp"]!!.jsonPrimitive.long)
            if (!verify(t, pkg)) return "offline"
            prefs.edit().putString("t:$pkg", "${t.payload}|${t.sig}|${t.exp}").apply()
            "ok"
        } catch (e: ApiException) {
            if (e.code == "not_in_store") "not_in_store" else cached(pkg)?.takeIf { it.exp > now && verify(it, pkg) }?.let { "ok" } ?: "offline"
        } catch (_: Exception) {
            cached(pkg)?.takeIf { it.exp > now && verify(it, pkg) }?.let { "ok" } ?: "offline"
        }
    }

    /** Подпись сервера (ECDSA P-256) и что билет выписан именно на эту игру */
    private fun verify(t: Ticket, pkg: String): Boolean = runCatching {
        val dec = Base64.getUrlDecoder()
        val payload = dec.decode(t.payload)
        val obj = json.parseToJsonElement(String(payload)).jsonObject
        if (obj["pkg"]?.jsonPrimitive?.content != pkg) return false
        val key = publicKey() ?: return false
        Signature.getInstance("SHA256withECDSA").run { initVerify(key); update(payload); verify(dec.decode(t.sig)) }
    }.getOrDefault(false)

    private fun publicKey(): java.security.PublicKey? {
        val server = (context!!.applicationContext as AlataApp).api.server
        var b64 = prefs.getString("key:$server", null)
        if (b64 == null) {
            b64 = runCatching {
                json.parseToJsonElement((context!!.applicationContext as AlataApp).api.licenseKeyRaw()).jsonObject["data"]!!.jsonObject["public_key"]!!.jsonPrimitive.content
            }.getOrNull() ?: return null
            prefs.edit().putString("key:$server", b64).apply()
        }
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(b64)))
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
}
