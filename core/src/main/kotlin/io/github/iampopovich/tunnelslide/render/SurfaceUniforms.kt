package io.github.iampopovich.tunnelslide.render

import com.badlogic.gdx.graphics.glutils.ShaderProgram
import io.github.iampopovich.tunnelslide.GameConfig
import io.github.iampopovich.tunnelslide.world.HazardKind
import io.github.iampopovich.tunnelslide.world.HazardTrack
import io.github.iampopovich.tunnelslide.world.RouteBend
import io.github.iampopovich.tunnelslide.world.RouteTrack
import io.github.iampopovich.tunnelslide.world.RunState
import io.github.iampopovich.tunnelslide.world.TunnelSurface
import io.github.iampopovich.tunnelslide.world.ZoneTrack

/** Per-frame values shared by all surface shaders, computed once per frame. */
class SurfaceUniforms {
    var seam = 0f
        private set
    var playerA = 0f
        private set
    var shape = 0f
        private set
    var mono = false
    /** Hazard visuals, each 0..1 (faded in/out with the hazard). */
    var invertTunnel = 0f
        private set
    /** 0..1: the setting (always 1) or the monochrome hazard fading in/out. */
    private var monoAmount = 0f
    var invertBlocks = 0f
        private set
    var hue = 0f
        private set
    var fogDist = GameConfig.VIEW_DISTANCE
        private set
    var hazardRoll = 0f
        private set
    /** Gravity-well image twist for the post pass, radians at the centre (signed). */
    var swirl = 0f
        private set

    fun updateHazards(run: RunState, hazards: HazardTrack) {
        val h = hazards.at(run.playerZ)
        val k = hazards.intensity(run.playerZ)
        // Negative/positive: a square wave with soft edges, so the flip is quick but not a strobe.
        val flip = if (h?.kind == HazardKind.NEGATIVE) {
            k * (0.5f + 0.5f * (kotlin.math.sin(run.time * TWO_PI / NEGATIVE_PERIOD) * 5f).coerceIn(-1f, 1f))
        } else 0f
        invertTunnel = maxOf(if (h?.kind == HazardKind.BLACKOUT) k else 0f, flip)
        invertBlocks = maxOf(if (h?.kind == HazardKind.NEBULA) k else 0f, flip)
        // Monochrome hazard drains colour gradually; the menu setting keeps it on for good.
        monoAmount = maxOf(if (mono) 1f else 0f, if (h?.kind == HazardKind.MONOCHROME) k else 0f)
        // Hue keeps turning while the disco is on; amount fades with intensity.
        hue = if (h?.kind == HazardKind.HUESHIFT) k else 0f
        val gravity = if (h?.kind == HazardKind.GRAVITY) k else 0f
        fogDist = GameConfig.VIEW_DISTANCE * (1f - (1f - GameConfig.GRAVITY_FOG) * gravity)
        hazardRoll = gravity * (h?.dir ?: 0) * GRAVITY_ROLL
        swirl = gravity * (h?.dir ?: 0) * GRAVITY_SWIRL
        time = run.time
    }

    private var time = 0f

    /** The bent tube in front of the player, recomputed every frame. */
    val bend = RouteBend()

    fun update(run: RunState, zones: ZoneTrack, route: RouteTrack) {
        bend.update(route, run.playerZ, run.playerU)
        // The seam only matters once the surface starts to open, i.e. right where we are.
        seam = zones.seamNear(run.playerZ, GameConfig.ZONE_TRANSITION)
        playerA = TunnelSurface.wrapAbs(run.playerU - seam)
        shape = zones.shapeAt(run.playerZ)
    }

    fun apply(shader: ShaderProgram) {
        shader.setUniformf("u_radius", GameConfig.TUNNEL_RADIUS)
        shader.setUniformf("u_playerA", playerA)
        shader.setUniformf("u_shape", shape)
        shader.setUniformf("u_mono", monoAmount)
        shader.setUniformf("u_invertTunnel", invertTunnel)
        shader.setUniformf("u_invertBlocks", invertBlocks)
        shader.setUniformf("u_hueAmount", hue)
        shader.setUniformf("u_hueAngle", (time * HUE_SPEED) % TWO_PI)
        shader.setUniformf("u_fogDist", fogDist)
        shader.setUniformf("u_bendStep", bend.step)
        shader.setUniform3fv("u_bendO", bend.origin, 0, bend.origin.size)
        shader.setUniform3fv("u_bendX", bend.axisX, 0, bend.axisX.size)
        shader.setUniform3fv("u_bendY", bend.axisY, 0, bend.axisY.size)
    }

    companion object {
        private const val HUE_SPEED = 2.5f
        private const val TWO_PI = 6.2831855f
        private const val GRAVITY_ROLL = 9f   // degrees of camera tilt towards the pull
        private const val GRAVITY_SWIRL = 0.7f
        private const val NEGATIVE_PERIOD = 2.4f   // seconds per negative+positive cycle
    }
}
