package dev.anjelojcr.slimdroid.service

import android.media.AudioManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.AlwaysOnDisplayManager
import dev.anjelojcr.slimdroid.tools.CaffeineManager
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.GameModeController
import dev.anjelojcr.slimdroid.tools.ProfileManager
import dev.anjelojcr.slimdroid.tools.QsTileConfigStore
import dev.anjelojcr.slimdroid.tools.ScreenshotManager
import kotlin.concurrent.thread

class CaffeineTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = if (CaffeineManager.isActive()) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        val active = CaffeineManager.toggle(this)
        qsTile?.apply {
            state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }
}

class AlwaysOnDisplayTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = if (AlwaysOnDisplayManager.isEnabled(this@AlwaysOnDisplayTileService)) {
                Tile.STATE_ACTIVE
            } else {
                Tile.STATE_INACTIVE
            }
            updateTile()
        }
    }

    override fun onClick() {
        val next = !AlwaysOnDisplayManager.isEnabled(this)
        thread {
            AlwaysOnDisplayManager.setEnabled(this, next)
            qsTile?.apply {
                state = if (next) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }
}

class GameModeTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = if (GameModeController.isActive(this@GameModeTileService)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        val currentlyActive = GameModeController.isActive(this)
        thread {
            if (currentlyActive) GameModeController.disable(this) else GameModeController.enable(this)
            qsTile?.apply {
                state = if (!currentlyActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }
}

class RestartSystemUiTileService : TileService() {
    override fun onClick() {
        thread { DeveloperOptionsManager.restartSystemUi() }
    }
}

class ScreenshotTileService : TileService() {
    override fun onClick() {
        thread {
            Thread.sleep(500L)
            ScreenshotManager.captureViaShell()
        }
    }
}

class SoundTileService : TileService() {
    override fun onStartListening() = refreshTile()

    override fun onClick() {
        val am = getSystemService(AudioManager::class.java) ?: return
        val next = when (am.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { am.ringerMode = next }
        refreshTile()
    }

    private fun refreshTile() {
        val am = getSystemService(AudioManager::class.java) ?: return
        qsTile?.apply {
            label = when (am.ringerMode) {
                AudioManager.RINGER_MODE_VIBRATE -> AppLocaleManager.tr(this@SoundTileService, "Vibrar", "Vibrate")
                AudioManager.RINGER_MODE_SILENT -> AppLocaleManager.tr(this@SoundTileService, "Silencio", "Silent")
                else -> AppLocaleManager.tr(this@SoundTileService, "Sonido", "Sound")
            }
            state = if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }
}

class AnimationTileService : TileService() {
    override fun onClick() {
        thread {
            val presets = SystemSettingsManager.getAnimationPresets(this)
            val id = QsTileConfigStore.getString(this, QsTileConfigStore.KEY_ANIM_PRESET_ID, "snappy")
            val target = presets.find { it.id == id } ?: presets.firstOrNull() ?: return@thread
            SystemSettingsManager.applyAllScales(this, target.windowScale, target.transitionScale, target.animatorScale)
        }
    }
}

class WidthTileService : TileService() {
    override fun onClick() {
        thread {
            val presets = SystemSettingsManager.getWidthPresets(this)
            val id = QsTileConfigStore.getString(this, QsTileConfigStore.KEY_WIDTH_PRESET_ID, "standard")
            val target = presets.find { it.id == id } ?: presets.firstOrNull() ?: return@thread
            SystemSettingsManager.applySmallestWidth(this, target.smallestWidthDp)
        }
    }
}

class ProfileTileService : TileService() {
    override fun onClick() {
        thread {
            val profiles = ProfileManager.getAll(this)
            val id = QsTileConfigStore.getString(this, QsTileConfigStore.KEY_PROFILE_ID, "turbo")
            val target = profiles.find { it.id == id } ?: profiles.firstOrNull() ?: return@thread
            ProfileManager.apply(this, target)
        }
    }
}

class TerminalTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val lbl = QsTileConfigStore.getString(this@TerminalTileService, "terminal_tile_label", "")
                if (lbl.isNotBlank()) subtitle = lbl
            }
            updateTile()
        }
    }

    override fun onClick() {
        thread {
            val cmd = QsTileConfigStore.getString(this, QsTileConfigStore.KEY_TERMINAL_CMD, "am kill-all")
            if (cmd.isNotBlank()) {
                CommandExecutor.execute(arrayOf("sh", "-c", cmd))
            }
        }
    }
}

class LayoutBoundsTileService : TileService() {
    override fun onStartListening() {
        thread {
            val active = DeveloperOptionsManager.isLayoutBounds()
            qsTile?.apply {
                state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }

    override fun onClick() {
        thread {
            val next = !DeveloperOptionsManager.isLayoutBounds()
            val ok = DeveloperOptionsManager.setLayoutBounds(next)
            qsTile?.apply {
                state = if (ok && next) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                updateTile()
            }
        }
    }
}

class GridOverlayTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = if (DesignOverlayService.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        if (DesignOverlayService.isRunning) {
            DesignOverlayService.stop(this)
            qsTile?.apply {
                state = Tile.STATE_INACTIVE
                updateTile()
            }
        } else if (android.provider.Settings.canDrawOverlays(this)) {
            DesignOverlayService.start(this)
            qsTile?.apply {
                state = Tile.STATE_ACTIVE
                updateTile()
            }
        }
    }
}
