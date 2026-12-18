package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StaffRole(val wireValue: String) {
    PUBLIC("public"),
    OFFICIAL("official"),
    ORGANISER("organiser"),
    DEVELOPER("developer"),
    SUPER_ADMIN("super_admin");

    fun isSuperAdmin(): Boolean = this == DEVELOPER || this == SUPER_ADMIN

    companion object {
        fun fromWire(value: String?): StaffRole = when (value?.lowercase()) {
            "super_admin" -> SUPER_ADMIN
            "developer" -> DEVELOPER
            "organiser" -> ORGANISER
            "official" -> OFFICIAL
            else -> PUBLIC
        }

        fun displayName(role: String?): String = when (role?.lowercase()) {
            "developer", "super_admin" -> "Super Admin"
            "organiser" -> "Admin / Organiser"
            "official" -> "Official"
            else -> "Public"
        }
    }
}

object RoleGuard {
    fun canAccessAdmin(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.OFFICIAL || role == StaffRole.ORGANISER || role.isSuperAdmin())
    }

    fun canPostNotices(role: StaffRole, disabled: Boolean): Boolean {
        return canAccessAdmin(role, disabled)
    }

    fun canManageNotices(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.ORGANISER || role.isSuperAdmin())
    }

    fun canManageFestivalContent(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.ORGANISER || role.isSuperAdmin())
    }

    fun canRunImports(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.ORGANISER || role.isSuperAdmin())
    }

    fun canManageParticipants(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.ORGANISER || role.isSuperAdmin())
    }

    fun canSendPushNotifications(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.ORGANISER || role.isSuperAdmin())
    }

    fun canManageStaffAccounts(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role.isSuperAdmin()
    }

    fun canViewAuditLog(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role.isSuperAdmin()
    }

    fun canToggleMaintenance(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role.isSuperAdmin()
    }

    fun canManageEmergencyContacts(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role.isSuperAdmin()
    }
}

object UserIdMapper {
    const val INTERNAL_DOMAIN = "aiuBHU.internal"
    private val validLocalRegex = Regex("^[a-z0-9._-]{2,64}$")

    fun normalizePart(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9.]"), "")

    fun generateLocalUserId(name: String, positionOrUniversity: String, group: String): String {
        val namePart = normalizePart(name)
        val suffixPart = when (group.trim().lowercase()) {
            "kcc" -> "kcc"
            "bhu", "official" -> normalizePart(positionOrUniversity)
            else -> throw IllegalArgumentException("Invalid staff group '$group'. Must be bhu, official, or kcc.")
        }
        val combined = listOf(namePart, suffixPart).filter { it.isNotBlank() }.joinToString("_")
        require(validLocalRegex.matches(combined)) {
            "Generated Staff User ID '$combined' is invalid."
        }
        return combined
    }

    fun generateStaffEmail(name: String, positionOrUniversity: String, group: String): String =
        "${generateLocalUserId(name, positionOrUniversity, group)}@$INTERNAL_DOMAIN"

    fun groupToDefaultRole(group: String): StaffRole = when (group.trim().lowercase()) {
        "kcc" -> StaffRole.DEVELOPER
        "bhu" -> StaffRole.ORGANISER
        "official" -> StaffRole.OFFICIAL
        else -> throw IllegalArgumentException("Unknown group '$group'")
    }

    fun normalizeUserId(input: String): String {
        val trimmed = input.trim()
        val local = if (trimmed.contains("@")) {
            val atIdx = trimmed.indexOf("@")
            val domain = trimmed.substring(atIdx + 1)
            if (domain.equals(INTERNAL_DOMAIN, ignoreCase = true)) {
                trimmed.substring(0, atIdx)
            } else {
                trimmed
            }
        } else {
            trimmed
        }
        return local.lowercase()
    }

    fun isValidUserId(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.contains("@")) {
            val atIdx = trimmed.indexOf("@")
            val local = trimmed.substring(0, atIdx).lowercase()
            val domain = trimmed.substring(atIdx + 1)
            return domain.equals(INTERNAL_DOMAIN, ignoreCase = true) && validLocalRegex.matches(local)
        }
        return validLocalRegex.matches(trimmed.lowercase())
    }

    fun toAuthEmail(input: String): String {
        val trimmed = input.trim()
        require(trimmed.isNotEmpty()) { "Please enter your Staff User ID." }
        val local = if (trimmed.contains("@")) {
            val atIdx = trimmed.indexOf("@")
            val beforeAt = trimmed.substring(0, atIdx)
            val domain = trimmed.substring(atIdx + 1)
            require(domain.equals(INTERNAL_DOMAIN, ignoreCase = true)) {
                "Invalid domain. Enter your User ID or @$INTERNAL_DOMAIN address."
            }
            beforeAt.lowercase()
        } else {
            trimmed.lowercase()
        }
        require(validLocalRegex.matches(local)) {
            "Invalid Staff User ID: must be 2-64 characters (a-z, 0-9, '.', '_', or '-')."
        }
        return "$local@$INTERNAL_DOMAIN"
    }

    // Backwards-compatible helper name for callers/tests
    fun toSyntheticEmail(userId: String): String = toAuthEmail(userId)

    fun fromSyntheticEmail(email: String): String {
        val atIdx = email.indexOf("@")
        return if (atIdx > 0) email.substring(0, atIdx).lowercase() else email.trim().lowercase()
    }
}

@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "organiser",
    val disabled: Boolean = false,
    val mustChangePassword: Boolean = false,
    val createdBy: String = "",
    val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object BhuCampusConstants {
    const val SINGH_DWAR_MAP_X = 0.567f
    const val SINGH_DWAR_MAP_Y = 0.113f
    const val SINGH_DWAR_LABEL = "BHU Lanka Gate"
}

@IgnoreExtraProperties
data class FestEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Music",
    val day: Int = 1,
    val startTime: String = "",
    val durationMin: Int = 60,
    val venueId: String = "",
    val rules: String = "",
    val judgingCriteria: String = "",
    val coordinatorName: String = "",
    val coordinatorPhone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val hindiName: String? = null,
    @get:Exclude val maxParticipants: Int = 0,
    @get:Exclude val maxAccompanists: Int = 0,
    @get:Exclude val maxTotal: Int = 0,
    @get:Exclude val minMinutes: Int? = null,
    @get:Exclude val maxMinutes: Int? = null,
    @get:Exclude val setupMinutes: Int? = null,
    @get:Exclude val entriesPerUniversity: Int = 0
)

@IgnoreExtraProperties
data class Performer(
    @DocumentId val id: String = "",
    val order: Int = 1,
    val name: String = "",
    val university: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val status: String = "upcoming", // "upcoming" | "live" | "done"
    val notes: String = ""
)

@IgnoreExtraProperties
data class VenueDirection(
    val from: String = "",
    val steps: List<String> = emptyList()
)

@IgnoreExtraProperties
data class Venue(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val capacity: Int = 0,
    val facilities: List<String> = emptyList(),
    val liveStatus: String = "Open",
    val lat: Double = 25.2677,
    val lng: Double = 82.9913,
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    val howToReach: String = "",
    val mapsUrl: String = "",
    val coordinatorName: String = "",
    val directions: List<VenueDirection> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val qrOnBrochure: Boolean = false,
    @get:Exclude val hasCoordinates: Boolean = true
)


@IgnoreExtraProperties
data class Notice(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "general",
    val eventId: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val pinned: Boolean = false
)

@IgnoreExtraProperties
data class Contingent(
    @DocumentId val id: String = "",
    val universityName: String = "",
    val state: String = "",
    val contactPerson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class EmergencyContact(
    @DocumentId val id: String = "",
    val label: String = "",
    val phone: String = "",
    val order: Int = 0
)

@IgnoreExtraProperties
data class Highlight(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val eventId: String = "",
    val order: Int = 0
)

@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val targetPath: String = "",
    val details: String? = null,
    @ServerTimestamp val timestamp: Timestamp? = null
)

@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val bannerMessage: String = "",
    val minSupportedVersionCode: Int = 1,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ParticipantRecord(
    @DocumentId val id: String = "",
    val name: String = "",
    val university: String = "",
    val event: String = "",
    val category: String = "",
    val phone: String = "",
    val email: String = "",
    val teamSize: Int = 1,
    val importId: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class GalleryItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val caption: String = "",
    val day: Int = 1,
    val imageKey: String = "bhu_hero",
    val featured: Boolean = false,
    val order: Int = 0
)

data class LostAndFoundItem(
    val fileId: String = "",
    val imageUrl: String = "",
    val status: String = "Lost",
    val description: String = "",
    val contactName: String = "",
    val contactPhone: String = "",
    val createdAt: String = ""
)

@IgnoreExtraProperties
data class ImportBatchRecord(
    @DocumentId val id: String = "",
    val importType: String = "registrations", // "registrations" | "schedule"
    val fileName: String = "",
    val createdCount: Int = 0,
    val createdParticipantIds: List<String> = emptyList(),
    val createdContingentIds: List<String> = emptyList(),
    val createdEventIds: List<String> = emptyList(),
    val createdPerformerPaths: List<String> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
