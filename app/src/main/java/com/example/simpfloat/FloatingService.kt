
package com.example.simpfloat

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*
import kotlinx.coroutines.*

class FloatingService : Service() {

    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null

    private lateinit var songView: TextView
    private lateinit var artistView: TextView
    private lateinit var lyricsView: TextView
    private lateinit var artworkView: ImageView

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

        if (panel == null) showPanel()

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

    private fun showPanel() {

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

        val handle = TextView(this).apply {
            text = "━━━━  SIMPFLOAT"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(10))
        }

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
            LinearLayout.LayoutParams(dp(64), dp(64))
        )

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        songView = TextView(this).apply {
            text = "Đang chờ SimpMusic..."
            textSize = 14f
            setTextColor(Color.WHITE)
            maxLines = 2
        }

        artistView = TextView(this).apply {
            text = "Chưa có nghệ sĩ"
            textSize = 12f
            setTextColor(Color.LTGRAY)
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

        lyricsView = TextView(this).apply {
            text = "Lyrics sẽ xuất hiện tại đây"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(14), 0, dp(8))
            maxLines = 3
        }

        val close = TextView(this).apply {
            text = "× Đóng trình phát"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, 0)
            setOnClickListener { stopSelf() }
        }

        root.addView(handle)
        root.addView(content)
        root.addView(lyricsView)
        root.addView(close)

        val params = WindowManager.LayoutParams(
            dp(290),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(8)
        }

        var downY = 0f
        var startY = 0

        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    startY = params.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.y =
                        startY + (event.rawY - downY).toInt()

                    wm.updateViewLayout(root, params)
                    true
                }

                else -> true
            }
        }

        wm.addView(root, params)
        panel = root
    }

    private fun updatePanel(state: MusicState) {

        if (panel == null) return

        songView.text = state.title
        artistView.text = state.artist
        lyricsView.text = state.lyrics

        state.artwork?.let { bitmap ->
            artworkView.setImageBitmap(bitmap)

            val color = bitmap.getPixel(
                bitmap.width / 2,
                bitmap.height / 2
            )

            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)

            val dark = Color.rgb(
                (r * 0.35).toInt(),
                (g * 0.35).toInt(),
                (b * 0.35).toInt()
            )

            panel?.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(color, dark)
            ).apply {
                cornerRadius = dp(22).toFloat()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()

        panel?.let {
            runCatching { wm.removeView(it) }
        }

        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
