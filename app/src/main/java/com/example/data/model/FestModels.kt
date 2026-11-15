package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StaffRole(val wireValue: String) {
    PUBLIC("public"),
    ORGANISER("organiser"),
    DEVELOPER("developer");

    companion object {
        fun fromWire(value: String?): StaffRole = when (value?.lowercase()) {
            "developer" -> DEVELOPER
            "organiser" -> ORGANISER
            else -> PUBLIC
        }
    }
}

object RoleGuard {
    fun canAccessAdmin(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && (role == StaffRole.ORGANISER || role == StaffRole.DEVELOPER)
    }

    fun canManageFestivalContent(role: StaffRole, disabled: Boolean): Boolean {
        return canAccessAdmin(role, disabled)
    }

    fun canSendPushNotifications(role: StaffRole, disabled: Boolean): Boolean {
        return canAccessAdmin(role, disabled)
    }

    fun canManageStaffAccounts(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role == StaffRole.DEVELOPER
    }

    fun canViewAuditLog(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role == StaffRole.DEVELOPER
    }

    fun canToggleMaintenance(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role == StaffRole.DEVELOPER
    }

    fun canManageEmergencyContacts(role: StaffRole, disabled: Boolean): Boolean {
        return !disabled && role == StaffRole.DEVELOPER
    }
}

object UserIdMapper {
    const val INTERNAL_DOMAIN = "aiufest.internal"
    private val validUserIdRegex = Regex("^[a-zA-Z0-9._-]{2,64}$")

    fun normalizeUserId(userId: String): String = userId.trim().lowercase()

    fun isValidUserId(userId: String): Boolean {
        val trimmed = userId.trim()
        return !trimmed.contains("@") && validUserIdRegex.matches(trimmed)
    }

    fun toSyntheticEmail(userId: String): String {
        val normalized = normalizeUserId(userId)
        require(isValidUserId(normalized)) {
            "Invalid Staff User ID: must be 2-64 alphanumeric, dot, underscore, or hyphen characters without '@'."
        }
        return "$normalized@$INTERNAL_DOMAIN"
    }

    fun fromSyntheticEmail(email: String): String {
        val suffix = "@$INTERNAL_DOMAIN"
        return if (email.lowercase().endsWith(suffix)) {
            email.substring(0, email.length - suffix.length)
        } else {
            email.substringBefore("@")
        }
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object BhuCampusConstants {
    const val SINGH_DWAR_MAP_X = 0.17f
    const val SINGH_DWAR_MAP_Y = 0.88f
    const val SINGH_DWAR_LABEL = "Singh Dwar (Main Gate)"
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
    @ServerTimestamp val updatedAt: Timestamp? = null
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
    val capacity: Int = 100,
    val facilities: List<String> = emptyList(),
    val liveStatus: String = "Open",
    val lat: Double = 25.2677,
    val lng: Double = 82.9913,
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    val howToReach: String = "",
    val directions: List<VenueDirection> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
