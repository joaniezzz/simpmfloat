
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
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MusicListenerService : NotificationListenerService() {

    companion object {
        private const val TARGET_PACKAGE = "com.maxrave.simpmusic"
        private const val UPDATE_INTERVAL = 500L
        private const val API = "https://api-lyrics.simpmusic.org/v1"
    }

    private var activeController: MediaController? = null
    private var sessionManager: MediaSessionManager? = null

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var lyricsJob: Job? = null
    private var lyricsKey = ""
    private var lyricsRaw = ""
    private var syncedLyrics = false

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

        sessionManager =
            getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager

        findMusicSession()

        handler.removeCallbacks(progressRunnable)
        handler.post(progressRunnable)
    }

    private fun findMusicSession() {
        try {
            val component =
                ComponentName(this, MusicListenerService::class.java)

            val sessions =
                sessionManager?.getActiveSessions(component) ?: return

            val controller =
                sessions.firstOrNull {
                    it.packageName == TARGET_PACKAGE
                }

            if (controller == null) {
                activeController?.unregisterCallback(controllerCallback)
                activeController = null
                MusicRepository.setController(null)

                lyricsJob?.cancel()
                lyricsKey = ""
                lyricsRaw = ""
                syncedLyrics = false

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

        val title =
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: "Chưa có bài hát"

        val artist =
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: "Không rõ nghệ sĩ"

        val album =
            metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""

        val videoId =
            metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_ID) ?: ""

        val artwork =
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val duration =
            metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L

        val playing =
            playback?.state == PlaybackState.STATE_PLAYING

        val position = if (playback != null) {
            val currentPosition = playback.position

            if (playing) {
                val elapsed =
                    SystemClock.elapsedRealtime() -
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

        requestLyrics(videoId, title, artist)

        val lyricsText = if (syncedLyrics) {
            getCurrentLyrics(position)
        } else {
            lyricsRaw.ifBlank {
                "Đang tìm lời bài hát..."
            }
        }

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
                lyrics = lyricsText
            )
        )
    }

    // =========================
    // LYRICS API
    // =========================

    private fun requestLyrics(
        videoId: String,
        title: String,
        artist: String
    ) {
        if (title == "Chưa có bài hát") return

        val key = "$videoId|$title|$artist"

        if (key == lyricsKey) return

        lyricsKey = key
        lyricsRaw = ""
        syncedLyrics = false

        lyricsJob?.cancel()

        lyricsJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                fetchLyrics(videoId, title, artist)
            }

            if (key != lyricsKey) return@launch

            lyricsRaw = result.first
            syncedLyrics = result.second

            updateMusic()
        }
    }

    private fun fetchLyrics(
        videoId: String,
        title: String,
        artist: String
    ): Pair<String, Boolean> {

        // Ưu tiên tìm bằng video ID
        if (videoId.isNotBlank()) {
            val directResult = runCatching {
                val encodedId = URLEncoder.encode(videoId, "UTF-8")
                val json = getJson("$API/$encodedId")
                extractLyrics(json)
            }.getOrNull()

            if (directResult != null && directResult.first.isNotBlank()) {
                return directResult
            }
        }

        // Fallback: tìm bằng tên bài hát và nghệ sĩ
        return runCatching {
            val query = URLEncoder.encode(
                "$title $artist",
                "UTF-8"
            )

            val json = getJson("$API/search?q=$query&limit=5")
            val data = json.optJSONArray("data")
                ?: return@runCatching Pair("", false)

            if (data.length() == 0) {
                return@runCatching Pair("", false)
            }

            val normalizedTitle = title.lowercase().trim()
            val normalizedArtist = artist.lowercase().trim()

            var selected = data.optJSONObject(0)

            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue

                val resultTitle =
                    item.optString("songTitle").lowercase().trim()

                val resultArtist =
                    item.optString("artistName").lowercase().trim()

                if (
                    resultTitle == normalizedTitle &&
                    (
                        normalizedArtist.isBlank() ||
                        resultArtist.contains(normalizedArtist) ||
                        normalizedArtist.contains(resultArtist)
                    )
                ) {
                    selected = item
                    break
                }
            }

            if (selected == null) {
                Pair("", false)
            } else {
                extractLyricsItem(selected)
            }

        }.getOrElse {
            Pair("", false)
        }
    }

    private fun getJson(urlString: String): JSONObject {
        val connection =
            URL(urlString).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            val responseCode = connection.responseCode

            if (responseCode !in 200..299) {
                throw Exception("HTTP $responseCode")
            }

            val body =
                connection.inputStream.bufferedReader().use {
                    it.readText()
                }

            return JSONObject(body)

        } finally {
            connection.disconnect()
        }
    }

    private fun extractLyrics(json: JSONObject): Pair<String, Boolean> {
        val data = json.optJSONArray("data")
            ?: return Pair("", false)

        if (data.length() == 0) {
            return Pair("", false)
        }

        val item = data.optJSONObject(0)
            ?: return Pair("", false)

        return extractLyricsItem(item)
    }

    private fun extractLyricsItem(
        item: JSONObject
    ): Pair<String, Boolean> {

        val synced = item.optString("syncedLyrics")
        val plain = item.optString("plainLyric")

        return if (
            synced.isNotBlank() &&
            synced != "null"
        ) {
            Pair(synced, true)
        } else if (
            plain.isNotBlank() &&
            plain != "null"
        ) {
            Pair(plain, false)
        } else {
            Pair("", false)
        }
    }

    // =========================
    // SYNCED LYRICS
    // =========================

    private fun getCurrentLyrics(position: Long): String {
        val regex =
            Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\]""")

        val lines = mutableListOf<Pair<Long, String>>()

        for (line in lyricsRaw.lines()) {
            val matches = regex.findAll(line).toList()

            if (matches.isEmpty()) continue

            val lyricText =
                line.replace(regex, "").trim()

            if (lyricText.isBlank()) continue

            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L

                val fraction =
                    match.groupValues[3].padEnd(3, '0')
                        .take(3)
                        .toLongOrNull() ?: 0L

                val timestamp =
                    minutes * 60000L +
                    seconds * 1000L +
                    fraction

                lines.add(timestamp to lyricText)
            }
        }

        if (lines.isEmpty()) {
            return lyricsRaw.ifBlank {
                "Không có lời bài hát"
            }
        }

        val sortedLines = lines.sortedBy { it.first }

        var currentIndex = sortedLines.indexOfLast {
            it.first <= position
        }

        if (currentIndex < 0) currentIndex = 0

        val start = (currentIndex - 1).coerceAtLeast(0)
        val end = (currentIndex + 1).coerceAtMost(
            sortedLines.lastIndex
        )

        return (start..end).joinToString("\n") { index ->
            val lyric = sortedLines[index].second

            if (index == currentIndex) {
                "♪ $lyric"
            } else {
                lyric
            }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()

        handler.removeCallbacks(progressRunnable)

        activeController?.unregisterCallback(controllerCallback)
        activeController = null

        lyricsJob?.cancel()

        MusicRepository.setController(null)
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)

        activeController?.unregisterCallback(controllerCallback)
        activeController = null

        lyricsJob?.cancel()
        scope.cancel()

        MusicRepository.setController(null)

        super.onDestroy()
    }
}
