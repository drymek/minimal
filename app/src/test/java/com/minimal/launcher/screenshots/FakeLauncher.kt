package com.minimal.launcher.screenshots

import android.content.ComponentName
import android.content.Intent
import android.os.Process
import android.os.SystemClock
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.minimal.launcher.AppsApi
import com.minimal.launcher.Launcher
import com.minimal.launcher.MediaApi
import com.minimal.launcher.SettingsApi
import com.minimal.launcher.UsageApi
import com.minimal.launcher.apps.AppEntry
import com.minimal.launcher.apps.AppKey
import com.minimal.launcher.apps.appOrder
import com.minimal.launcher.media.Action
import com.minimal.launcher.media.MediaAccess
import com.minimal.launcher.media.Playback
import com.minimal.launcher.media.PlayerState
import com.minimal.launcher.settings.Settings
import com.minimal.launcher.usage.Usage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

/** Made-up apps and data for screenshots — nothing from a real phone. */
class FakeLauncher : Launcher {
    private val glyphs: Map<String, ImageVector> = mapOf(
        "Phone" to Icons.Filled.Call, "Messages" to Icons.Filled.Chat, "Camera" to Icons.Filled.PhotoCamera,
        "Maps" to Icons.Filled.Map, "Clock" to Icons.Filled.Schedule, "Music" to Icons.Filled.MusicNote,
        "Podcasts" to Icons.Filled.Podcasts, "Audiobooks" to Icons.Filled.Headphones, "Weather" to Icons.Filled.WbSunny,
        "Notes" to Icons.Filled.EditNote, "Calendar" to Icons.Filled.CalendarMonth, "Mail" to Icons.Filled.Mail,
        "Browser" to Icons.Filled.Public, "Gallery" to Icons.Filled.Image, "Contacts" to Icons.Filled.Contacts,
        "Calculator" to Icons.Filled.Calculate, "Docs" to Icons.Filled.Description, "Bank" to Icons.Filled.AccountBalance,
        "Cycling" to Icons.Filled.DirectionsBike, "Running" to Icons.Filled.DirectionsRun, "Translate" to Icons.Filled.Translate,
        "Files" to Icons.Filled.Folder, "Feed" to Icons.Filled.DynamicFeed, "Chat" to Icons.Filled.Forum,
        "Video" to Icons.Filled.Movie, "Shop" to Icons.Filled.ShoppingCart, "Books" to Icons.Filled.MenuBook,
        "Settings" to Icons.Filled.Settings, "Cinema" to Icons.Filled.Theaters, "Workout" to Icons.Filled.FitnessCenter,
        "Editor" to Icons.Filled.Brush, "Groceries" to Icons.Filled.Checklist,
        "Alarm" to Icons.Filled.AccessAlarm, "Recorder" to Icons.Filled.Mic, "Flashlight" to Icons.Filled.FlashlightOn,
        "Scanner" to Icons.Filled.QrCodeScanner, "Wallet" to Icons.Filled.AccountBalanceWallet, "Tickets" to Icons.Filled.ConfirmationNumber,
        "Trains" to Icons.Filled.Train, "Taxi" to Icons.Filled.LocalTaxi, "Flights" to Icons.Filled.Flight,
        "Stays" to Icons.Filled.Hotel, "Food" to Icons.Filled.Restaurant, "Coffee" to Icons.Filled.LocalCafe,
        "Pharmacy" to Icons.Filled.LocalPharmacy, "Health" to Icons.Filled.Favorite, "Sleep" to Icons.Filled.Bedtime,
        "Meditation" to Icons.Filled.SelfImprovement, "Water" to Icons.Filled.WaterDrop, "Walks" to Icons.Filled.DirectionsWalk,
        "Pool" to Icons.Filled.Pool, "Games" to Icons.Filled.SportsEsports, "Puzzles" to Icons.Filled.Extension,
        "Radio" to Icons.Filled.Radio, "TV" to Icons.Filled.Tv, "Cloud" to Icons.Filled.Cloud,
        "Passwords" to Icons.Filled.Key, "VPN" to Icons.Filled.Shield, "Home" to Icons.Filled.Home,
        "Lights" to Icons.Filled.Lightbulb, "Thermostat" to Icons.Filled.Thermostat, "Car" to Icons.Filled.DirectionsCar,
        "Parking" to Icons.Filled.LocalParking, "Charging" to Icons.Filled.EvStation, "Tasks" to Icons.Filled.TaskAlt,
        "Projects" to Icons.Filled.ViewKanban, "Sheets" to Icons.Filled.TableChart, "Slides" to Icons.Filled.Slideshow,
        "Video Call" to Icons.Filled.VideoCall, "Groups" to Icons.Filled.Groups, "Print" to Icons.Filled.Print,
        "Learn" to Icons.Filled.School, "News" to Icons.Filled.Newspaper, "Compass" to Icons.Filled.Explore,
        "Timer" to Icons.Filled.Timer, "Measure" to Icons.Filled.Straighten,
    )

    val appList: List<AppEntry> = glyphs.keys.map { label ->
        val pkg = "demo." + label.lowercase().filter { it in 'a'..'z' }
        AppEntry(AppKey(ComponentName(pkg, "$pkg.Main"), Process.myUserHandle()), label, isWorkProfile = false)
    }.sortedWith(appOrder(java.util.Locale.ENGLISH))

    fun entry(label: String) = appList.first { it.label == label }
    private fun key(label: String) = entry(label).key
    fun pkg(label: String) = entry(label).packageName

    val demoSettings = Settings(
        // 60 of the 96 cells on the screenshot (~62%), with two open bands to show free placement.
        homeApps = ((0..31) + (40..63) + (88..91)).zip(glyphs.keys) { cell, label -> cell to key(label) }.toMap(),
        musicApps = listOf(pkg("Music"), pkg("Podcasts"), pkg("Audiobooks")),
        hiddenApps = emptySet(),
        brakes = mapOf(pkg("Feed") to 0),
    )

    override val apps = object : AppsApi {
        override val apps: StateFlow<List<AppEntry>> = MutableStateFlow(appList)
        override suspend fun icon(key: AppKey): ImageBitmap? =
            appList.firstOrNull { it.key == key }?.let { glyphTile(glyphs.getValue(it.label), 168) }
        override fun launch(key: AppKey) = Unit
        override fun openAppInfo(key: AppKey) = Unit
        override fun launchPackage(packageName: String) = Unit
    }

    override val media = object : MediaApi {
        override val access = MutableStateFlow<MediaAccess>(MediaAccess.Granted)
        override val players = MutableStateFlow(
            mapOf(
                pkg("Music") to PlayerState.Active(
                    packageName = pkg("Music"),
                    title = "Night Train",
                    artist = "Lumen",
                    art = albumArt(400),
                    playback = Playback.Playing,
                    actions = setOf(Action.PlayPause, Action.Next, Action.Previous, Action.Seek),
                    durationMs = 214_000,
                    positionMs = 83_000,
                    positionUpdatedAt = SystemClock.elapsedRealtime(),
                    speed = 0f,
                ),
                pkg("Audiobooks") to PlayerState.Active(
                    packageName = pkg("Audiobooks"),
                    title = "Chapter 7",
                    artist = "Mountain Tales",
                    art = albumArt(400, light = true),
                    playback = Playback.Paused,
                    actions = setOf(Action.PlayPause, Action.Seek),
                    durationMs = 2_710_000,
                    positionMs = 1_204_000,
                    positionUpdatedAt = SystemClock.elapsedRealtime(),
                    speed = 1f,
                ),
            ),
        )
        override fun send(packageName: String, action: Action, seekToMs: Long) = Unit
        override fun accessSettingsIntent() = Intent()
        override fun mediaAppPackages() = setOf(pkg("Music"), pkg("Podcasts"), pkg("Audiobooks"))
    }

    override val settings = object : SettingsApi {
        override val settings = flowOf(demoSettings)
        override suspend fun addToHome(key: AppKey) = Unit
        override suspend fun removeFromHome(key: AppKey) = Unit
        override suspend fun moveOnHome(key: AppKey, cell: Int) = Unit
        override suspend fun setMusicApp(packageName: String, enabled: Boolean) = Unit
        override suspend fun setMusicOrder(packages: List<String>) = Unit
        override suspend fun setHidden(key: AppKey, hidden: Boolean) = Unit
        override suspend fun setBrake(packageName: String, allowanceMin: Int?) = Unit
    }

    override val usage = object : UsageApi {
        private val minutes = mapOf(
            "Feed" to (47 to 0), "Messages" to (38 to 0), "Browser" to (31 to 0), "Maps" to (22 to 41),
            "Music" to (6 to 95), "Mail" to (12 to 0), "Camera" to (5 to 0), "Audiobooks" to (3 to 54), "Bank" to (2 to 0),
        )
        override fun hasAccess() = true
        override fun accessIntents() = emptyList<Intent>()
        override suspend fun load(start: Long, end: Long) =
            minutes.entries.associate { (label, m) -> pkg(label) to Usage(m.first * 60_000L, m.second * 60_000L) }
    }
}

private fun glyphTile(vector: ImageVector, px: Int): ImageBitmap {
    val bitmap = ImageBitmap(px, px)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(px.toFloat(), px.toFloat())) {
        drawRoundRect(Color(0xFF262626), cornerRadius = CornerRadius(px * 0.28f))
        translate(px * 0.25f, px * 0.25f) {
            scale(px * 0.5f / vector.viewportWidth, pivot = Offset.Zero) {
                paths(vector.root).forEach { drawPath(it, Color.White) }
            }
        }
    }
    return bitmap
}

private fun paths(group: VectorGroup): List<Path> = group.flatMap { node ->
    when (node) {
        is VectorPath -> listOf(PathParser().addPathNodes(node.pathData).toPath().apply { fillType = node.pathFillType })
        is VectorGroup -> paths(node)
    }
}

private fun albumArt(px: Int, light: Boolean = false): ImageBitmap {
    val bitmap = ImageBitmap(px, px)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(px.toFloat(), px.toFloat())) {
        val (a, b) = if (light) Color(0xFFB0B0B0) to Color(0xFF404040) else Color(0xFF505050) to Color(0xFF0A0A0A)
        drawRect(Brush.linearGradient(listOf(a, b)))
        drawCircle(Color.White.copy(alpha = 0.85f), radius = px * 0.18f, center = Offset(px * 0.68f, px * 0.32f))
        val ridge = Path().apply {
            moveTo(0f, px * 0.85f); lineTo(px * 0.3f, px * 0.5f); lineTo(px * 0.5f, px * 0.7f)
            lineTo(px * 0.75f, px * 0.45f); lineTo(px.toFloat(), px * 0.8f); lineTo(px.toFloat(), px.toFloat()); lineTo(0f, px.toFloat()); close()
        }
        drawPath(ridge, Color.Black.copy(alpha = 0.8f))
    }
    return bitmap
}
