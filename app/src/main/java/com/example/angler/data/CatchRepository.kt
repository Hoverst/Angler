package com.example.angler.data

import android.util.Log
import androidx.annotation.StringRes
import com.example.angler.R
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class CatchDraft(
    val species: String,
    val weightKg: Double,
    val lengthCm: Double?,
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
    val caughtAtMillis: Long
)

sealed interface SaveResult {
    data object Success : SaveResult
    data class Error(@param:StringRes val messageRes: Int) : SaveResult
}

/**
 * Catches live in Firestore under `users/{uid}/catches`; Room no longer stores them.
 * Offline persistence is left at the Firestore default, so queued writes sync automatically.
 */
class CatchRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val photoEncoder: PhotoEncoder = PhotoEncoder()
) {
    fun observeRecent(uid: String, limit: Int): Flow<List<Catch>> = observeCatches(uid, limit)

    fun observeAll(uid: String, limit: Int = LIBRARY_LOAD_LIMIT): Flow<List<Catch>> =
        observeCatches(uid, limit)

    private fun observeCatches(uid: String, limit: Int): Flow<List<Catch>> = callbackFlow {
        val registration = catchesCollection(uid)
            .orderBy(FIELD_CAUGHT_AT, Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Never log user data: only the exception code is safe.
                    Log.w(TAG, "Catches listener failed: ${error.code}")
                    close(error)
                    return@addSnapshotListener
                }
                val catches = snapshot?.documents?.mapNotNull { document ->
                    document.data?.toCatchOrNull(document.id)
                } ?: emptyList()
                trySend(catches)
            }
        awaitClose { registration.remove() }
    }

    /** Observes one catch; emits `null` when the document does not exist. */
    fun observeCatch(uid: String, id: String): Flow<Catch?> = callbackFlow {
        val registration = catchesCollection(uid).document(id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Never log user data: only the exception code is safe.
                    Log.w(TAG, "Catch listener failed: ${error.code}")
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.data?.toCatchOrNull(id))
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveCatch(
        uid: String,
        pendingPhotoPath: String,
        draft: CatchDraft
    ): SaveResult {
        val photoBase64 = when (val encoded = photoEncoder.encode(pendingPhotoPath)) {
            is PhotoEncodeResult.Success -> encoded.base64
            PhotoEncodeResult.TooLarge -> return SaveResult.Error(R.string.catch_photo_too_large)
            PhotoEncodeResult.Unreadable -> return SaveResult.Error(R.string.catch_save_failed)
        }

        val document = catchesCollection(uid).document()
        val catch = Catch(
            id = document.id,
            species = draft.species,
            weightKg = draft.weightKg,
            lengthCm = draft.lengthCm,
            latitude = draft.latitude,
            longitude = draft.longitude,
            placeName = draft.placeName,
            caughtAtMillis = draft.caughtAtMillis,
            photoBase64 = photoBase64
        )

        return awaitWrite(
            write = document.set(catch.toFirestoreMap()),
            logLabel = "Saving catch failed",
            errorRes = R.string.catch_save_failed
        )
    }

    suspend fun updateCatch(
        uid: String,
        id: String,
        species: String,
        weightKg: Double,
        lengthCm: Double?
    ): SaveResult = awaitWrite(
        write = catchesCollection(uid).document(id)
            .update(toUpdateMap(species, weightKg, lengthCm)),
        logLabel = "Updating catch failed",
        errorRes = R.string.catch_update_failed
    )

    /**
     * Deletes the catch owned by the currently signed-in user. The uid is read here so a
     * missing session becomes a controlled error instead of a crash. Like save/update, the
     * write is given a short timeout: offline deletions update the local Firestore cache
     * (and therefore the listeners) immediately and sync when the device is online.
     */
    suspend fun deleteCatch(catchId: String): SaveResult {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return SaveResult.Error(R.string.catch_delete_failed)
        return awaitWrite(
            write = catchesCollection(uid).document(catchId).delete(),
            logLabel = "Deleting catch failed",
            errorRes = R.string.catch_delete_failed
        )
    }

    private suspend fun awaitWrite(
        write: Task<Void>,
        logLabel: String,
        errorRes: Int
    ): SaveResult = try {
        // A timeout means the write is queued locally and will sync when online.
        withTimeoutOrNull(SAVE_TIMEOUT_MILLIS) { write.await() }
        SaveResult.Success
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: FirebaseFirestoreException) {
        Log.w(TAG, "$logLabel: ${error.code}")
        SaveResult.Error(
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                R.string.catch_no_access
            } else {
                errorRes
            }
        )
    } catch (error: Exception) {
        Log.w(TAG, "$logLabel: ${error.javaClass.simpleName}")
        SaveResult.Error(errorRes)
    }

    private fun catchesCollection(uid: String) =
        firestore.collection(USERS_COLLECTION).document(uid).collection(CATCHES_COLLECTION)

    private companion object {
        const val TAG = "CatchRepository"
        const val USERS_COLLECTION = "users"
        const val CATCHES_COLLECTION = "catches"
        const val SAVE_TIMEOUT_MILLIS = 5_000L
    }
}
