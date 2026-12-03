package com.example.angler.data.curated

import com.google.android.gms.maps.model.LatLng

/**
 * One curated water body. [searchQueries] are tried in order; [manualLatLng] pins the
 * marker when Google cannot locate the spot reliably (left null when empty).
 */
data class CuratedWaterSpot(
    val key: String,
    val searchQueries: List<String>,
    val manualLatLng: LatLng? = null
)

object CuratedWaterSpots {
    val spots: List<CuratedWaterSpot> = listOf(
        CuratedWaterSpot(
            key = "stir_oxbow_pidhaitsi",
            searchQueries = listOf(
                "стариці Стиру Підгайці",
                "річка Стир Підгайці",
                "Підгайці Луцький район"
            )
        ),
        CuratedWaterSpot(
            key = "stir_river_pidhaitsi",
            searchQueries = listOf(
                "річка Стир Підгайці",
                "Підгайці Луцький район"
            )
        ),
        CuratedWaterSpot(
            key = "teremno_pond",
            searchQueries = listOf(
                "озеро Теремно Луцьк",
                "ставок Теремно Луцьк",
                "Теремно Луцьк"
            )
        ),
        CuratedWaterSpot(
            key = "lake_sviate",
            searchQueries = listOf(
                "озеро Святе Щитинська Воля",
                "Щитинська Воля"
            )
        ),
        CuratedWaterSpot(
            key = "lake_domashnie",
            searchQueries = listOf(
                "озеро Домашнє Любохини",
                "Любохини"
            )
        )
    )
}
