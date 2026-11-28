
package com.example.simpfloat

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService

class MusicListenerService : NotificationListenerService() {

    companion object {
        private const val TARGET_PACKAGE = "com.maxrave.simpmusic"
        private const val UPDATE_INTERVAL = 500L
    }

    private var activeController: MediaController? = null
    private var sessionManager: MediaSessionManager? = null

    private val handler = Handler(Looper.getMainLooper())

    private val progressRunnable = object : Runnable {
        override fun run() {
            findMusicSession()
            updateMusic()
            handler.postDelayed(this, UPDATE_INTERVAL)
        }
    }

    private val controllerCallback =
        object : MediaController.Callback() {

            override fun onMetadataChanged(metadata: MediaMetadata?) {
                updateMusic()
            }

            override fun onPlaybackStateChanged(state: PlaybackState?) {
                updateMusic()
            }

            override fun onSessionDestroyed() {
                activeController?.unregisterCallback(this)
                activeController = null
                MusicRepository.setController(null)
                findMusicSession()
            }
        }

    override fun onListenerConnected() {
        super.onListenerConnected()

        sessionManager = getSystemService(
            MEDIA_SESSION_SERVICE
        ) as MediaSessionManager

        findMusicSession()

        handler.removeCallbacks(progressRunnable)
        handler.post(progressRunnable)
    }

    private fun findMusicSession() {
        try {
            val component = ComponentName(
                this,
                MusicListenerService::class.java
            )

            val sessions = sessionManager?.getActiveSessions(component)
                ?: return

            val controller = sessions.firstOrNull {
                it.packageName == TARGET_PACKAGE
            }

            if (controller == null) {
                activeController?.unregisterCallback(controllerCallback)
                activeController = null

                MusicRepository.setController(null)
                MusicRepository.update(MusicState())
                return
            }

            if (activeController?.sessionToken != controller.sessionToken) {
                activeController?.unregisterCallback(controllerCallback)

                activeController = controller
                MusicRepository.setController(controller)

                controller.registerCallback(controllerCallback)
            }

        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun updateMusic() {
        val controller = activeController ?: return

        val metadata = controller.metadata
        val playback = controller.playbackState

        val title = metadata?.getString(
            MediaMetadata.METADATA_KEY_TITLE
        ) ?: "Chưa có bài hát"

        val artist = metadata?.getString(
            MediaMetadata.METADATA_KEY_ARTIST
        ) ?: "Không rõ nghệ sĩ"

        val album = metadata?.getString(
            MediaMetadata.METADATA_KEY_ALBUM
        ) ?: ""

        val artwork =
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val duration = metadata?.getLong(
            MediaMetadata.METADATA_KEY_DURATION
        ) ?: 0L

        val playing = playback?.state == PlaybackState.STATE_PLAYING

        val position = if (playback != null) {
            val currentPosition = playback.position

            if (playing) {
                val elapsed = SystemClock.elapsedRealtime() -
                    playback.lastPositionUpdateTime

                (
                    currentPosition +
                    (elapsed * playback.playbackSpeed).toLong()
                ).coerceAtLeast(0L)
            } else {
                currentPosition.coerceAtLeast(0L)
            }
        } else {
            0L
        }

        val oldState = MusicRepository.state.value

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
                shuffle = false,
                repeatMode = 0,
                lyrics = oldState.lyrics
            )
        )
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()

        handler.removeCallbacks(progressRunnable)

        activeController?.unregisterCallback(controllerCallback)
        activeController = null

        MusicRepository.setController(null)
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)

        activeController?.unregisterCallback(controllerCallback)
        activeController = null

        MusicRepository.setController(null)

        super.onDestroy()
    }
}
