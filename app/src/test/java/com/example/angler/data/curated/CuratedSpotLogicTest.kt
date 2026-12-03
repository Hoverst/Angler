package com.example.angler.data.curated

import com.example.angler.data.ukrainianPlural
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedSpotLogicTest {

    private val volynBounds = CuratedBounds(south = 50.35, west = 23.50, north = 52.15, east = 26.20)

    @Test
    fun curatedSpotsAreExactlyFiveWithUniqueKeys() {
        val keys = CuratedWaterSpots.spots.map { it.key }

        assertEquals(5, CuratedWaterSpots.spots.size)
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun everyCuratedSpotHasSearchQueries() {
        CuratedWaterSpots.spots.forEach { spot ->
            assertTrue(spot.key, spot.searchQueries.isNotEmpty())
            spot.searchQueries.forEach { query -> assertTrue(spot.key, query.isNotBlank()) }
        }
    }

    @Test
    fun manualPointAcceptsNearestCandidateWithinRadius() {
        val candidates = listOf(
            candidate(50.5050, 25.5050),
            candidate(50.5006, 25.5006)
        )

        val match = pickMatch(candidates, CuratedLatLng(50.5005, 25.5005), volynBounds)

        assertTrue(match is SpotMatch.Exact)
        assertEquals(50.5006, (match as SpotMatch.Exact).candidate.latitude, 0.000001)
    }

    @Test
    fun manualPointRejectsCandidateBeyondAcceptRadius() {
        val candidates = listOf(candidate(50.5200, 25.5200))

        val match = pickMatch(candidates, CuratedLatLng(50.5000, 25.5000), volynBounds)

        assertEquals(SpotMatch.NotFound, match)
    }

    @Test
    fun restrictedBoundsRejectCandidateOutsideVolyn() {
        val candidates = listOf(candidate(54.3667, -2.9333))

        val match = pickMatch(candidates, null, volynBounds)

        assertEquals(SpotMatch.NotFound, match)
    }

    @Test
    fun firstQueryInsideBoundsIsExactMatch() {
        val candidates = listOf(candidate(50.7000, 25.2000))

        val match = pickMatch(candidates, null, volynBounds, queryIndex = 0)

        assertTrue(match is SpotMatch.Exact)
        val exact = match as SpotMatch.Exact
        assertEquals(50.7000, exact.candidate.latitude, 0.000001)
        assertEquals(25.2000, exact.candidate.longitude, 0.000001)
    }

    @Test
    fun laterVillageQueryIsApproximateWithCoordinatesOnly() {
        val candidates = listOf(candidate(50.7100, 25.2100, withGoogleData = true))

        val match = pickMatch(candidates, null, volynBounds, queryIndex = 1)

        assertTrue(match is SpotMatch.Approximate)
        val approximate = match as SpotMatch.Approximate
        assertEquals(50.7100, approximate.latitude, 0.000001)
        assertEquals(25.2100, approximate.longitude, 0.000001)
    }

    @Test
    fun distanceBetweenSamePointIsZero() {
        assertEquals(0.0, distanceMeters(50.4501, 30.5234, 50.4501, 30.5234), 0.000001)
    }

    @Test
    fun distanceForOneKilometreNorthIsAboutOneKilometre() {
        val meters = distanceMeters(50.4501, 30.5234, 50.4591, 30.5234)

        assertTrue("expected ~1000 m, got $meters", meters in 990.0..1010.0)
    }

    @Test
    fun ukrainianPluralUsesOneFewManyForms() {
        val cases = mapOf(
            1 to "1 оцінка",
            2 to "2 оцінки",
            4 to "4 оцінки",
            5 to "5 оцінок",
            11 to "11 оцінок",
            21 to "21 оцінка",
            22 to "22 оцінки",
            25 to "25 оцінок"
        )

        cases.forEach { (count, expected) ->
            val word = ukrainianPlural(count, "оцінка", "оцінки", "оцінок")
            assertEquals(expected, "$count $word")
        }
    }

    private fun candidate(
        latitude: Double,
        longitude: Double,
        withGoogleData: Boolean = false
    ): SpotCandidate = SpotCandidate(
        latitude = latitude,
        longitude = longitude,
        placeId = if (withGoogleData) "place-id" else null,
        displayName = if (withGoogleData) "Village" else null,
        address = if (withGoogleData) "Address" else null,
        rating = if (withGoogleData) 4.5 else null,
        ratingCount = if (withGoogleData) 10 else null,
        googleMapsUri = if (withGoogleData) "https://maps.google.com" else null
    )
}
