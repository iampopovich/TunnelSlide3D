package io.github.iampopovich.tunnelslide.world

import io.github.iampopovich.tunnelslide.GameConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GridTest {
    @Test
    fun laneCountMustBeEvenAndAtLeastTheMinimum() {
        assertFailsWith<IllegalArgumentException> { Grid.with(GameConfig.MIN_LANES - 2) {} }
        assertFailsWith<IllegalArgumentException> { Grid.with(GameConfig.MIN_LANES + 1) {} }
        Grid.with(GameConfig.MIN_LANES) {}
    }

    @Test
    fun sizesFollowTheLaneSoTheGameLooksTheSameOnAnyGrid() {
        for (lanes in GameConfig.MIN_LANES..32 step 2) Grid.with(lanes) {
            val circumference = TunnelSurface.TAU * GameConfig.TUNNEL_RADIUS
            assertEquals(circumference, Grid.laneWidth * lanes, 1e-3f)
            // Tiles and blocks keep their proportions.
            assertEquals(Grid.tileAspect, Grid.ringLength / Grid.laneWidth, 1e-4f)
            assertEquals(GameConfig.BLOCK_LENGTH_LANES, Grid.blockLength / Grid.laneWidth, 1e-4f)
            // Rollers move around the tube at the same speed whatever the lane width.
            assertEquals(GameConfig.ROLLER_SPEED, Grid.laneU / Grid.rollerStep, 1e-5f)
            // Mesh facets line up with the panel lines.
            assertEquals(0, Grid.tunnelSides % lanes)
            assertTrue(Grid.tunnelSides >= GameConfig.MIN_TUNNEL_SIDES)
        }
    }
}
