package com.theumamiledger.youtubersathi

import com.theumamiledger.youtubersathi.core.model.OwnershipPolicy
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthDomainTest {

    @Test
    fun onlyActiveOwnerCanAccessSuperAdminPanel() {
        val owner = TeamMember(
            uid = "u1",
            email = "owner@example.com",
            displayName = "Owner",
            role = UserRole.OWNER,
            active = true
        )
        val inactiveOwner = owner.copy(active = false)
        val admin = owner.copy(uid = "u2", role = UserRole.ADMIN)
        val member = owner.copy(uid = "u3", role = UserRole.MEMBER)

        assertTrue(OwnershipPolicy.canAccessSuperAdmin(owner))
        assertFalse(OwnershipPolicy.canAccessSuperAdmin(inactiveOwner))
        assertFalse(OwnershipPolicy.canAccessSuperAdmin(admin))
        assertFalse(OwnershipPolicy.canAccessSuperAdmin(member))
        assertFalse(OwnershipPolicy.canAccessSuperAdmin(null))
    }

    @Test
    fun assignableInviteRolesNeverIncludeOwner() {
        val roles = OwnershipPolicy.assignableInviteRoles()
        assertFalse(roles.contains(UserRole.OWNER))
        assertEquals(5, roles.size)
    }

    @Test
    fun ownershipTransferConfirmationMustMatchExactly() {
        assertTrue(OwnershipPolicy.isValidTransferConfirmation("TRANSFER_OWNERSHIP"))
        assertFalse(OwnershipPolicy.isValidTransferConfirmation("transfer_ownership"))
        assertFalse(OwnershipPolicy.isValidTransferConfirmation(""))
    }
}
