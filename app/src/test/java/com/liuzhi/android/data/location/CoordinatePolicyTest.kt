package com.liuzhi.android.data.location

import com.liuzhi.android.data.remote.dto.PlotDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 坐标回退链：定位 → 首个有坐标地块 → 无。任何情况下都不允许编造坐标。 */
class CoordinatePolicyTest {

    @Test
    fun gpsWinsOverPlots() {
        val gps = GeoPoint(26.6, 102.2, GeoPoint.Source.GPS)
        val plots = listOf(plot(1, "一号地", 26.9, 102.5))

        val result = CoordinatePolicy.resolve(gps, plots)

        assertEquals(gps, result)
        assertEquals(GeoPoint.Source.GPS, result?.source)
    }

    @Test
    fun fallsBackToFirstPlotWithCoordinates() {
        val plots = listOf(
            plot(1, "没有坐标的地", null, null),
            plot(2, "二号地", 26.91, 102.51),
            plot(3, "三号地", 26.95, 102.55)
        )

        val result = CoordinatePolicy.resolve(null, plots)

        assertEquals(26.91, result!!.lat, 0.0001)
        assertEquals(GeoPoint.Source.PLOT, result.source)
        assertEquals("二号地", result.plotName)
    }

    @Test
    fun nullWhenNoPlotHasCoordinates() {
        val plots = listOf(plot(1, "只有名字", null, null), plot(2, "也是", null, 102.5))

        assertNull(CoordinatePolicy.resolve(null, plots))
    }

    @Test
    fun nullWhenPlotsEmptyOrMissing() {
        assertNull(CoordinatePolicy.resolve(null, emptyList()))
        assertNull(CoordinatePolicy.resolve(null, null))
    }

    private fun plot(id: Long, name: String, lat: Double?, lng: Double?) = PlotDto(
        id = id,
        name = name,
        latitude = lat,
        longitude = lng
    )
}
