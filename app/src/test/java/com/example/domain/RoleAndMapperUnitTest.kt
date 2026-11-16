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
    fun userIdMapper_autoAppendsAiuBhuDomainCaseInsensitively() {
        assertEquals("ananya_stagecoordinator@aiuBHU.internal", UserIdMapper.toAuthEmail("  Ananya_StageCoordinator "))
        assertEquals(
            "meenakshi_universityofdelhi@aiuBHU.internal",
            UserIdMapper.toAuthEmail("Meenakshi_UniversityOfDelhi@AIUBHU.internal")
        )
        assertEquals("ananya_stagecoordinator", UserIdMapper.fromSyntheticEmail("ANANYA_STAGECOORDINATOR@aiuBHU.internal"))
    }

    @Test
    fun userIdMapper_generatesNormalizedGroupIds() {
        assertEquals(
            "ananya_stagecoordinator@aiuBHU.internal",
            UserIdMapper.generateStaffEmail("Ananya", "Stage Coordinator", "bhu")
        )
        assertEquals(
            "dr.meenakshi_universityofdelhi@aiuBHU.internal",
            UserIdMapper.generateStaffEmail("Dr. Meenakshi!", "University of Delhi", "official")
        )
        assertEquals(
            "sumitkumar_kcc@aiuBHU.internal",
            UserIdMapper.generateStaffEmail("Sumit Kumar", "", "kcc")
        )
    }

    @Test
    fun userIdMapper_rejectsExternalDomainsAndShortIds() {
        assertFalse(UserIdMapper.isValidUserId("a"))
        assertFalse(UserIdMapper.isValidUserId("user@gmail.com"))
        assertThrows(IllegalArgumentException::class.java) {
            UserIdMapper.toAuthEmail("user@domain.com")
        }
    }

    @Test
    fun roleGuard_publicVisitorHasNoStaffAccess() {
        assertFalse(RoleGuard.canAccessAdmin(StaffRole.PUBLIC, disabled = false))
        assertFalse(RoleGuard.canPostNotices(StaffRole.PUBLIC, disabled = false))
        assertFalse(RoleGuard.canManageParticipants(StaffRole.PUBLIC, disabled = false))
    }

    @Test
    fun roleGuard_officialCanPostNoticesOnly() {
        assertTrue(RoleGuard.canAccessAdmin(StaffRole.OFFICIAL, disabled = false))
        assertTrue(RoleGuard.canPostNotices(StaffRole.OFFICIAL, disabled = false))

        assertFalse(RoleGuard.canManageNotices(StaffRole.OFFICIAL, disabled = false))
        assertFalse(RoleGuard.canManageFestivalContent(StaffRole.OFFICIAL, disabled = false))
        assertFalse(RoleGuard.canRunImports(StaffRole.OFFICIAL, disabled = false))
        assertFalse(RoleGuard.canManageParticipants(StaffRole.OFFICIAL, disabled = false))
        assertFalse(RoleGuard.canManageStaffAccounts(StaffRole.OFFICIAL, disabled = false))
    }

    @Test
    fun roleGuard_organiserCanManageContentImportsAndParticipants_notDevTools() {
        assertTrue(RoleGuard.canAccessAdmin(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canManageFestivalContent(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canManageNotices(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canRunImports(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canManageParticipants(StaffRole.ORGANISER, disabled = false))
        assertTrue(RoleGuard.canSendPushNotifications(StaffRole.ORGANISER, disabled = false))

        assertFalse(RoleGuard.canManageStaffAccounts(StaffRole.ORGANISER, disabled = false))
        assertFalse(RoleGuard.canViewAuditLog(StaffRole.ORGANISER, disabled = false))
        assertFalse(RoleGuard.canToggleMaintenance(StaffRole.ORGANISER, disabled = false))
        assertFalse(RoleGuard.canManageEmergencyContacts(StaffRole.ORGANISER, disabled = false))
    }

    @Test
    fun roleGuard_disabledStaffLosesAllRights() {
        assertFalse(RoleGuard.canAccessAdmin(StaffRole.DEVELOPER, disabled = true))
        assertFalse(RoleGuard.canManageStaffAccounts(StaffRole.DEVELOPER, disabled = true))
        assertFalse(RoleGuard.canPostNotices(StaffRole.OFFICIAL, disabled = true))
    }

    @Test
    fun roleGuard_activeDeveloperHasFullSupersetRights() {
        assertTrue(RoleGuard.canAccessAdmin(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canManageFestivalContent(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canRunImports(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canManageParticipants(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canManageStaffAccounts(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canViewAuditLog(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canToggleMaintenance(StaffRole.DEVELOPER, disabled = false))
        assertTrue(RoleGuard.canManageEmergencyContacts(StaffRole.DEVELOPER, disabled = false))
    }
}
