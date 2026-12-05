package io.github.iampopovich.tunnelslide.world

import io.github.iampopovich.tunnelslide.GameConfig

/**
 * The floor grid: [lanes] panel columns around the tube and rings every [ringLength] along it.
 * Everything that sits on the grid (block width, bonus tiles, roller steps, seams) is derived
 * from here, so the lane count is ONE parameter: any even number from [GameConfig.MIN_LANES]
 * up gives the same game, only with a coarser or finer grid.
 *
 * Even, because the panel pattern repeats every two lanes and open seams snap to even lane
 * boundaries (an odd count would show a seam in the checkerboard). At least ten, because
 * fewer facets stop reading as a round tube.
 *
 * Mutable only for dev runs (TS_LANES) and tests; set it before a run starts.
 */
object Grid {
    var lanes: Int = GameConfig.DEFAULT_LANES
        set(value) {
            require(value >= GameConfig.MIN_LANES && value % 2 == 0) {
                "lanes must be even and >= ${GameConfig.MIN_LANES}: $value"
            }
            field = value
        }

    /** Panel length / panel width (TS_TILE in dev runs). */
    var tileAspect: Float = GameConfig.TILE_ASPECT
        set(value) { require(value > 0f); field = value }

    /** One lane in u (share of the circumference). */
    val laneU: Float get() = 1f / lanes

    /** One lane in world units along the tube's circumference. */
    val laneWidth: Float get() = TunnelSurface.TAU * GameConfig.TUNNEL_RADIUS / lanes

    /** Panel length along the tunnel: the tile keeps its proportions for any lane count. */
    val ringLength: Float get() = laneWidth * tileAspect

    /** Static block size, proportional to the lane (so blocks stay cubes-ish on any grid). */
    val blockLength: Float get() = laneWidth * GameConfig.BLOCK_LENGTH_LANES
    val blockHeight: Float get() = laneWidth * GameConfig.BLOCK_HEIGHT_LANES

    /** Seconds per roller tick: a wider cube rolls slower, its speed around the tube is fixed. */
    val rollerStep: Float get() = laneU / GameConfig.ROLLER_SPEED

    /** Tunnel mesh columns: a whole number of facets per lane, at least [GameConfig.MIN_TUNNEL_SIDES]. */
    val tunnelSides: Int get() = lanes * ((GameConfig.MIN_TUNNEL_SIDES + lanes - 1) / lanes)

    /** Lanes covering a share [u] of the circumference, at least [min]. */
    fun lanesFor(u: Float, min: Int = 1): Int = maxOf(min, Math.round(u * lanes))

    /** Runs [block] with a different lane count (tests). */
    inline fun <T> with(lanes: Int, block: () -> T): T {
        val old = this.lanes
        this.lanes = lanes
        try { return block() } finally { this.lanes = old }
    }
}
