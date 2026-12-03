package com.raccoon.plushie.music

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Exists only so Android lets Save Room see which music session is playing
 * (MediaSessionManager.getActiveSessions needs an enabled listener).
 * It deliberately ignores every notification: nothing is read, kept or sent.
 */
class MediaListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) = Unit
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = Unit
}
