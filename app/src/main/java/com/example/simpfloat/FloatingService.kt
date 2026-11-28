
package com.example.simpfloat

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*
import kotlinx.coroutines.*

class FloatingService : Service() {

    private lateinit var wm: WindowManager

    private var bubbleView: TextView? = null
    private var panelView: LinearLayout? = null

    private var currentParams: WindowManager.LayoutParams? = null
    private var expanded = false

    private lateinit var songView: TextView
    private lateinit var artistView: TextView
    private lateinit var lyricsView: TextView
    private lateinit var artworkView: ImageView
    private lateinit var playButton: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var timeView: TextView

    private var userSeeking = false

    private val scope =
        CoroutineScope(Dispatchers.Main + SupervisorJob())

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotification()

        scope.launch {
            MusicRepository.state.collect { state ->
                updatePanel(state)
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (bubbleView == null && panelView == null) {
            showBubble()
        }

        return START_STICKY
    }

    private fun createNotification() {
        val channelId = "simpfloat_service"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "SimpFloat",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val notification =
            Notification.Builder(this, channelId)
                .setContentTitle("SimpFloat đang hoạt động")
                .setContentText("Floating Music Player")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(true)
                .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                1,
                notification,
                android.content.pm.ServiceInfo
                    .FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(1, notification)
        }
    }

    private fun createParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(6)
            y = 0
        }
    }

    // =========================
    // MINI FLOATING PILL
    // =========================

    private fun showBubble() {
        removeCurrentView()

        val bubble = TextView(this).apply {
            text = "♫  MUSIC"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(12))

            background = GradientDrawable().apply {
                setColor(Color.rgb(35, 35, 48))
                cornerRadius = dp(30).toFloat()
                setStroke(dp(1), Color.rgb(100, 95, 140))
            }
        }

        val params = createParams()

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragged = false

        bubble.setOnTouchListener { _, event ->
            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragged = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY

                    if (kotlin.math.abs(dx) > dp(5) ||
                        kotlin.math.abs(dy) > dp(5)) {
                        dragged = true
                    }

                    if (dragged) {
                        params.x = startX - dx.toInt()
                        params.y = startY + dy.toInt()

                        runCatching {
                            wm.updateViewLayout(bubble, params)
                        }
                    }

                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!dragged) {
                        showExpanded()
                    }
                    true
                }

                else -> true
            }
        }

        wm.addView(bubble, params)

        bubbleView = bubble
        currentParams = params
        expanded = false
    }

    // =========================
    // EXPANDED MUSIC PLAYER
    // =========================

    private fun showExpanded() {
        removeCurrentView()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(45, 40, 85),
                    Color.rgb(15, 18, 35)
                )
            ).apply {
                cornerRadius = dp(22).toFloat()
            }
        }

        // HEADER

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val handle = TextView(this).apply {
            text = "━━━━  SIMPFLOAT"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(12))
        }

        val collapse = TextView(this).apply {
            text = "−"
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(4), dp(8))
            setOnClickListener {
                showBubble()
            }
        }

        header.addView(
            handle,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        header.addView(collapse)

        // ALBUM ART AND SONG INFO

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        artworkView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.DKGRAY)
        }

        content.addView(
            artworkView,
            LinearLayout.LayoutParams(dp(76), dp(76))
        )

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        songView = TextView(this).apply {
            text = "Đang chờ SimpMusic..."
            textSize = 15f
            setTextColor(Color.WHITE)
            maxLines = 2
        }

        artistView = TextView(this).apply {
            text = "Chưa có nghệ sĩ"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(5), 0, 0)
        }

        info.addView(songView)
        info.addView(artistView)

        content.addView(
            info,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        // PROGRESS

        timeView = TextView(this).apply {
            text = "00:00 / 00:00"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(12), 0, 0)
        }

        seekBar = SeekBar(this).apply {
            max = 1000

            setOnSeekBarChangeListener(
                object : SeekBar.OnSeekBarChangeListener {

                    override fun onStartTrackingTouch(
                        seekBar: SeekBar
                    ) {
                        userSeeking = true
                    }

                    override fun onProgressChanged(
                        seekBar: SeekBar,
                        progress: Int,
                        fromUser: Boolean
                    ) {
                        if (fromUser) {
                            val duration =
                                MusicRepository.state.value.duration

                            val position =
                                duration * progress / 1000L

                            timeView.text =
                                "${formatTime(position)} / " +
                                formatTime(duration)
                        }
                    }

                    override fun onStopTrackingTouch(
                        seekBar: SeekBar
                    ) {
                        val duration =
                            MusicRepository.state.value.duration

                        val position =
                            duration * seekBar.progress / 1000L

                        MusicRepository.seekTo(position)
                        userSeeking = false
                    }
                }
            )
        }

        // PLAYBACK CONTROLS

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }

        val previousButton = createButton("|◀") {
            MusicRepository.previous()
        }

        playButton = createButton("▶") {
            MusicRepository.playPause()
        }

        val nextButton = createButton("▶|") {
            MusicRepository.next()
        }

        controls.addView(previousButton)
        controls.addView(playButton)
        controls.addView(nextButton)

        // LYRICS

        val lyricsTitle = TextView(this).apply {
            text = "LYRICS"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(5))
        }

        lyricsView = TextView(this).apply {
            text = "Chưa có lời bài hát"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(4), 0, dp(8))
            maxLines = 4
        }

        // CLOSE BUTTON

        val close = TextView(this).apply {
            text = "×  Đóng SimpFloat"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)

            setOnClickListener {
                stopSelf()
            }
        }

        root.addView(header)
        root.addView(content)
        root.addView(timeView)
        root.addView(seekBar)
        root.addView(controls)
        root.addView(lyricsTitle)
        root.addView(lyricsView)
        root.addView(close)

        val params = createParams().apply {
            width = dp(300)
            height = WindowManager.LayoutParams.WRAP_CONTENT
        }

        // DRAG HEADER

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0

        handle.setOnTouchListener { _, event ->
            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x =
                        startX - (event.rawX - downX).toInt()

                    params.y =
                        startY + (event.rawY - downY).toInt()

                    runCatching {
                        wm.updateViewLayout(root, params)
                    }

                    true
                }

                else -> true
            }
        }

        wm.addView(root, params)

        panelView = root
        currentParams = params
        expanded = true

        updatePanel(MusicRepository.state.value)
    }

    // =========================
    // UI HELPERS
    // =========================

    private fun createButton(
        label: String,
        action: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER

            background = GradientDrawable().apply {
                setColor(Color.argb(45, 255, 255, 255))
                cornerRadius = dp(30).toFloat()
            }

            setPadding(dp(16), dp(10), dp(16), dp(10))

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            params.setMargins(dp(6), 0, dp(6), 0)
            layoutParams = params

            setOnClickListener {
                action()
            }
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return "%02d:%02d".format(minutes, seconds)
    }

    private fun updatePanel(state: MusicState) {
        val bubble = bubbleView

        if (bubble != null) {
            bubble.text = if (state.playing) {
                "♫  PLAYING"
            } else {
                "♫  MUSIC"
            }
        }

        if (!expanded || panelView == null) return

        songView.text = state.title
        artistView.text = state.artist
        lyricsView.text = state.lyrics

        playButton.text = if (state.playing) "Ⅱ" else "▶"

        artworkView.setImageBitmap(state.artwork)

        val duration = state.duration.coerceAtLeast(0L)
        val position = state.position.coerceIn(0L, duration)

        if (!userSeeking) {
            seekBar.progress =
                if (duration > 0L) {
                    ((position * 1000L) / duration).toInt()
                } else {
                    0
                }

            timeView.text =
                "${formatTime(position)} / ${formatTime(duration)}"
        }

        state.artwork?.let { bitmap ->
            if (bitmap.width > 0 && bitmap.height > 0) {
                val color = runCatching {
                    bitmap.getPixel(
                        bitmap.width / 2,
                        bitmap.height / 2
                    )
                }.getOrDefault(Color.rgb(45, 40, 85))

                val dark = Color.rgb(
                    (Color.red(color) * 0.35).toInt(),
                    (Color.green(color) * 0.35).toInt(),
                    (Color.blue(color) * 0.35).toInt()
                )

                panelView?.background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(color, dark)
                ).apply {
                    cornerRadius = dp(22).toFloat()
                }
            }
        }
    }

    // =========================
    // WINDOW MANAGEMENT
    // =========================

    private fun removeCurrentView() {
        bubbleView?.let {
            runCatching { wm.removeView(it) }
        }

        panelView?.let {
            runCatching { wm.removeView(it) }
        }

        bubbleView = null
        panelView = null
        currentParams = null
    }

    override fun onDestroy() {
        scope.cancel()
        removeCurrentView()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
