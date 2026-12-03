package com.example.angler.data

import com.google.firebase.Timestamp
import java.util.Date

/**
 * A catch stored in `users/{uid}/catches/{id}`.
 *
 * [photoBase64] is a JPEG encoded with [android.util.Base64.NO_WRAP]; there is no Cloud Storage.
 */
data class Catch(
    val id: String,
    val species: String,
    val weightKg: Double,
    val lengthCm: Double?,
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
    val caughtAtMillis: Long,
    val photoBase64: String
)

fun Catch.toFirestoreMap(): Map<String, Any?> = mapOf(
    FIELD_SPECIES to species,
    FIELD_WEIGHT_KG to weightKg,
    FIELD_LENGTH_CM to lengthCm,
    FIELD_LATITUDE to latitude,
    FIELD_LONGITUDE to longitude,
    FIELD_PLACE_NAME to placeName,
    FIELD_CAUGHT_AT to Timestamp(Date(caughtAtMillis)),
    FIELD_PHOTO_BASE64 to photoBase64
)

/**
 * Tolerant reader: returns null for a document that is missing a field or has a wrong type,
 * so one malformed document cannot crash the Home screen.
 */
fun Map<String, Any?>.toCatchOrNull(id: String): Catch? {
    val species = this[FIELD_SPECIES] as? String ?: return null
    val weightKg = (this[FIELD_WEIGHT_KG] as? Number)?.toDouble() ?: return null
    val lengthCm = when (val value = this[FIELD_LENGTH_CM]) {
        null -> null
        is Number -> value.toDouble()
        else -> return null
    }
    val latitude = (this[FIELD_LATITUDE] as? Number)?.toDouble() ?: return null
    val longitude = (this[FIELD_LONGITUDE] as? Number)?.toDouble() ?: return null
    val placeName = this[FIELD_PLACE_NAME] as? String ?: return null
    val caughtAt = this[FIELD_CAUGHT_AT] as? Timestamp ?: return null
    val photoBase64 = this[FIELD_PHOTO_BASE64] as? String ?: return null

    return Catch(
        id = id,
        species = species,
        weightKg = weightKg,
        lengthCm = lengthCm,
        latitude = latitude,
        longitude = longitude,
        placeName = placeName,
        caughtAtMillis = caughtAt.toDate().time,
        photoBase64 = photoBase64
    )
}

const val FIELD_SPECIES = "species"
const val FIELD_WEIGHT_KG = "weightKg"
const val FIELD_LENGTH_CM = "lengthCm"
const val FIELD_LATITUDE = "latitude"
const val FIELD_LONGITUDE = "longitude"
const val FIELD_PLACE_NAME = "placeName"
const val FIELD_CAUGHT_AT = "caughtAt"
const val FIELD_PHOTO_BASE64 = "photoBase64"
