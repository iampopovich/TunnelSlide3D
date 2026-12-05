package io.github.iampopovich.tunnelslide.render

import io.github.iampopovich.tunnelslide.GameConfig
import io.github.iampopovich.tunnelslide.debug.DebugOptions
import kotlin.test.Test
import kotlin.test.assertEquals

class CameraParamsTest {
    @Test
    fun horizontalFovGivesTheSameWidthOnAnyScreen() {
        // Square screen: both FOVs are the same.
        assertEquals(90f, CameraParams.verticalFov(90f, 1f), 1e-3f)
        // 2:1 screen, 90 degrees across: tan(v/2) = tan(45)/2.
        assertEquals(53.130f, CameraParams.verticalFov(90f, 2f), 1e-2f)
        // The old phone setup (68 deg vertical on 2340x1080) was ~111 degrees across.
        assertEquals(68f, CameraParams.verticalFov(111.2f, 2340f / 1080f), 0.2f)
    }

    @Test
    fun fovWidensWithSpeedAndOverridesApply() {
        val p = CameraParams(DebugOptions(mapOf("TS_HFOV" to "80", "TS_HFOV_MAX" to "90", "TS_CAM_H" to "1.5")))
        assertEquals(80f, p.hfov(GameConfig.START_SPEED), 1e-4f)
        assertEquals(90f, p.hfov(GameConfig.MAX_SPEED), 1e-4f)
        assertEquals(85f, p.hfov((GameConfig.START_SPEED + GameConfig.MAX_SPEED) / 2f), 1e-3f)
        assertEquals(1.5f, p.height)
    }
}
