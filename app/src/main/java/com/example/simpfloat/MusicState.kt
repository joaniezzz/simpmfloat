
package com.example.simpfloat

import android.graphics.Bitmap

data class MusicState(
    val title: String = "Chưa có bài hát",
    val artist: String = "Mở SimpMusic để bắt đầu",
    val album: String = "",
    val packageName: String = "",

    val artwork: Bitmap? = null,

    val playing: Boolean = false,

    val duration: Long = 0L,
    val position: Long = 0L,

    val shuffle: Boolean = false,
    val repeatMode: Int = 0,

    val lyrics: String = "Lyrics sẽ xuất hiện tại đây"
)
