package com.example.data.support

import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val DEVELOPER_ADMIN_EMAIL = "shoaibshah5457@gmail.com"

enum class SupportCategory(val label: String) {
    FEEDBACK("General Feedback"),
    STREAM_ISSUE("Stream / M3U Issue"),
    BUG_REPORT("Bug Report"),
    FEATURE_REQUEST("Feature Idea");

    companion object {
        fun fromStored(raw: String?): SupportCategory =
            entries.firstOrNull { it.name == raw } ?: FEEDBACK
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    RESOLVED("Resolved");

    companion object {
        fun fromStored(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class DiagnosticShareOption(val label: String, val subtitle: String) {
    NONE("Do not share link", "Send feedback only — no playlist info attached"),
    REDACTED_HOST("Share host only (safer)", "Redacts username, password & tokens from the link"),
    FULL_LINK("Share full link for debugging", "Only if you want Shoaib to test your exact playlist URL")
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val displayName: String = "",
    val category: String = SupportCategory.FEEDBACK.name,
    val message: String = "",
    val sharePlaylistDiagnostics: Boolean = false,
    val playlistType: String = "",
    val diagnosticLink: String = "",
    val deviceSummary: String = "",
    val appVersion: String = "1.0",
    val status: String = TicketStatus.OPEN.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): SupportCategory = SupportCategory.fromStored(category)
    fun statusEnum(): TicketStatus = TicketStatus.fromStored(status)
}

/**
 * Redacts sensitive query parameters (password, username, token, key) from a playlist URL
 * so users can safely share server host/path diagnostics without leaking private credentials.
 */
fun redactPlaylistUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return ""
    return try {
        val uri = Uri.parse(trimmed)
        val scheme = uri.scheme ?: "https"
        val host = uri.host ?: return trimmed.take(80)
        val portPart = if (uri.port != -1) ":${uri.port}" else ""
        val path = uri.encodedPath.orEmpty()
        val hasQuery = !uri.encodedQuery.isNullOrBlank()
        val suffix = if (hasQuery) "?[credentials redacted]" else ""
        "$scheme://$host$portPart$path$suffix".take(480)
    } catch (_: Exception) {
        trimmed.substringBefore("?").take(480)
    }
}
