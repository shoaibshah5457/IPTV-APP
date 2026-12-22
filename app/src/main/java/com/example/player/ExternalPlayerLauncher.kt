package com.example.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.remote.UrlValidator

object ExternalPlayerLauncher {

    fun launch(context: Context, streamUrl: String, title: String): Result<Unit> {
        if (!UrlValidator.isValidStreamUrl(streamUrl)) {
            return Result.failure(IllegalArgumentException("Invalid stream URL."))
        }
        return runCatching {
            val mimeType = detectMimeType(streamUrl)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(streamUrl), mimeType)
                putExtra("title", title)
                putExtra("name", title)
                putExtra("secure_uri", true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(viewIntent, "Play \"$title\" with…").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun detectMimeType(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".m3u8") -> "application/x-mpegURL"
            clean.endsWith(".mpd") -> "application/dash+xml"
            clean.endsWith(".ts") -> "video/mp2t"
            clean.endsWith(".mkv") -> "video/x-matroska"
            clean.endsWith(".mp4") -> "video/mp4"
            else -> "video/*"
        }
    }
}
