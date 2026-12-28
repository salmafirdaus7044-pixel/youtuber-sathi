package com.theumamiledger.youtubersathi.core.network

import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.AiVideoReviewResult
import com.theumamiledger.youtubersathi.core.model.PublicChannelSummary
import com.theumamiledger.youtubersathi.core.model.PublicVideoStat
import com.theumamiledger.youtubersathi.core.model.RemoteState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AnalyticsApiClient {

    suspend fun fetchPublicChannel(): RemoteState<PublicChannelSummary> =
        withContext(Dispatchers.IO) {
            if (!AppConfig.isBackendConfigured) {
                return@withContext RemoteState.Unavailable(
                    "Data unavailable: Cloud Run backend URL is not configured yet for YouTube Data API v3."
                )
            }
            return@withContext try {
                val url = "${AppConfig.apiBaseUrl.trimEnd('/')}/api/v1/youtube/public/channel"
                val json = JSONObject(request("GET", url))
                val msg = json.optString("message", "Data unavailable")
                if (json.optString("status") != "available") {
                    return@withContext RemoteState.Unavailable(msg)
                }
                val videos = mutableListOf<PublicVideoStat>()
                val arr = json.optJSONArray("latestVideos")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        videos.add(
                            PublicVideoStat(
                                videoId = o.optString("videoId"),
                                title = o.optString("title"),
                                publishedAt = o.optString("publishedAt"),
                                views = o.optNullableLong("views"),
                                likes = o.optNullableLong("likes"),
                                comments = o.optNullableLong("comments")
                            )
                        )
                    }
                }
                RemoteState.Ready(
                    PublicChannelSummary(
                        channelHandle = json.optString("channelHandle", AppConfig.youtubeChannelHandle),
                        channelId = json.optString("channelId").takeIf { it.isNotBlank() },
                        channelTitle = json.optString("channelTitle").takeIf { it.isNotBlank() },
                        subscriberCount = json.optNullableLong("subscriberCount"),
                        videoCount = json.optNullableLong("videoCount"),
                        viewCount = json.optNullableLong("viewCount"),
                        latestVideos = videos
                    ),
                    msg
                )
            } catch (_: Exception) {
                RemoteState.Unavailable("Data unavailable: could not reach YouTube public stats service.")
            }
        }

    suspend fun requestAiVideoReview(
        videoTitle: String,
        ownerNotes: String
    ): RemoteState<AiVideoReviewResult> = withContext(Dispatchers.IO) {
        if (!AppConfig.isBackendConfigured) {
            return@withContext RemoteState.Unavailable(
                "Data unavailable: Cloud Run backend URL is not configured yet for Gemini AI review. Note: a personal Gemini subscription does not include API access."
            )
        }
        return@withContext try {
            val url = "${AppConfig.apiBaseUrl.trimEnd('/')}/api/v1/ai/review-video"
            val payload = JSONObject().apply {
                put("videoTitle", videoTitle.trim())
                if (ownerNotes.isNotBlank()) put("ownerNotes", ownerNotes.trim())
            }
            val json = JSONObject(request("POST", url, payload.toString()))
            val msg = json.optString("message", "Data unavailable")
            if (json.optString("status") != "available") {
                return@withContext RemoteState.Unavailable(msg)
            }
            val rec = json.optJSONObject("recommendations")
                ?: return@withContext RemoteState.Unavailable(msg)

            RemoteState.Ready(
                AiVideoReviewResult(
                    model = json.optString("model", "gemini"),
                    footageAnalyzed = json.optBoolean("footageAnalyzed", false),
                    limitations = json.optString("limitations"),
                    hooks = rec.optJSONArray("hooks").toStringList(),
                    openingSequence = rec.optJSONArray("openingSequence").toStringList(),
                    thumbnails = rec.optJSONArray("thumbnails").toStringList(),
                    retention = rec.optJSONArray("retention").toStringList(),
                    editing = rec.optJSONArray("editing").toStringList(),
                    storytelling = rec.optJSONArray("storytelling").toStringList(),
                    engagement = rec.optJSONArray("engagement").toStringList(),
                    futureIdeas = rec.optJSONArray("futureIdeas").toStringList()
                ),
                msg
            )
        } catch (_: Exception) {
            RemoteState.Unavailable("Data unavailable: could not reach Gemini AI review service.")
        }
    }

    private fun request(method: String, urlString: String, body: String? = null): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body) }
            }
        }
        try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key) else null

    private fun JSONArray?.toStringList(): List<String> = buildList {
        if (this@toStringList != null) {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotBlank()) add(item)
            }
        }
    }
}
