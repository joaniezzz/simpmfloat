
package com.example.simpfloat

import android.media.session.MediaController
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

    // Shuffle và Repeat tạm thời chưa được hỗ trợ
    // bởi MediaController API đang sử dụng.
    fun toggleShuffle() {
        // Chờ tích hợp API phù hợp.
    }

    fun toggleRepeat() {
        // Chờ tích hợp API phù hợp.
    }
}
