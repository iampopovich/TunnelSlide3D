package io.github.iampopovich.tunnelslide

/** Tunable constants. Values are our own guesses from gameplay videos (see docs/SPEC.md). */
object GameConfig {
    // Geometry
    // Was 4: with the same eye height the tube read like a cave; 3 makes it a tight pipe.
    const val TUNNEL_RADIUS = 3f
    const val CAMERA_HEIGHT = 0.75f          // eye height above the surface
    const val VIEW_DISTANCE = 140f           // how far ahead the tunnel is drawn
    const val MIN_TUNNEL_SIDES = 72          // mesh columns around the tube, rounded up to whole facets per lane
    const val TUNNEL_RINGS = 200             // mesh rows along the tube

    // Floor grid (world/Grid derives every grid-bound size from these)
    const val DEFAULT_LANES = 16             // panel columns per revolution (original ~16): any even number >= MIN_LANES
    const val MIN_LANES = 10                 // below this the tube stops reading as round
    // Panel length / width. Was 5.73 (long strips); near-square panels flicker past like in
    // the original and carry most of the sense of speed.
    const val TILE_ASPECT = 2f

    // Motion
    const val START_SPEED = 18f              // units per second
    const val ACCELERATION = 0.22f           // speed gain per second
    const val MAX_SPEED = 75f
    const val MAX_TURN_RATE = 0.55f          // revolutions per second at full tilt
    const val TURN_RESPONSE = 0f // 0 = turn rate follows the tilt instantly (no inertia);           // how fast turn rate follows input, 1/s

    // Camera feel (see render/CameraParams: the FOV is horizontal, independent of screen shape)
    const val CAMERA_PITCH = -3.4f           // degrees, negative looks down
    // Was 68..95 degrees VERTICAL = 111..134 across a 19.5:9 phone: a fish-eye that pushed the
    // walls away and made the tube read like a cave. A narrow lens keeps the pipe tight.
    const val HFOV_START = 80f               // degrees across the screen at the start speed
    const val HFOV_MAX = 92f                 // at top speed
    const val ROLL_PER_TURN = 14f            // degrees of camera roll at max turn rate

    // Player body in tunnel coordinates
    const val PLAYER_HALF_WIDTH = 0.006f     // in u (~0.15 world units), independent of the grid
    const val PLAYER_LENGTH = 0.3f

    // Obstacles and generator
    const val FIRST_ROW_DISTANCE = 60f
    const val WALL_LENGTH = 1.5f
    const val PATTERN_PAUSE_EASY = 30f       // empty stretch between patterns
    const val PATTERN_PAUSE_HARD = 10f
    const val ROUTE_MARGIN_EASY = 0.05f      // free space around the route, in u
    const val ROUTE_MARGIN_HARD = 0.0146f
    const val DIFFICULTY_RAMP_DISTANCE = 6000f  // distance at which difficulty reaches 1
    const val BLOCK_LENGTH_LANES = 1.91f     // block length along the tunnel, in lane widths
    const val ROW_Z_JITTER = 4f              // blocks of one row are spread over this depth
    const val BLOCK_HEIGHT_LANES = 1.05f     // block height, in lane widths
    const val BLOCK_WIDTH_FILL = 0.9f        // block width as a share of the lane
    // Same as blocks: riding the grid line next to any obstacle is a crash (one rule for all).
    const val PILLAR_WIDTH_FILL = BLOCK_WIDTH_FILL
    const val PILLAR_LENGTH = 0.9f
    const val REACH_SAFETY = 0.55f           // share of max turn the gap may drift per row
    const val TRAIL_LENGTH = 9f              // coloured warning strip in front of a block

    // Route of the tube in space (world/RouteTrack): straights and roller-coaster bends
    const val ROUTE_FIRST_BEND = 150f        // straight run-up from the start
    const val ROUTE_BEND_MIN = 70f           // bend length along the tunnel
    const val ROUTE_BEND_MAX = 180f
    const val ROUTE_STRAIGHT_MIN = 40f       // straight between bends (halves with difficulty)
    const val ROUTE_STRAIGHT_MAX = 160f
    const val ROUTE_TURN_EASY = 0.7f         // heading change over a whole bend, radians
    const val ROUTE_TURN_HARD = 1.3f
    const val ROUTE_S_CHANCE = 0.3f          // next bend follows at once, the other way

    // Surface zones (tube / flat / outside)
    const val ZONE_FIRST_SPECIAL = 700f      // first flat/outside episode starts around here
    const val ZONE_TUBE_MIN = 500f
    const val ZONE_TUBE_MAX = 1000f
    const val ZONE_SPECIAL_MIN = 250f
    const val ZONE_SPECIAL_MAX = 450f
    const val ZONE_TRANSITION = 60f          // distance over which the whole surface morphs
    const val ZONE_CHAIN_CHANCE = 0.3f       // flat -> outside (or back) without a tube between
    const val SETTLE_TIME = 0.18f             // straight run before a wall, seconds
    const val EDGE_MARGIN = 1f / 6f          // route keeps this far (in u) from an open edge

    // Moving obstacles
    const val ROLLER_SPEED = 1f / 14.4f      // u per second: each tick a roller rests, then rolls one lane over
    const val ROLLER_REST = 0.55f            // share of a tick the roller stands still
    const val CROSSER_REST = 0.2f            // share of a crosser's cycle it rests at each end
    const val CROSSER_PERIOD_EASY = 2.6f     // seconds there and back
    const val CROSSER_PERIOD_HARD = 1.7f
    const val ROUTE_TIME_WINDOW = 0.15f      // +- seconds checked around the player's arrival time

    // Bonuses
    // Close call: passing an obstacle with less than this side clearance (in u, ~1/4 lane).
    const val CLOSE_CALL_MARGIN = 0.0104f    // in u, independent of the grid
    /** Close-call points at the start speed; they scale with speed / START_SPEED. */
    const val CLOSE_CALL_POINTS = 20f
    const val PICKUP_CHANCE = 0.45f          // chance to place a bonus in the pause after a pattern
    const val MAX_SHIELDS = 3
    const val SLOWMO_SCALE = 0.5f            // game clock speed while time dilation is on
    const val SLOWMO_DURATION = 2.5f         // game seconds (5 real seconds at half speed)

    // Hazard zones
    const val HAZARD_FIRST = 900f
    const val HAZARD_MIN = 250f
    const val HAZARD_MAX = 450f
    const val HAZARD_GAP_MIN = 500f          // at full difficulty
    const val HAZARD_GAP_MAX = 1100f
    const val HAZARD_RAMP = 30f              // fade in/out distance
    const val GRAVITY_PULL = 0.25f           // share of the max turn rate
    const val GRAVITY_FOG = 0.45f            // view distance multiplier inside a gravity well
    const val VORTICES_PER_PATTERN = 3

    // Simulation
    const val FIXED_STEP = 1f / 120f
    const val MAX_FRAME_TIME = 0.25f
}
