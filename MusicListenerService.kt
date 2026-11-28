package com.example.simpfloat

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Reads media-style notifications. This is a reliable fallback when an app's
 * MediaSession is not directly exposed to this companion app.
 */
class MusicListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != " com.maxrave.simpmusic".trim()) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val playing = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val bitmap = extras.getParcelable(Notification.EXTRA_LARGE_ICON) as? android.graphics.Bitmap
        MusicRepository.update(
            MusicState(
                title = title,
                artist = artist,
                packageName = sbn.packageName,
                artwork = bitmap,
                playing = playing
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == " com.maxrave.simpmusic".trim()) {
            MusicRepository.update(MusicState())
        }
    }
}
