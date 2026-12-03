package com.example.angler.data

import java.util.Locale

/** Maximum number of catches loaded by the Library; stats are based on this snapshot. */
const val LIBRARY_LOAD_LIMIT = 40

sealed interface LibraryFilter {
    data object Recent : LibraryFilter
    data object Heaviest : LibraryFilter
    data class Species(val key: String) : LibraryFilter
}

data class LibraryStats(
    val count: Int,
    val bestWeightKg: Double?
)

data class SpeciesChip(
    val key: String,
    val label: String,
    val count: Int
)

private val UK_LOCALE = Locale.forLanguageTag("uk-UA")

fun speciesKey(species: String): String = species.trim().lowercase(UK_LOCALE)

fun libraryStats(catches: List<Catch>): LibraryStats = LibraryStats(
    count = catches.size,
    bestWeightKg = catches.maxOfOrNull { it.weightKg }
)

/**
 * Groups catches by species (case-insensitive), labels each group using the most recent
 * record's spelling with a capitalised first letter, and returns the [max] largest groups.
 */
fun speciesChips(catches: List<Catch>, max: Int = 3): List<SpeciesChip> {
    if (max <= 0) return emptyList()

    return catches
        .filter { it.species.isNotBlank() }
        .groupBy { speciesKey(it.species) }
        .filterKeys { it.isNotEmpty() }
        .map { (key, items) ->
            val latest = items.maxByOrNull { it.caughtAtMillis } ?: items.first()
            SpeciesChip(
                key = key,
                label = latest.species.trim().capitalizeFirstLetter(),
                count = items.size
            )
        }
        .sortedWith(compareByDescending<SpeciesChip> { it.count }.thenBy { it.label })
        .take(max)
}

/**
 * Applies the selected chip and the case-insensitive species query.
 * Recent/Species sort newest first; Heaviest sorts by weight then newest.
 */
fun applyFilter(
    catches: List<Catch>,
    filter: LibraryFilter,
    query: String
): List<Catch> {
    val trimmedQuery = query.trim()
    val matches = catches.filter { catch ->
        val matchesSpecies = when (filter) {
            LibraryFilter.Recent, LibraryFilter.Heaviest -> true
            is LibraryFilter.Species -> speciesKey(catch.species) == filter.key
        }
        matchesSpecies &&
            (trimmedQuery.isEmpty() || catch.species.contains(trimmedQuery, ignoreCase = true))
    }

    return when (filter) {
        LibraryFilter.Heaviest -> matches.sortedWith(
            compareByDescending<Catch> { it.weightKg }
                .thenByDescending { it.caughtAtMillis }
        )

        LibraryFilter.Recent, is LibraryFilter.Species -> matches.sortedByDescending {
            it.caughtAtMillis
        }
    }
}

/** Falls back to [LibraryFilter.Recent] when the selected species is no longer present. */
fun resolveFilter(
    filter: LibraryFilter,
    chips: List<SpeciesChip>
): LibraryFilter = when {
    filter is LibraryFilter.Species && chips.none { it.key == filter.key } -> LibraryFilter.Recent
    else -> filter
}

fun ukrainianCatchesCount(n: Int): String = "$n ${ukrainianCatchesWord(n)}"

fun ukrainianCatchesWord(n: Int): String = when {
    n % 100 in 11..14 -> "уловів"
    n % 10 == 1 -> "улов"
    n % 10 in 2..4 -> "улови"
    else -> "уловів"
}

private fun String.capitalizeFirstLetter(): String = replaceFirstChar { char ->
    if (char.isLowerCase()) char.titlecase(UK_LOCALE) else char.toString()
}
