package com.theumamiledger.youtubersathi.core.model

data class PublicVideoStat(
    val videoId: String,
    val title: String,
    val publishedAt: String,
    val views: Long?,
    val likes: Long?,
    val comments: Long?
)

data class PublicChannelSummary(
    val channelHandle: String,
    val channelId: String?,
    val channelTitle: String?,
    val subscriberCount: Long?,
    val videoCount: Long?,
    val viewCount: Long?,
    val latestVideos: List<PublicVideoStat>
)

data class AiVideoReviewResult(
    val model: String,
    val footageAnalyzed: Boolean,
    val limitations: String,
    val hooks: List<String>,
    val openingSequence: List<String>,
    val thumbnails: List<String>,
    val retention: List<String>,
    val editing: List<String>,
    val storytelling: List<String>,
    val engagement: List<String>,
    val futureIdeas: List<String>
)

sealed interface RemoteState<out T> {
    data object Idle : RemoteState<Nothing>
    data object Loading : RemoteState<Nothing>
    data class Ready<T>(val data: T, val message: String) : RemoteState<T>
    data class Unavailable(val message: String) : RemoteState<Nothing>
}
