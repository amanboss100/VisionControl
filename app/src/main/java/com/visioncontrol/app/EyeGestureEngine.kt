package com.visioncontrol.app

import com.google.mlkit.vision.face.Face

/**
 * Low-latency eye-cursor smoothing & 1 / 2 / 3 blink command engine.
 */
class EyeGestureEngine {

    enum class BlinkAction(val label: String) {
        CLICK_AT_CURSOR("Click @ Cursor (1 Blink)"),
        SCROLL_DOWN("Scroll Down (2 Blinks)"),
        BACK("Back (3 Blinks)")
    }

    data class FrameOutput(
        val normX: Float,
        val normY: Float,
        val action: BlinkAction?
    )

    // Smoothed normalized cursor position [0f..1f]
    private var smoothX = 0.5f
    private var smoothY = 0.5f
    private val smoothAlpha = 0.28f // Fast response with low jitter

    // Blink state machine
    private val eyeClosedThreshold = 0.28f
    private var eyesWereClosed = false
    private var blinkCount = 0
    private var lastBlinkMs = 0L
    private val blinkGapWindowMs = 420L // Tight low-latency multi-blink window
    private var lastActionMs = 0L
    private val actionCooldownMs = 350L

    fun processFace(face: Face, nowMs: Long = System.currentTimeMillis()): FrameOutput {
        // 1. Update smooth cursor position using subtle mirrored Euler angles
        val yaw = face.headEulerAngleY   // positive when looking left on front camera
        val pitch = face.headEulerAngleX // positive when tilting up

        // Map ±14° yaw and ±10° pitch to full screen [0..1]
        val targetX = (0.5f - (yaw / 28f)).coerceIn(0.03f, 0.97f)
        val targetY = (0.5f - (pitch / 20f)).coerceIn(0.03f, 0.97f)

        smoothX += (targetX - smoothX) * smoothAlpha
        smoothY += (targetY - smoothY) * smoothAlpha

        // 2. Detect intentional blinks (both eyes closed)
        val leftOpen = face.leftEyeOpenProbability
        val rightOpen = face.rightEyeOpenProbability
        if (leftOpen != null && rightOpen != null) {
            val bothClosed = leftOpen < eyeClosedThreshold && rightOpen < eyeClosedThreshold
            if (bothClosed && !eyesWereClosed) {
                eyesWereClosed = true
                if (nowMs - lastBlinkMs <= blinkGapWindowMs) {
                    blinkCount++
                } else {
                    blinkCount = 1
                }
                lastBlinkMs = nowMs
            } else if (!bothClosed) {
                eyesWereClosed = false
            }
        }

        // 3. Fire blink command once window settles
        var action: BlinkAction? = null
        if (blinkCount > 0 && !eyesWereClosed && (nowMs - lastBlinkMs) > blinkGapWindowMs) {
            if ((nowMs - lastActionMs) >= actionCooldownMs) {
                action = when (blinkCount) {
                    1 -> BlinkAction.CLICK_AT_CURSOR
                    2 -> BlinkAction.SCROLL_DOWN
                    else -> BlinkAction.BACK
                }
                lastActionMs = nowMs
            }
            blinkCount = 0
        }

        return FrameOutput(smoothX, smoothY, action)
    }
}
