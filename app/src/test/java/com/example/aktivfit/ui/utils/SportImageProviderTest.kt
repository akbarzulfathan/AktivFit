package com.example.aktivfit.ui.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SportImageProviderTest {

    @Test
    fun `resolveSportImageUrl prioritizes valid custom url from admin`() {
        val custom = "https://cdn.example.com/custom-running.jpg"
        val resolved = SportImageProvider.resolveSportImageUrl(
            sportName = "Lari",
            category = "Kardio",
            customUrl = "  $custom  "
        )
        assertEquals(custom, resolved)
    }

    @Test
    fun `resolveSportImageUrl ignores blank or invalid custom url and falls back to curated sport photo`() {
        val resolved = SportImageProvider.resolveSportImageUrl(
            sportName = "Badminton",
            category = "Raket & Tim",
            customUrl = "invalid-url"
        )
        assertEquals(SportImageProvider.URL_BADMINTON, resolved)
    }

    @Test
    fun `resolveSportImageUrl maps all supported Indonesian sport categories accurately`() {
        assertEquals(SportImageProvider.URL_RUNNING, SportImageProvider.resolveSportImageUrl("Lari Pagi", "Kardio"))
        assertEquals(SportImageProvider.URL_RUNNING, SportImageProvider.resolveSportImageUrl("Jogging", "Kardio"))
        assertEquals(SportImageProvider.URL_FUTSAL, SportImageProvider.resolveSportImageUrl("Futsal", "Raket & Tim"))
        assertEquals(SportImageProvider.URL_SOCCER, SportImageProvider.resolveSportImageUrl("Mini Soccer", "Raket & Tim"))
        assertEquals(SportImageProvider.URL_SOCCER, SportImageProvider.resolveSportImageUrl("Sepak Bola", "Tim"))
        assertEquals(SportImageProvider.URL_BADMINTON, SportImageProvider.resolveSportImageUrl("Bulutangkis", "Raket"))
        assertEquals(SportImageProvider.URL_CYCLING, SportImageProvider.resolveSportImageUrl("Bersepeda", "Kardio"))
        assertEquals(SportImageProvider.URL_GYM, SportImageProvider.resolveSportImageUrl("Gym & Angkat Beban", "Kekuatan"))
        assertEquals(SportImageProvider.URL_SWIMMING, SportImageProvider.resolveSportImageUrl("Renang", "Air"))
        assertEquals(SportImageProvider.URL_YOGA, SportImageProvider.resolveSportImageUrl("Yoga & Stretching", "Fleksibilitas"))
        assertEquals(SportImageProvider.URL_WALKING, SportImageProvider.resolveSportImageUrl("Jalan Cepat", "Kardio"))
        assertEquals(SportImageProvider.URL_TENNIS_PADEL, SportImageProvider.resolveSportImageUrl("Padel", "Raket"))
        assertEquals(SportImageProvider.URL_TENNIS_PADEL, SportImageProvider.resolveSportImageUrl("Tenis Lapangan", "Raket"))
        assertEquals(SportImageProvider.URL_BASKETBALL, SportImageProvider.resolveSportImageUrl("Basket", "Tim"))
        assertEquals(SportImageProvider.URL_GENERAL_SPORT, SportImageProvider.resolveSportImageUrl("Panahan", "Rekreasi"))
    }

    @Test
    fun `curated sport urls use optimized web resolution parameters`() {
        val allUrls = listOf(
            SportImageProvider.URL_RUNNING,
            SportImageProvider.URL_WALKING,
            SportImageProvider.URL_FUTSAL,
            SportImageProvider.URL_SOCCER,
            SportImageProvider.URL_BADMINTON,
            SportImageProvider.URL_CYCLING,
            SportImageProvider.URL_GYM,
            SportImageProvider.URL_SWIMMING,
            SportImageProvider.URL_YOGA,
            SportImageProvider.URL_TENNIS_PADEL,
            SportImageProvider.URL_BASKETBALL,
            SportImageProvider.URL_GENERAL_SPORT
        )
        allUrls.forEach { url ->
            assertTrue("Expected w=800&q=80 in $url", url.contains("w=800&q=80"))
        }
    }
}
