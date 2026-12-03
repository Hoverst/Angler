package com.example.angler.auth

internal object AuthConstants {
    const val EMAIL_DOMAIN = "users.angler.app"
}

/**
 * The single source of truth for turning a typed username into the Firebase email.
 * Usernames are case-insensitive; the original case is kept separately as `displayName`.
 */
object AuthEmail {
    fun fromUsername(username: String): String =
        username.trim().lowercase() + "@" + AuthConstants.EMAIL_DOMAIN
}

/**
 * Resolves the name shown in the UI: the original registration case first, then the
 * email prefix (lowercase), and finally the provided fallback (e.g. "рибалко").
 */
fun displayNameOrFallback(
    displayName: String?,
    email: String?,
    fallback: String
): String {
    val trimmedName = displayName?.trim()
    if (!trimmedName.isNullOrEmpty()) return trimmedName

    val emailPrefix = email?.substringBefore('@')?.trim()
    if (!emailPrefix.isNullOrEmpty()) return emailPrefix

    return fallback
}
