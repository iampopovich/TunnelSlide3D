package io.github.iampopovich.tunnelslide.world

import com.badlogic.gdx.math.MathUtils
import io.github.iampopovich.tunnelslide.GameConfig

enum class ObstacleKind(
    /** Moves over time: the route must be checked at the moment the player gets there. */
    val moving: Boolean = false,
) {
    /** Static block standing on the surface. */
    BLOCK,
    /** Full-span pillar: in the tube it crosses the axis and also blocks the opposite side. */
    PILLAR,
    /** "Tick-tock" cube: every tick it rests, then rolls one lane over its bottom edge. */
    ROLLER(moving = true),
    /**
     * Crosser: a cube that flies straight across the tube, through the axis, from its home
     * spot to the diametrically opposite one and back. Dangerous only while it is low over
     * either end; in mid-flight it passes high above the player.
     */
    CROSSER(moving = true),
}

/**
 * An obstacle lying on the tunnel surface, in tunnel coordinates.
 * [u] is the centre across the tunnel (absolute, [0, 1)); for a roller it is the centre of
 * its home lane. [z] is the near edge.
 *
 * Rollers move in one of two ways:
 * - [sweepLanes] == 0: around the whole circumference in direction [dir], one lane per tick;
 * - [sweepLanes] >= 2: back and forth over that many lanes starting at home (on the flat:
 *   from edge to edge).
 * [phase] shifts the roller's clock by a number of ticks.
 */
class Obstacle(
    val u: Float,
    val halfWidth: Float,
    val z: Float,
    val length: Float,
    val height: Float,
    val colorIndex: Int,
    val kind: ObstacleKind = ObstacleKind.BLOCK,
    val phase: Float = 0f,
    val dir: Int = 1,
    val sweepLanes: Int = 0,
    /** Crosser: seconds for a full cycle (there and back). */
    val period: Float = 0f,
) {
    /**
     * Crosser at [time]: 0 = resting at home, 1 = at the opposite end, in between = share of
     * the way across. Must match crosserTravel() in block.vert.
     */
    fun crosserTravel(time: Float): Float {
        val c = mod(time / period + phase, 1f)
        val r = GameConfig.CROSSER_REST
        return when {
            c < r -> 0f
            c < 0.5f -> smoothstep(r, 0.5f, c)
            c < 0.5f + r -> 1f
            else -> 1f - smoothstep(0.5f + r, 1f, c)
        }
    }

    /** Crosser: which end it is dangerous at, -1 = airborne (high above both ends). */
    private fun crosserEnd(time: Float): Int {
        val e = crosserTravel(time)
        // Height over an end is e * diameter; it clears the player once above one cube side.
        val low = Grid.laneWidth / (2f * GameConfig.TUNNEL_RADIUS)
        return when {
            e < low -> 0
            e > 1f - low -> 1
            else -> -1
        }
    }

    /** Lane width in u for a roller (it rolls exactly one of its own widths per tick). */
    val step: Float get() = halfWidth * 2f

    /** Lane offsets of a roller at [time]: before the current roll, after it, and whether it is rolling. */
    fun rollerLanes(time: Float, out: FloatArray): FloatArray {
        val s = time / Grid.rollerStep + phase
        val k = MathUtils.floor(s).toFloat()
        val q = s - k
        if (sweepLanes < 2) {
            val l0 = mod(dir * k, Grid.lanes.toFloat())
            out[0] = l0; out[1] = l0 + dir
        } else {
            out[0] = tri(k, sweepLanes.toFloat()); out[1] = tri(k + 1f, sweepLanes.toFloat())
        }
        out[2] = if (q >= GameConfig.ROLLER_REST) 1f else 0f
        return out
    }

    /** True if a body of half-width [hw] at [pu] overlaps this obstacle (u only). */
    fun overlapsU(pu: Float, hw: Float, time: Float, shape: Float): Boolean {
        val reach = halfWidth + hw
        fun near(c: Float) = kotlin.math.abs(TunnelSurface.wrapRel(c - pu)) < reach
        return when (kind) {
            ObstacleKind.BLOCK -> near(u)
            // The far end touches the opposite wall only while the tube is closed.
            ObstacleKind.PILLAR -> near(u) || (shape < 0.5f && near(u + 0.5f))
            ObstacleKind.ROLLER -> {
                val l = rollerLanes(time, tmp)
                near(u + l[0] * step) || (l[2] > 0f && (near(u + l[1] * step) || near(u + (l[0] + l[1]) * 0.5f * step)))
            }
            ObstacleKind.CROSSER -> when (crosserEnd(time)) {
                0 -> near(u)
                1 -> near(u + 0.5f)
                else -> false
            }
        }
    }

    /**
     * Side clearance between a body of half-width [hw] at [pu] and this obstacle at [time]:
     * negative when they overlap (same footprints as [overlapsU]).
     */
    fun clearanceU(pu: Float, hw: Float, time: Float, shape: Float): Float {
        fun gap(c: Float) = kotlin.math.abs(TunnelSurface.wrapRel(c - pu)) - halfWidth - hw
        return when (kind) {
            ObstacleKind.BLOCK -> gap(u)
            ObstacleKind.PILLAR -> if (shape < 0.5f) minOf(gap(u), gap(u + 0.5f)) else gap(u)
            ObstacleKind.ROLLER -> {
                val l = rollerLanes(time, tmp)
                var g = gap(u + l[0] * step)
                if (l[2] > 0f) g = minOf(g, gap(u + l[1] * step), gap(u + (l[0] + l[1]) * 0.5f * step))
                g
            }
            ObstacleKind.CROSSER -> when (crosserEnd(time)) {
                0 -> gap(u)
                1 -> gap(u + 0.5f)
                else -> 1f
            }
        }
    }

    /**
     * Where this obstacle will hit a player who keeps position [pu] until reaching it at
     * [time]: the centre of the dangerous spot, or null if it will miss.
     */
    fun threatAt(pu: Float, hw: Float, time: Float, shape: Float): Float? {
        val reach = halfWidth + hw
        fun near(c: Float) = kotlin.math.abs(TunnelSurface.wrapRel(c - pu)) < reach
        return when (kind) {
            ObstacleKind.BLOCK -> if (near(u)) u else null
            ObstacleKind.PILLAR -> when {
                near(u) -> u
                shape < 0.5f && near(u + 0.5f) -> TunnelSurface.wrapAbs(u + 0.5f)
                else -> null
            }
            ObstacleKind.ROLLER -> {
                val l = rollerLanes(time, tmp)
                val c0 = TunnelSurface.wrapAbs(u + l[0] * step)
                val c1 = TunnelSurface.wrapAbs(u + l[1] * step)
                when {
                    near(c0) -> c0
                    l[2] > 0f && near(c1) -> c1
                    else -> null
                }
            }
            ObstacleKind.CROSSER -> when (crosserEnd(time)) {
                0 -> if (near(u)) u else null
                1 -> TunnelSurface.wrapAbs(u + 0.5f).takeIf { near(it) }
                else -> null
            }
        }
    }

    /** Route planning for static obstacles: everything they may ever cover. */
    fun mayCoverU(pu: Float, margin: Float): Boolean {
        val reach = halfWidth + margin
        fun near(c: Float) = kotlin.math.abs(TunnelSurface.wrapRel(c - pu)) < reach
        return when (kind) {
            ObstacleKind.BLOCK -> near(u)
            ObstacleKind.PILLAR -> near(u) || near(u + 0.5f)
            ObstacleKind.ROLLER, ObstacleKind.CROSSER -> true   // moving: checked in time, see ObstacleField
        }
    }

    private val tmp = FloatArray(3)

    companion object {
        fun mod(x: Float, m: Float) = x - m * MathUtils.floor(x / m)

        /** Same as GLSL smoothstep. */
        fun smoothstep(e0: Float, e1: Float, x: Float): Float {
            val t = MathUtils.clamp((x - e0) / (e1 - e0), 0f, 1f)
            return t * t * (3f - 2f * t)
        }

        /** Ping-pong over n positions: 0, 1, .., n-1, n-2, .., 1, 0, 1, ... */
        fun tri(k: Float, n: Float): Float {
            val p = 2f * (n - 1f)
            val r = mod(k, p)
            return if (r <= n - 1f) r else p - r
        }
    }
}
