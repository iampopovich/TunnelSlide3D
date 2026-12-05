package io.github.iampopovich.tunnelslide.world

import com.badlogic.gdx.math.MathUtils
import kotlin.math.cos
import kotlin.math.sin
import io.github.iampopovich.tunnelslide.GameConfig

/**
 * The bent tube as seen from the player: [SAMPLES] frames of the centre line spread evenly
 * over the view distance, relative to the player's own frame (origin at the player's depth,
 * looking down -Z), so the camera itself never moves - the tube curves away in front of it.
 *
 * Sample i (distance i * [step] ahead): [origin] = where the axis is, [axisX] / [axisY] =
 * where the cross-section's x / y axes point. A cross-section point (x, y) at that depth
 * goes to origin + axisX * x + axisY * y. MUST match bendPoint() in surface.glsl.
 *
 * The route is fixed to the tube (absolute u), while the view turns with the player, so
 * the frames are rotated by the player's angle around the tunnel: steer half a turn and a
 * bend to the left becomes a bend to the right, as in a real pipe.
 */
class RouteBend {
    val origin = FloatArray(SAMPLES * 3)
    val axisX = FloatArray(SAMPLES * 3)
    val axisY = FloatArray(SAMPLES * 3)
    val step = GameConfig.VIEW_DISTANCE / (SAMPLES - 1)
    private val k = FloatArray(2)

    fun update(route: RouteTrack, playerZ: Float, playerU: Float) {
        // View = bend space turned by -playerU around the axis (see TunnelSurface.theta).
        val phi = -playerU * TunnelSurface.TAU
        val cp = cos(phi)
        val sp = sin(phi)
        var yaw = 0f; var pitch = 0f
        var ox = 0f; var oy = 0f; var oz = 0f
        val h = step / SUBSTEPS
        for (i in 0 until SAMPLES) {
            if (i > 0) for (s in 0 until SUBSTEPS) {
                // Midpoint rule: curvature in the middle of the sub-step turns the heading.
                route.curvature(playerZ + (i - 1) * step + (s + 0.5f) * h, k)
                val yaw1 = yaw + k[0] * h
                val pitch1 = pitch + k[1] * h
                val ym = (yaw + yaw1) * 0.5f
                val pm = (pitch + pitch1) * 0.5f
                ox += sin(ym) * cos(pm) * h
                oy += sin(pm) * h
                oz -= cos(ym) * cos(pm) * h
                yaw = yaw1; pitch = pitch1
            }
            // Frame M = Ry(-yaw) * Rx(pitch) in bend space; columns for x and y.
            val cy = cos(yaw); val sy = sin(yaw)
            val cpi = cos(pitch); val spi = sin(pitch)
            val mx0 = cy; val mx1 = 0f; val mx2 = sy                     // M * (1, 0, 0)
            val my0 = -spi * sy; val my1 = cpi; val my2 = spi * cy       // M * (0, 1, 0)
            // View frame V = Rz(phi) * M * Rz(-phi): V*e_x = Rz(phi) M (cp, -sp, 0), etc.
            val j = i * 3
            rotZ(cp, sp, mx0 * cp - my0 * sp, mx1 * cp - my1 * sp, mx2 * cp - my2 * sp, axisX, j)
            rotZ(cp, sp, mx0 * sp + my0 * cp, mx1 * sp + my1 * cp, mx2 * sp + my2 * cp, axisY, j)
            rotZ(cp, sp, ox, oy, oz, origin, j)
        }
    }

    private fun rotZ(c: Float, s: Float, x: Float, y: Float, z: Float, out: FloatArray, j: Int) {
        out[j] = c * x - s * y
        out[j + 1] = s * x + c * y
        out[j + 2] = z
    }

    /** Same as bendPoint() in surface.glsl: cross-section point (x, y) at [dist] ahead. */
    fun point(x: Float, y: Float, dist: Float, out: FloatArray): FloatArray {
        if (dist <= 0f) { out[0] = x; out[1] = y; out[2] = -dist; return out }
        val f = minOf(dist / step, (SAMPLES - 1).toFloat())
        val i = minOf(f.toInt(), SAMPLES - 2)
        val t = f - i
        for (c in 0..2) {
            val a = i * 3 + c; val b = a + 3
            out[c] = MathUtils.lerp(origin[a], origin[b], t) +
                MathUtils.lerp(axisX[a], axisX[b], t) * x + MathUtils.lerp(axisY[a], axisY[b], t) * y
        }
        // Past the last sample the tube carries on straight along the last frame.
        val past = dist - (SAMPLES - 1) * step
        if (past > 0f) {
            val j = (SAMPLES - 1) * 3
            // axisX x axisY points back along the tube (identity: +Z), so subtract it.
            val fx = axisX[j + 1] * axisY[j + 2] - axisX[j + 2] * axisY[j + 1]
            val fy = axisX[j + 2] * axisY[j] - axisX[j] * axisY[j + 2]
            val fz = axisX[j] * axisY[j + 1] - axisX[j + 1] * axisY[j]
            out[0] -= fx * past; out[1] -= fy * past; out[2] -= fz * past
        }
        return out
    }

    companion object {
        /** Must match BEND_SAMPLES in surface.glsl. */
        const val SAMPLES = 24
        private const val SUBSTEPS = 4
    }
}
