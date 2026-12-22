package cc.skysparkle.alata.data

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import cc.skysparkle.alata.AlataApp
import cc.skysparkle.alata.R
import kotlinx.coroutines.launch

/** Плитка в шторке «Автообновление»: включить/выключить, не открывая приложение */
class AutoUpdateTile : TileService() {
    private val app get() = application as AlataApp

    override fun onStartListening() = refresh(app.settings.state.value.autoUpdate != "off")

    override fun onClick() {
        val on = app.settings.state.value.autoUpdate == "off"
        app.scope.launch {
            app.settings.setAutoUpdate(if (on) "wifi" else "off")
            Updates.schedule(app, app.settings.state.value)
        }
        refresh(on)
    }

    private fun refresh(on: Boolean) {
        val t = qsTile ?: return
        t.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.label = getString(R.string.auto_update_apps)
        if (android.os.Build.VERSION.SDK_INT >= 29) t.subtitle = getString(if (on) R.string.tile_on else R.string.tile_off)
        t.updateTile()
    }
}

/** Плитка «Проверить обновления»: проверка сразу, результат — уведомлением */
class CheckUpdatesTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply { state = Tile.STATE_INACTIVE; label = getString(R.string.check_updates_now); updateTile() }
    }

    override fun onClick() {
        val app = application as AlataApp
        qsTile?.apply { state = Tile.STATE_ACTIVE; updateTile() }
        app.scope.launch {
            runCatching { Updates.check(app, auto = app.settings.state.value.autoUpdate != "off") }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { runCatching { qsTile?.apply { state = Tile.STATE_INACTIVE; updateTile() } } }
        }
    }
}
