package com.example.itestsubtitle

import android.app.Service
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    companion object {
        @Volatile private var instance: OverlayService? = null
        fun update(text: String) { instance?.showText(text) }
        fun updateFinal(text: String, chinese: String = "") { instance?.showText(text, true, chinese) }
        fun updatePreview(text: String) { instance?.showText(text, false) }
        fun refreshSettings() { instance?.applySettings() }
    }

    private lateinit var wm: WindowManager
    private lateinit var caption: TextView
    private lateinit var translation: TextView
    private lateinit var panel: LinearLayout
    private lateinit var windowParams: WindowManager.LayoutParams
    @Volatile private var currentFinal = ""
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        instance = this
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(14), dp(17), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply {
                val alpha = getSharedPreferences("ui", MODE_PRIVATE).getInt("overlay_alpha", 92).coerceIn(40, 100)
                setColor(Color.argb(alpha * 255 / 100, 22, 43, 80)); cornerRadius = dp(24).toFloat(); setStroke(dp(1), 0xFF527DB5.toInt())
            }
        }
        val heading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heading.addView(TextView(this).apply {
            text = "●  iTest 听力字幕助手 · 运行中"; textSize = 15f
            setTextColor(0xFF2BE28B.toInt()); setTypeface(typeface, android.graphics.Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(TextView(this).apply {
            text = "×"; textSize = 25f; setTextColor(Color.WHITE); setPadding(dp(10), 0, dp(5), 0)
            setOnClickListener { stopSelf() }
        })
        panel.addView(heading)

        caption = TextView(this).apply {
            text = "英文字幕将在这里显示"; textSize = 21f; setTextColor(0xFFFFFFFF.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(13), 0, dp(10))
        }
        panel.addView(caption)
        val divider = android.view.View(this).apply { setBackgroundColor(0xFF465B7B.toInt()) }
        panel.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
        translation = TextView(this).apply {
            text = "中文翻译将在这里显示"; textSize = 17f; setTextColor(0xFFC2D2EB.toInt()); setPadding(0, dp(9), 0, dp(7))
        }
        panel.addView(translation)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
        actions.addView(Button(this).apply { text = "复制英文"; isAllCaps = false; setOnClickListener { SubtitleStore.copy(this@OverlayService, currentFinal) } })
        actions.addView(Button(this).apply { text = "复制全部"; isAllCaps = false; setOnClickListener { SubtitleStore.copy(this@OverlayService, SubtitleStore.get(this@OverlayService).joinToString("\n")) } })
        panel.addView(actions)
        val resize = TextView(this).apply {
            text = "拖动右下角调整大小  ◢"
            textSize = 11f
            gravity = Gravity.END
            setTextColor(0xFFB8D9FF.toInt())
            setPadding(0, dp(5), dp(2), 0)
        }
        panel.addView(resize)

        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        val presets = intArrayOf(dp(260), dp(320), dp(380))
        val initialWidth = prefs.getInt("overlay_width", presets[prefs.getInt("overlay_size", 1).coerceIn(0, 2)])
        val initialHeight = prefs.getInt("overlay_height", WindowManager.LayoutParams.WRAP_CONTENT)
        windowParams = WindowManager.LayoutParams(
            initialWidth.coerceIn(dp(220), resources.displayMetrics.widthPixels - dp(16)),
            initialHeight, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("overlay_x", dp(8)).coerceAtLeast(0)
            y = prefs.getInt("overlay_y", dp(220)).coerceAtLeast(0)
        }
        // Drag from the title row; the resize grip at bottom-right changes width and height.
        heading.setOnTouchListener(object : android.view.View.OnTouchListener {
            private var sx = 0f; private var sy = 0f; private var ix = 0; private var iy = 0
            override fun onTouch(v: android.view.View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ix=windowParams.x; iy=windowParams.y; return true }
                    MotionEvent.ACTION_MOVE -> {
                        windowParams.x=(ix + e.rawX-sx).toInt().coerceIn(0, resources.displayMetrics.widthPixels-windowParams.width)
                        windowParams.y=(iy + e.rawY-sy).toInt().coerceAtLeast(0)
                        wm.updateViewLayout(panel, windowParams); return true
                    }
                    MotionEvent.ACTION_UP -> {
                        prefs.edit().putInt("overlay_x", windowParams.x).putInt("overlay_y", windowParams.y).apply()
                        return true
                    }
                }
                return true
            }
        })
        resize.setOnTouchListener(object : android.view.View.OnTouchListener {
            private var sx=0f; private var sy=0f; private var sw=0; private var sh=0
            override fun onTouch(v: android.view.View, e: MotionEvent): Boolean {
                when(e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; sw=windowParams.width; sh=if(windowParams.height>0) windowParams.height else panel.height; return true }
                    MotionEvent.ACTION_MOVE -> {
                        windowParams.width=(sw + e.rawX-sx).toInt().coerceIn(dp(220), resources.displayMetrics.widthPixels-dp(16))
                        windowParams.height=(sh + e.rawY-sy).toInt().coerceIn(dp(130), resources.displayMetrics.heightPixels-dp(80))
                        wm.updateViewLayout(panel, windowParams); return true
                    }
                    MotionEvent.ACTION_UP -> {
                        prefs.edit().putInt("overlay_width",windowParams.width).putInt("overlay_height",windowParams.height).apply()
                        return true
                    }
                }
                return true
            }
        })
        wm.addView(panel, windowParams)
    }

    private fun showText(text: String, finalized: Boolean = false, chinese: String = "") {
        if (!::caption.isInitialized) return
        caption.post {
            caption.text = text
            if (finalized) currentFinal = text
            if (::translation.isInitialized) {
                translation.text = chinese
                translation.visibility = if (chinese.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
            }
            val prefs = getSharedPreferences("ui", MODE_PRIVATE)
            val size = prefs.getInt("font_size", 21)
            caption.textSize = size.toFloat()
            caption.setTextColor(prefs.getInt("font_color", Color.WHITE))
            if (::translation.isInitialized) translation.textSize = (size - 4).coerceAtLeast(13).toFloat()
        }
    }

    fun applySettings() {
        if (!::panel.isInitialized) return
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        val alpha = prefs.getInt("overlay_alpha", 92).coerceIn(40, 100)
        panel.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.argb(alpha * 255 / 100, 22, 43, 80)); cornerRadius = dp(24).toFloat(); setStroke(dp(1), 0xFF527DB5.toInt())
        }
        caption.textSize = prefs.getInt("font_size", 21).toFloat()
        caption.setTextColor(prefs.getInt("font_color", Color.WHITE))
    }

    override fun onDestroy() {
        instance = null
        if (::panel.isInitialized) wm.removeView(panel)
        super.onDestroy()
    }
    override fun onBind(intent: android.content.Intent?): IBinder? = null
}
