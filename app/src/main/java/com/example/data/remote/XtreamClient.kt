package com.example.data.remote

import com.example.data.local.XtreamStreamFormat
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class XtreamAccountSummary(
    val status: String,
    val expiryFormatted: String,
    val maxConnections: String
)

data class XtreamSyncResult(
    val account: XtreamAccountSummary,
    val channels: List<ParsedChannelItem>,
    val epgUrl: String
)

class XtreamClient(
    private val httpClient: OkHttpClient
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private val listOfMapsAdapter = moshi.adapter<List<Map<String, Any?>>>(
        Types.newParameterizedType(
            List::class.java,
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
    )

    suspend fun fetchAccountAndStreams(
        rawServerUrl: String,
        username: String,
        password: String,
        streamFormat: XtreamStreamFormat,
        userAgent: String
    ): XtreamSyncResult = withContext(Dispatchers.IO) {
        val baseUrl = UrlValidator.normalizeBaseServerUrl(rawServerUrl)
            ?: throw IllegalArgumentException("Please enter a valid Xtream server URL (http:// or https://).")

        val authJson = executeApiCall(baseUrl, username, password, action = null, userAgent = userAgent)
        val authMap = mapAdapter.fromJson(authJson)
            ?: throw IOException("Invalid response from Xtream server.")

        @Suppress("UNCHECKED_CAST")
        val userInfo = authMap["user_info"] as? Map<String, Any?>
            ?: throw IOException("Authentication failed: server did not return account details.")

        val authFlag = userInfo["auth"]?.toString()?.toDoubleOrNull()?.toInt() ?: 0
        val status = userInfo["status"]?.toString().orEmpty()
        if (authFlag == 0 && !status.equals("Active", ignoreCase = true)) {
            throw IOException("Invalid Xtream Codes username or password.")
        }

        val expSeconds = userInfo["exp_date"]?.toString()?.toLongOrNull()
        val expiryFormatted = if (expSeconds != null && expSeconds > 0L) {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(expSeconds * 1000L))
        } else {
            "Unlimited"
        }
        val maxConnections = userInfo["max_connections"]?.toString().orEmpty().ifBlank { "1" }

        val liveCategories = runCatching {
            parseCategories(
                executeApiCall(baseUrl, username, password, "get_live_categories", userAgent)
            )
        }.getOrDefault(emptyMap())

        val vodCategories = runCatching {
            parseCategories(
                executeApiCall(baseUrl, username, password, "get_vod_categories", userAgent)
            )
        }.getOrDefault(emptyMap())

        val liveStreamsRaw = runCatching {
            listOfMapsAdapter.fromJson(
                executeApiCall(baseUrl, username, password, "get_live_streams", userAgent)
            ).orEmpty()
        }.getOrDefault(emptyList())

        val vodStreamsRaw = runCatching {
            listOfMapsAdapter.fromJson(
                executeApiCall(baseUrl, username, password, "get_vod_streams", userAgent)
            ).orEmpty()
        }.getOrDefault(emptyList())

        val parsedItems = ArrayList<ParsedChannelItem>(liveStreamsRaw.size + vodStreamsRaw.size)
        val encodedUser = java.net.URLEncoder.encode(username, "UTF-8")
        val encodedPass = java.net.URLEncoder.encode(password, "UTF-8")

        liveStreamsRaw.forEachIndexed { idx, row ->
            val streamId = stringField(row, "stream_id")
            if (streamId.isBlank()) return@forEachIndexed
            val name = stringField(row, "name").ifBlank { "Channel ${idx + 1}" }
            val categoryId = stringField(row, "category_id")
            val group = liveCategories[categoryId].orEmpty().ifBlank { "Live TV" }
            val logo = stringField(row, "stream_icon").takeIf { UrlValidator.normalizeHttpUrl(it) != null }.orEmpty()
            val epgId = stringField(row, "epg_channel_id")
            val streamUrl = "$baseUrl/live/$encodedUser/$encodedPass/$streamId.${streamFormat.extension}"

            parsedItems.add(
                ParsedChannelItem(
                    channelNumber = idx + 1,
                    name = name,
                    streamUrl = streamUrl,
                    groupTitle = group,
                    logoUrl = logo,
                    tvgId = epgId,
                    isMovie = false,
                    containerExtension = streamFormat.extension
                )
            )
        }

        vodStreamsRaw.forEachIndexed { idx, row ->
            val streamId = stringField(row, "stream_id")
            if (streamId.isBlank()) return@forEachIndexed
            val name = stringField(row, "name").ifBlank { "Movie ${idx + 1}" }
            val categoryId = stringField(row, "category_id")
            val group = vodCategories[categoryId].orEmpty().ifBlank { "Movies" }
            val poster = stringField(row, "stream_icon").takeIf { UrlValidator.normalizeHttpUrl(it) != null }.orEmpty()
            val ext = stringField(row, "container_extension").lowercase().ifBlank { "mp4" }
            val safeExt = ext.filter { it.isLetterOrDigit() }.ifBlank { "mp4" }
            val streamUrl = "$baseUrl/movie/$encodedUser/$encodedPass/$streamId.$safeExt"

            parsedItems.add(
                ParsedChannelItem(
                    channelNumber = idx + 1,
                    name = name,
                    streamUrl = streamUrl,
                    groupTitle = group,
                    logoUrl = poster,
                    tvgId = stringField(row, "rating"),
                    isMovie = true,
                    containerExtension = safeExt
                )
            )
        }

        val epgHttpUrl = baseUrl.toHttpUrl().newBuilder()
            .addPathSegment("xmltv.php")
            .addQueryParameter("username", username)
            .addQueryParameter("password", password)
            .build()
            .toString()

        XtreamSyncResult(
            account = XtreamAccountSummary(
                status = status.ifBlank { "Active" },
                expiryFormatted = expiryFormatted,
                maxConnections = maxConnections
            ),
            channels = parsedItems,
            epgUrl = epgHttpUrl
        )
    }

    private fun executeApiCall(
        baseUrl: String,
        username: String,
        password: String,
        action: String?,
        userAgent: String
    ): String {
        val urlBuilder = baseUrl.toHttpUrl().newBuilder()
            .addPathSegment("player_api.php")
            .addQueryParameter("username", username)
            .addQueryParameter("password", password)
        if (!action.isNullOrBlank()) {
            urlBuilder.addQueryParameter("action", action)
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code}")
            }
            return response.body?.string() ?: throw IOException("Empty server response")
        }
    }

    private fun parseCategories(json: String): Map<String, String> {
        val rows = listOfMapsAdapter.fromJson(json).orEmpty()
        val result = HashMap<String, String>(rows.size)
        for (row in rows) {
            val id = stringField(row, "category_id")
            val name = stringField(row, "category_name")
            if (id.isNotBlank() && name.isNotBlank()) {
                result[id] = name
            }
        }
        return result
    }

    private fun stringField(map: Map<String, Any?>, key: String): String {
        val value = map[key] ?: return ""
        return when (value) {
            is Number -> {
                val d = value.toDouble()
                if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
            }
            else -> value.toString().trim()
        }
    }
}
