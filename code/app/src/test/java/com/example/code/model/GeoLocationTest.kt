/*
 * GeoLocationTest.kt
 * Tests checking, formatting and linking campsite coordinates.
 * AI use: Claude (Anthropic) helped write these tests.
 */
package com.example.code.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoLocationTest {
    @Test
    fun realPlacesAreValid() {
        assertTrue(GeoLocation.isValid(51.4254, -116.1773))
        assertTrue(GeoLocation.isValid(-90.0, 180.0))
    }

    @Test
    fun impossiblePlacesAreRejected() {
        assertFalse(GeoLocation.isValid(91.0, 0.0))
        assertFalse(GeoLocation.isValid(0.0, -181.0))
        assertFalse(GeoLocation.isValid(Double.NaN, 0.0))
    }

    @Test
    fun parseReadsFormTextOrReturnsNull() {
        assertEquals(51.4254 to -116.1773, GeoLocation.parse(" 51.4254 ", "-116.1773"))
        assertNull(GeoLocation.parse("", "-116.1773"))
        assertNull(GeoLocation.parse("abc", "1"))
        assertNull(GeoLocation.parse("100", "1"))
    }

    @Test
    fun formatUsesDotAndDropsTrailingZeros() {
        assertEquals("51.4254", GeoLocation.format(51.4254))
        assertEquals("-116.177301", GeoLocation.format(-116.1773009))
        assertEquals("53", GeoLocation.format(53.0))
    }

    @Test
    fun geoUriHasPinAndEncodedName() {
        assertEquals(
            "geo:51.4254,-116.1773?q=51.4254,-116.1773(Lake%20Louise)",
            GeoLocation.geoUri(51.4254, -116.1773, "Lake Louise"),
        )
    }

    @Test
    fun webUrlPointsAtTheLocation() {
        assertEquals(
            "https://www.openstreetmap.org/?mlat=51.4254&mlon=-116.1773#map=16/51.4254/-116.1773",
            GeoLocation.webUrl(51.4254, -116.1773),
        )
    }

    @Test
    fun zeroZeroMeansNoSavedLocation() {
        assertFalse(GeoLocation.hasSavedLocation(0.0, 0.0))
        assertTrue(GeoLocation.hasSavedLocation(51.4254, -116.1773))
        assertTrue(GeoLocation.hasSavedLocation(0.0, 10.0))
        assertFalse(GeoLocation.hasSavedLocation(95.0, 0.0))
    }

    @Test
    fun describeShowsCoordinatesOrNotProvided() {
        assertEquals("51.4254, -116.1773", GeoLocation.describe(51.4254, -116.1773))
        assertEquals("Not provided", GeoLocation.describe(0.0, 0.0))
    }
}
