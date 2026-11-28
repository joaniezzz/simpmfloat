
package com.example.simpfloat

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import kotlinx.coroutines.*

class FloatingService : Service() {

    private lateinit var wm: WindowManager
    private var panel: View? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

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

        if (panel == null) {
            showPanel()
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

        val notification = Notification.Builder(this, channelId)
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
            setPadding(20, 16, 20, 16)

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(40, 35, 75),
                    Color.rgb(18, 22, 42)
                )
            ).apply {
                cornerRadius = 32f
            }
        }

        val title = TextView(this).apply {
            text = "♫ SimpFloat"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }

        val song = TextView(this).apply {
            text = "Đang chờ SimpMusic..."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 12, 0, 4)
        }

        val artist = TextView(this).apply {
            text = "Mở SimpMusic để phát nhạc"
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }

        val lyrics = TextView(this).apply {
            text = "Lyrics sẽ hiển thị tại đây"
            textSize = 12f
            setTextColor(Color.rgb(190, 180, 255))
            setPadding(0, 12, 0, 8)
        }

        val close = TextView(this).apply {
            text = "Thu gọn / Đóng"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 0)
            setOnClickListener {
                stopSelf()
            }
        }

        root.addView(title)
        root.addView(song)
        root.addView(artist)
        root.addView(lyrics)
        root.addView(close)

        val params = WindowManager.LayoutParams(
            270,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 10
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0

        root.setOnTouchListener { view, event ->

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = startX -
                        (event.rawX - downX).toInt()

                    params.y = startY +
                        (event.rawY - downY).toInt()

                    wm.updateViewLayout(view, params)
                    true
                }

                else -> true
            }
        }

        wm.addView(root, params)
        panel = root
    }

    private fun updatePanel(state: MusicState) {
        // Metadata will be connected to the expanded UI
        // in the next integration step.
    }

    override fun onDestroy() {
        scope.cancel()

        panel?.let {
            runCatching {
                wm.removeView(it)
            }
        }

        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
