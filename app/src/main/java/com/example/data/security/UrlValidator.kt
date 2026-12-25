package com.example.data.security

import android.net.Uri
import java.net.InetAddress
import java.util.Locale

/**
 * Validates outbound media URLs and sanitizes saved filenames before downloading.
 */
object UrlValidator {

    sealed class ValidationResult {
        data class Valid(val normalizedUrl: String, val host: String) : ValidationResult()
        data class Invalid(val reason: String) : ValidationResult()
    }

    fun validateDownloadUrl(rawUrl: String): ValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid("Enter an authorized HTTPS photo or video URL.")
        }

        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
            ?: return ValidationResult.Invalid("That doesn't look like a valid URL.")

        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "https") {
            return ValidationResult.Invalid("Only secure HTTPS media URLs are supported.")
        }

        val host = uri.host?.lowercase(Locale.US)?.trim().orEmpty()
        if (host.isEmpty()) {
            return ValidationResult.Invalid("URL is missing a valid hostname.")
        }

        if (isBlockedHost(host)) {
            return ValidationResult.Invalid("Local or private network addresses cannot be downloaded.")
        }

        // Flag standard Instagram web post URLs honestly so users know official APIs don't allow scraping.
        val path = uri.path?.lowercase(Locale.US).orEmpty()
        if ((host == "instagram.com" || host == "www.instagram.com" || host == "m.instagram.com") &&
            (path.startsWith("/p/") || path.startsWith("/reel/") || path.startsWith("/reels/") || path.startsWith("/stories/"))
        ) {
            return ValidationResult.Invalid(
                "Instagram post page links can't be scraped. Connect your Instagram account via official OAuth or paste a direct authorized media file URL."
            )
        }

        return ValidationResult.Valid(trimmed, host)
    }

    fun extractFirstHttpsUrl(sharedText: String): String? {
        val regex = Regex("https://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
        return regex.find(sharedText)?.value?.trimEnd('.', ',', ')', ';')
    }

    fun sanitizeFileName(rawName: String, fallbackPrefix: String, extension: String): String {
        val cleaned = rawName
            .substringAfterLast('/')
            .substringBefore('?')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('.', '_', ' ')
            .take(64)
        val base = if (cleaned.isNotBlank()) cleaned.substringBeforeLast('.') else ""
        val safeBase = if (base.isNotBlank()) base else "${fallbackPrefix}_${System.currentTimeMillis()}"
        val safeExt = extension.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").ifBlank { "jpg" }
        return "${safeBase}.${safeExt}"
    }

    private fun isBlockedHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) {
            return true
        }
        // Check literal IPv4 / IPv6 addresses without triggering DNS on main thread
        val unbracketed = host.removePrefix("[").removeSuffix("]")
        val looksLikeIp = unbracketed.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) || unbracketed.contains(':')
        if (!looksLikeIp) return false

        return runCatching {
            val address = InetAddress.getByName(unbracketed)
            address.isLoopbackAddress ||
                address.isAnyLocalAddress ||
                address.isLinkLocalAddress ||
                address.isSiteLocalAddress ||
                address.isMulticastAddress ||
                isCarrierGradeNat(address.address)
        }.getOrDefault(true)
    }

    private fun isCarrierGradeNat(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val first = bytes[0].toInt() and 0xFF
        val second = bytes[1].toInt() and 0xFF
        return first == 100 && second in 64..127
    }
}
