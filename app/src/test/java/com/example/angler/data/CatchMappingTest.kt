package com.example.angler.data

import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatchMappingTest {
    private val sample = Catch(
        id = "catch-1",
        species = "Щука звичайна",
        weightKg = 2.4,
        lengthCm = 45.0,
        latitude = 49.842,
        longitude = 24.032,
        placeName = "Озеро Синяк",
        caughtAtMillis = 1_700_000_000_000L,
        photoBase64 = "cGhvdG8="
    )

    @Test
    fun roundTripPreservesAllFields() {
        val restored = sample.toFirestoreMap().toCatchOrNull(sample.id)

        assertEquals(sample, restored)
    }

    @Test
    fun nullLengthRoundTrips() {
        val catch = sample.copy(lengthCm = null)

        val restored = catch.toFirestoreMap().toCatchOrNull(catch.id)

        assertEquals(catch, restored)
    }

    @Test
    fun firestoreMapHasExactlyTheAllowedKeys() {
        assertEquals(
            setOf(
                "species",
                "weightKg",
                "lengthCm",
                "latitude",
                "longitude",
                "placeName",
                "caughtAt",
                "photoBase64"
            ),
            sample.toFirestoreMap().keys
        )
    }

    @Test
    fun caughtAtIsStoredAsFirestoreTimestamp() {
        val caughtAt = sample.toFirestoreMap()["caughtAt"]

        assertEquals(Timestamp(Date(sample.caughtAtMillis)), caughtAt)
    }

    @Test
    fun missingRequiredFieldReturnsNull() {
        val map = sample.toFirestoreMap().toMutableMap().apply { remove("species") }

        assertNull(map.toCatchOrNull(sample.id))
    }

    @Test
    fun wrongTypedRequiredFieldReturnsNull() {
        assertNull(
            sample.toFirestoreMap().toMutableMap()
                .apply { put("weightKg", "2.4") }
                .toCatchOrNull(sample.id)
        )
        assertNull(
            sample.toFirestoreMap().toMutableMap()
                .apply { put("caughtAt", sample.caughtAtMillis) }
                .toCatchOrNull(sample.id)
        )
        assertNull(
            sample.toFirestoreMap().toMutableMap()
                .apply { put("photoBase64", 42) }
                .toCatchOrNull(sample.id)
        )
    }

    @Test
    fun wrongTypedLengthReturnsNull() {
        val map = sample.toFirestoreMap().toMutableMap().apply { put("lengthCm", "45") }

        assertNull(map.toCatchOrNull(sample.id))
    }

    @Test
    fun absentLengthIsTreatedAsNoLength() {
        val map = sample.toFirestoreMap().toMutableMap().apply { remove("lengthCm") }

        assertEquals(sample.copy(lengthCm = null), map.toCatchOrNull(sample.id))
    }

    @Test
    fun extraFieldsAreIgnored() {
        val map = sample.toFirestoreMap().toMutableMap().apply { put("legacyField", true) }

        assertEquals(sample, map.toCatchOrNull(sample.id))
    }
}
