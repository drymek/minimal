package com.minimal.launcher.gestures

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Only used for global actions (lock screen, notifications) that Android reserves for
 * accessibility services. It reads no window content and ignores every event.
 */
class GestureService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        @Volatile private var instance: GestureService? = null

        /** False when the user hasn't enabled the service. */
        fun perform(action: Int): Boolean = instance?.performGlobalAction(action) ?: false
    }
}
