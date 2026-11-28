
package com.example.simpfloat

import android.media.session.MediaController
import android.media.session.MediaSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object MusicRepository {

    private val _state = MutableStateFlow(MusicState())

    val state = _state.asStateFlow()

    private var controller: MediaController? = null

    fun update(value: MusicState) {
        _state.value = value
    }

    fun setController(value: MediaController?) {
        controller = value
    }

    fun playPause() {
        val controls = controller?.transportControls ?: return

        if (_state.value.playing) {
            controls.pause()
        } else {
            controls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }

    fun seekTo(position: Long) {
        controller?.transportControls?.seekTo(position)
    }

    fun toggleShuffle() {
        val current = controller ?: return

        val newMode = if (
            current.shuffleMode == MediaSession.SHUFFLE_MODE_ALL
        ) {
            MediaSession.SHUFFLE_MODE_NONE
        } else {
            MediaSession.SHUFFLE_MODE_ALL
        }

        current.transportControls.setShuffleMode(newMode)
    }

    fun toggleRepeat() {
        val current = controller ?: return

        val newMode = when (current.repeatMode) {
            MediaSession.REPEAT_MODE_NONE ->
                MediaSession.REPEAT_MODE_ALL

            MediaSession.REPEAT_MODE_ALL ->
                MediaSession.REPEAT_MODE_ONE

            else ->
                MediaSession.REPEAT_MODE_NONE
        }

        current.transportControls.setRepeatMode(newMode)
    }
}
