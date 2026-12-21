package com.visioncontrol.app

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager

/**
 * Draws and moves a small translucent mouse-size cursor across the entire screen.
 */
class CursorOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cursorView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val cursorSizePx = (18 * context.resources.displayMetrics.density).toInt()

    var currentX: Float = 0f
        private set
    var currentY: Float = 0f
        private set

    fun show() {
        mainHandler.post {
            if (cursorView != null) return@post
            val metrics: DisplayMetrics = context.resources.displayMetrics
            currentX = metrics.widthPixels * 0.5f
            currentY = metrics.heightPixels * 0.5f

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                cursorSizePx,
                cursorSizePx,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (currentX - cursorSizePx / 2f).toInt()
                y = (currentY - cursorSizePx / 2f).toInt()
            }

            val view = View(context).apply {
                setBackgroundResource(R.drawable.bg_cursor_dot)
                elevation = 20f
            }

            try {
                windowManager.addView(view, params)
                cursorView = view
                layoutParams = params
            } catch (_: Exception) {
                cursorView = null
            }
        }
    }

    fun updateNormalized(normX: Float, normY: Float) {
        val metrics = context.resources.displayMetrics
        val targetX = normX * metrics.widthPixels
        val targetY = normY * metrics.heightPixels
        currentX = targetX
        currentY = targetY

        mainHandler.post {
            val view = cursorView ?: return@post
            val params = layoutParams ?: return@post
            params.x = (targetX - cursorSizePx / 2f).toInt()
            params.y = (targetY - cursorSizePx / 2f).toInt()
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {
            }
        }
    }

    fun flashClick() {
        mainHandler.post {
            val view = cursorView ?: return@post
            view.setBackgroundResource(R.drawable.bg_cursor_click)
            view.animate().scaleX(1.6f).scaleY(1.6f).setDuration(90L).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                view.setBackgroundResource(R.drawable.bg_cursor_dot)
            }.start()
        }
    }

    fun hide() {
        mainHandler.post {
            val view = cursorView ?: return@post
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
            cursorView = null
            layoutParams = null
        }
    }
}
