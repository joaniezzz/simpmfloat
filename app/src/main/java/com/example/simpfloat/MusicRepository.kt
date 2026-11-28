
package com.example.simpfloat

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object MusicRepository {

    private val _state = MutableStateFlow(MusicState())

    val state = _state.asStateFlow()

    fun update(value: MusicState) {
        _state.value = value
    }
}
