package com.nova.browser

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Resolves text entered in the address/search field into a web URL. */
object UrlResolver {
    fun resolve(input: String): String {
        val value = input.trim()
        if (value.isEmpty()) return "https://www.google.com"

        if (value.startsWith("https://", ignoreCase = true) ||
            value.startsWith("http://", ignoreCase = true)
        ) return value

        val looksLikeHost = !value.contains(' ') &&
            (value.equals("localhost", ignoreCase = true) ||
             value.startsWith("localhost:", ignoreCase = true) ||
             value.contains('.') ||
             value.startsWith("127.0.0.1"))

        return if (looksLikeHost) {
            "https://$value"
        } else {
            val query = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            "https://www.google.com/search?q=$query"
        }
    }
}
