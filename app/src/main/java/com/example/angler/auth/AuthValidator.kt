package com.example.angler.auth

import androidx.annotation.StringRes
import com.example.angler.R

/** Pure validation rules shared by registration and login. */
object AuthValidator {
    @StringRes
    fun usernameError(username: String): Int? {
        val trimmed = username.trim()
        return when {
            trimmed.isEmpty() -> R.string.auth_username_required
            trimmed.length < USERNAME_MIN_LENGTH -> R.string.auth_username_too_short
            trimmed.length > USERNAME_MAX_LENGTH -> R.string.auth_username_too_long
            !USERNAME_PATTERN.matches(trimmed) -> R.string.auth_username_invalid
            else -> null
        }
    }

    @StringRes
    fun passwordError(password: String): Int? = when {
        password.isEmpty() -> R.string.auth_password_required
        password.length < PASSWORD_MIN_LENGTH -> R.string.auth_password_too_short
        password.first().isWhitespace() || password.last().isWhitespace() ->
            R.string.auth_password_edge_space
        else -> null
    }

    @StringRes
    fun repeatPasswordError(password: String, repeatedPassword: String): Int? =
        if (password == repeatedPassword) null else R.string.auth_password_mismatch

    private const val USERNAME_MIN_LENGTH = 4
    private const val USERNAME_MAX_LENGTH = 20
    private const val PASSWORD_MIN_LENGTH = 6
    private val USERNAME_PATTERN = Regex("[A-Za-z0-9_]+")
}
