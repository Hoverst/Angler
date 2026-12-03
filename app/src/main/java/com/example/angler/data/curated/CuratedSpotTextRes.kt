package com.example.angler.data.curated

import androidx.annotation.StringRes
import com.example.angler.R

/** String resources for one curated spot; all texts live in res/values/strings.xml. */
data class CuratedSpotTextRes(
    @param:StringRes val title: Int,
    @param:StringRes val region: Int,
    @param:StringRes val location: Int,
    @param:StringRes val access: Int,
    @param:StringRes val restrictions: Int
)

fun curatedSpotTextRes(key: String): CuratedSpotTextRes? = when (key) {
    "stir_oxbow_pidhaitsi" -> CuratedSpotTextRes(
        title = R.string.spot_stir_oxbow_pidhaitsi_title,
        region = R.string.spot_stir_oxbow_pidhaitsi_region,
        location = R.string.spot_stir_oxbow_pidhaitsi_location,
        access = R.string.spot_stir_oxbow_pidhaitsi_access,
        restrictions = R.string.spot_stir_oxbow_pidhaitsi_restrictions
    )

    "stir_river_pidhaitsi" -> CuratedSpotTextRes(
        title = R.string.spot_stir_river_pidhaitsi_title,
        region = R.string.spot_stir_river_pidhaitsi_region,
        location = R.string.spot_stir_river_pidhaitsi_location,
        access = R.string.spot_stir_river_pidhaitsi_access,
        restrictions = R.string.spot_stir_river_pidhaitsi_restrictions
    )

    "teremno_pond" -> CuratedSpotTextRes(
        title = R.string.spot_teremno_pond_title,
        region = R.string.spot_teremno_pond_region,
        location = R.string.spot_teremno_pond_location,
        access = R.string.spot_teremno_pond_access,
        restrictions = R.string.spot_teremno_pond_restrictions
    )

    "lake_sviate" -> CuratedSpotTextRes(
        title = R.string.spot_lake_sviate_title,
        region = R.string.spot_lake_sviate_region,
        location = R.string.spot_lake_sviate_location,
        access = R.string.spot_lake_sviate_access,
        restrictions = R.string.spot_lake_sviate_restrictions
    )

    "lake_domashnie" -> CuratedSpotTextRes(
        title = R.string.spot_lake_domashnie_title,
        region = R.string.spot_lake_domashnie_region,
        location = R.string.spot_lake_domashnie_location,
        access = R.string.spot_lake_domashnie_access,
        restrictions = R.string.spot_lake_domashnie_restrictions
    )

    else -> null
}
