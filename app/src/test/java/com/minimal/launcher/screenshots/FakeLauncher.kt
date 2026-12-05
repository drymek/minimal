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
        "Telefon" to Icons.Filled.Call, "Wiadomości" to Icons.Filled.Chat, "Aparat" to Icons.Filled.PhotoCamera,
        "Mapy" to Icons.Filled.Map, "Zegar" to Icons.Filled.Schedule, "Muzyka" to Icons.Filled.MusicNote,
        "Podcasty" to Icons.Filled.Podcasts, "Audiobooki" to Icons.Filled.Headphones, "Pogoda" to Icons.Filled.WbSunny,
        "Notatki" to Icons.Filled.EditNote, "Kalendarz" to Icons.Filled.CalendarMonth, "Poczta" to Icons.Filled.Mail,
        "Przeglądarka" to Icons.Filled.Public, "Galeria" to Icons.Filled.Image, "Kontakty" to Icons.Filled.Contacts,
        "Kalkulator" to Icons.Filled.Calculate, "Dokumenty" to Icons.Filled.Description, "Bank" to Icons.Filled.AccountBalance,
        "Rower" to Icons.Filled.DirectionsBike, "Bieganie" to Icons.Filled.DirectionsRun, "Tłumacz" to Icons.Filled.Translate,
        "Pliki" to Icons.Filled.Folder, "Feed" to Icons.Filled.DynamicFeed, "Czat" to Icons.Filled.Forum,
        "Wideo" to Icons.Filled.Movie, "Sklep" to Icons.Filled.ShoppingCart, "Książki" to Icons.Filled.MenuBook,
        "Ustawienia" to Icons.Filled.Settings, "Kino" to Icons.Filled.Theaters, "Ćwiczenia" to Icons.Filled.FitnessCenter,
        "Edytor" to Icons.Filled.Brush, "Lista zakupów" to Icons.Filled.Checklist,
        "Alarm" to Icons.Filled.AccessAlarm, "Dyktafon" to Icons.Filled.Mic, "Latarka" to Icons.Filled.FlashlightOn,
        "Skaner" to Icons.Filled.QrCodeScanner, "Portfel" to Icons.Filled.AccountBalanceWallet, "Bilety" to Icons.Filled.ConfirmationNumber,
        "Pociągi" to Icons.Filled.Train, "Taksówka" to Icons.Filled.LocalTaxi, "Loty" to Icons.Filled.Flight,
        "Noclegi" to Icons.Filled.Hotel, "Jedzenie" to Icons.Filled.Restaurant, "Kawa" to Icons.Filled.LocalCafe,
        "Apteka" to Icons.Filled.LocalPharmacy, "Zdrowie" to Icons.Filled.Favorite, "Sen" to Icons.Filled.Bedtime,
        "Medytacja" to Icons.Filled.SelfImprovement, "Woda" to Icons.Filled.WaterDrop, "Spacery" to Icons.Filled.DirectionsWalk,
        "Basen" to Icons.Filled.Pool, "Gry" to Icons.Filled.SportsEsports, "Łamigłówki" to Icons.Filled.Extension,
        "Radio" to Icons.Filled.Radio, "Telewizja" to Icons.Filled.Tv, "Chmura" to Icons.Filled.Cloud,
        "Hasła" to Icons.Filled.Key, "VPN" to Icons.Filled.Shield, "Dom" to Icons.Filled.Home,
        "Światło" to Icons.Filled.Lightbulb, "Termostat" to Icons.Filled.Thermostat, "Auto" to Icons.Filled.DirectionsCar,
        "Parking" to Icons.Filled.LocalParking, "Ładowanie" to Icons.Filled.EvStation, "Zadania" to Icons.Filled.TaskAlt,
        "Projekty" to Icons.Filled.ViewKanban, "Arkusze" to Icons.Filled.TableChart, "Prezentacje" to Icons.Filled.Slideshow,
        "Wideorozmowy" to Icons.Filled.VideoCall, "Grupy" to Icons.Filled.Groups, "Drukarka" to Icons.Filled.Print,
        "Nauka" to Icons.Filled.School, "Gazeta" to Icons.Filled.Newspaper, "Kompas" to Icons.Filled.Explore,
        "Stoper" to Icons.Filled.Timer, "Miarka" to Icons.Filled.Straighten,
    )

    val appList: List<AppEntry> = glyphs.keys.map { label ->
        val pkg = "demo." + label.lowercase().filter { it in 'a'..'z' }
        AppEntry(AppKey(ComponentName(pkg, "$pkg.Main"), Process.myUserHandle()), label, isWorkProfile = false)
    }.sortedWith(appOrder)

    fun entry(label: String) = appList.first { it.label == label }
    private fun key(label: String) = entry(label).key
    fun pkg(label: String) = entry(label).packageName

    val demoSettings = Settings(
        // 60 of the 96 cells on the screenshot (~62%), with two open bands to show free placement.
        homeApps = ((0..31) + (40..63) + (88..91)).zip(glyphs.keys) { cell, label -> cell to key(label) }.toMap(),
        musicApps = listOf(pkg("Muzyka"), pkg("Podcasty"), pkg("Audiobooki")),
        hiddenApps = emptySet(),
        brakedApps = setOf(pkg("Feed")),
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
                pkg("Muzyka") to PlayerState.Active(
                    packageName = pkg("Muzyka"),
                    title = "Nocny pociąg",
                    artist = "Lumen",
                    art = albumArt(400),
                    playback = Playback.Playing,
                    actions = setOf(Action.PlayPause, Action.Next, Action.Previous, Action.Seek),
                    durationMs = 214_000,
                    positionMs = 83_000,
                    positionUpdatedAt = SystemClock.elapsedRealtime(),
                    speed = 0f,
                ),
                pkg("Audiobooki") to PlayerState.Active(
                    packageName = pkg("Audiobooki"),
                    title = "Rozdział 7",
                    artist = "Opowieści z gór",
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
        override fun mediaAppPackages() = setOf(pkg("Muzyka"), pkg("Podcasty"), pkg("Audiobooki"))
    }

    override val settings = object : SettingsApi {
        override val settings = flowOf(demoSettings)
        override suspend fun addToHome(key: AppKey) = Unit
        override suspend fun removeFromHome(key: AppKey) = Unit
        override suspend fun moveOnHome(key: AppKey, cell: Int) = Unit
        override suspend fun setMusicApp(packageName: String, enabled: Boolean) = Unit
        override suspend fun setMusicOrder(packages: List<String>) = Unit
        override suspend fun setHidden(key: AppKey, hidden: Boolean) = Unit
        override suspend fun setBrake(packageName: String, on: Boolean) = Unit
    }

    override val usage = object : UsageApi {
        private val minutes = mapOf(
            "Feed" to (47 to 0), "Wiadomości" to (38 to 0), "Przeglądarka" to (31 to 0), "Mapy" to (22 to 41),
            "Muzyka" to (6 to 95), "Poczta" to (12 to 0), "Aparat" to (5 to 0), "Audiobooki" to (3 to 54), "Bank" to (2 to 0),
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
