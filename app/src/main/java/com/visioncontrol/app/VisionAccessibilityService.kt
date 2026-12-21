package com.visioncontrol.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent

class VisionAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: VisionAccessibilityService? = null
            private set

        @Volatile
        var lastActionLabel: String = "Idle"

        var onActionListener: ((String) -> Unit)? = null

        fun isConnected(): Boolean = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
    }

    fun executeAt(action: EyeGestureEngine.BlinkAction, x: Float, y: Float) {
        when (action) {
            EyeGestureEngine.BlinkAction.CLICK_AT_CURSOR -> performTapAt(x, y)
            EyeGestureEngine.BlinkAction.SCROLL_DOWN -> performScrollDown()
            EyeGestureEngine.BlinkAction.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
        }
        lastActionLabel = action.label
        onActionListener?.invoke(action.label)
    }

    private fun performTapAt(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun performScrollDown() {
        val metrics: DisplayMetrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val path = Path().apply {
            moveTo(x, metrics.heightPixels * 0.72f)
            lineTo(x, metrics.heightPixels * 0.28f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 220L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }
}
