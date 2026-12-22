package com.example.data.remote

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object UrlValidator {

    private val allowedStreamSchemes = setOf("http", "https", "rtsp", "rtmp")
    private val allowedHttpSchemes = setOf("http", "https")

    fun normalizeHttpUrl(raw: String): HttpUrl? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        val parsed = withScheme.toHttpUrlOrNull() ?: return null
        if (parsed.scheme.lowercase() !in allowedHttpSchemes) return null
        if (parsed.host.isBlank()) return null
        return parsed
    }

    fun isValidStreamUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        val scheme = trimmed.substringBefore("://", "").lowercase()
        if (scheme !in allowedStreamSchemes) return false
        if (scheme == "http" || scheme == "https") {
            return trimmed.toHttpUrlOrNull()?.host?.isNotBlank() == true
        }
        return trimmed.length > scheme.length + 4
    }

    fun normalizeBaseServerUrl(raw: String): String? {
        val parsed = normalizeHttpUrl(raw) ?: return null
        return parsed.newBuilder()
            .encodedPath(parsed.encodedPath.trimEnd('/'))
            .query(null)
            .fragment(null)
            .build()
            .toString()
            .trimEnd('/')
    }

    fun redactUrlForDisplay(raw: String): String {
        val parsed = raw.toHttpUrlOrNull() ?: return "Remote server"
        return "${parsed.scheme}://${parsed.host}${if (parsed.port != 80 && parsed.port != 443) ":${parsed.port}" else ""}"
    }
}
