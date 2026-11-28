
package com.example.simpfloat

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MusicListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {

        if (sbn.packageName != "com.maxrave.simpmusic") return

        val extras = sbn.notification.extras

        val title = extras.getCharSequence(
            Notification.EXTRA_TITLE
        )?.toString() ?: return

        val artist = extras.getCharSequence(
            Notification.EXTRA_TEXT
        )?.toString().orEmpty()

        val bitmap = extras.getParcelable(
            Notification.EXTRA_LARGE_ICON
        ) as? android.graphics.Bitmap

        MusicRepository.update(
            MusicState(
                title = title,
                artist = artist,
                packageName = sbn.packageName,
                artwork = bitmap
            )
        )
    }
}
