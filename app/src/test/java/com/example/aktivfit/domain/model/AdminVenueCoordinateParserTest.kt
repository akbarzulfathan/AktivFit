package com.example.aktivfit.domain.model

import com.example.aktivfit.ui.screens.explore.resolveGoogleMapsSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AdminVenueCoordinateParserTest {

    @Test
    fun parseLatLng_acceptsStandardGoogleMapsFormat() {
        val parsed = VenueCoordinateParser.parseLatLng("-6.208800, 106.845600")
        assertNotNull(parsed)
        assertEquals(-6.2088, parsed!!.first, 0.000001)
        assertEquals(106.8456, parsed.second, 0.000001)
    }

    @Test
    fun parseLatLng_acceptsParenthesesAndExtraSpaces() {
        val parsed = VenueCoordinateParser.parseLatLng("  (-6.917464 ,  107.619123) ")
        assertNotNull(parsed)
        assertEquals(-6.917464, parsed!!.first, 0.000001)
        assertEquals(107.619123, parsed.second, 0.000001)
    }

    @Test
    fun parseLatLng_rejectsOutOfRangeOrMalformedInput() {
        assertNull(VenueCoordinateParser.parseLatLng(""))
        assertNull(VenueCoordinateParser.parseLatLng("-95.0, 106.8"))
        assertNull(VenueCoordinateParser.parseLatLng("-6.2, 200.0"))
        assertNull(VenueCoordinateParser.parseLatLng("Jakarta Pusat"))
        assertNull(VenueCoordinateParser.parseLatLng("-6.2, 106.8, 12.0"))
    }

    @Test
    fun parseStoredCategory_handlesEnumNamesAndFallbackSafely() {
        assertEquals(VenueCategory.FUTSAL, VenueCoordinateParser.parseStoredCategory("FUTSAL"))
        assertEquals(VenueCategory.BADMINTON_GOR, VenueCoordinateParser.parseStoredCategory("badminton_gor"))
        assertEquals(VenueCategory.GYM_FITNESS, VenueCoordinateParser.parseStoredCategory("Gym & Fitness"))
        assertEquals(VenueCategory.FUTSAL, VenueCoordinateParser.parseStoredCategory("ALL"))
        assertEquals(VenueCategory.FUTSAL, VenueCoordinateParser.parseStoredCategory(null))
    }

    @Test
    fun resolveGoogleMapsSearchQuery_neverReturnsBlank() {
        assertEquals(
            "futsal bandung",
            resolveGoogleMapsSearchQuery("  futsal bandung  ", VenueCategory.ALL)
        )
        assertEquals(
            "futsal",
            resolveGoogleMapsSearchQuery("", VenueCategory.FUTSAL)
        )
        assertEquals(
            "lapangan olahraga",
            resolveGoogleMapsSearchQuery("   ", VenueCategory.ALL)
        )
    }
}
