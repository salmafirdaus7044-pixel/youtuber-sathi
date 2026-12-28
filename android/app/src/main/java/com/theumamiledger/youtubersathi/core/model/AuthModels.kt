package com.theumamiledger.youtubersathi.core.model

data class TeamMember(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String = "",
    val role: UserRole,
    val active: Boolean = true
)

data class TeamInvite(
    val email: String,
    val role: UserRole,
    val status: String
)

sealed interface AuthUiState {
    data object SignedOut : AuthUiState
    data object Loading : AuthUiState
    data class Authenticated(val member: TeamMember) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

object OwnershipPolicy {
    const val TRANSFER_CONFIRMATION = "TRANSFER_OWNERSHIP"

    fun canAccessSuperAdmin(member: TeamMember?): Boolean =
        member != null && member.active && member.role.isSuperAdmin

    fun isValidTransferConfirmation(input: String): Boolean =
        input == TRANSFER_CONFIRMATION

    fun assignableInviteRoles(): List<UserRole> =
        UserRole.entries.filter { it != UserRole.OWNER }
}
