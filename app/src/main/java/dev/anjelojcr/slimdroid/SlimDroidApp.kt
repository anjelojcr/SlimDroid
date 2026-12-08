package dev.anjelojcr.slimdroid

import android.app.Application
import dev.anjelojcr.slimdroid.shell.CommandExecutor

class SlimDroidApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CommandExecutor.init(this)
    }
}
