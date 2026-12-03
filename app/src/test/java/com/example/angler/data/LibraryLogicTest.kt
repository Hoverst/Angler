package com.example.angler.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryLogicTest {
    @Test
    fun statsForEmptyList() {
        val stats = libraryStats(emptyList())

        assertEquals(0, stats.count)
        assertNull(stats.bestWeightKg)
    }

    @Test
    fun statsForSingleCatch() {
        val stats = libraryStats(listOf(catch("a", "Короп", 2.4, 100)))

        assertEquals(1, stats.count)
        assertEquals(2.4, stats.bestWeightKg!!, 0.0001)
    }

    @Test
    fun statsForManyCatches() {
        val stats = libraryStats(
            listOf(
                catch("a", "Короп", 2.4, 100),
                catch("b", "Щука", 6.2, 200),
                catch("c", "Окунь", 0.8, 300)
            )
        )

        assertEquals(3, stats.count)
        assertEquals(6.2, stats.bestWeightKg!!, 0.0001)
    }

    @Test
    fun speciesAreGroupedCaseInsensitively() {
        val chips = speciesChips(
            listOf(
                catch("a", "Короп", 2.0, 100),
                catch("b", "короп ", 2.0, 200)
            )
        )

        assertEquals(listOf(SpeciesChip("короп", "Короп", 2)), chips)
    }

    @Test
    fun speciesChipsUseTheMostRecentSpellingForTheLabel() {
        val chips = speciesChips(
            listOf(
                catch("a", "щука", 2.0, 100),
                catch("b", "  ЩУКА ", 3.0, 200)
            )
        )

        assertEquals("ЩУКА", chips.single().label)
    }

    @Test
    fun speciesChipsAreSortedByCountThenLabelAndCapped() {
        val catches = buildList {
            repeat(3) { add(catch("k$it", "Короп", 1.0, it.toLong())) }
            repeat(2) { add(catch("s$it", "Щука", 1.0, 10L + it)) }
            repeat(2) { add(catch("o$it", "Окунь", 1.0, 20L + it)) }
            add(catch("c", "Сом", 1.0, 30))
        }

        val chips = speciesChips(catches)

        assertEquals(listOf("Короп", "Окунь", "Щука"), chips.map { it.label })
        assertEquals(listOf(3, 2, 2), chips.map { it.count })
    }

    @Test
    fun blankSpeciesAreIgnored() {
        val chips = speciesChips(
            listOf(
                catch("a", "   ", 1.0, 100),
                catch("b", "Короп", 1.0, 200)
            )
        )

        assertEquals(listOf("Короп"), chips.map { it.label })
    }

    @Test
    fun recentFilterSortsNewestFirst() {
        val catches = listOf(
            catch("a", "Короп", 2.0, 100),
            catch("b", "Щука", 1.0, 300),
            catch("c", "Окунь", 3.0, 200)
        )

        val filtered = applyFilter(catches, LibraryFilter.Recent, "")

        assertEquals(listOf("b", "c", "a"), filtered.map { it.id })
    }

    @Test
    fun heaviestFilterSortsByWeightThenNewest() {
        val catches = listOf(
            catch("a", "Короп", 2.0, 100),
            catch("b", "Щука", 6.0, 200),
            catch("c", "Окунь", 6.0, 300),
            catch("d", "Сом", 1.0, 400)
        )

        val filtered = applyFilter(catches, LibraryFilter.Heaviest, "")

        assertEquals(listOf("c", "b", "a", "d"), filtered.map { it.id })
    }

    @Test
    fun speciesFilterUsesTheNormalizedKeyAndSortsNewest() {
        val catches = listOf(
            catch("a", "Короп", 2.0, 100),
            catch("b", "короп ", 5.0, 300),
            catch("c", "Щука", 9.0, 200)
        )

        val filtered = applyFilter(catches, LibraryFilter.Species("короп"), "")

        assertEquals(listOf("b", "a"), filtered.map { it.id })
    }

    @Test
    fun queryIsTrimmedAndCaseInsensitive() {
        val catches = listOf(
            catch("a", "Щука звичайна", 2.0, 100),
            catch("b", "Короп", 2.0, 200)
        )

        val filtered = applyFilter(catches, LibraryFilter.Recent, "  щУкА ")

        assertEquals(listOf("a"), filtered.map { it.id })
    }

    @Test
    fun queryAndSpeciesChipAreCombined() {
        val catches = listOf(
            catch("a", "Щука звичайна", 2.0, 100),
            catch("b", "Окунь", 2.0, 200)
        )

        assertEquals(
            listOf("a"),
            applyFilter(catches, LibraryFilter.Species("щука звичайна"), "щука").map { it.id }
        )
        assertEquals(
            emptyList<String>(),
            applyFilter(catches, LibraryFilter.Species("щука звичайна"), "окунь").map { it.id }
        )
    }

    @Test
    fun missingSelectedSpeciesFallsBackToRecent() {
        val chips = listOf(SpeciesChip("короп", "Короп", 1))

        assertEquals(
            LibraryFilter.Recent,
            resolveFilter(LibraryFilter.Species("щука"), chips)
        )
        assertEquals(
            LibraryFilter.Species("короп"),
            resolveFilter(LibraryFilter.Species("короп"), chips)
        )
        assertEquals(
            LibraryFilter.Heaviest,
            resolveFilter(LibraryFilter.Heaviest, chips)
        )
    }

    @Test
    fun ukrainianPluralForms() {
        val expected = mapOf(
            0 to "0 уловів",
            1 to "1 улов",
            2 to "2 улови",
            4 to "4 улови",
            5 to "5 уловів",
            11 to "11 уловів",
            12 to "12 уловів",
            14 to "14 уловів",
            21 to "21 улов",
            22 to "22 улови",
            25 to "25 уловів",
            101 to "101 улов",
            111 to "111 уловів"
        )

        expected.forEach { (count, text) ->
            assertEquals("count=$count", text, ukrainianCatchesCount(count))
        }
    }

    private fun catch(
        id: String,
        species: String,
        weightKg: Double,
        caughtAtMillis: Long
    ) = Catch(
        id = id,
        species = species,
        weightKg = weightKg,
        lengthCm = null,
        latitude = 0.0,
        longitude = 0.0,
        placeName = "Озеро Синяк",
        caughtAtMillis = caughtAtMillis,
        photoBase64 = ""
    )
}
