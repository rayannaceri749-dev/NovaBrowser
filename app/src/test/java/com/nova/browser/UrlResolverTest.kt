package com.nova.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlResolverTest {
    @Test
    fun keepsExplicitHttpsUrl() {
        assertEquals("https://example.com", UrlResolver.resolve("https://example.com"))
    }

    @Test
    fun addsHttpsToHostLikeText() {
        assertEquals("https://example.com", UrlResolver.resolve("example.com"))
    }

    @Test
    fun sendsSearchTextToGoogle() {
        assertEquals("https://www.google.com/search?q=hola+mundo", UrlResolver.resolve("hola mundo"))
    }

    @Test
    fun trimsWhitespace() {
        assertEquals("https://example.com", UrlResolver.resolve("  example.com  "))
    }

    @Test
    fun defaultsEmptyInputToGoogle() {
        assertEquals("https://www.google.com", UrlResolver.resolve("  "))
    }
}
