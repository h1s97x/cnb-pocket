package dev.h1s97x.cnbpocket.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenScopesTest {

    @Test
    fun `write scope satisfies read requirement`() {
        assertTrue(listOf("repo-basic-info:rw").grants("repo-basic-info:r"))
    }

    @Test
    fun `read scope does not satisfy write requirement`() {
        assertFalse(listOf("repo-basic-info:r").grants("repo-basic-info:rw"))
    }

    @Test
    fun `different scope with same access does not match`() {
        assertFalse(listOf("repo-issue:rw").grants("repo-basic-info:r"))
    }

    @Test
    fun `wildcard satisfies read and write requirements`() {
        val scopes = listOf("*")
        assertTrue(scopes.grants("repo-basic-info:r"))
        assertTrue(scopes.grants("repo-pr:rw"))
    }

    @Test
    fun `core home scopes do not include optional features`() {
        assertTrue(TokenScopes.core.contains("account-engage:r"))
        assertFalse(TokenScopes.core.contains("repo-code:r"))
        assertFalse(TokenScopes.core.contains("repo-issue:r"))
    }
}
