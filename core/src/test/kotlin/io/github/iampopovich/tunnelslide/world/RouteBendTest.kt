package io.github.iampopovich.tunnelslide.world

import io.github.iampopovich.tunnelslide.GameConfig
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RouteBendTest {
    private val eps = 2e-3f

    private fun len(a: FloatArray, j: Int) = sqrt(a[j] * a[j] + a[j + 1] * a[j + 1] + a[j + 2] * a[j + 2])
    private fun dot(a: FloatArray, b: FloatArray, j: Int) = a[j] * b[j] + a[j + 1] * b[j + 1] + a[j + 2] * b[j + 2]

    @Test
    fun straightRouteIsTheOldStraightTube() {
        val route = RouteTrack(1L).apply { enabled = false }
        val bend = RouteBend().apply { update(route, 500f, 0.3f) }
        val out = FloatArray(3)
        for (d in floatArrayOf(0f, 3f, 50f, 139f, 160f)) {
            bend.point(1.5f, -2f, d, out)
            assertEquals(1.5f, out[0], eps); assertEquals(-2f, out[1], eps); assertEquals(-d, out[2], eps)
        }
    }

    @Test
    fun framesStayOrthonormalAndStartAtThePlayer() {
        val route = RouteTrack(7L)
        val bend = RouteBend()
        var z = 0f
        while (z < 4000f) {
            bend.update(route, z, z * 0.001f)
            for (i in 0 until RouteBend.SAMPLES) {
                val j = i * 3
                assertEquals(1f, len(bend.axisX, j), eps)
                assertEquals(1f, len(bend.axisY, j), eps)
                assertEquals(0f, dot(bend.axisX, bend.axisY, j), eps)
            }
            // At the player the view is not bent at all: the camera stays put.
            assertEquals(0f, len(bend.origin, 0), 1e-6f)
            assertEquals(1f, bend.axisX[0], 1e-5f); assertEquals(1f, bend.axisY[1], 1e-5f)
            z += 37f
        }
    }

    @Test
    fun centreLineIsContinuousAndKeepsItsLength() {
        val route = RouteTrack(3L)
        val bend = RouteBend().apply { update(route, 900f, 0f) }
        val a = FloatArray(3); val b = FloatArray(3)
        var total = 0f
        var d = 0f
        val h = 0.5f
        while (d < GameConfig.VIEW_DISTANCE - h) {
            bend.point(0f, 0f, d, a); bend.point(0f, 0f, d + h, b)
            val s = sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]))
            assertTrue(s < h * 1.05f, "jump at $d: $s")
            total += s
            d += h
        }
        // Arc length along the axis matches the distance (no stretching), within chord error.
        assertEquals(d, total, d * 0.01f)
    }

    @Test
    fun routeReallyBendsAndTheBendTurnsWithThePlayer() {
        val route = RouteTrack(5L)
        route.ensure(5000f)
        val b = route.all.first { it.start > GameConfig.ROUTE_FIRST_BEND - 1f }
        val z = b.start - 40f
        val o0 = FloatArray(3); val o1 = FloatArray(3)
        RouteBend().apply { update(route, z, 0f) }.point(0f, 0f, 130f, o0)
        RouteBend().apply { update(route, z, 0.5f) }.point(0f, 0f, 130f, o1)
        val side = sqrt(o0[0] * o0[0] + o0[1] * o0[1])
        assertTrue(side > 3f, "the tube should visibly leave the straight line: $side")
        // Half a turn around the tube mirrors the bend through the axis.
        assertEquals(-o0[0], o1[0], 0.05f); assertEquals(-o0[1], o1[1], 0.05f); assertEquals(o0[2], o1[2], 0.05f)
        assertTrue(abs(o0[2]) > 100f)
    }
}
