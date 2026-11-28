
package com.example.simpfloat

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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

    private val progressUpdater = object : Runnable {
        override fun run() {
            updateMusic()
            handler.postDelayed(this, 500)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()

        sessionManager =
            getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager

        findMusicSession()
        handler.post(progressUpdater)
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

            MusicRepository.setController(controller)

            activeController?.registerCallback(callback, handler)
            updateMusic()

        } catch (e: SecurityException) {
            MusicRepository.update(MusicState())
        }
    }

    private fun updateMusic() {

        val controller = activeController ?: run {
            MusicRepository.update(MusicState())
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState

        val title =
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(
                    MediaMetadata.METADATA_KEY_DISPLAY_TITLE
                )
                ?: "Không rõ tên bài hát"

        val artist =
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(
                    MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE
                )
                ?: "Không rõ nghệ sĩ"

        val album =
            metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
                ?: ""

        val artwork =
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(
                    MediaMetadata.METADATA_KEY_DISPLAY_ICON
                )

        val duration =
            metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)
                ?: 0L

        val playing =
            playback?.state == PlaybackState.STATE_PLAYING

        var position = playback?.position ?: 0L

        if (playing && playback != null) {
            val elapsed = SystemClock.elapsedRealtime() -
                playback.lastPositionUpdateTime

            position += (elapsed * playback.playbackSpeed).toLong()
        }

        if (duration > 0L) {
            position = position.coerceIn(0L, duration)
        } else {
            position = position.coerceAtLeast(0L)
        }

        val shuffle =
            controller.shuffleMode == MediaSession.SHUFFLE_MODE_ALL

        val repeatMode = controller.repeatMode

        val oldLyrics = MusicRepository.state.value.lyrics

        MusicRepository.update(
            MusicState(
                title = title,
                artist = artist,
                album = album,
                packageName = controller.packageName,
                artwork = artwork,
                playing = playing,
                duration = duration,
                position = position,
                shuffle = shuffle,
                repeatMode = repeatMode,
                lyrics = oldLyrics
            )
        )
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressUpdater)
        activeController?.unregisterCallback(callback)
        activeController = null
        super.onDestroy()
    }
}
