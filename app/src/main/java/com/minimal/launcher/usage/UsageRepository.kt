package com.minimal.launcher.usage

import com.minimal.launcher.UsageApi

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UsageRepository(private val context: Context) : UsageApi {
    private val stats = context.getSystemService(UsageStatsManager::class.java)
    private val appOps = context.getSystemService(AppOpsManager::class.java)

    override fun hasAccess(): Boolean =
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
            AppOpsManager.MODE_ALLOWED

    /** Opens our entry in "Usage access" where the system supports it, else the general list. */
    override fun accessIntents(): List<Intent> = listOf(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
    )

    override suspend fun load(start: Long, end: Long): Map<String, Usage> = withContext(Dispatchers.IO) {
        val result = stats.queryEvents(start, end)
        val event = UsageEvents.Event()
        val events = mutableListOf<UsageEvent>()
        while (result.hasNextEvent()) {
            result.getNextEvent(event)
            val kind = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> EventKind.Resumed
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> EventKind.Paused
                UsageEvents.Event.FOREGROUND_SERVICE_START -> EventKind.ServiceStart
                UsageEvents.Event.FOREGROUND_SERVICE_STOP -> EventKind.ServiceStop
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> EventKind.ScreenOff
                else -> null
            } ?: continue
            events += UsageEvent(event.packageName, event.className.orEmpty(), kind, event.timeStamp)
        }
        usageFrom(events, start, end)
    }
}
