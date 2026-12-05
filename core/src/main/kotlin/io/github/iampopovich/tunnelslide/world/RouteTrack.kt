package io.github.iampopovich.tunnelslide.world

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.RandomXS128
import io.github.iampopovich.tunnelslide.GameConfig

/**
 * One bend of the tunnel's route: between [start] and [end] the centre line curves towards
 * the direction [dirAngle] (in the tube's own cross-section, 0 = right, PI/2 = up) with a
 * curvature that swells from 0 to [peak] and back (half a sine), so the route never kinks.
 */
class Bend(val start: Float, val end: Float, val peak: Float, val dirAngle: Float)

/**
 * The route of the tube in space: straights and bends in any direction, like a roller
 * coaster. It is pure geometry of the centre line - the game itself still lives in tunnel
 * coordinates (u around, z along), which a bent tube keeps, so collisions, the generator and
 * the bot never see it. The renderer (RouteBend) turns it into the view of the curved tube.
 */
class RouteTrack(seed: Long) {
    private val rng = RandomXS128(seed)
    private val bends = ArrayList<Bend>()
    private var builtTo = 0f
    /** Dev switch (TS_STRAIGHT): no bends at all. */
    var enabled = true

    init { reset(seed) }

    fun reset(seed: Long) {
        rng.setSeed(seed)
        bends.clear()
        builtTo = GameConfig.ROUTE_FIRST_BEND
    }

    val all: List<Bend> get() = bends

    /** Makes sure the route is planned up to [z]. */
    fun ensure(z: Float) {
        while (builtTo < z) {
            val d = MathUtils.clamp(builtTo / GameConfig.DIFFICULTY_RAMP_DISTANCE, 0f, 1f)
            val len = MathUtils.lerp(GameConfig.ROUTE_BEND_MIN, GameConfig.ROUTE_BEND_MAX, rng.nextFloat())
            // Turn of the whole bend: a half sine of curvature integrates to peak * len * 2 / PI.
            val turn = MathUtils.lerp(GameConfig.ROUTE_TURN_EASY, GameConfig.ROUTE_TURN_HARD, d) *
                MathUtils.lerp(0.5f, 1f, rng.nextFloat())
            val peak = turn * MathUtils.PI / (2f * len)
            val previous = bends.lastOrNull()
            // Sometimes an S-curve: the next bend right away, in the opposite direction.
            val dir = if (previous != null && previous.end == builtTo) previous.dirAngle + MathUtils.PI
                      else rng.nextFloat() * MathUtils.PI2
            bends.add(Bend(builtTo, builtTo + len, peak, dir))
            builtTo += len
            if (rng.nextFloat() >= GameConfig.ROUTE_S_CHANCE) {
                builtTo += MathUtils.lerp(GameConfig.ROUTE_STRAIGHT_MIN, GameConfig.ROUTE_STRAIGHT_MAX, rng.nextFloat()) *
                    MathUtils.lerp(1f, 0.5f, d)
            }
        }
    }

    /**
     * Curvature of the centre line at [z], split into the tube's own axes: x = towards u = 0.25
     * (right of u = 0 seen from the axis), y = towards u = 0.5 (up). Writes into [out] (2 floats).
     */
    fun curvature(z: Float, out: FloatArray): FloatArray {
        out[0] = 0f; out[1] = 0f
        if (!enabled) return out
        ensure(z)
        // Bends are sorted and few are near z: walk back from the last one.
        var i = bends.size - 1
        while (i >= 0 && bends[i].start > z) i--
        if (i < 0) return out
        val b = bends[i]
        if (z >= b.end) return out
        val k = b.peak * MathUtils.sin(MathUtils.PI * (z - b.start) / (b.end - b.start))
        out[0] = k * MathUtils.cos(b.dirAngle)
        out[1] = k * MathUtils.sin(b.dirAngle)
        return out
    }

    /** Drops bends far behind [z]. */
    fun trimBefore(z: Float) {
        while (bends.size > 2 && bends[1].end < z) bends.removeAt(0)
    }
}
