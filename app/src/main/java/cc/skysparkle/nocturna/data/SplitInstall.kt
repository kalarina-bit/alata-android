package cc.skysparkle.nocturna.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * Установка наборов split-APK (APKS от bundletool и XAPK от APKPure) через PackageInstaller.
 * Из набора берутся только части, нужные этому телефону: свой вариант по версии Android,
 * одна архитектура процессора, одна плотность экрана и языки системы — как это делает Google Play.
 */
object SplitInstall {
    fun isBundle(name: String) = name.endsWith(".apks", true) || name.endsWith(".xapk", true)

    private val ABIS = setOf("armeabi", "armeabi_v7a", "arm64_v8a", "x86", "x86_64", "mips", "mips64")
    private val DENSITIES = linkedMapOf("ldpi" to 120, "mdpi" to 160, "tvdpi" to 213, "hdpi" to 240, "xhdpi" to 320, "xxhdpi" to 480, "xxxhdpi" to 640)

    /** Какая это часть: по имени файла (base-arm64_v8a.apk, config.xxhdpi.apk, split_x.config.ru.apk) */
    private sealed interface Kind {
        data object Master : Kind
        data class Abi(val abi: String) : Kind
        data class Density(val dpi: Int) : Kind
        data class Lang(val lang: String) : Kind
    }

    private fun kindOf(path: String): Pair<String, Kind> {
        val file = path.substringAfterLast('/').removeSuffix(".apk").removeSuffix(".APK")
        // APKS: <module>-<config>[_N]; XAPK: config.<config> или <module>.config.<config>
        val (module, cfg) = when {
            file.contains("config.") -> file.substringBefore("config.").trimEnd('.').ifBlank { "base" } to file.substringAfter("config.")
            file.contains('-') -> file.substringBefore('-') to file.substringAfter('-').replace(Regex("_\\d+$"), "")
            else -> "base" to "master" // XAPK: <package>.apk, split_<feature>.apk
        }
        val c = cfg.lowercase()
        val kind = when {
            c == "master" -> Kind.Master
            c.startsWith("b+") -> Kind.Lang(c.split('+').getOrElse(1) { "" })
            c in ABIS -> Kind.Abi(c)
            c in DENSITIES -> Kind.Density(DENSITIES.getValue(c))
            Regex("^[a-z]{2,3}([_-][a-z0-9]+)?$").matches(c) -> Kind.Lang(c.substringBefore('_').substringBefore('-'))
            else -> Kind.Master
        }
        return module to kind
    }

    /** Части для этого устройства. Если в APKS есть toc.pb — сначала выбираем вариант по версии Android */
    fun select(zip: ZipFile, ctx: Context): List<ZipEntry> {
        val all = zip.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".apk", true) && !it.name.startsWith("standalones/") }.toList()
        // универсальный APK внутри APKS — ставим только его
        all.firstOrNull { it.name.substringAfterLast('/') == "universal.apk" }?.let { return listOf(it) }
        val variant = zip.getEntry("toc.pb")?.let { e -> zip.getInputStream(e).use { Toc.pickVariant(it.readBytes(), Build.VERSION.SDK_INT) } }
        val candidates = if (variant != null) all.filter { it.name in variant } else all
        val parsed = candidates.map { it to kindOf(it.name) }
        val abis = Build.SUPPORTED_ABIS.map { it.replace('-', '_') }
        val dpi = ctx.resources.displayMetrics.densityDpi
        val langs = buildSet {
            val l = ctx.resources.configuration.locales
            for (i in 0 until l.size()) add(l[i].language)
            add("en")
        }
        val out = mutableListOf<ZipEntry>()
        for ((_, group) in parsed.groupBy { it.second.first }) {
            // без toc.pb варианты не различить: из «master», «master_2»… оставляем основной
            val masters = group.filter { it.second.second is Kind.Master }.map { it.first }
            out += if (variant == null && masters.size > 1) masters.filterNot { Regex("master_\\d+\\.apk$", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }.ifEmpty { masters.take(1) } else masters
            group.filter { it.second.second is Kind.Abi }.let { a ->
                abis.firstNotNullOfOrNull { want -> a.firstOrNull { (it.second.second as Kind.Abi).abi == want } }?.let { out += it.first }
            }
            group.filter { it.second.second is Kind.Density }.let { d ->
                if (d.isNotEmpty()) {
                    val best = d.filter { (it.second.second as Kind.Density).dpi >= dpi }.minByOrNull { (it.second.second as Kind.Density).dpi }
                        ?: d.maxBy { (it.second.second as Kind.Density).dpi }
                    out += best.first
                }
            }
            out += group.filter { (it.second.second as? Kind.Lang)?.lang in langs }.map { it.first }
        }
        return out.distinctBy { it.name }
    }

    /**
     * Пишет APK (или нужные части набора) в сессию PackageInstaller и отправляет её на установку.
     * silent — автообновление: на Android 12+ просим поставить без подтверждения (получится, если Nocturna
     * уже ставила это приложение); если система всё же спросит — покажем уведомление, а не окно поверх всего.
     */
    suspend fun install(ctx: Context, file: File, silent: Boolean = false, title: String = ""): Int = withContext(Dispatchers.IO) {
        val pi = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(
            if (silent) PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED else PackageInstaller.SessionParams.USER_ACTION_REQUIRED,
        )
        val id = pi.createSession(params)
        try {
            pi.openSession(id).use { s ->
                if (!isBundle(file.name)) {
                    file.inputStream().use { input ->
                        s.openWrite("base.apk", 0, file.length()).use { out -> input.copyTo(out, 256 * 1024); s.fsync(out) }
                    }
                } else ZipFile(file).use { zip ->
                    val parts = select(zip, ctx)
                    check(parts.isNotEmpty()) { "no_apk_parts" }
                    parts.forEachIndexed { i, e ->
                        zip.getInputStream(e).use { input ->
                            s.openWrite("part$i-${e.name.substringAfterLast('/')}", 0, e.size.takeIf { it > 0 } ?: -1).use { out ->
                                input.copyTo(out, 256 * 1024)
                                s.fsync(out)
                            }
                        }
                    }
                }
                val intent = Intent(ctx, InstallResultReceiver::class.java).setAction(InstallResultReceiver.ACTION)
                    .putExtra(InstallResultReceiver.EXTRA_SILENT, silent).putExtra(InstallResultReceiver.EXTRA_TITLE, title)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                s.commit(PendingIntent.getBroadcast(ctx, id, intent, flags).intentSender)
            }
            id
        } catch (e: Throwable) {
            runCatching { pi.abandonSession(id) }
            throw e
        }
    }

    /**
     * Минимальный разбор toc.pb (BuildApksResult из bundletool):
     * variant(1) → targeting(1) → sdk_version_targeting(1) → value(1) → min(1) → Int32Value(1);
     * variant(1) → apk_set(2) → apk_description(2) → path(2).
     */
    internal object Toc {
        private class Reader(val b: ByteArray, var p: Int = 0, val end: Int = b.size) {
            fun varint(): Long { var r = 0L; var s = 0; while (true) { val x = b[p++].toInt() and 0xff; r = r or ((x and 0x7f).toLong() shl s); if (x < 0x80) return r; s += 7 } }
            /** (номер поля, тип, значение или кусок байтов) */
            fun fields(): List<Triple<Int, Int, Any>> {
                val out = mutableListOf<Triple<Int, Int, Any>>()
                while (p < end) {
                    val key = varint(); val f = (key shr 3).toInt(); val t = (key and 7).toInt()
                    when (t) {
                        0 -> out += Triple(f, t, varint())
                        1 -> { p += 8 }
                        2 -> { val n = varint().toInt(); out += Triple(f, t, b.copyOfRange(p, p + n)); p += n }
                        5 -> { p += 4 }
                        else -> return out
                    }
                }
                return out
            }
        }
        private fun msg(b: ByteArray) = Reader(b).fields()
        private fun sub(fs: List<Triple<Int, Int, Any>>, field: Int) = fs.filter { it.first == field && it.second == 2 }.map { it.third as ByteArray }

        data class Variant(val minSdk: Int, val paths: Set<String>)

        fun variants(toc: ByteArray): List<Variant> = sub(msg(toc), 1).map { v ->
            val vf = msg(v)
            val minSdk = sub(vf, 1).flatMap { sub(msg(it), 1) }.flatMap { sub(msg(it), 1) }
                .flatMap { sub(msg(it), 1) }.flatMap { msg(it).filter { f -> f.first == 1 && f.second == 0 } }
                .maxOfOrNull { (it.third as Long).toInt() } ?: 1
            val paths = sub(vf, 2).flatMap { set -> sub(msg(set), 2) }.flatMap { d -> sub(msg(d), 2).map { String(it) } }.toSet()
            Variant(minSdk, paths)
        }

        /** Пути частей варианта с самым большим minSdk, который подходит этому устройству */
        fun pickVariant(toc: ByteArray, sdk: Int): Set<String>? =
            runCatching { variants(toc).filter { it.paths.isNotEmpty() && it.minSdk <= sdk }.maxByOrNull { it.minSdk }?.paths }.getOrNull()
    }
}

/** Ответ системы об установке: просьба подтвердить — показываем окно, ошибка — сообщаем */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val silent = intent.getBooleanExtra(EXTRA_SILENT, false)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm ?: return
                // в фоне окно открыть нельзя — просим нажать на уведомление
                if (silent) Updates.notifyConfirm(ctx, title, confirm)
                else runCatching { ctx.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> if (silent) Updates.notifyUpdated(ctx, title)
            PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> {
                val m = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                if (!silent) Toast.makeText(ctx, ctx.getString(cc.skysparkle.nocturna.R.string.install_failed, m), Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        const val ACTION = "cc.skysparkle.nocturna.INSTALL_RESULT"
        const val EXTRA_SILENT = "silent"
        const val EXTRA_TITLE = "title"
    }
}
