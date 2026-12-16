package cc.skysparkle.nocturna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.NocturnaRoot
import cc.skysparkle.nocturna.ui.theme.NocturnaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = intent?.data
        setContent {
            CompositionLocalProvider(LocalApp provides application as NocturnaApp) {
                NocturnaTheme { NocturnaRoot(deepLink) }
            }
        }
    }
}
