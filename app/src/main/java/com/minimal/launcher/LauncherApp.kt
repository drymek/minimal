package com.minimal.launcher

import android.app.Application
import com.minimal.launcher.apps.AppRepository
import com.minimal.launcher.media.MediaRepository
import com.minimal.launcher.settings.SettingsStore
import com.minimal.launcher.usage.UsageRepository
import kotlinx.coroutines.MainScope

class LauncherApp : Application(), Launcher {
    override lateinit var apps: AppRepository
        private set
    override lateinit var media: MediaRepository
        private set
    override lateinit var settings: SettingsStore
        private set
    override lateinit var usage: UsageRepository
        private set

    override fun onCreate() {
        super.onCreate()
        apps = AppRepository(this, MainScope())
        media = MediaRepository(this)
        settings = SettingsStore(this)
        usage = UsageRepository(this)
    }
}
