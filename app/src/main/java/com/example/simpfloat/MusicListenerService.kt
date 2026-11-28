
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

    companion object {
        private const val TARGET_PACKAGE = "com.maxrave.simpmusic"
        private const val UPDATE_INTERVAL = 500L
    }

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

        override fun onShuffleModeChanged(shuffleMode: Int) {
            updateMusic()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            updateMusic()
        }

        override fun onSessionDestroyed() {
            activeController?.unregisterCallback(this)
            activeController = null
            MusicRepository.setController(null)
            findMusicSession()
        }
    }

    private val progressUpdater = object : Runnable {
        override fun run() {
            updateMusic()
            handler.postDelayed(this, UPDATE_INTERVAL)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()

        sessionManager =
            getSystemService(MEDIA_SESSION_SERVICE)
                as MediaSessionManager

        findMusicSession()
        handler.post(progressUpdater)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn?.packageName == TARGET_PACKAGE) {
            findMusicSession()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.packageName == TARGET_PACKAGE) {
            findMusicSession()
        }
    }

    private fun findMusicSession() {

        try {
            val sessions = sessionManager.getActiveSessions(
                ComponentName(
                    this,
                    MusicListenerService::class.java
                )
            )

            val controller = sessions.firstOrNull {
                it.packageName == TARGET_PACKAGE
            }

            if (
                controller?.sessionToken ==
                activeController?.sessionToken
            ) {
                updateMusic()
                return
            }

            activeController?.unregisterCallback(callback)

            activeController = controller

            MusicRepository.setController(controller)

            controller?.registerCallback(callback, handler)

            updateMusic()

        } catch (e: SecurityException) {
            activeController?.unregisterCallback(callback)
            activeController = null

            MusicRepository.setController(null)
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
            metadata?.getString(
                MediaMetadata.METADATA_KEY_TITLE
            ) ?: metadata?.getString(
                MediaMetadata.METADATA_KEY_DISPLAY_TITLE
            ) ?: "Không rõ tên bài hát"

        val artist =
            metadata?.getString(
                MediaMetadata.METADATA_KEY_ARTIST
            ) ?: metadata?.getString(
                MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE
            ) ?: "Không rõ nghệ sĩ"

        val album =
            metadata?.getString(
                MediaMetadata.METADATA_KEY_ALBUM
            ) ?: ""

        val artwork =
            metadata?.getBitmap(
                MediaMetadata.METADATA_KEY_ALBUM_ART
            ) ?: metadata?.getBitmap(
                MediaMetadata.METADATA_KEY_ART
            ) ?: metadata?.getBitmap(
                MediaMetadata.METADATA_KEY_DISPLAY_ICON
            )

        val duration =
            metadata?.getLong(
                MediaMetadata.METADATA_KEY_DURATION
            ) ?: 0L

        val playing =
            playback?.state == PlaybackState.STATE_PLAYING

        var position = playback?.position ?: 0L

        if (
            playing &&
            playback != null &&
            playback.lastPositionUpdateTime > 0L
        ) {
            val elapsed =
                SystemClock.elapsedRealtime() -
                playback.lastPositionUpdateTime

            position += (
                elapsed * playback.playbackSpeed
            ).toLong()
        }

        position = if (duration > 0L) {
            position.coerceIn(0L, duration)
        } else {
            position.coerceAtLeast(0L)
        }

        val shuffle =
            controller.shuffleMode ==
            MediaSession.SHUFFLE_MODE_ALL

        val repeatMode = controller.repeatMode

        val oldLyrics =
            MusicRepository.state.value.lyrics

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

    override fun onListenerDisconnected() {
        handler.removeCallbacks(progressUpdater)

        activeController?.unregisterCallback(callback)
        activeController = null

        MusicRepository.setController(null)

        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressUpdater)

        activeController?.unregisterCallback(callback)
        activeController = null

        MusicRepository.setController(null)

        super.onDestroy()
    }
}
