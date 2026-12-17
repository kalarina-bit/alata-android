package cc.skysparkle.nocturna

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import cc.skysparkle.nocturna.data.Api
import cc.skysparkle.nocturna.data.Library
import cc.skysparkle.nocturna.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath

/** Простой контейнер зависимостей: без DI-библиотек, всё создаётся один раз. */
class NocturnaApp : Application(), SingletonImageLoader.Factory {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val http by lazy { Api.defaultHttp() }
    val settings by lazy { SettingsRepo(this, scope) }
    val api by lazy {
        Api(http) { settings.state.value.let { Api.Config(it.server, it.apiKey, it.mature, it.token, it.clientId.takeIf { _ -> it.personalized }, track = it.personalized) } }
    }
    val library by lazy { Library(this, scope, settings) }

    override fun onCreate() {
        super.onCreate()
        // случайный id установки для рекомендаций (создаётся один раз)
        scope.launch { settings.ensureClientId() }
        // автообновление: фоновая проверка по текущим настройкам
        cc.skysparkle.nocturna.data.Updates.createChannel(this)
        scope.launch {
            settings.state.collect { s -> runCatching { cc.skysparkle.nocturna.data.Updates.schedule(this@NocturnaApp, s) } }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { http })) }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("images").toOkioPath()).maxSizeBytes(150L * 1024 * 1024).build() }
        .crossfade(true)
        .build()
}
