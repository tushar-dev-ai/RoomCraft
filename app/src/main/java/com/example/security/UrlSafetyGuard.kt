package com.example.security

import java.net.InetAddress
import java.net.URI
import java.util.Locale

sealed interface UrlCheckResult {
    data class Allowed(val normalizedUrl: String, val host: String) : UrlCheckResult
    data class Blocked(val reason: String) : UrlCheckResult
}

/**
 * Strict outbound URL validator to prevent unsafe link requests, cleartext downgrades,
 * loopback/private network access, and cloud metadata probing.
 */
object UrlSafetyGuard {
    private val allowedHostSuffixes = listOf(
        "roomcraft.app",
        "firebaseapp.com",
        "googleapis.com",
        "googleusercontent.com",
        "pinterest.com",
        "archdaily.com",
        "dezeen.com",
        "ikea.com",
        "westelm.com",
    )

    private val blockedExactHosts = setOf(
        "localhost",
        "localhost.localdomain",
        "metadata.google.internal",
        "metadata",
        "0.0.0.0",
        "::1",
    )

    fun validate(rawUrl: String): UrlCheckResult {
        val candidate = rawUrl.trim()
        if (candidate.isEmpty()) {
            return UrlCheckResult.Blocked("Enter a web link to verify.")
        }
        if (candidate.length > 512) {
            return UrlCheckResult.Blocked("Link exceeds maximum allowed length.")
        }
        val uri = try {
            URI(candidate)
        } catch (_: Exception) {
            return UrlCheckResult.Blocked("Link format is invalid.")
        }

        val scheme = uri.scheme?.lowercase(Locale.US) ?: ""
        if (scheme != "https") {
            return UrlCheckResult.Blocked("Only encrypted https:// links are allowed.")
        }
        if (uri.userInfo != null) {
            return UrlCheckResult.Blocked("Embedded credentials in links are blocked.")
        }

        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: ""
        if (host.isEmpty()) {
            return UrlCheckResult.Blocked("Link must include a valid domain name.")
        }
        if (host in blockedExactHosts || host.endsWith(".local") || host.endsWith(".internal")) {
            return UrlCheckResult.Blocked("Internal or local network addresses are blocked.")
        }

        val port = uri.port
        if (port != -1 && port != 443) {
            return UrlCheckResult.Blocked("Non-standard ports are blocked for outbound links.")
        }

        if (looksLikeIpLiteral(host)) {
            if (isDisallowedIp(host)) {
                return UrlCheckResult.Blocked("Private, loopback, or metadata IP addresses are blocked.")
            }
            return UrlCheckResult.Blocked("Direct IP address links are blocked. Use an approved domain.")
        }

        val hostAllowed = allowedHostSuffixes.any { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
        if (!hostAllowed) {
            return UrlCheckResult.Blocked("Domain \"$host\" is not on the approved outbound allowlist.")
        }

        return UrlCheckResult.Allowed(normalizedUrl = uri.toASCIIString(), host = host)
    }

    private fun looksLikeIpLiteral(host: String): Boolean {
        if (host.contains(":")) return true
        return host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) ||
            host.matches(Regex("^0x[0-9a-f]+$", RegexOption.IGNORE_CASE)) ||
            host.matches(Regex("^\\d+$"))
    }

    private fun isDisallowedIp(ipText: String): Boolean {
        return try {
            val addr = InetAddress.getByName(ipText)
            val bytes = addr.address
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress ||
                addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isMulticastAddress
            ) {
                return true
            }
            if (bytes.size == 4) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                if (b0 == 100 && b1 in 64..127) return true // CGNAT 100.64.0.0/10
                if (b0 == 169 && b1 == 254) return true // Link-local / cloud metadata
                if (b0 == 127 || b0 == 0 || b0 == 10) return true
                if (b0 == 172 && b1 in 16..31) return true
                if (b0 == 192 && b1 == 168) return true
            }
            false
        } catch (_: Exception) {
            true
        }
    }
}
