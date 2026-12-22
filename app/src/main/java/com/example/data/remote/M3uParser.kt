package com.example.data.remote

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class ParsedChannelItem(
    val channelNumber: Int,
    val name: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String,
    val tvgId: String,
    val isMovie: Boolean,
    val containerExtension: String = ""
)

data class ParsedM3uResult(
    val channels: List<ParsedChannelItem>,
    val detectedEpgUrl: String
)

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*"([^"]*)"""")
    private val movieExtensions = setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv", "flv", "webm")
    private const val MAX_ITEMS = 60_000

    fun parse(inputStream: InputStream): ParsedM3uResult {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        return parseReader(reader)
    }

    fun parseText(content: String): ParsedM3uResult {
        return parseReader(BufferedReader(content.reader()))
    }

    private fun parseReader(reader: BufferedReader): ParsedM3uResult {
        val items = ArrayList<ParsedChannelItem>(256)
        var detectedEpgUrl = ""

        var pendingName = ""
        var pendingGroup = ""
        var pendingLogo = ""
        var pendingTvgId = ""
        var pendingExplicitNumber: Int? = null
        var hasPendingExtInf = false

        var liveCounter = 1
        var movieCounter = 1

        reader.useLines { sequence ->
            for (rawLine in sequence) {
                if (items.size >= MAX_ITEMS) break
                val line = rawLine.trim()
                if (line.isEmpty()) continue

                when {
                    line.startsWith("#EXTM3U", ignoreCase = true) -> {
                        val attrs = extractAttributes(line)
                        val epgCandidate = attrs["url-tvg"]
                            ?: attrs["x-tvg-url"]
                            ?: attrs["tvg-url"]
                            ?: ""
                        if (epgCandidate.isNotBlank() && detectedEpgUrl.isBlank()) {
                            val firstUrl = epgCandidate.split(",").firstOrNull()?.trim().orEmpty()
                            if (UrlValidator.normalizeHttpUrl(firstUrl) != null) {
                                detectedEpgUrl = firstUrl
                            }
                        }
                    }

                    line.startsWith("#EXTINF:", ignoreCase = true) -> {
                        val attrs = extractAttributes(line)
                        val commaIndex = findMetadataCommaIndex(line)
                        val displayName = if (commaIndex >= 0 && commaIndex + 1 < line.length) {
                            line.substring(commaIndex + 1).trim()
                        } else {
                            ""
                        }
                        pendingTvgId = attrs["tvg-id"].orEmpty().trim()
                        pendingLogo = attrs["tvg-logo"].orEmpty().trim()
                            .takeIf { UrlValidator.normalizeHttpUrl(it) != null }
                            .orEmpty()
                        pendingGroup = attrs["group-title"].orEmpty().trim()
                        pendingExplicitNumber = attrs["tvg-chno"]?.trim()?.toIntOrNull()
                            ?.takeIf { it > 0 }
                        pendingName = displayName.ifBlank {
                            attrs["tvg-name"].orEmpty().trim()
                        }
                        hasPendingExtInf = true
                    }

                    line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = line.substringAfter(":", "").trim()
                        if (grp.isNotBlank() && pendingGroup.isBlank()) {
                            pendingGroup = grp
                        }
                    }

                    line.startsWith("#") -> {
                        // Skip other directives (#EXTVLCOPT, #KODIPROP, comments)
                    }

                    else -> {
                        if (UrlValidator.isValidStreamUrl(line)) {
                            val isMovie = detectIsMovie(line, pendingGroup)
                            val ext = extractExtension(line)
                            val resolvedGroup = pendingGroup.ifBlank {
                                if (isMovie) "Movies" else "General"
                            }
                            val resolvedName = pendingName.ifBlank {
                                extractFallbackName(line, if (isMovie) movieCounter else liveCounter)
                            }
                            val number = if (isMovie) {
                                movieCounter++
                            } else {
                                val nextNum = pendingExplicitNumber ?: liveCounter
                                liveCounter = maxOf(liveCounter + 1, nextNum + 1)
                                nextNum
                            }
                            items.add(
                                ParsedChannelItem(
                                    channelNumber = number,
                                    name = resolvedName,
                                    streamUrl = line,
                                    groupTitle = resolvedGroup,
                                    logoUrl = pendingLogo,
                                    tvgId = pendingTvgId,
                                    isMovie = isMovie,
                                    containerExtension = ext
                                )
                            )
                        }
                        if (hasPendingExtInf) {
                            pendingName = ""
                            pendingGroup = ""
                            pendingLogo = ""
                            pendingTvgId = ""
                            pendingExplicitNumber = null
                            hasPendingExtInf = false
                        }
                    }
                }
            }
        }

        // Normalize live channel numbering cleanly starting at 1 if explicit numbers caused gaps or duplicates
        val liveItems = items.filter { !it.isMovie }
        val movieItems = items.filter { it.isMovie }
        val normalized = ArrayList<ParsedChannelItem>(items.size)
        liveItems.forEachIndexed { index, item ->
            normalized.add(item.copy(channelNumber = index + 1))
        }
        movieItems.forEachIndexed { index, item ->
            normalized.add(item.copy(channelNumber = index + 1))
        }

        return ParsedM3uResult(
            channels = normalized,
            detectedEpgUrl = detectedEpgUrl
        )
    }

    private fun extractAttributes(line: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        attrRegex.findAll(line).forEach { match ->
            map[match.groupValues[1].lowercase()] = match.groupValues[2]
        }
        return map
    }

    private fun findMetadataCommaIndex(line: String): Int {
        var inQuotes = false
        for (i in line.indices) {
            when (line[i]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) return i
            }
        }
        return -1
    }

    private fun extractExtension(url: String): String {
        val clean = url.substringBefore('?').substringBefore('#')
        val lastSegment = clean.substringAfterLast('/', "")
        return if ('.' in lastSegment) {
            lastSegment.substringAfterLast('.').lowercase()
        } else {
            ""
        }
    }

    private fun detectIsMovie(url: String, groupTitle: String): Boolean {
        val lowerUrl = url.lowercase()
        if (lowerUrl.contains("/movie/") || lowerUrl.contains("/movies/") || lowerUrl.contains("/vod/")) {
            return true
        }
        val ext = extractExtension(lowerUrl)
        if (ext in movieExtensions) {
            return true
        }
        val lowerGroup = groupTitle.lowercase()
        if ((lowerGroup.contains("vod") || lowerGroup.contains("movie")) &&
            ext != "m3u8" && ext != "ts" && !lowerUrl.contains("/live/")
        ) {
            return ext.isNotBlank()
        }
        return false
    }

    private fun extractFallbackName(url: String, index: Int): String {
        val clean = url.substringBefore('?').substringAfterLast('/')
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        return clean.ifBlank { "Channel $index" }
    }
}
