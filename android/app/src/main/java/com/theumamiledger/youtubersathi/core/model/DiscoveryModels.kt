package com.theumamiledger.youtubersathi.core.model

object DiscoveryAreas {
    val defaultAreas: List<String> = listOf(
        "Kolkata",
        "Haroa",
        "Bhangar",
        "Basirhat",
        "Rajarhat"
    )
    const val REGION_CODE = "IN"
    const val REGION_LABEL = "West Bengal, India"
}

data class FoodTrendItem(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedAt: String?,
    val area: String,
    val whyItMayAttract: String,
    val suggestedHook: String
)

data class PlaceResult(
    val placeId: String,
    val name: String,
    val address: String,
    val category: String?,
    val rating: Double?,
    val userRatingCount: Int?,
    val priceLevel: String?,
    val websiteUrl: String?,
    val googleMapsUrl: String?,
    val openNow: Boolean?,
    val suggestedVideoIdeas: List<String>
)

sealed interface DiscoveryResultState<out T> {
    data object Idle : DiscoveryResultState<Nothing>
    data object Loading : DiscoveryResultState<Nothing>
    data class Available<T>(val items: List<T>, val message: String) : DiscoveryResultState<T>
    data class Unavailable(val message: String) : DiscoveryResultState<Nothing>
}
