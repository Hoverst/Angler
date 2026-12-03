package com.example.angler.auth

import androidx.annotation.StringRes
import com.example.angler.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

sealed interface AuthResult {
    data object Success : AuthResult
    data class Error(@param:StringRes val message: Int) : AuthResult
}

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun register(username: String, password: String): AuthResult = safely {
        val normalizedUsername = username.trim()
        val result = auth.createUserWithEmailAndPassword(
            AuthEmail.fromUsername(normalizedUsername),
            password
        ).await()
        val profile = UserProfileChangeRequest.Builder()
            .setDisplayName(normalizedUsername)
            .build()
        result.user?.updateProfile(profile)?.await()
        AuthResult.Success
    }

    suspend fun login(username: String, password: String): AuthResult = safely {
        auth.signInWithEmailAndPassword(
            AuthEmail.fromUsername(username),
            password
        ).await()
        AuthResult.Success
    }

    fun logout() {
        auth.signOut()
    }

    private suspend fun safely(action: suspend () -> AuthResult): AuthResult = try {
        action()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: FirebaseAuthUserCollisionException) {
        AuthResult.Error(R.string.auth_username_taken)
    } catch (_: FirebaseAuthInvalidCredentialsException) {
        AuthResult.Error(R.string.auth_invalid_credentials)
    } catch (_: FirebaseAuthInvalidUserException) {
        AuthResult.Error(R.string.auth_invalid_credentials)
    } catch (_: FirebaseNetworkException) {
        AuthResult.Error(R.string.auth_network_error)
    } catch (_: FirebaseTooManyRequestsException) {
        AuthResult.Error(R.string.auth_too_many_requests)
    } catch (_: Exception) {
        AuthResult.Error(R.string.auth_generic_error)
    }
}
