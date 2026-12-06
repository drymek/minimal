package com.minimal.launcher

import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.apps.AppKey
import com.minimal.launcher.media.Action
import com.minimal.launcher.media.MediaAccess
import com.minimal.launcher.media.PlayerState
import com.minimal.launcher.settings.Settings
import com.minimal.launcher.usage.Usage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Everything the UI needs. [LauncherApp] wires the real Android-backed parts; screenshot tests wire fakes. */
interface Launcher {
    val apps: AppsApi
    val media: MediaApi
    val settings: SettingsApi
    val usage: UsageApi
}

interface AppsApi {
    val apps: StateFlow<List<AppEntry>>
    suspend fun icon(key: AppKey): ImageBitmap?
    fun launch(key: AppKey)
    fun openAppInfo(key: AppKey)
    fun launchPackage(packageName: String)
}

interface MediaApi {
    val access: StateFlow<MediaAccess>
    val players: StateFlow<Map<String, PlayerState.Active>>
    fun send(packageName: String, action: Action, seekToMs: Long = 0)
    fun accessSettingsIntent(): Intent
    fun mediaAppPackages(): Set<String>
}

interface SettingsApi {
    val settings: Flow<Settings>
    suspend fun addToHome(key: AppKey)
    suspend fun removeFromHome(key: AppKey)
    suspend fun moveOnHome(key: AppKey, cell: Int)
    suspend fun setMusicApp(packageName: String, enabled: Boolean)
    suspend fun setMusicOrder(packages: List<String>)
    suspend fun setHidden(key: AppKey, hidden: Boolean)
    /** [allowanceMin] = daily minutes before the brake kicks in (0 = always); null turns the brake off. */
    suspend fun setBrake(packageName: String, allowanceMin: Int?)
}

interface UsageApi {
    fun hasAccess(): Boolean
    fun accessIntents(): List<Intent>
    suspend fun load(start: Long, end: Long): Map<String, Usage>
}
