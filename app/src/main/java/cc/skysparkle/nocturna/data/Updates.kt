package cc.skysparkle.nocturna.data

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
import cc.skysparkle.nocturna.MainActivity
import cc.skysparkle.nocturna.NocturnaApp
import cc.skysparkle.nocturna.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Автообновление, как в Play: раз в несколько часов (только по Wi-Fi или по любой сети — как выбрано)
 * проверяем установленные из Nocturna приложения, скачиваем новые версии и ставим их.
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
        val existing = js.getPendingJob(JOB_ID)
        if (existing != null && existing.networkType == net) return
        js.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(ctx, UpdateJob::class.java))
                .setRequiredNetworkType(net)
                .setPeriodic(6 * 3600_000L)
                .setPersisted(true)
                .build(),
        )
    }

    /**
     * Нужно ли обновлять: сравниваем versionCode установленного приложения с релизной сборкой на сервере,
     * а если кода нет (ПК-игры, ссылки) — номер версии и сам файл. Бету у тестеров релизом не «откатываем».
     */
    fun isOutdated(app: NocturnaApp, item: LibraryItem, remote: cc.skysparkle.nocturna.data.Game): Boolean {
        val code = remote.apkVersionCode
        val have = app.library.installedVersionCode(item)
        if (code != null && have != null) return code > have
        val v = remote.version
        if (!v.isNullOrBlank() && v != item.version) return true
        return remote.apkFileId != null && remote.apkFileId != item.fileId && have == null
    }

    /** Найти обновления; auto — скачать и поставить. Возвращает, сколько приложений можно обновить */
    suspend fun check(app: NocturnaApp, auto: Boolean): Int {
        val s = app.settings.state.value
        app.getSharedPreferences("updates", Context.MODE_PRIVATE).edit().putLong("last", System.currentTimeMillis()).apply()
        checkSelf(app, auto)
        val installed = app.library.items.value.filter { app.library.isInstalled(it) }
        if (installed.isEmpty()) return 0
        val remote = app.api.updates(installed.map { it.slug }.distinct()).associateBy { it.slug }
        val outdated = installed.filter { i -> remote[i.slug]?.let { isOutdated(app, i, it) } == true }.distinctBy { it.slug }
        if (outdated.isEmpty()) return 0
        if (auto) {
            for (i in outdated) runCatching { update(app, i, wifiOnly = s.autoUpdate == "wifi") }
        } else if (s.updateNotify) notifyAvailable(app, outdated.map { it.title })
        return outdated.size
    }

    /** Проверка при запуске приложения — не чаще раза в 2 часа (фоновая — раз в 6 часов) */
    fun checkOnLaunch(app: NocturnaApp) {
        val last = app.getSharedPreferences("updates", Context.MODE_PRIVATE).getLong("last", 0)
        if (System.currentTimeMillis() - last < 2 * 3600_000L) return
        app.scope.launch { runCatching { check(app, auto = app.settings.state.value.autoUpdate != "off") } }
    }

    /** Новая версия самого Nocturna: при автообновлении скачиваем и ставим (система спросит подтверждение), иначе уведомляем */
    private suspend fun checkSelf(app: NocturnaApp, auto: Boolean) {
        val rel = app.api.appRelease() ?: return
        if (rel.versionCode <= cc.skysparkle.nocturna.BuildConfig.VERSION_CODE) return
        val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
        if (prefs.getInt("self_done", 0) == rel.versionCode) return
        val slug = rel.url.substringAfterLast("/g/").substringBefore("/").ifBlank { return }
        if (auto && app.library.canInstall()) {
            runCatching {
                val g = app.api.game(slug)
                val f = g.apk ?: return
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
    suspend fun update(app: NocturnaApp, item: LibraryItem, wifiOnly: Boolean = false) {
        val g = app.api.game(item.slug)
        val f = g.apk ?: return
        val next = app.library.download(g, f, wifiOnly)
        app.settings.addPending(next.downloadId)
        // старая сборка больше не нужна
        app.library.items.value.filter { it.slug == item.slug && it.fileId != next.fileId }.forEach { app.library.remove(it) }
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
        val app = applicationContext as NocturnaApp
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
        val app = ctx.applicationContext as? NocturnaApp ?: return
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app.settings.takePending(id)) {
                    val item = app.library.items.value.firstOrNull { it.downloadId == id }
                    if (item != null && app.library.canInstall()) runCatching { app.library.installBundle(item, silent = true) }
                }
            } finally { done.finish() }
        }
    }
}
