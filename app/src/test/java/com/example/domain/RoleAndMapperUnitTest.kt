package com.example.domain

import com.example.data.model.RoleGuard
import com.example.data.model.StaffRole
import com.example.data.model.UserIdMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RoleAndMapperUnitTest {

    @Test
    fun userIdMapper_convertsValidUserIdToSyntheticEmail() {
        assertEquals("dev_bhu.01@aiufest.internal", UserIdMapper.toSyntheticEmail("  Dev_BHU.01 "))
        assertEquals("dev_bhu.01", UserIdMapper.fromSyntheticEmail("dev_bhu.01@aiufest.internal"))
    }

    @Test
    fun userIdMapper_rejectsEmailOrShortUserId() {
        assertFalse(UserIdMapper.isValidUserId("a"))
        assertFalse(UserIdMapper.isValidUserId("user@gmail.com"))
        assertThrows(IllegalArgumentException::class.java) {
            UserIdMapper.toSyntheticEmail("user@domain.com")
        }
    }

    @Test
    fun roleGuard_publicVisitorCannotAccessAdmin() {
        assertFalse(RoleGuard.canAccessAdmin(StaffRole.PUBLIC, disabled = false))
        assertFalse(RoleGuard.canManageStaffAccounts(StaffRole.PUBLIC, disabled = false))
        assertFalse(RoleGuard.canViewAuditLog(StaffRole.PUBLIC, disabled = false))
    }

    @Test
    fun roleGuard_organiserCanManageFestivalContentOnly() {
        assertTrue(RoleGuard.canAccessAdmin(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canManageFestivalContent(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canSendPushNotifications(StaffRole.ORGANISER, disabled = false))

        assertFalse(RoleGuard.canManageStaffAccounts(StaffRole.ORGANISER, disabled = false))
        assertFalse(RoleGuard.canViewAuditLog(StaffRole.ORGANISER, disabled = false))
        assertFalse(RoleGuard.canToggleMaintenance(StaffRole.ORGANISER, disabled = false))
    }

    @Test
    fun roleGuard_disabledStaffLosesAllRights() {
        assertFalse(RoleGuard.canAccessAdmin(StaffRole.DEVELOPER, disabled = true))
        assertFalse(RoleGuard.canManageStaffAccounts(StaffRole.DEVELOPER, disabled = true))
        assertFalse(RoleGuard.canViewAuditLog(StaffRole.DEVELOPER, disabled = true))
    }

    @Test
    fun roleGuard_activeDeveloperHasFullRights() {
        assertTrue(RoleGuard.canAccessAdmin(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canManageStaffAccounts(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canViewAuditLog(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canToggleMaintenance(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canManageEmergencyContacts(StaffRole.DEVELOPER, disabled = false))
    }
}
