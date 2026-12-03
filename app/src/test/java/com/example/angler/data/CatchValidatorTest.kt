package com.example.angler.data

import com.example.angler.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatchValidatorTest {
    @Test
    fun weightIsRequired() {
        assertEquals(R.string.catch_weight_required, CatchValidator.weightError(""))
        assertEquals(R.string.catch_weight_required, CatchValidator.weightError("   "))
    }

    @Test
    fun weightBoundariesAreEnforced() {
        assertEquals(R.string.catch_weight_range, CatchValidator.weightError("0"))
        assertEquals(R.string.catch_weight_range, CatchValidator.weightError("0.001"))
        assertNull(CatchValidator.weightError("0.01"))
        assertNull(CatchValidator.weightError("200"))
        assertEquals(R.string.catch_weight_range, CatchValidator.weightError("200.01"))
    }

    @Test
    fun weightAcceptsCommaAndDot() {
        assertNull(CatchValidator.weightError("2,4"))
        assertNull(CatchValidator.weightError("2.4"))
    }

    @Test
    fun weightRejectsNonNumbers() {
        assertEquals(R.string.catch_number_invalid, CatchValidator.weightError("abc"))
        assertEquals(R.string.catch_number_invalid, CatchValidator.weightError("NaN"))
        assertEquals(R.string.catch_number_invalid, CatchValidator.weightError("Infinity"))
    }

    @Test
    fun lengthIsOptional() {
        assertNull(CatchValidator.lengthError(""))
        assertNull(CatchValidator.lengthError("  "))
    }

    @Test
    fun lengthBoundariesAreEnforced() {
        assertEquals(R.string.catch_length_range, CatchValidator.lengthError("0"))
        assertEquals(R.string.catch_length_range, CatchValidator.lengthError("0.001"))
        assertNull(CatchValidator.lengthError("1"))
        assertNull(CatchValidator.lengthError("300"))
        assertEquals(R.string.catch_length_range, CatchValidator.lengthError("300.01"))
        assertEquals(R.string.catch_number_invalid, CatchValidator.lengthError("abc"))
    }

    @Test
    fun lengthAcceptsCommaAndDot() {
        assertNull(CatchValidator.lengthError("45,5"))
        assertNull(CatchValidator.lengthError("45.5"))
    }

    @Test
    fun speciesIsRequired() {
        assertEquals(R.string.catch_species_required, CatchValidator.speciesError(""))
        assertEquals(R.string.catch_species_required, CatchValidator.speciesError("   "))
    }

    @Test
    fun speciesLengthBoundariesAreEnforced() {
        assertEquals(R.string.catch_species_length, CatchValidator.speciesError("a"))
        assertNull(CatchValidator.speciesError("ab"))
        assertNull(CatchValidator.speciesError("a".repeat(50)))
        assertEquals(R.string.catch_species_length, CatchValidator.speciesError("a".repeat(51)))
    }

    @Test
    fun speciesIsTrimmedBeforeValidation() {
        assertNull(CatchValidator.speciesError("  Щука  "))
    }

    @Test
    fun valuesAreRoundedToTwoDecimals() {
        assertEquals(2.35, CatchValidator.round2(2.346), 0.0001)
        assertEquals(2.34, CatchValidator.round2(2.344), 0.0001)
    }
}
