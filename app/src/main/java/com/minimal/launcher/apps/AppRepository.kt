package com.minimal.launcher.apps

import com.minimal.launcher.AppsApi

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import java.util.Locale
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Owns the list of launchable apps (all profiles) and their icons. */
class AppRepository(private val context: Context, private val scope: CoroutineScope) : AppsApi {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val icons = LruCache<String, ImageBitmap>(400)
    private val iconPx = (64 * context.resources.displayMetrics.density).toInt()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    init {
        launcherApps.registerCallback(object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
            override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
            override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
            override fun onPackagesAvailable(p: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
            override fun onPackagesUnavailable(p: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        }, Handler(Looper.getMainLooper()))
        reload()
    }

    private fun reload() {
        icons.evictAll()
        scope.launch(Dispatchers.IO) {
            val me = Process.myUserHandle()
            _apps.value = userManager.userProfiles
                .flatMap { user -> launcherApps.getActivityList(null, user) }
                .filter { it.componentName.packageName != context.packageName }
                .map { AppEntry(AppKey(it.componentName, it.user), it.label.toString(), it.user != me) }
                .sortedWith(appOrder(Locale.getDefault()))
        }
    }

    override suspend fun icon(key: AppKey): ImageBitmap? {
        icons.get(key.stableId)?.let { return it }
        return withContext(Dispatchers.IO) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(key.component)
            val info = launcherApps.resolveActivity(intent, key.user) ?: return@withContext null
            val dpi = context.resources.displayMetrics.densityDpi
            val mono = monochromeLayer(info.getIcon(dpi))
            val bitmap = if (mono == null) {
                info.getBadgedIcon(dpi).toBitmap(iconPx, iconPx)
            } else {
                val tile = monoTile(mono, iconPx)
                if (key.user == Process.myUserHandle()) tile
                else context.packageManager.getUserBadgedIcon(BitmapDrawable(context.resources, tile), key.user).toBitmap(iconPx, iconPx)
            }
            bitmap.asImageBitmap().also { icons.put(key.stableId, it) }
        }
    }

    override fun launch(key: AppKey) {
        try {
            launcherApps.startMainActivity(key.component, key.user, null, null)
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }

    override fun openAppInfo(key: AppKey) {
        launcherApps.startAppDetailsActivity(key.component, key.user, null, null)
    }

    /** Launches the personal-profile entry of a package, e.g. from a music card. */
    override fun launchPackage(packageName: String) {
        val entry = _apps.value.firstOrNull { it.packageName == packageName && !it.isWorkProfile }
        if (entry != null) launch(entry.key)
    }
}

private const val TILE_COLOR = 0xFF262626.toInt()

/** The single-colour layer apps ship for Android 13+ themed icons; null if the app has none. */
private fun monochromeLayer(icon: Drawable): Drawable? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) (icon as? AdaptiveIconDrawable)?.monochrome else null

/** White glyph on a dark rounded tile. Adaptive layers are 108dp with the middle 72dp visible, hence the 1.5x bounds. */
private fun monoTile(mono: Drawable, px: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = px * 0.28f
    canvas.drawRoundRect(0f, 0f, px.toFloat(), px.toFloat(), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TILE_COLOR })
    val glyph = mono.mutate().apply { setTint(Color.WHITE) }
    val extra = px / 4
    glyph.setBounds(-extra, -extra, px + extra, px + extra)
    glyph.draw(canvas)
    return bitmap
}
