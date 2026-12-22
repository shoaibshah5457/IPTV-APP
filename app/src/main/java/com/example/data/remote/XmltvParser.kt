package com.example.data.remote

import android.util.Xml
import com.example.data.local.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

object XmltvParser {

    private const val MAX_EPG_PROGRAMS = 25_000

    fun parse(
        inputStream: InputStream,
        playlistId: Long,
        relevantTvgIds: Set<String>
    ): List<EpgProgramEntity> {
        val buffered = BufferedInputStream(inputStream)
        val stream = unwrapIfGzip(buffered)

        val parser = Xml.newPullParser().apply {
            // Disable external DTD/entity resolution for safe untrusted XMLTV parsing
            runCatching { setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false) }
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(stream, null)
        }

        val now = System.currentTimeMillis()
        val windowStart = now - 2L * 60L * 60L * 1000L
        val windowEnd = now + 24L * 60L * 60L * 1000L

        val normalizedIds = relevantTvgIds
            .asSequence()
            .filter { it.isNotBlank() }
            .map { it.lowercase(Locale.ROOT) }
            .toHashSet()

        val programs = ArrayList<EpgProgramEntity>(512)

        var inProgramme = false
        var currentChannelId = ""
        var currentStart = 0L
        var currentStop = 0L
        var currentTitle = ""
        var currentDesc = ""
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && programs.size < MAX_EPG_PROGRAMS) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty().lowercase(Locale.ROOT)
                    if (currentTag == "programme") {
                        val channelAttr = parser.getAttributeValue(null, "channel").orEmpty().trim()
                        val matchesPlaylist = normalizedIds.isEmpty() ||
                            normalizedIds.contains(channelAttr.lowercase(Locale.ROOT))
                        if (matchesPlaylist && channelAttr.isNotBlank()) {
                            val startMs = parseXmltvTime(parser.getAttributeValue(null, "start"))
                            val stopMs = parseXmltvTime(parser.getAttributeValue(null, "stop"))
                            if (startMs > 0L && stopMs > startMs && stopMs >= windowStart && startMs <= windowEnd) {
                                inProgramme = true
                                currentChannelId = channelAttr
                                currentStart = startMs
                                currentStop = stopMs
                                currentTitle = ""
                                currentDesc = ""
                            }
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val text = parser.text.orEmpty().trim()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> if (currentTitle.isEmpty()) currentTitle = text
                                "desc" -> if (currentDesc.isEmpty()) currentDesc = text
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val endName = parser.name.orEmpty().lowercase(Locale.ROOT)
                    if (endName == "programme" && inProgramme) {
                        if (currentTitle.isNotBlank()) {
                            programs.add(
                                EpgProgramEntity(
                                    playlistId = playlistId,
                                    tvgId = currentChannelId,
                                    title = currentTitle,
                                    description = currentDesc,
                                    startTimeMs = currentStart,
                                    endTimeMs = currentStop
                                )
                            )
                        }
                        inProgramme = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        return programs
    }

    private fun unwrapIfGzip(stream: BufferedInputStream): InputStream {
        stream.mark(2)
        val b1 = stream.read()
        val b2 = stream.read()
        stream.reset()
        return if (b1 == 0x1f && b2 == 0x8b) {
            GZIPInputStream(stream)
        } else {
            stream
        }
    }

    private fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
        val formats = listOf("yyyyMMddHHmmss Z", "yyyyMMddHHmmssZ", "yyyyMMddHHmmss")
        for (pattern in formats) {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = true
            }
            val parsed = runCatching { sdf.parse(cleaned)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }
}
