package io.github.iampopovich.tunnelslide.render

import io.github.iampopovich.tunnelslide.GameConfig
import io.github.iampopovich.tunnelslide.debug.DebugOptions
import kotlin.math.atan
import kotlin.math.tan

/**
 * Camera framing. The field of view is fixed HORIZONTALLY: a wide phone screen must not turn
 * the tube into a fish-eye cave (libGDX takes a vertical FOV, so on 19.5:9 a "68 degree"
 * camera was really 111 degrees across). Dev overrides: TS_HFOV, TS_HFOV_MAX, TS_CAM_H,
 * TS_PITCH (degrees, negative = down).
 */
class CameraParams(debug: DebugOptions = DebugOptions.NONE) {
    val height = debug.float("TS_CAM_H") ?: GameConfig.CAMERA_HEIGHT
    val pitchDeg = debug.float("TS_PITCH") ?: GameConfig.CAMERA_PITCH
    val hfovStart = debug.float("TS_HFOV") ?: GameConfig.HFOV_START
    val hfovMax = maxOf(hfovStart, debug.float("TS_HFOV_MAX") ?: GameConfig.HFOV_MAX)

    /** Horizontal FOV at [speed]: widens from the start value to the max at top speed. */
    fun hfov(speed: Float): Float {
        val k = ((speed - GameConfig.START_SPEED) / (GameConfig.MAX_SPEED - GameConfig.START_SPEED)).coerceIn(0f, 1f)
        return hfovStart + (hfovMax - hfovStart) * k
    }

    companion object {
        /** Vertical FOV (what libGDX wants) for a horizontal FOV on a screen of [aspect] = w / h. */
        fun verticalFov(hfovDeg: Float, aspect: Float): Float {
            val h = Math.toRadians(hfovDeg.toDouble())
            return Math.toDegrees(2.0 * atan(tan(h / 2.0) / aspect)).toFloat()
        }

        private fun DebugOptions.float(key: String) = this[key]?.toFloatOrNull()
    }
}
