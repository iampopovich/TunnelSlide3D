// Batched obstacles: every vertex carries its obstacle's tunnel placement, and the cube is
// assembled on the surface here. surface.glsl is prepended at load time.
attribute vec3 a_position;   // corner of a unit cube, [-0.5, 0.5]
attribute vec3 a_normal;     // face normal in block space
attribute vec4 a_block;      // x = position from the seam [0,1), y = near z (relative to zBase),
                             // z = length, w = width in world units
attribute vec4 a_extra;      // x = height, y = lift, z = mode (0 block, 1 roller, 2 pillar,
                             // 3 roller trail: slides along instead of tumbling,
                             // 4 flat on the surface: pads, trails),
                             // w = roller clock offset in ticks
attribute vec2 a_roll;       // x = sweep lanes (0 = around the whole tube), y = circling direction

uniform mat4 u_projView;
uniform float u_playerA;     // player position from the seam, [0, 1)
uniform float u_zShift;      // zBase - playerZ: turns stored z into distance ahead
uniform float u_clock;       // game time in roller ticks (vertex shaders are highp)
uniform float u_rest;        // share of a tick rollers stand still
uniform float u_lanes;
uniform float u_crosserRest; // share of a crosser cycle spent resting at each end

attribute vec3 a_color;

varying vec3 v_local;
varying vec3 v_normal;
varying float v_dist;
varying vec3 v_color;

// Ping-pong over n positions; must match Obstacle.tri().
float tri(float k, float n) {
    float p = 2.0 * (n - 1.0);
    float r = mod(k, p);
    return r <= n - 1.0 ? r : p - r;
}

mat2 rot(float a) {
    return mat2(cos(a), sin(a), -sin(a), cos(a));
}

// Resting pose of a rigid box of width w standing on the surface at angle th: origin under
// its centre, axis along the surface. On a convex surface (outside of the tube) it is sunk
// by the sagitta so the bottom corners touch instead of hovering; inside the tube the
// corners dip into the wall, where they are hidden.
void restPose(float th, float w, float lift, out vec2 p, out vec2 t) {
    t = surfaceTangent(th, u_shape);
    float k = (1.0 - u_shape) / u_radius;
    float sag = max(-k, 0.0) * w * w * 0.125;
    p = surfacePoint(th, u_shape) + vec2(-t.y, t.x) * (lift - sag);
}

vec2 placeOn(vec2 p, vec2 t, vec2 l) {
    return p + t * l.x + vec2(-t.y, t.x) * l.y;
}

// Roller state at the current tick: x = lane before the roll, y = lane after it,
// z = roll progress 0..1 (0 while resting). Must match Obstacle.rollerLanes().
vec3 rollerLanes() {
    float s = u_clock + a_extra.w;
    float k = floor(s);
    float q = s - k;
    float l0;
    float l1;
    if (a_roll.x < 1.5) {
        l0 = mod(a_roll.y * k, u_lanes);
        l1 = l0 + a_roll.y;
    } else {
        l0 = tri(k, a_roll.x);
        l1 = tri(k + 1.0, a_roll.x);
    }
    return vec3(l0, l1, smoothstep(u_rest, 1.0, q));
}

// Crosser travel for cycle position c: 0 at home, 1 at the opposite end.
// Must match Obstacle.crosserTravel().
float crosserTravel(float c) {
    float r = u_crosserRest;
    if (c < r) return 0.0;
    if (c < 0.5) return smoothstep(r, 0.5, c);
    if (c < 0.5 + r) return 1.0;
    return 1.0 - smoothstep(0.5 + r, 1.0, c);
}

// Sideways offset of a sliding roller trail, in lanes.
float rollerOffset() {
    vec3 l = rollerLanes();
    return mix(l.x, l.y, l.z);
}

void main() {
    float near = a_block.y + u_zShift;
    float len = a_block.z;
    float centre = near + 0.5 * len;
    float th = (a_block.x - u_playerA) * TAU;
    float w = a_block.w;
    float height = a_extra.x;
    float lift = a_extra.y;
    float mode = a_extra.z;
    vec2 xy;
    vec2 nrm = a_normal.xy;

    // Cube corner in its own cross-section: x across the surface, y up from the bottom face.
    vec2 lp = vec2(a_position.x * w, height * (a_position.y + 0.5));

    if (mode > 1.5 && mode < 2.5) {
        // Pillar: a straight box along the surface normal. Bending it like small blocks
        // would make its side faces cross each other at the tunnel axis.
        vec2 p = surfacePoint(th, u_shape);
        vec2 t = surfaceTangent(th, u_shape);
        vec2 n = vec2(-t.y, t.x);
        xy = p + t * lp.x + n * (lift + lp.y);
    } else if (mode > 4.5) {
        // Crosser: flies in a straight line from its rest pose here to the rest pose on the
        // opposite side (through the tube axis), turning over on the way so it lands on its
        // bottom face. a_roll.x = cycle length in roller ticks, a_extra.w = phase in cycles.
        float e = crosserTravel(fract(u_clock / a_roll.x + a_extra.w));
        float thB = (fract(a_block.x + 0.5) - u_playerA) * TAU;
        vec2 pA; vec2 tA; vec2 pB; vec2 tB;
        restPose(th, w, lift, pA, tA);
        restPose(thB, w, lift, pB, tB);
        vec2 cen = vec2(0.0, 0.5 * height);
        vec2 c = mix(placeOn(pA, tA, cen), placeOn(pB, tB, cen), e);
        float ang = atan(tA.x * tB.y - tA.y * tB.x, dot(tA, tB)) * e;
        vec2 off = placeOn(pA, tA, lp) - placeOn(pA, tA, cen);
        xy = c + rot(ang) * off;
        nrm = rot(ang) * nrm;
    } else if (mode > 2.5) {
        // Flat things lying ON the surface (bonus pads, warning trails): bent along it, so a
        // thin strip never cuts into the curved wall.
        if (mode < 3.5) lp.x += rollerOffset() * w;   // roller trail slides with its cube
        float th2 = th + lp.x / u_radius;
        vec2 t = surfaceTangent(th2, u_shape);
        xy = surfacePoint(th2, u_shape) + vec2(-t.y, t.x) * (lift + lp.y);
    } else if (mode < 0.5) {
        // Block: a rigid box on the tangent plane under its centre. Bending its cross-section
        // onto the tube turned cubes into truncated pyramids.
        vec2 p; vec2 t;
        restPose(th, w, lift, p, t);
        xy = placeOn(p, t, lp);
    } else {
        // Tick-tock roller: a rigid cube that rests on lane l0, then tumbles onto lane l1.
        // The move from one resting pose to the next is a single rigid rotation (a quarter
        // turn plus the curve of the tube between the lanes) around its fixed point, so the
        // cube never deforms and lands exactly on the next lane on any surface shape.
        vec3 lanes = rollerLanes();
        float l0 = lanes.x;
        float l1 = lanes.y;
        float f = lanes.z;
        // Lane positions are wrapped into the ribbon [seam, seam + 1): a circling roller must
        // not run past the cut onto the continuation of the arc, which hangs in the air while
        // the surface is open (physics wraps it the same way, see Obstacle.overlapsU).
        float thA = (fract(a_block.x + l0 / u_lanes) - u_playerA) * TAU;
        float thB = thA + (l1 - l0) * TAU / u_lanes;
        float thBWrapped = (fract(a_block.x + l1 / u_lanes) - u_playerA) * TAU;
        if (abs(thBWrapped - thB) > 1e-3 && u_shape > 0.01 && u_shape < 1.99) {
            // Crossing the cut of an open surface: no tumble over the edge, the cube hops
            // from one edge lane to the other halfway through the tick.
            if (f >= 0.5) thA = thBWrapped;
            thB = thA;
            f = 0.0;
        }
        vec2 pA; vec2 tA; vec2 pB; vec2 tB;
        restPose(thA, w, lift, pA, tA);
        restPose(thB, w, lift, pB, tB);
        vec2 x = placeOn(pA, tA, lp);
        if (f > 0.0) {
            float roll = -(l1 - l0) * 1.5707963;
            float ang = atan(tA.x * tB.y - tA.y * tB.x, dot(tA, tB)) + roll;
            vec2 cen = vec2(0.0, 0.5 * height);
            vec2 x0 = placeOn(pA, tA, cen);
            vec2 y0 = placeOn(pB, tB, cen);
            mat2 r = rot(ang);
            // Fixed point c of X -> y0 + R (X - x0): (I - R) c = y0 - R x0.
            vec2 rhs = y0 - r * x0;
            float ca = 1.0 - cos(ang);
            float sa = sin(ang);
            vec2 c = vec2(ca * rhs.x - sa * rhs.y, sa * rhs.x + ca * rhs.y) / (ca * ca + sa * sa);
            x = c + rot(ang * f) * (x - c);
            nrm = rot(roll * f) * nrm;
        }
        xy = x;
    }
    float z = -(centre - a_position.z * len);
    v_local = a_position;
    v_normal = vec3(nrm, a_normal.z);
    v_dist = -z;
    v_color = a_color;
    gl_Position = u_projView * vec4(bendPoint(xy, -z), 1.0);
}
