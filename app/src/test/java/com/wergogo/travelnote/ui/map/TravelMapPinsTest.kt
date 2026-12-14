package com.wergogo.travelnote.ui.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.Point

class TravelMapPinsTest {

    private val pins = listOf(
        MapPin(37.5547, 126.9707, "1"),   // Seoul
        MapPin(34.7025, 135.4959, "2"),   // Osaka
        MapPin(34.9949, 135.7850, "3")    // Kyoto
    )

    private fun labels(features: org.maplibre.geojson.FeatureCollection) =
        features.features()!!.map { it.getStringProperty("label") }

    @Test
    fun `every pin can be grouped when none is picked`() {
        val (grouped, picked) = pinFeatures(pins, picked = null)
        assertEquals(listOf("1", "2", "3"), labels(grouped))
        assertTrue(picked.features()!!.isEmpty())
    }

    @Test
    fun `the picked pin is kept out of the groups, so it always shows on top`() {
        val (grouped, picked) = pinFeatures(pins, picked = pins[1])
        assertEquals(listOf("1", "3"), labels(grouped))
        assertEquals(listOf("2"), labels(picked))
    }

    @Test
    fun `each pin carries its number, so a group can show the numbers it holds`() {
        val (grouped, _) = pinFeatures(pins, picked = null)
        assertEquals(listOf(1, 2, 3), grouped.features()!!.map { it.getNumberProperty("n").toInt() })
    }

    @Test
    fun `a pin without a number is numbered by its place in the list`() {
        val (grouped, _) = pinFeatures(listOf(MapPin(1.0, 2.0, "A"), MapPin(3.0, 4.0, "B")), picked = null)
        assertEquals(listOf(1, 2), grouped.features()!!.map { it.getNumberProperty("n").toInt() })
    }

    @Test
    fun `pins keep their positions`() {
        val (grouped, _) = pinFeatures(pins, picked = null)
        val seoul = grouped.features()!!.first().geometry() as Point
        assertEquals(126.9707, seoul.longitude(), 1e-9)
        assertEquals(37.5547, seoul.latitude(), 1e-9)
    }
}
