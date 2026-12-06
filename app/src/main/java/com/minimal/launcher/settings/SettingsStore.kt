package com.minimal.launcher.settings

import com.minimal.launcher.SettingsApi

import android.content.ComponentName
import android.content.Context
import android.os.UserManager
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimal.launcher.apps.AppKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Settings(
    /** Cell index (row * columns + column) → app. See HomeGrid.kt. */
    val homeApps: Map<Int, AppKey>,
    /** Packages whose media sessions get a player card, in display order. */
    val musicApps: List<String>,
    /** Removed from the A–Z list and search. */
    val hiddenApps: Set<AppKey>,
    /** Braked package → daily allowance in minutes (0 = always). See Brake.kt. */
    val brakes: Map<String, Int>,
)

private val Context.dataStore by preferencesDataStore("settings")
private val HOME = stringPreferencesKey("home_apps")
private val MUSIC_LEGACY = stringSetPreferencesKey("music_apps") // unordered; builds before music ordering
private val MUSIC = stringPreferencesKey("music_order")
private val HIDDEN = stringSetPreferencesKey("hidden_apps")
private val BRAKE = stringSetPreferencesKey("brake_apps")

class SettingsStore(private val context: Context) : SettingsApi {
    private val userManager = context.getSystemService(UserManager::class.java)

    override val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            homeApps = p.home(),
            musicApps = p.music(),
            hiddenApps = p[HIDDEN].orEmpty().mapNotNull(::decode).toSet(),
            brakes = decodeBrakes(p[BRAKE].orEmpty()),
        )
    }

    override suspend fun addToHome(key: AppKey) = editHome { if (key in it.values) it else it + (it.firstFreeCell() to key) }

    override suspend fun removeFromHome(key: AppKey) = editHome { grid -> grid.filterValues { it != key } }

    override suspend fun moveOnHome(key: AppKey, cell: Int) = editHome { it.moveTo(key, cell) }

    override suspend fun setMusicApp(packageName: String, enabled: Boolean) = editMusic { current ->
        when {
            !enabled -> current - packageName
            packageName in current -> current
            else -> current + packageName
        }
    }

    override suspend fun setHidden(key: AppKey, hidden: Boolean) {
        context.dataStore.edit { p ->
            val current = p[HIDDEN].orEmpty()
            p[HIDDEN] = if (hidden) current + encode(key) else current - encode(key)
        }
    }

    override suspend fun setBrake(packageName: String, allowanceMin: Int?) {
        context.dataStore.edit { p ->
            val current = decodeBrakes(p[BRAKE].orEmpty())
            p[BRAKE] = encodeBrakes(if (allowanceMin == null) current - packageName else current + (packageName to allowanceMin))
        }
    }

    override suspend fun setMusicOrder(packages: List<String>) = editMusic { packages }

    private suspend fun editMusic(transform: (List<String>) -> List<String>) {
        context.dataStore.edit { p ->
            p[MUSIC] = transform(p.music()).joinToString("\n")
            p.remove(MUSIC_LEGACY)
        }
    }

    private fun Preferences.music(): List<String> =
        this[MUSIC]?.lines()?.filter { it.isNotBlank() } ?: this[MUSIC_LEGACY].orEmpty().sorted()

    private suspend fun editHome(transform: (Map<Int, AppKey>) -> Map<Int, AppKey>) {
        context.dataStore.edit { p ->
            p[HOME] = transform(p.home()).entries.joinToString("\n") { (cell, key) -> "$cell@${encode(key)}" }
        }
    }

    // Lines are "cell@component|serial". Builds before free placement stored a plain ordered list;
    // such a line's position becomes its cell.
    private fun Preferences.home(): Map<Int, AppKey> =
        this[HOME].orEmpty().lines().filter { it.isNotBlank() }.withIndex().mapNotNull { (index, line) ->
            val cell = line.substringBefore('@', "").toIntOrNull()
            decode(if (cell != null) line.substringAfter('@') else line)?.let { (cell ?: index) to it }
        }.toMap()

    // UserHandle isn't persistable; the profile's serial number is stable across reboots.
    private fun encode(key: AppKey): String =
        "${key.component.flattenToString()}|${userManager.getSerialNumberForUser(key.user)}"

    private fun decode(raw: String): AppKey? {
        val component = ComponentName.unflattenFromString(raw.substringBefore('|')) ?: return null
        val user = raw.substringAfter('|').toLongOrNull()?.let(userManager::getUserForSerialNumber) ?: return null
        return AppKey(component, user)
    }
}
