package cc.skysparkle.alata

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.AlataRoot
import cc.skysparkle.alata.ui.theme.AlataTheme
import cc.skysparkle.alata.ui.theme.isDarkTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = intent?.data
        val startTab = intent?.getStringExtra(EXTRA_TAB)
        val app = application as AlataApp
        // проверка обновлений при запуске (не чаще раза в 2 часа)
        cc.skysparkle.alata.data.Updates.checkOnLaunch(app)
        // уборка: APK уже установленных приложений больше не нужны
        if (app.settings.state.value.autoCleanup) app.scope.launch { runCatching { app.library.cleanup() } }
        // уведомления об обновлениях: спрашиваем один раз (Android 13+)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            lifecycleScope.launch { if (app.settings.firstNotificationAsk()) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) }
        // удалённые игры — сигнал «не понравилось» для подборки
        lifecycle.addObserver(androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) app.scope.launch {
                runCatching { app.library.removedSinceLastCheck().forEach { app.api.event(it, "uninstall") } }
            }
        })
        setContent {
            CompositionLocalProvider(LocalApp provides app) {
                val dark = isDarkTheme(app.settings.state.collectAsState().value.theme)
                // значки строки состояния и кнопки навигации — под выбранную тему, а не только под системную
                DisposableEffect(dark) {
                    enableEdgeToEdge(
                        SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                        SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    )
                    onDispose {}
                }
                AlataTheme(dark) { AlataRoot(deepLink, startTab) }
            }
        }
    }

    companion object { const val EXTRA_TAB = "tab" }
}
