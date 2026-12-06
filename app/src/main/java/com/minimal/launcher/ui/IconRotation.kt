package com.minimal.launcher.ui

import android.content.Context
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/*
 * The launcher stays portrait; when the phone is turned sideways, each home icon turns upright instead.
 */

/**
 * Icon angle (clockwise, degrees) for a sensor reading of how far the phone is turned clockwise, or null
 * between positions, so a tilt near 45° doesn't flicker. Upside down is ignored, as phones don't rotate there.
 */
fun iconAngleFor(degrees: Int): Float? = when (degrees) {
    in 0..30, in 330..359 -> 0f
    in 60..120 -> -90f
    in 240..300 -> 90f
    else -> null
}

/** Animated icon angle following the phone, only while the launcher is resumed and auto-rotate is on. */
@Composable
fun rememberIconRotation(): State<Float> {
    val context = LocalContext.current
    var target by remember { mutableFloatStateOf(0f) }
    LifecycleResumeEffect(context) {
        var snapped: Float? = null
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(degrees: Int) {
                if (degrees == ORIENTATION_UNKNOWN) return // flat on a table
                val angle = iconAngleFor(degrees) ?: return
                if (angle == snapped) return
                snapped = angle
                target = if (autoRotate(context)) angle else 0f
            }
        }
        listener.enable()
        onPauseOrDispose { listener.disable() }
    }
    return animateFloatAsState(target, label = "iconRotation")
}

private fun autoRotate(context: Context): Boolean =
    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
