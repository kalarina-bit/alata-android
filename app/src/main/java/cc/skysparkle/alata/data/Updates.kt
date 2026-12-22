package cc.skysparkle.alata.data

import android.Manifest
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import cc.skysparkle.alata.MainActivity
import cc.skysparkle.alata.AlataApp
import cc.skysparkle.alata.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Автообновление, как в Play: раз в несколько часов (только по Wi-Fi или по любой сети — как выбрано)
 * проверяем установленные из Alata приложения, скачиваем новые версии и ставим их.
 * Если автообновление выключено — просто уведомляем, что есть обновления.
 */
object Updates {
    private const val JOB_ID = 4201
    const val CHANNEL = "updates"
    private const val N_AVAILABLE = 1
    private const val N_SELF = 3

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        ctx.getSystemService<NotificationManager>()?.createNotificationChannel(
            NotificationChannel(CHANNEL, ctx.getString(R.string.notif_channel_updates), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** Поставить или снять фоновую проверку по текущим настройкам */
    fun schedule(ctx: Context, s: UserSettings) {
        val js = ctx.getSystemService<JobScheduler>() ?: return
        if (s.autoUpdate == "off" && !s.updateNotify) { js.cancel(JOB_ID); return }
        val net = if (s.autoUpdate == "wifi") JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY
        val period = s.checkHours.coerceIn(1, 24) * 3600_000L
        val existing = js.getPendingJob(JOB_ID)
        if (existing != null && existing.networkType == net && existing.intervalMillis == period) return
        js.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(ctx, UpdateJob::class.java))
                .setRequiredNetworkType(net)
                .setPeriodic(period)
                .setPersisted(true)
                .build(),
        )
    }

    /**
     * Нужно ли обновлять: сравниваем versionCode установленного приложения с релизной сборкой на сервере,
     * а если кода нет — номер версии и сам файл. Бету у тестеров релизом не «откатываем».
     */
    fun isOutdated(app: AlataApp, item: LibraryItem, remote: cc.skysparkle.alata.data.Game): Boolean {
        val code = remote.apkVersionCode
        val have = app.library.installedVersionCode(item)
        if (code != null && have != null) return code > have
        val v = remote.version
        if (!v.isNullOrBlank() && v != item.version) return true
        return remote.apkFileId != null && remote.apkFileId != item.fileId && have == null
    }

    /** Найти обновления; auto — скачать и поставить. Возвращает, сколько приложений можно обновить */
    suspend fun check(app: AlataApp, auto: Boolean): Int {
        val s = app.settings.state.value
        app.getSharedPreferences("updates", Context.MODE_PRIVATE).edit().putLong("last", System.currentTimeMillis()).apply()
        checkSelf(app, auto)
        val all = app.library.all().filter { app.library.isInstalled(it) }
        if (all.isEmpty()) return 0
        val (fromRepos, installed) = all.partition { it.slug.startsWith("repo:") }
        val remote = if (installed.isEmpty()) emptyMap() else app.api.updates(installed.map { it.slug }.distinct()).associateBy { it.slug }
        val outdated = installed.filter { i -> remote[i.slug]?.let { isOutdated(app, i, it) } == true }.distinctBy { it.slug } +
            repoOutdated(app, fromRepos).map { it.first }
        if (outdated.isEmpty()) return 0
        if (auto) {
            for (i in outdated) runCatching { update(app, i, wifiOnly = s.autoUpdate == "wifi") }
        } else if (s.updateNotify) notifyAvailable(app, outdated.map { it.title })
        return outdated.size
    }

    /** Проверка при запуске приложения — не чаще раза в 2 часа (фоновая — раз в 6 часов) */
    fun checkOnLaunch(app: AlataApp) {
        val last = app.getSharedPreferences("updates", Context.MODE_PRIVATE).getLong("last", 0)
        if (System.currentTimeMillis() - last < 2 * 3600_000L) return
        app.scope.launch { runCatching { check(app, auto = app.settings.state.value.autoUpdate != "off") } }
    }

    /** Новая версия самого Alata: при автообновлении скачиваем и ставим (система спросит подтверждение), иначе уведомляем */
    private suspend fun checkSelf(app: AlataApp, auto: Boolean) {
        val rel = app.api.appRelease() ?: return
        if (rel.versionCode <= cc.skysparkle.alata.BuildConfig.VERSION_CODE) return
        if (rel.packageName.isNotBlank() && rel.packageName != app.packageName) return
        val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
        if (prefs.getInt("self_done", 0) == rel.versionCode) return
        val slug = rel.url.substringAfterLast("/g/").substringBefore("/").ifBlank { return }
        if (auto && app.library.canInstall()) {
            runCatching {
                val g = app.api.game(slug)
                // только сборка с тем же пакетом — иначе это было бы другое приложение
                val f = g.files.firstOrNull { it.apk?.packageName == app.packageName && it.channel == "stable" && it.available } ?: return
                val next = app.library.download(g, f, app.settings.state.value.autoUpdate == "wifi")
                app.settings.addPending(next.downloadId)
                prefs.edit().putInt("self_done", rel.versionCode).apply()
            }
        } else if (app.settings.state.value.updateNotify) {
            post(app, N_SELF, app.getString(R.string.app_update_title), app.getString(R.string.app_update_text, rel.version), openApp(app, 3))
            prefs.edit().putInt("self_done", rel.versionCode).apply()
        }
    }

    /** Скачать новую версию; когда загрузка закончится, DownloadDoneReceiver поставит её сам */
    /** Программы из репозиториев: новее ли версия в своём репозитории, чем установленная */
    suspend fun repoOutdated(app: AlataApp, items: List<LibraryItem>): List<Pair<LibraryItem, RepoApp>> {
        if (items.isEmpty()) return emptyList()
        val byPkg = items.mapNotNull { i -> app.library.apkPackage(i)?.let { it to i } }.toMap()
        val remote = runCatching { app.api.repoUpdates(byPkg.keys.toList()) }.getOrDefault(emptyList())
        return remote.mapNotNull { r ->
            val i = byPkg[r.packageName] ?: return@mapNotNull null
            val have = app.library.installedVersionCode(i) ?: return@mapNotNull null
            if (r.versionCode > have) i to r else null
        }
    }

    suspend fun update(app: AlataApp, item: LibraryItem, wifiOnly: Boolean = false) {
        if (item.slug.startsWith("repo:")) {
            val (repo, pkg) = item.slug.removePrefix("repo:").split(":", limit = 2).let { it[0] to it[1] }
            val next = app.library.downloadRepo(app.api.repoApp(repo, pkg))
            app.settings.addPending(next.downloadId)
            return
        }
        val g = app.api.game(item.slug)
        val f = g.apk ?: return
        val next = app.library.download(g, f, wifiOnly)
        app.settings.addPending(next.downloadId)
        // старая сборка больше не нужна
        app.library.all().filter { it.slug == item.slug && it.fileId != next.fileId }.forEach { app.library.remove(it) }
    }

    private fun canNotify(ctx: Context) =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openApp(ctx: Context, req: Int) = PendingIntent.getActivity(
        ctx, req, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra(MainActivity.EXTRA_TAB, "library"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun post(ctx: Context, id: Int, title: String, text: String, tap: PendingIntent) {
        if (!canNotify(ctx)) return
        createChannel(ctx)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission")
        ctx.getSystemService<NotificationManager>()?.notify(id, n)
    }

    fun notifyAvailable(ctx: Context, titles: List<String>) =
        post(ctx, N_AVAILABLE, ctx.resources.getQuantityString(R.plurals.updates_available, titles.size, titles.size), titles.joinToString(", "), openApp(ctx, 1))

    fun notifyUpdated(ctx: Context, title: String) =
        post(ctx, 1000 + title.hashCode() % 1000, ctx.getString(R.string.notif_updated), title, openApp(ctx, 2))

    fun notifyConfirm(ctx: Context, title: String, confirm: Intent) {
        val pi = PendingIntent.getActivity(ctx, title.hashCode(), confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        post(ctx, 2000 + title.hashCode() % 1000, ctx.getString(R.string.notif_tap_to_update), title, pi)
    }
}

/** Фоновая проверка обновлений (JobScheduler — без лишних библиотек) */
class UpdateJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onStartJob(params: JobParameters): Boolean {
        val app = applicationContext as AlataApp
        scope.launch {
            runCatching { Updates.check(app, auto = app.settings.state.value.autoUpdate != "off") }
            jobFinished(params, false)
        }
        return true
    }
    override fun onStopJob(params: JobParameters) = true
}

/** Загрузка закончилась: если это автообновление или «Обновить всё» — ставим */
class DownloadDoneReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
        val app = ctx.applicationContext as? AlataApp ?: return
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app.library.downloadOk(id) && app.settings.takePending(id)) {
                    val item = app.library.all().firstOrNull { it.downloadId == id }
                    if (item != null && app.library.canInstall()) runCatching { app.library.installBundle(item, silent = true) }
                }
            } finally { done.finish() }
        }
    }
}
