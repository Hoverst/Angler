package com.example.angler.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatchEditLogicTest {
    @Test
    fun formatsWholeNumbersWithoutDecimals() {
        assertEquals("52", formatNumberForInput(52.0))
        assertEquals("0", formatNumberForInput(0.0))
    }

    @Test
    fun formatsOneAndTwoDecimalsWithComma() {
        assertEquals("2,4", formatNumberForInput(2.4))
        assertEquals("0,85", formatNumberForInput(0.85))
        assertEquals("12,35", formatNumberForInput(12.346))
    }

    @Test
    fun noChangesWhenTextsMatchTheSavedCatch() {
        val original = sample()

        assertFalse(hasChanges(original, "Щука звичайна", "2,4", "45"))
    }

    @Test
    fun speciesIsComparedAfterTrimming() {
        val original = sample()

        assertFalse(hasChanges(original, "  Щука звичайна  ", "2,4", "45"))
    }

    @Test
    fun dotAndCommaNumbersAreEqual() {
        val original = sample()

        assertFalse(hasChanges(original, "Щука звичайна", "2.4", "45.0"))
        assertFalse(hasChanges(original, "Щука звичайна", "2,40", "45,00"))
    }

    @Test
    fun emptyLengthEqualsMissingLength() {
        val original = sample(lengthCm = null)

        assertFalse(hasChanges(original, "Щука звичайна", "2,4", ""))
        assertFalse(hasChanges(original, "Щука звичайна", "2,4", "   "))
    }

    @Test
    fun realChangesAreDetected() {
        val original = sample()

        assertTrue(hasChanges(original, "Короп", "2,4", "45"))
        assertTrue(hasChanges(original, "Щука звичайна", "3,1", "45"))
        assertTrue(hasChanges(original, "Щука звичайна", "2,4", "46"))
        assertTrue(hasChanges(original, "Щука звичайна", "2,4", ""))
    }

    @Test
    fun addingLengthToCatchWithoutLengthIsAChange() {
        val original = sample(lengthCm = null)

        assertTrue(hasChanges(original, "Щука звичайна", "2,4", "45"))
    }

    @Test
    fun invalidNumbersCountAsChangesSoValidationCanShow() {
        val original = sample()

        assertTrue(hasChanges(original, "Щука звичайна", "abc", "45"))
        assertTrue(hasChanges(original, "Щука звичайна", "2,4", "abc"))
    }

    @Test
    fun updateMapContainsExactlyTheThreeEditableKeys() {
        val map = toUpdateMap("Короп", 3.25, 52.0)

        assertEquals(setOf("species", "weightKg", "lengthCm"), map.keys)
        assertEquals("Короп", map["species"])
        assertEquals(3.25, map["weightKg"])
        assertEquals(52.0, map["lengthCm"])
    }

    @Test
    fun updateMapKeepsNullLength() {
        val map = toUpdateMap("Короп", 3.25, null)

        assertEquals(setOf("species", "weightKg", "lengthCm"), map.keys)
        assertEquals(null, map["lengthCm"])
    }

    private fun sample(
        species: String = "Щука звичайна",
        weightKg: Double = 2.4,
        lengthCm: Double? = 45.0
    ) = Catch(
        id = "catch-1",
        species = species,
        weightKg = weightKg,
        lengthCm = lengthCm,
        latitude = 49.842,
        longitude = 24.032,
        placeName = "Озеро Синяк",
        caughtAtMillis = 1_700_000_000_000L,
        photoBase64 = "cGhvdG8="
    )
}
