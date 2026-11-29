package com.prophet1218.originosicon

import android.app.Application
import com.prophet1218.originosicon.icons.IconEngine

class App : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var iconEngine: IconEngine
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = Prefs(this)
        iconEngine = IconEngine(this, prefs)
    }

    companion object {
        lateinit var instance: App
            private set
    }
}
