package com.jarvis.assistant

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

/** Tampilan UI melayang yang muncul saat Jarvis dipanggil. Butuh izin "tampil di atas aplikasi lain". */
class OverlayView(private val context: Context) {

    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: TextView? = null

    fun show(text: String) {
        if (!Settings.canDrawOverlays(context)) return
        if (view == null) {
            val tv = TextView(context).apply {
                setTextColor(Color.parseColor("#00E5FF"))
                textSize = 18f
                gravity = Gravity.CENTER
                setPadding(48, 36, 48, 36)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#E60A1624"))
                    cornerRadius = 48f
                    setStroke(3, Color.parseColor("#00E5FF"))
                }
            }
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 160
            }
            wm.addView(tv, lp)
            view = tv
        }
        view?.text = text
    }

    fun hide() {
        view?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }
        view = null
    }
}
