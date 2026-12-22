package cc.skysparkle.alata.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.getSystemService
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import cc.skysparkle.alata.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/** Скачанная сборка игры */
@Serializable
data class LibraryItem(
    val slug: String,
    val title: String,
    val coverUrl: String = "",
    val version: String? = null,
    val fileId: Int,
    val fileLabel: String = "",
    val filename: String,
    val platform: String = "",
    val downloadId: Long = -1,
    val size: Long? = null,
    val addedAt: Long = System.currentTimeMillis(),
    /** Пакет из данных сервера — для APKS/XAPK его не прочитать из файла напрямую */
    val packageName: String? = null,
    val iconUrl: String? = null,
    /** game или app */
    val kind: String = "game",
    /** SHA-256 от сервера или репозитория: файл с другим хешем не ставим */
    val sha256: String? = null,
) {
    val isBundle get() = SplitInstall.isBundle(filename)
}

data class DownloadProgress(val status: Int, val done: Long, val total: Long) {
    val running get() = status == DownloadManager.STATUS_RUNNING || status == DownloadManager.STATUS_PENDING || status == DownloadManager.STATUS_PAUSED
    val ok get() = status == DownloadManager.STATUS_SUCCESSFUL
    val failed get() = status == DownloadManager.STATUS_FAILED
    val fraction get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null
}

/**
 * Библиотека: что скачано и откуда. Файлы лежат в папке приложения (Android/data/.../Download),
 * разрешение на память не нужно. Скачивает системный DownloadManager — с уведомлением и докачкой.
 */
class Library(private val ctx: Context, scope: CoroutineScope, private val settings: SettingsRepo) {
    private val key = stringPreferencesKey("library")
    private val json = Json { ignoreUnknownKeys = true }
    private val dm get() = ctx.getSystemService<DownloadManager>()!!

    val items: StateFlow<List<LibraryItem>> = ctx.prefs.data.map { p ->
        p[key]?.let { runCatching { json.decodeFromString(ListSerializer(LibraryItem.serializer()), it) }.getOrNull() } ?: emptyList()
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /**
     * Список прямо из хранилища. Для фоновой работы: сразу после запуска процесса items ещё пуст,
     * и уборка по пустому списку стёрла бы библиотеку.
     */
    suspend fun all(): List<LibraryItem> =
        ctx.prefs.data.first()[key]?.let { runCatching { json.decodeFromString(ListSerializer(LibraryItem.serializer()), it) }.getOrNull() } ?: emptyList()

    /** Изменить список атомарно: читаем и пишем внутри одной транзакции хранилища */
    private suspend fun modify(f: (List<LibraryItem>) -> List<LibraryItem>) = ctx.prefs.edit { p ->
        val cur = p[key]?.let { runCatching { json.decodeFromString(ListSerializer(LibraryItem.serializer()), it) }.getOrNull() } ?: emptyList()
        p[key] = json.encodeToString(ListSerializer(LibraryItem.serializer()), f(cur))
    }

    fun fileOf(item: LibraryItem): File = File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), localName(item.slug.replace(':', '_'), item.fileId, item.filename))

    private fun localName(slug: String, fileId: Int, filename: String) =
        "$slug-$fileId-" + filename.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(80)

    /** wifiOnly — ждать Wi-Fi (по умолчанию — как в настройке «Скачивание приложений») */
    suspend fun download(game: GameDetail, file: GameFile, wifiOnly: Boolean? = null, auth: Boolean = false): LibraryItem {
        val s = settings.state.value
        val name = file.filename ?: "${game.slug}-${file.id}.bin"
        // бета и «в разработке» отдаются только тестерам — скачиваем с ключом входа
        val beta = (auth || file.channel != "stable") && s.token.isNotBlank() && file.downloadUrl.isNotBlank()
        val req = DownloadManager.Request(Uri.parse(if (beta) file.downloadUrl else file.publicDownloadUrl))
            .setTitle(game.title)
            .setDescription(file.label)
            .addRequestHeader("User-Agent", "AlataAndroid/${BuildConfig.VERSION_NAME}")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, localName(game.slug, file.id, name))
            .setAllowedOverMetered(!(wifiOnly ?: (s.downloadNetwork == "wifi")))
        // игры 18+ сайт отдаёт только после подтверждения возраста (cookie как в браузере)
        if (s.mature) req.addRequestHeader("Cookie", "nx_age=1")
        if (beta) req.addRequestHeader("Authorization", "Bearer ${s.token}")
        if (file.isApk) req.setMimeType(if (SplitInstall.isBundle(name)) "application/octet-stream" else APK_MIME)
        val old = all().filter { it.slug == game.slug && it.fileId == file.id }
        old.forEach { runCatching { dm.remove(it.downloadId) }; fileOf(it).delete() }
        val id = dm.enqueue(req)
        val item = LibraryItem(game.slug, game.title, game.coverUrl, game.version, file.id, file.label, name, file.platform, id, file.size,
            packageName = file.apk?.packageName, iconUrl = game.iconUrl, kind = game.kind, sha256 = file.sha256)
        modify { l -> l.filterNot { it.slug == game.slug && it.fileId == file.id } + item }
        return item
    }

    /** Скачать APK из репозитория F-Droid-формата (ссылка ведёт прямо на сервер репозитория) */
    suspend fun downloadRepo(a: RepoApp): LibraryItem {
        val s = settings.state.value
        val fileId = (a.versionCode % Int.MAX_VALUE).toInt()
        val name = "${a.packageName}_${a.versionCode}.apk"
        val req = DownloadManager.Request(Uri.parse(a.apkUrl))
            .setTitle(a.name).setDescription(a.repoName)
            .addRequestHeader("User-Agent", "AlataAndroid/${BuildConfig.VERSION_NAME}")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, localName(a.slug.replace(':', '_'), fileId, name))
            .setAllowedOverMetered(s.downloadNetwork != "wifi")
            .setMimeType(APK_MIME)
        val old = all().filter { it.slug == a.slug }
        old.forEach { runCatching { dm.remove(it.downloadId) }; fileOf(it).delete() }
        val id = dm.enqueue(req)
        val item = LibraryItem(a.slug, a.name, a.iconUrl, a.versionName, fileId, a.repoName, name, "android", id, a.size, packageName = a.packageName, iconUrl = a.iconUrl, kind = "app", sha256 = a.apkSha256.ifBlank { null })
        modify { l -> l.filterNot { it.slug == a.slug } + item }
        return item
    }

    fun progress(item: LibraryItem): Flow<DownloadProgress> = flow {
        while (true) {
            val p = query(item.downloadId) ?: run {
                val f = fileOf(item)
                if (f.exists()) DownloadProgress(DownloadManager.STATUS_SUCCESSFUL, f.length(), f.length()) else DownloadProgress(DownloadManager.STATUS_FAILED, 0, 0)
            }
            emit(p)
            if (!p.running) break
            delay(500)
        }
    }

    /** Загрузка действительно завершилась успешно (а не просто пришло сообщение о ней) */
    fun downloadOk(id: Long): Boolean = runCatching { query(id)?.ok == true }.getOrDefault(false)

    private fun query(id: Long): DownloadProgress? {
        if (id < 0) return null
        dm.query(DownloadManager.Query().setFilterById(id)).use { c ->
            if (!c.moveToFirst()) return null
            val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            return DownloadProgress(st, done, total)
        }
    }

    suspend fun cancel(item: LibraryItem) {
        runCatching { dm.remove(item.downloadId) }
        remove(item)
    }

    suspend fun remove(item: LibraryItem) {
        fileOf(item).delete()
        modify { l -> l.filterNot { it.slug == item.slug && it.fileId == item.fileId } }
    }

    /* ---------- уборка скачанных файлов ---------- */

    private fun downloadsDir() = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)

    /** Сколько места занимают скачанные APK */
    fun cacheBytes(): Long = downloadsDir()?.listFiles()?.sumOf { it.length() } ?: 0L

    /**
     * Удалить APK уже установленных приложений и «осиротевшие» файлы. Пакет запоминаем заранее —
     * без файла его иначе не узнать, а по нему работают «Открыть», «Удалить» и обновления.
     */
    suspend fun cleanup(): Long = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var freed = 0L
        val keep = mutableSetOf<String>()
        val pkgs = mutableMapOf<String, String>()
        for (item in all()) {
            val f = fileOf(item)
            // удаляем, только если приложение поставлено (или обновлено) уже после загрузки этого файла:
            // так не пропадёт скачанное, но ещё не установленное обновление
            val installedAt = apkPackage(item)?.let { pkg -> runCatching { ctx.packageManager.getPackageInfo(pkg, 0).lastUpdateTime }.getOrNull() }
            if (installedAt != null && installedAt >= item.addedAt - 60_000 && f.exists()) {
                apkPackage(item)?.let { pkgs[f.name] = it }
                freed += f.length(); f.delete()
            } else keep += f.name
        }
        if (pkgs.isNotEmpty()) modify { l -> l.map { i -> pkgs[fileOf(i).name]?.let { if (i.packageName == null) i.copy(packageName = it) else i } ?: i } }
        // «осиротевшие» файлы; свежие не трогаем — это может быть только что начатая загрузка
        val fresh = System.currentTimeMillis() - 15 * 60_000L
        downloadsDir()?.listFiles()?.forEach { f -> if (f.name !in keep && f.lastModified() < fresh && f.name !in pkgs) { freed += f.length(); f.delete() } }
        freed
    }

    /* ---------- установка APK ---------- */

    fun canInstall(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ctx.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent() = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))

    fun installIntent(item: LibraryItem): Intent {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", fileOf(item))
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * Установка через PackageInstaller (и APK, и APKS/XAPK): так Alata становится «установщиком» приложения
     * и потом может обновлять его без лишних вопросов (Android 12+). silent — для автообновления.
     */
    suspend fun installBundle(item: LibraryItem, silent: Boolean = false): Int {
        // файл должен совпасть с тем, что опубликовано: иначе удаляем и не ставим
        if (!verify(item)) {
            fileOf(item).delete()
            throw SecurityException(ctx.getString(cc.skysparkle.alata.R.string.hash_mismatch))
        }
        // Shizuku или root: ставим тихо, без окон; не получилось — обычной установкой
        val s = settings.state.value
        if (s.installMode != Privileged.MODE_SYSTEM && Privileged.ready(s.installMode)) {
            val ok = runCatching { Privileged.install(ctx, s.installMode, fileOf(item), s.currentUserOnly) }.isSuccess
            if (ok) return -1
        }
        return SplitInstall.install(ctx, fileOf(item), silent, item.title)
    }

    /** Сверка SHA-256 скачанного файла (если хеш известен) */
    suspend fun verify(item: LibraryItem): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val want = item.sha256?.lowercase()?.takeIf { it.length == 64 } ?: return@withContext true
        val f = fileOf(item)
        if (!f.exists()) return@withContext true
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered(1 shl 16).use { inp ->
            val buf = ByteArray(1 shl 16)
            while (true) { val n = inp.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        md.digest().joinToString("") { "%02x".format(it) } == want
    }

    /** Пакет внутри скачанного APK и установлен ли он */
    fun apkPackage(item: LibraryItem): String? =
        item.packageName ?: if (item.isBundle) null else runCatching { ctx.packageManager.getPackageArchiveInfo(fileOf(item).path, 0)?.packageName }.getOrNull()

    fun launchIntent(item: LibraryItem): Intent? {
        val pkg = apkPackage(item) ?: return null
        return runCatching {
            ctx.packageManager.getPackageInfo(pkg, 0)
            ctx.packageManager.getLaunchIntentForPackage(pkg)
        }.getOrNull()
    }

    /** Окно удаления приложения системой */
    fun uninstallIntent(item: LibraryItem): Intent? = apkPackage(item)?.let { Intent(Intent.ACTION_DELETE, Uri.parse("package:$it")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

    /** versionCode установленного приложения (null — не установлено или не Android) */
    fun installedVersionCode(item: LibraryItem): Long? {
        val pkg = apkPackage(item) ?: return null
        return try {
            val pi = ctx.packageManager.getPackageInfo(pkg, 0)
            if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        } catch (_: PackageManager.NameNotFoundException) { null }
    }

    private val seenKey = stringPreferencesKey("installed_seen")

    /**
     * Сверка установленного: игры из библиотеки, которые были установлены, а теперь нет, — удалены.
     * Возвращает их адреса (для сигнала рекомендациям). Программы из репозиториев не считаются.
     */
    suspend fun removedSinceLastCheck(): List<String> {
        // список берём из хранилища, а не из items: сразу после запуска он ещё может быть пуст
        val list = all().ifEmpty { return emptyList() }
        val now = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            list.filter { !it.slug.startsWith("repo:") && isInstalled(it) }.map { it.slug }.toSet()
        }
        var gone = emptyList<String>()
        ctx.prefs.edit { p ->
            val before = p[seenKey]?.split('\n')?.filter { it.isNotBlank() }?.toSet()
            val known = list.map { it.slug }.toSet()
            if (before != null) gone = (before - now).filter { it in known }
            p[seenKey] = now.joinToString("\n")
        }
        return gone
    }

    fun isInstalled(item: LibraryItem): Boolean {
        val pkg = apkPackage(item) ?: return false
        return try { ctx.packageManager.getPackageInfo(pkg, 0); true } catch (_: PackageManager.NameNotFoundException) { false }
    }

    companion object { const val APK_MIME = "application/vnd.android.package-archive" }
}
