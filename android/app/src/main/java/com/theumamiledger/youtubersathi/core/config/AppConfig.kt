package com.theumamiledger.youtubersathi.core.config

import com.theumamiledger.youtubersathi.BuildConfig

object AppConfig {
    val apiBaseUrl: String get() = BuildConfig.API_BASE_URL
    val youtubeChannelUrl: String get() = BuildConfig.YOUTUBE_CHANNEL_URL
    val youtubeChannelHandle: String get() = BuildConfig.YOUTUBE_CHANNEL_HANDLE
    val firestoreDatabaseId: String get() = BuildConfig.FIRESTORE_DATABASE_ID
    val isBackendConfigured: Boolean get() = apiBaseUrl.startsWith("https://")
}
