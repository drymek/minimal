package com.minimal.launcher.media

import android.service.notification.NotificationListenerService

/** Intentionally empty: being an enabled notification listener is what unlocks MediaSessionManager.getActiveSessions. */
class MediaKeyService : NotificationListenerService()
