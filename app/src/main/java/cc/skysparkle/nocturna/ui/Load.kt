package cc.skysparkle.nocturna.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import cc.skysparkle.nocturna.NocturnaApp

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T) : Load<T>
    data class Err(val error: Throwable) : Load<Nothing>
}

class Loader<T> internal constructor() {
    var state by mutableStateOf<Load<T>>(Load.Loading)
        internal set
    internal var tick by mutableIntStateOf(0)
    fun reload() { tick++ }
}

/** Загрузить данные при входе на экран и при смене ключей; reload() — повторить */
@Composable
fun <T> rememberLoad(vararg keys: Any?, block: suspend () -> T): Loader<T> {
    val loader = remember(*keys) { Loader<T>() }
    LaunchedEffect(loader, loader.tick) {
        if (loader.state !is Load.Ok) loader.state = Load.Loading
        loader.state = try { Load.Ok(block()) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; Load.Err(e) }
    }
    return loader
}

val LocalApp = staticCompositionLocalOf<NocturnaApp?> { null }

fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

fun Context.shareText(text: String) {
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
