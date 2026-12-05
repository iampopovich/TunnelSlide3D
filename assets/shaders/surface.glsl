// Shared surface mapping, prepended to every vertex shader that places things on the tunnel.
// MUST stay identical to world/TunnelSurface.kt.

#ifdef GL_ES
#define MEDP mediump
#else
#define MEDP
#endif

uniform float u_radius;
// Current surface shape: 0 tube, 1 flat, 2 outside. One value for the whole view, so the
// tunnel opens and closes around the player in real time.
// Also read by tunnel.frag: on GLES a uniform shared by both stages must have the same
// precision, and fragment shaders default to mediump.
uniform MEDP float u_shape;

const float TAU = 6.2831853;

// The surface is a curve of constant curvature k = (1 - shape) / R through the player's point
// (0, -R), unrolled with arc length kept: shape 0 is the tube (k = 1/R), 1 the flat ribbon
// (k = 0), 2 the outside of the tube (k = -1/R). In between the circle opens like a rolled
// sheet: the edges at the seam simply part and later meet again, nothing sweeps across.
// With a = k * s (s = R * th is the arc length) this is
//   x = s * sin(a) / a,   y = -R + s * (1 - cos(a)) / a.
vec2 surfacePoint(float th, float shape) {
    float a = (1.0 - shape) * th;
    float s = u_radius * th;
    float sinc;
    float cosc;
    if (abs(a) < 1e-3) {
        // Series near the flat ribbon, where sin(a)/a and (1-cos a)/a are 0/0.
        sinc = 1.0 - a * a / 6.0;
        cosc = a * 0.5;
    } else {
        sinc = sin(a) / a;
        cosc = (1.0 - cos(a)) / a;
    }
    return vec2(s * sinc, -u_radius + s * cosc);
}

vec2 surfaceTangent(float th, float shape) {
    float a = (1.0 - shape) * th;
    return vec2(cos(a), sin(a));
}

// Route of the tube (world/RouteBend.kt, MUST match): frames of the bent centre line every
// u_bendStep units ahead, relative to the player. A cross-section point (x, y) at distance
// d ahead goes to origin + axisX * x + axisY * y, interpolated between the two nearest
// frames; behind the player the tube is straight, past the last frame it carries on straight.
#define BEND_SAMPLES 24
uniform vec3 u_bendO[BEND_SAMPLES];
uniform vec3 u_bendX[BEND_SAMPLES];
uniform vec3 u_bendY[BEND_SAMPLES];
uniform float u_bendStep;

vec3 bendPoint(vec2 xy, float dist) {
    if (dist <= 0.0) return vec3(xy, -dist);
    float f = min(dist / u_bendStep, float(BEND_SAMPLES - 1));
    int i = int(min(floor(f), float(BEND_SAMPLES - 2)));
    float t = f - float(i);
    vec3 o = mix(u_bendO[i], u_bendO[i + 1], t);
    vec3 ax = mix(u_bendX[i], u_bendX[i + 1], t);
    vec3 ay = mix(u_bendY[i], u_bendY[i + 1], t);
    vec3 p = o + ax * xy.x + ay * xy.y;
    float past = dist - float(BEND_SAMPLES - 1) * u_bendStep;
    if (past > 0.0) p -= cross(u_bendX[BEND_SAMPLES - 1], u_bendY[BEND_SAMPLES - 1]) * past;
    return p;
}
