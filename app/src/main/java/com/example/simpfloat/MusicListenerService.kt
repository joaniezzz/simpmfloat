
package com.example.simpfloat

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MusicListenerService : NotificationListenerService() {

    private val targetPackage = "com.maxrave.simpmusic"

    private lateinit var sessionManager: MediaSessionManager

    private var activeController: MediaController? = null

    private val handler = Handler(Looper.getMainLooper())

    private val callback = object : MediaController.Callback() {

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateMusic()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateMusic()
        }

        override fun onSessionDestroyed() {
            activeController = null
            findMusicSession()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()

        sessionManager =
            getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager

        findMusicSession()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        findMusicSession()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        findMusicSession()
    }

    private fun findMusicSession() {
        try {
            val sessions = sessionManager.getActiveSessions(
                ComponentName(this, MusicListenerService::class.java)
            )

            val controller = sessions.firstOrNull {
                it.packageName == targetPackage
            }

            if (controller?.sessionToken == activeController?.sessionToken) {
                updateMusic()
                return
            }

            activeController?.unregisterCallback(callback)

            activeController = controller

            activeController?.registerCallback(callback, handler)

            updateMusic()

        } catch (e: SecurityException) {
            MusicRepository.update(MusicState())
        }
    }

    private fun updateMusic() {
        val controller = activeController

        if (controller == null) {
            MusicRepository.update(MusicState())
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState

        val title =
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "Không rõ tên bài hát"

        val artist =
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?: "Không rõ nghệ sĩ"

        val artwork =
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val playing =
            playback?.state == PlaybackState.STATE_PLAYING

        val oldLyrics = MusicRepository.state.value.lyrics

        MusicRepository.update(
            MusicState(
                title = title,
                artist = artist,
                packageName = controller.packageName,
                artwork = artwork,
                playing = playing,
                lyrics = oldLyrics
            )
        )
    }

    override fun onDestroy() {
        activeController?.unregisterCallback(callback)
        activeController = null
        super.onDestroy()
    }
}
