package com.minimal.launcher.media

import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap

enum class Playback { Playing, Paused, Buffering, Stopped }

enum class Action { PlayPause, Next, Previous, Seek }

sealed interface MediaAccess {
    data object Granted : MediaAccess
    data object Missing : MediaAccess
}

sealed interface PlayerState {
    val packageName: String

    data class Active(
        override val packageName: String,
        val title: String?,
        val artist: String?,
        val art: ImageBitmap?,
        val playback: Playback,
        val actions: Set<Action>,
        val durationMs: Long?,
        // PlaybackState reports position at a point in time; the UI extrapolates from it.
        val positionMs: Long?,
        val positionUpdatedAt: Long,
        val speed: Float,
    ) : PlayerState {
        fun positionNow(): Long? {
            val base = positionMs ?: return null
            val elapsed = if (playback == Playback.Playing) ((SystemClock.elapsedRealtime() - positionUpdatedAt) * speed).toLong() else 0L
            val pos = base + elapsed
            return if (durationMs != null && durationMs > 0) pos.coerceIn(0, durationMs) else pos.coerceAtLeast(0)
        }
    }

    /** Allowed app with no live session — rendered as an "Open" card. */
    data class Idle(override val packageName: String) : PlayerState
}

/** One card per allowed package, in the user's order; live session if there is one. */
fun musicCards(allowed: List<String>, players: Map<String, PlayerState.Active>): List<PlayerState> =
    allowed.map { players[it] ?: PlayerState.Idle(it) }
