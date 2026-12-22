package cc.skysparkle.alata.data

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

/**
 * Тихая установка и служебные команды через Shizuku или root (как в Orion/Aurora):
 * `pm install-create / install-write / install-commit`, APK передаётся через stdin —
 * оболочке не нужен доступ к папкам приложения. Если не вышло — вызывающий код ставит обычным способом.
 */
object Privileged {
    const val MODE_SYSTEM = "system"
    const val MODE_SHIZUKU = "shizuku"
    const val MODE_ROOT = "root"

    /* ---------- доступность ---------- */
    fun shizukuRunning(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
    fun shizukuGranted(): Boolean = shizukuRunning() && runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
    fun requestShizuku(code: Int = 7) { if (shizukuRunning() && !shizukuGranted()) runCatching { Shizuku.requestPermission(code) } }

    fun rootAvailable(): Boolean = runCatching {
        val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor() == 0 && out.contains("uid=0")
    }.getOrDefault(false)

    fun ready(mode: String) = when (mode) { MODE_SHIZUKU -> shizukuGranted(); MODE_ROOT -> rootAvailable(); else -> false }

    /* ---------- запуск команды ---------- */
    private fun start(mode: String, cmd: String): Process = when (mode) {
        MODE_ROOT -> ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        // в Shizuku 13 newProcess скрыт, но доступен — так делают Aurora и другие магазины
        else -> Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            .apply { isAccessible = true }.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
    }

    private fun run(mode: String, cmd: String, stdin: InputStream? = null): String {
        val p = start(mode, cmd)
        if (stdin != null) p.outputStream.use { out -> stdin.copyTo(out, 256 * 1024) } else p.outputStream.close()
        val out = p.inputStream.bufferedReader().readText() + runCatching { p.errorStream.bufferedReader().readText() }.getOrDefault("")
        p.waitFor()
        return out.trim()
    }

    /** Установить APK или набор APKS/XAPK. currentUser — только для текущего профиля (не рабочего) */
    suspend fun install(ctx: Context, mode: String, file: File, currentUser: Boolean = true) = withContext(Dispatchers.IO) {
        val user = if (currentUser) "--user current " else ""
        val parts: List<Triple<String, Long, () -> InputStream>>
        var zip: ZipFile? = null
        if (!SplitInstall.isBundle(file.name)) parts = listOf(Triple("base.apk", file.length()) { file.inputStream() })
        else {
            val z = ZipFile(file).also { zip = it }
            parts = SplitInstall.select(z, ctx).mapIndexed { i, e -> Triple("part$i.apk", e.size) { z.getInputStream(e) } }
            check(parts.isNotEmpty()) { "no_apk_parts" }
        }
        try {
            val total = parts.sumOf { it.second }
            val created = run(mode, "pm install-create -r -i ${ctx.packageName} $user-S $total")
            val id = Regex("\\[(\\d+)]").find(created)?.groupValues?.get(1) ?: error("install-create: $created")
            try {
                for ((name, size, open) in parts) {
                    val w = open().use { run(mode, "pm install-write -S $size $id $name -", it) }
                    if (!w.contains("Success")) error("install-write: $w")
                }
                val c = run(mode, "pm install-commit $id")
                if (!c.contains("Success")) error(c.ifBlank { "install-commit failed" })
            } catch (e: Throwable) {
                runCatching { run(mode, "pm install-abandon $id") }
                throw e
            }
        } finally { zip?.close() }
    }

    /* ---------- уборка общей памяти (видна только оболочке Shizuku/root) ---------- */
    enum class Junk(val find: String) {
        /** старые установщики в «Загрузках» */
        INSTALLERS("/sdcard/Download -maxdepth 3 -type f \\( -iname '*.apk' -o -iname '*.apks' -o -iname '*.xapk' \\)"),
        /** миниатюры галереи — система создаст заново */
        THUMBNAILS("/sdcard/DCIM/.thumbnails /sdcard/Pictures/.thumbnails -type f"),
    }

    /** сколько файлов и байт в категории */
    suspend fun scan(mode: String, j: Junk): Pair<Int, Long> = withContext(Dispatchers.IO) {
        runCatching {
            val out = run(mode, "find ${j.find} -exec stat -c %s {} \\; 2>/dev/null")
            val sizes = out.lines().mapNotNull { it.trim().toLongOrNull() }
            sizes.size to sizes.sum()
        }.getOrDefault(0 to 0L)
    }

    suspend fun clean(mode: String, j: Junk) = withContext(Dispatchers.IO) { runCatching { run(mode, "find ${j.find} -delete 2>/dev/null") } }

    /** Очистить кэш всех приложений (нужен Shizuku или root) */
    suspend fun trimAllCaches(mode: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { run(mode, "pm trim-caches 999G").let { true } }.getOrDefault(false)
    }
}
