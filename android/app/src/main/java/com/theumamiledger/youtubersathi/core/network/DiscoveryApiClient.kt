package com.theumamiledger.youtubersathi.core.network

import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.DiscoveryResultState
import com.theumamiledger.youtubersathi.core.model.FoodTrendItem
import com.theumamiledger.youtubersathi.core.model.PlaceResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Lightweight HTTPS client talking exclusively to the Cloud Run backend proxy.
 * Holds zero API keys inside the Android APK and never fabricates fallback data.
 */
object DiscoveryApiClient {

    suspend fun fetchFoodTrends(
        area: String,
        query: String = ""
    ): DiscoveryResultState<FoodTrendItem> = withContext(Dispatchers.IO) {
        if (!AppConfig.isBackendConfigured) {
            return@withContext DiscoveryResultState.Unavailable(
                "Data unavailable: Cloud Run backend URL is not configured yet. Deploy the backend proxy to stream live food-only RSS trends for $area."
            )
        }

        val encodedArea = URLEncoder.encode(area.trim(), "UTF-8")
        val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "${AppConfig.apiBaseUrl.trimEnd('/')}/api/v1/trends/food?area=$encodedArea&q=$encodedQuery"

        return@withContext try {
            val body = httpGet(url)
            val json = JSONObject(body)
            val status = json.optString("status", "unavailable")
            val message = json.optString("message", "Data unavailable")
            if (status != "available") {
                return@withContext DiscoveryResultState.Unavailable(message)
            }

            val arr = json.optJSONArray("items") ?: return@withContext DiscoveryResultState.Unavailable(message)
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val sourceUrl = o.optString("sourceUrl")
                    if (!sourceUrl.startsWith("https://")) continue
                    add(
                        FoodTrendItem(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            sourceName = o.optString("sourceName", "RSS"),
                            sourceUrl = sourceUrl,
                            publishedAt = o.optString("publishedAt").takeIf { it.isNotBlank() },
                            area = o.optString("area", area),
                            whyItMayAttract = o.optString("whyItMayAttract"),
                            suggestedHook = o.optString("suggestedHook")
                        )
                    )
                }
            }
            if (items.isEmpty()) DiscoveryResultState.Unavailable(message)
            else DiscoveryResultState.Available(items, message)
        } catch (_: Exception) {
            DiscoveryResultState.Unavailable(
                "Data unavailable: could not reach the food trends service."
            )
        }
    }

    suspend fun searchPlacesByArea(
        area: String,
        query: String = ""
    ): DiscoveryResultState<PlaceResult> {
        val encodedArea = URLEncoder.encode(area.trim(), "UTF-8")
        val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
        return fetchPlaces("/api/v1/places/search?area=$encodedArea&q=$encodedQuery", area)
    }

    suspend fun searchPlacesNearby(
        latitude: Double,
        longitude: Double
    ): DiscoveryResultState<PlaceResult> {
        return fetchPlaces("/api/v1/places/search?lat=$latitude&lng=$longitude", "GPS")
    }

    private suspend fun fetchPlaces(
        pathAndQuery: String,
        label: String
    ): DiscoveryResultState<PlaceResult> = withContext(Dispatchers.IO) {
        if (!AppConfig.isBackendConfigured) {
            return@withContext DiscoveryResultState.Unavailable(
                "Data unavailable: Cloud Run backend URL is not configured yet for Google Places API (New) lookup ($label)."
            )
        }
        return@withContext try {
            val body = httpGet("${AppConfig.apiBaseUrl.trimEnd('/')}$pathAndQuery")
            val json = JSONObject(body)
            val status = json.optString("status", "unavailable")
            val message = json.optString("message", "Data unavailable")
            if (status != "available") {
                return@withContext DiscoveryResultState.Unavailable(message)
            }
            val arr = json.optJSONArray("places") ?: return@withContext DiscoveryResultState.Unavailable(message)
            val places = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ideasArr = o.optJSONArray("suggestedVideoIdeas")
                    val ideas = buildList {
                        if (ideasArr != null) {
                            for (j in 0 until ideasArr.length()) {
                                val text = ideasArr.optString(j)
                                if (text.isNotBlank()) add(text)
                            }
                        }
                    }
                    add(
                        PlaceResult(
                            placeId = o.optString("placeId"),
                            name = o.optString("name"),
                            address = o.optString("address"),
                            category = o.optString("category").takeIf { it.isNotBlank() },
                            rating = if (o.has("rating") && !o.isNull("rating")) o.optDouble("rating") else null,
                            userRatingCount = if (o.has("userRatingCount") && !o.isNull("userRatingCount")) o.optInt("userRatingCount") else null,
                            priceLevel = o.optString("priceLevel").takeIf { it.isNotBlank() },
                            websiteUrl = o.optString("websiteUrl").takeIf { it.startsWith("https://") },
                            googleMapsUrl = o.optString("googleMapsUrl").takeIf { it.startsWith("https://") },
                            openNow = if (o.has("openNow") && !o.isNull("openNow")) o.optBoolean("openNow") else null,
                            suggestedVideoIdeas = ideas
                        )
                    )
                }
            }
            if (places.isEmpty()) DiscoveryResultState.Unavailable(message)
            else DiscoveryResultState.Available(places, message)
        } catch (_: Exception) {
            DiscoveryResultState.Unavailable(
                "Data unavailable: could not reach the nearby places service."
            )
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
