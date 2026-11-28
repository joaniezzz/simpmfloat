
package com.example.simpfloat

import android.graphics.Bitmap

data class MusicState(
    val title: String = "Chưa có bài hát",
    val artist: String = "Mở SimpMusic để bắt đầu",
    val packageName: String = "",
    val artwork: Bitmap? = null,
    val playing: Boolean = false,
    val lyrics: String =
        "Lời bài hát sẽ xuất hiện ở đây khi có nguồn lời phù hợp."
)
