package com.example.angler.data

import androidx.annotation.StringRes
import com.example.angler.R
import kotlin.math.round

/** Pure validation rules for the add-catch form. */
object CatchValidator {
    @StringRes
    fun weightError(value: String): Int? {
        if (value.isBlank()) return R.string.catch_weight_required
        val weight = parseNumber(value) ?: return R.string.catch_number_invalid
        return if (weight <= 0.0 || weight > MAX_WEIGHT_KG || round2(weight) <= 0.0) {
            R.string.catch_weight_range
        } else {
            null
        }
    }

    @StringRes
    fun lengthError(value: String): Int? {
        if (value.isBlank()) return null
        val length = parseNumber(value) ?: return R.string.catch_number_invalid
        return if (length <= 0.0 || length > MAX_LENGTH_CM || round2(length) <= 0.0) {
            R.string.catch_length_range
        } else {
            null
        }
    }

    @StringRes
    fun speciesError(value: String): Int? {
        val species = value.trim()
        return when (species.length) {
            0 -> R.string.catch_species_required
            in SPECIES_MIN_LENGTH..SPECIES_MAX_LENGTH -> null
            else -> R.string.catch_species_length
        }
    }

    fun parseNumber(value: String): Double? =
        value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    private const val MAX_WEIGHT_KG = 200.0
    private const val MAX_LENGTH_CM = 300.0
    private const val SPECIES_MIN_LENGTH = 2
    private const val SPECIES_MAX_LENGTH = 50
}
