package com.theumamiledger.youtubersathi.core.model

enum class UserRole(val key: String, val displayLabel: String) {
    OWNER("owner", "Owner & Super Admin"),
    ADMIN("admin", "Admin"),
    EDITOR("editor", "Video Editor"),
    VIDEOGRAPHER("videographer", "Videographer"),
    RESEARCHER("researcher", "Content Researcher"),
    MEMBER("member", "Team Member");

    val isSuperAdmin: Boolean get() = this == OWNER
    val canModerate: Boolean get() = this == OWNER || this == ADMIN
    val canPostAnnouncements: Boolean get() = this == OWNER || this == ADMIN
    val canManageAllTasks: Boolean get() = this == OWNER || this == ADMIN
    val canViewPrivateAnalytics: Boolean get() = this == OWNER
    val canManageTeamRoles: Boolean get() = this == OWNER
    val canConnectYouTubeOAuth: Boolean get() = this == OWNER

    companion object {
        fun fromKey(raw: String?): UserRole? =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class DataAvailability {
    AVAILABLE,
    UNAVAILABLE,
    REQUIRES_OWNER_AUTH,
    ERROR
}

enum class YouTubeMetricScope {
    PUBLIC_DATA_API,
    PRIVATE_OWNER_ANALYTICS
}

data class DashboardModuleStatus(
    val id: String,
    val title: String,
    val description: String,
    val phaseLabel: String,
    val availability: DataAvailability
)
