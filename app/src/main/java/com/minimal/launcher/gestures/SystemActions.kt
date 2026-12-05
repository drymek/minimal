package com.minimal.launcher.gestures

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context

object SystemActions {
    /** Status-bar call first (needs only a normal permission); the accessibility service as fallback. */
    @SuppressLint("WrongConstant")
    fun expandNotifications(context: Context): Boolean =
        try {
            val statusBar = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(statusBar)
            true
        } catch (_: Exception) {
            GestureService.perform(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        }

    fun lockScreen(): Boolean = GestureService.perform(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
}
