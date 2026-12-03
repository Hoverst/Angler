package com.example.angler.data

import java.util.Locale

/**
 * Formats a stored number for a text field: up to two decimals, comma separator,
 * no trailing zeros ("52", "2,4", "0,85").
 */
fun formatNumberForInput(value: Double): String =
    String.format(Locale.ROOT, "%.2f", CatchValidator.round2(value))
        .trimEnd('0')
        .trimEnd('.')
        .replace('.', ',')

/**
 * True when the form texts differ from the saved catch. Numbers are compared after parsing
 * (so "2,4" and "2.4" are equal) and rounding to two decimals; a blank length equals null.
 * Unparseable numbers count as a change so validation can show the error on save.
 */
fun hasChanges(
    original: Catch,
    speciesText: String,
    weightText: String,
    lengthText: String
): Boolean {
    if (speciesText.trim() != original.species.trim()) return true

    val weight = CatchValidator.parseNumber(weightText) ?: return true
    if (CatchValidator.round2(weight) != CatchValidator.round2(original.weightKg)) return true

    val trimmedLength = lengthText.trim()
    val length = if (trimmedLength.isEmpty()) {
        null
    } else {
        CatchValidator.parseNumber(trimmedLength) ?: return true
    }
    return length?.let(CatchValidator::round2) != original.lengthCm?.let(CatchValidator::round2)
}

/** The only three fields an edit is allowed to write. */
fun toUpdateMap(
    species: String,
    weightKg: Double,
    lengthCm: Double?
): Map<String, Any?> = mapOf(
    FIELD_SPECIES to species,
    FIELD_WEIGHT_KG to weightKg,
    FIELD_LENGTH_CM to lengthCm
)
