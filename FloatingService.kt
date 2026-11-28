package com.example.simpfloat

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.graphics.Color
import android.view.View
import android.view.MotionEvent
import android.graphics.Typeface

class FloatingService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        if (panel == null) showPanel()
        return START_STICKY
    }

    private fun showPanel() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(235, 27, 25, 42))
            setPadding(22, 18, 22, 18)
        }
        val label = TextView(this).apply {
            text = "♫  SimpFloat\nĐang chờ SimpMusic…\nChạm để đóng"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(label)
        root.setOnClickListener { stopSelf() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 12
        }
        // Drag gesture: vertical movement along the screen edge.
        root.setOnTouchListener(object : View.OnTouchListener {
            var downY = 0f
            var startY = 0
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { downY = e.rawY; startY = params.y; return true }
                    MotionEvent.ACTION_MOVE -> {
                        params.y = startY + (e.rawY - downY).toInt()
                        wm.updateViewLayout(root, params); return true
                    }
                    MotionEvent.ACTION_UP -> return true
                }
                return false
            }
        })
        wm.addView(root, params)
        panel = root
    }

    override fun onDestroy() {
        panel?.let { runCatching { wm.removeView(it) } }
        panel = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
