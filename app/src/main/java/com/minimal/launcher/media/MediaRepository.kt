package com.minimal.launcher.media

import com.minimal.launcher.MediaApi

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.media.MediaBrowserService
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Owns the live media sessions. Lives in the app process; MediaKeyService only grants access. */
class MediaRepository(private val context: Context) : MediaApi {
    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(context, MediaKeyService::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private val _access = MutableStateFlow<MediaAccess>(MediaAccess.Missing)
    override val access: StateFlow<MediaAccess> = _access.asStateFlow()

    private val _players = MutableStateFlow<Map<String, PlayerState.Active>>(emptyMap())
    override val players: StateFlow<Map<String, PlayerState.Active>> = _players.asStateFlow()

    private var controllers: Map<String, MediaController> = emptyMap()
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var listening = false
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { setControllers(it.orEmpty()) }

    /** Call on every resume: the user may have just toggled access in system settings. */
    fun refreshAccess() {
        val granted = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        _access.value = if (granted) MediaAccess.Granted else MediaAccess.Missing
        if (granted && !listening) {
            try {
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
                listening = true
                setControllers(sessionManager.getActiveSessions(listenerComponent))
            } catch (_: SecurityException) {
                _access.value = MediaAccess.Missing
            }
        } else if (!granted && listening) {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
            listening = false
            setControllers(emptyList())
        }
    }

    override fun accessSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listenerComponent.flattenToString())

    /** Packages that declare a media service — good default candidates for the music page. */
    override fun mediaAppPackages(): Set<String> =
        listOf(
            MediaBrowserService.SERVICE_INTERFACE,
            "androidx.media3.session.MediaSessionService",
            "androidx.media3.session.MediaLibraryService",
        ).flatMap { action ->
            context.packageManager.queryIntentServices(Intent(action), 0).map { it.serviceInfo.packageName }
        }.toSet()

    override fun send(packageName: String, action: Action, seekToMs: Long) {
        val controls = controllers[packageName]?.transportControls ?: return
        when (action) {
            Action.PlayPause ->
                if (_players.value[packageName]?.playback == Playback.Playing) controls.pause() else controls.play()
            Action.Next -> controls.skipToNext()
            Action.Previous -> controls.skipToPrevious()
            Action.Seek -> controls.seekTo(seekToMs)
        }
    }

    private fun setControllers(list: List<MediaController>) {
        callbacks.forEach { (controller, callback) -> controller.unregisterCallback(callback) }
        callbacks.clear()
        // A package can own several sessions; prefer the one that is playing.
        controllers = list.groupBy { it.packageName }.mapValues { (_, sessions) ->
            sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.first()
        }
        controllers.values.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
                override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
            }
            controller.registerCallback(callback, handler)
            callbacks[controller] = callback
        }
        publish()
    }

    private fun publish() {
        _players.value = controllers.mapValues { (pkg, controller) -> controller.toPlayer(pkg) }
    }
}

private fun MediaController.toPlayer(pkg: String): PlayerState.Active {
    val meta = metadata
    val state = playbackState
    val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    return PlayerState.Active(
        packageName = pkg,
        title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE),
        artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
        art = art?.asImageBitmap(),
        playback = when (state?.state) {
            PlaybackState.STATE_PLAYING -> Playback.Playing
            PlaybackState.STATE_PAUSED -> Playback.Paused
            PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> Playback.Buffering
            else -> Playback.Stopped
        },
        actions = actionsOf(state?.actions ?: 0L),
        durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 },
        positionMs = state?.position?.takeIf { it >= 0 },
        positionUpdatedAt = state?.lastPositionUpdateTime ?: 0L,
        speed = state?.playbackSpeed ?: 1f,
    )
}

private fun actionsOf(flags: Long): Set<Action> = buildSet {
    add(Action.PlayPause) // many players omit the flag but still honour play/pause
    if (flags and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) add(Action.Next)
    if (flags and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) add(Action.Previous)
    if (flags and PlaybackState.ACTION_SEEK_TO != 0L) add(Action.Seek)
}
