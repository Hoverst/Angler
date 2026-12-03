package com.example.angler.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AuthEmailTest {
    @Test
    fun usernameCaseDoesNotMatter() {
        val expected = AuthEmail.fromUsername("CaseTest1")

        assertEquals(expected, AuthEmail.fromUsername("casetest1"))
        assertEquals(expected, AuthEmail.fromUsername("CASETEST1"))
        assertEquals(expected, AuthEmail.fromUsername("  CaseTest1 "))
    }

    @Test
    fun usernameBecomesLowercaseEmailWithDomain() {
        assertEquals(
            "testuser1@${AuthConstants.EMAIL_DOMAIN}",
            AuthEmail.fromUsername("TestUser1")
        )
    }

    @Test
    fun emailNeverContainsUppercaseLetters() {
        val email = AuthEmail.fromUsername("CaseTest1")

        assertEquals(email, email.lowercase())
    }

    @Test
    fun differentUsernamesGiveDifferentEmails() {
        assertNotEquals(
            AuthEmail.fromUsername("user_1"),
            AuthEmail.fromUsername("user1")
        )
    }

    @Test
    fun displayNameKeepsOriginalCase() {
        assertEquals(
            "CaseTest1",
            displayNameOrFallback("CaseTest1", "casetest1@users.angler.app", "рибалко")
        )
    }

    @Test
    fun displayNameIsTrimmed() {
        assertEquals(
            "CaseTest1",
            displayNameOrFallback("  CaseTest1  ", "casetest1@users.angler.app", "рибалко")
        )
    }

    @Test
    fun nullOrBlankDisplayNameFallsBackToEmailPrefix() {
        assertEquals(
            "casetest1",
            displayNameOrFallback(null, "casetest1@users.angler.app", "рибалко")
        )
        assertEquals(
            "casetest1",
            displayNameOrFallback("   ", "casetest1@users.angler.app", "рибалко")
        )
    }

    @Test
    fun missingDisplayNameAndEmailFallsBackToFinalName() {
        assertEquals("рибалко", displayNameOrFallback(null, null, "рибалко"))
        assertEquals("рибалко", displayNameOrFallback("", "", "рибалко"))
        assertEquals("рибалко", displayNameOrFallback(null, "@users.angler.app", "рибалко"))
    }
}
