package cc.skysparkle.nocturna

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.NocturnaRoot
import cc.skysparkle.nocturna.ui.theme.NocturnaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = intent?.data
        val startTab = intent?.getStringExtra(EXTRA_TAB)
        val app = application as NocturnaApp
        // проверка обновлений при запуске (не чаще раза в 2 часа)
        cc.skysparkle.nocturna.data.Updates.checkOnLaunch(app)
        // уведомления об обновлениях: спрашиваем один раз (Android 13+)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            lifecycleScope.launch { if (app.settings.firstNotificationAsk()) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) }
        setContent {
            CompositionLocalProvider(LocalApp provides app) {
                NocturnaTheme { NocturnaRoot(deepLink, startTab) }
            }
        }
    }

    companion object { const val EXTRA_TAB = "tab" }
}
