package com.theumamiledger.youtubersathi

import com.theumamiledger.youtubersathi.core.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelTest {

    @Test
    fun ownerHasAllSuperAdminCapabilities() {
        assertTrue(UserRole.OWNER.isSuperAdmin)
        assertTrue(UserRole.OWNER.canManageTeamRoles)
        assertTrue(UserRole.OWNER.canConnectYouTubeOAuth)
        assertTrue(UserRole.OWNER.canViewPrivateAnalytics)
        assertTrue(UserRole.OWNER.canModerate)
    }

    @Test
    fun nonOwnerRolesCannotAccessSuperAdminCapabilities() {
        UserRole.entries.filter { it != UserRole.OWNER }.forEach { role ->
            assertFalse("${role.name} must not be super admin", role.isSuperAdmin)
            assertFalse("${role.name} must not manage roles", role.canManageTeamRoles)
            assertFalse("${role.name} must not connect YouTube OAuth", role.canConnectYouTubeOAuth)
            assertFalse("${role.name} must not view private analytics", role.canViewPrivateAnalytics)
        }
    }

    @Test
    fun roleParsingRejectsUnknownValues() {
        assertEquals(UserRole.EDITOR, UserRole.fromKey("editor"))
        assertEquals(UserRole.ADMIN, UserRole.fromKey(" ADMIN "))
        assertNull(UserRole.fromKey("superadmin"))
        assertNull(UserRole.fromKey(null))
    }
}
