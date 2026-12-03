package com.example.angler.auth

import com.example.angler.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {
    @Test
    fun usernameMustNotBeBlank() {
        assertEquals(R.string.auth_username_required, AuthValidator.usernameError(" \t\n"))
    }

    @Test
    fun usernameLengthBoundariesAreEnforced() {
        assertEquals(R.string.auth_username_too_short, AuthValidator.usernameError("abc"))
        assertNull(AuthValidator.usernameError("abcd"))
        assertNull(AuthValidator.usernameError("a".repeat(20)))
        assertEquals(R.string.auth_username_too_long, AuthValidator.usernameError("a".repeat(21)))
    }

    @Test
    fun usernameMustContainOnlyAsciiLettersDigitsOrUnderscore() {
        assertEquals(R.string.auth_username_invalid, AuthValidator.usernameError("юзер123"))
        assertEquals(R.string.auth_username_invalid, AuthValidator.usernameError("user name"))
        assertNull(AuthValidator.usernameError("User_123"))
    }

    @Test
    fun usernameIsTrimmedBeforeValidation() {
        assertNull(AuthValidator.usernameError("  user1  "))
    }

    @Test
    fun passwordMustNotBeEmpty() {
        assertEquals(R.string.auth_password_required, AuthValidator.passwordError(""))
    }

    @Test
    fun passwordLengthBoundaryIsEnforced() {
        assertEquals(R.string.auth_password_too_short, AuthValidator.passwordError("12345"))
        assertNull(AuthValidator.passwordError("123456"))
    }

    @Test
    fun passwordCannotHaveWhitespaceAtEitherEdge() {
        assertEquals(R.string.auth_password_edge_space, AuthValidator.passwordError(" 123456"))
        assertEquals(R.string.auth_password_edge_space, AuthValidator.passwordError("123456 "))
        assertNull(AuthValidator.passwordError("12 3456"))
    }

    @Test
    fun repeatedPasswordMustMatch() {
        assertEquals(
            R.string.auth_password_mismatch,
            AuthValidator.repeatPasswordError("secret1", "secret2")
        )
        assertNull(AuthValidator.repeatPasswordError("secret1", "secret1"))
    }
}
