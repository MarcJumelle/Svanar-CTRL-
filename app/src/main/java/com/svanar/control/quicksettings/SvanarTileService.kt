package com.svanar.control.quicksettings

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.svanar.control.R
import com.svanar.control.audio.SvanarAudioService
import com.svanar.control.data.SvanarRepository
import com.svanar.control.ui.AppLocaleManager
import com.svanar.control.ui.localizedActivePresetName
import com.svanar.control.widget.SvanarWidgetProvider

/**
 * Quick Settings tile to toggle the Svanar global EQ on/off directly from the Android shade.
 */
class SvanarTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val repository = SvanarRepository(applicationContext)
        val current = repository.load()
        val nextEnabled = !(current.eqServiceEnabled && !current.bypass)
        val updated = current.copy(
            eqServiceEnabled = nextEnabled,
            bypass = false
        )
        repository.save(updated)

        if (nextEnabled) {
            SvanarAudioService.startOrUpdate(applicationContext, SvanarAudioService.ACTION_START)
        } else {
            SvanarAudioService.stop(applicationContext)
        }
        SvanarWidgetProvider.updateAll(applicationContext)
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val loc = AppLocaleManager.localizedContext(this)
        val settings = SvanarRepository(applicationContext).load()
        val active = settings.eqServiceEnabled && !settings.bypass

        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = loc.getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (active) {
                settings.localizedActivePresetName(loc)
            } else {
                loc.getString(R.string.eq_status_paused)
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestUpdate(context: Context) {
            try {
                requestListeningState(
                    context,
                    ComponentName(context, SvanarTileService::class.java)
                )
            } catch (_: Exception) {
                // Tile may not be placed in Quick Settings yet
            }
        }
    }
}
