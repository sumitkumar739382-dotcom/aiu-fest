package com.example.data.repository

import com.example.data.model.AppConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.FestEvent
import com.example.data.model.GalleryItem
import com.example.data.model.Highlight
import com.example.data.model.Notice
import com.example.data.model.Performer
import com.example.data.model.StaffMember
import com.example.data.model.UserIdMapper
import com.example.data.model.Venue
import com.example.data.model.VenueDirection
import com.google.firebase.Timestamp
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object SupabaseConfig {
    const val STAFF_SYNTHETIC_EMAIL_DOMAIN = UserIdMapper.INTERNAL_DOMAIN

    fun toSyntheticStaffEmail(userId: String): String = UserIdMapper.toAuthEmail(userId)
}

object SupabaseMappers {
    private val isoRegex =
        Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.\d+)?(Z|[+-]\d{2}:?\d{2})?$""")

    fun parseIsoTimestamp(raw: Any?): Timestamp? {
        val text = raw?.toString()?.trim().orEmpty()
        if (text.isBlank()) return null
        val match = isoRegex.find(text) ?: return null
        val basePart = "${match.groupValues[1]}T${match.groupValues[2]}"
        val tzPart = match.groupValues[3]
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val utcMillis = sdf.parse(basePart)?.time ?: return null
            val offsetMillis = if (tzPart.isNotBlank() && tzPart != "Z") {
                val clean = tzPart.replace(":", "")
                val sign = if (clean.startsWith("-")) -1 else 1
                val digits = clean.removePrefix("+").removePrefix("-")
                val hours = digits.take(2).toIntOrNull() ?: 0
                val mins = digits.drop(2).take(2).toIntOrNull() ?: 0
                sign * ((hours * 60L + mins) * 60_000L)
            } else {
                0L
            }
            val epochMillis = utcMillis - offsetMillis
            Timestamp(epochMillis / 1000L, ((epochMillis % 1000L) * 1_000_000L).toInt().coerceAtLeast(0))
        }.getOrNull()
    }

    fun mapVenue(row: Map<String, Any?>, bundled: Venue? = null): Venue {
        val rawDirs = (row["directions"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            VenueDirection(
                from = m["from"]?.toString().orEmpty(),
                steps = (m["steps"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            )
        }.orEmpty()

        val rawFacilities = (row["facilities"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
        val latVal = (row["lat"] as? Number)?.toDouble() ?: bundled?.lat ?: 25.2677
        val lngVal = (row["lng"] as? Number)?.toDouble() ?: bundled?.lng ?: 82.9913
        val mapXVal = (row["map_x"] as? Number)?.toDouble() ?: bundled?.mapX ?: 0.5
        val mapYVal = (row["map_y"] as? Number)?.toDouble() ?: bundled?.mapY ?: 0.5

        return Venue(
            id = row["id"]?.toString().orEmpty(),
            name = row["name"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.name.orEmpty(),
            description = row["description"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.description.orEmpty(),
            capacity = (row["capacity"] as? Number)?.toInt() ?: bundled?.capacity ?: 0,
            facilities = rawFacilities.ifEmpty { bundled?.facilities ?: emptyList() },
            liveStatus = row["live_status"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.liveStatus ?: "Open",
            lat = latVal,
            lng = lngVal,
            mapX = mapXVal,
            mapY = mapYVal,
            howToReach = row["how_to_reach"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.howToReach.orEmpty(),
            mapsUrl = row["maps_url"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.mapsUrl.orEmpty(),
            coordinatorName = row["coordinator_name"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.coordinatorName.orEmpty(),
            directions = rawDirs.ifEmpty { bundled?.directions ?: emptyList() },
            createdAt = parseIsoTimestamp(row["created_at"]) ?: bundled?.createdAt,
            updatedAt = parseIsoTimestamp(row["updated_at"]) ?: bundled?.updatedAt,
            qrOnBrochure = bundled?.qrOnBrochure ?: false,
            hasCoordinates = bundled?.hasCoordinates ?: (row["lat"] is Number && row["lng"] is Number)
        )
    }

    fun mapEvent(row: Map<String, Any?>, bundled: FestEvent? = null): FestEvent {
        val dayVal = (row["day"] as? Number)?.toInt()?.takeIf { it > 0 } ?: bundled?.day ?: 0
        val startTimeVal = row["start_time"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.startTime.orEmpty()
        val venueIdVal = row["venue_id"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.venueId.orEmpty()
        val durationVal = (row["duration_min"] as? Number)?.toInt()?.takeIf { it > 0 } ?: bundled?.durationMin ?: 0

        return FestEvent(
            id = row["id"]?.toString().orEmpty(),
            title = row["title"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.title.orEmpty(),
            hindiName = row["hindi_name"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.hindiName,
            category = row["category"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.category ?: "Music",
            description = row["description"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.description.orEmpty(),
            rules = row["rules"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.rules.orEmpty(),
            judgingCriteria = row["judging_criteria"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.judgingCriteria.orEmpty(),
            day = dayVal,
            startTime = startTimeVal,
            durationMin = durationVal,
            venueId = venueIdVal,
            maxParticipants = (row["max_participants"] as? Number)?.toInt() ?: bundled?.maxParticipants ?: 0,
            maxAccompanists = (row["max_accompanists"] as? Number)?.toInt() ?: bundled?.maxAccompanists ?: 0,
            maxTotal = (row["max_total"] as? Number)?.toInt() ?: bundled?.maxTotal ?: 0,
            minMinutes = (row["min_minutes"] as? Number)?.toInt() ?: bundled?.minMinutes,
            maxMinutes = (row["max_minutes"] as? Number)?.toInt() ?: bundled?.maxMinutes,
            setupMinutes = (row["setup_minutes"] as? Number)?.toInt() ?: bundled?.setupMinutes,
            entriesPerUniversity = (row["entries_per_university"] as? Number)?.toInt() ?: bundled?.entriesPerUniversity ?: 1,
            coordinatorName = row["venue_coordinator_name"]?.toString()?.takeIf { it.isNotBlank() } ?: bundled?.coordinatorName.orEmpty(),
            coordinatorPhone = "",
            createdAt = parseIsoTimestamp(row["created_at"]) ?: bundled?.createdAt,
            updatedAt = parseIsoTimestamp(row["updated_at"]) ?: bundled?.updatedAt
        )
    }

    fun mapPerformer(row: Map<String, Any?>): Performer {
        val uni = row["university_name"]?.toString().orEmpty()
        return Performer(
            id = row["id"]?.toString().orEmpty(),
            order = (row["position"] as? Number)?.toInt() ?: 1,
            name = uni,
            university = uni,
            startTime = row["start_time"]?.toString().orEmpty(),
            endTime = row["end_time"]?.toString().orEmpty(),
            status = row["status"]?.toString()?.takeIf { it.isNotBlank() } ?: "upcoming",
            notes = row["notes"]?.toString().orEmpty()
        )
    }

    fun mapNotice(row: Map<String, Any?>): Notice {
        val rawType = row["type"]?.toString().orEmpty().lowercase()
        val type = if (rawType in setOf("general", "event", "alert")) rawType else "general"
        return Notice(
            id = row["id"]?.toString().orEmpty(),
            title = row["title"]?.toString().orEmpty(),
            body = row["body"]?.toString().orEmpty(),
            type = type,
            eventId = row["event_id"]?.toString()?.takeIf { it.isNotBlank() },
            createdBy = row["created_by"]?.toString().orEmpty(),
            createdAt = parseIsoTimestamp(row["created_at"]),
            pinned = (row["pinned"] as? Boolean) ?: false
        )
    }

    fun mapContingent(row: Map<String, Any?>): Contingent {
        return Contingent(
            id = row["id"]?.toString().orEmpty(),
            universityName = row["university_name"]?.toString().orEmpty(),
            state = row["state"]?.toString().orEmpty(),
            contactPerson = row["professor_name"]?.toString().orEmpty(),
            createdAt = parseIsoTimestamp(row["created_at"])
        )
    }

    fun mapEmergencyContact(row: Map<String, Any?>): EmergencyContact {
        return EmergencyContact(
            id = row["id"]?.toString().orEmpty(),
            label = row["label"]?.toString().orEmpty(),
            phone = row["phone"]?.toString().orEmpty(),
            order = (row["position"] as? Number)?.toInt() ?: 0
        )
    }

    fun mapHighlight(row: Map<String, Any?>): Highlight {
        return Highlight(
            id = row["id"]?.toString().orEmpty(),
            title = row["title"]?.toString().orEmpty(),
            subtitle = row["subtitle"]?.toString().orEmpty(),
            eventId = row["event_id"]?.toString().orEmpty(),
            order = (row["position"] as? Number)?.toInt() ?: 0
        )
    }

    fun mapGalleryItem(row: Map<String, Any?>): GalleryItem {
        val caption = row["caption"]?.toString().orEmpty()
        val storagePath = row["storage_path"]?.toString().orEmpty()
        return GalleryItem(
            id = row["id"]?.toString().orEmpty(),
            title = caption,
            caption = caption,
            day = (row["day"] as? Number)?.toInt() ?: 1,
            imageKey = row["image_url"]?.toString().orEmpty(),
            featured = (row["featured"] as? Boolean) == true || storagePath.startsWith("gdrive:featured:"),
            order = (row["position"] as? Number)?.toInt() ?: 0
        )
    }

    fun mapAppConfig(row: Map<String, Any?>?): AppConfig {
        val valueMap = row?.get("value") as? Map<*, *>
        return AppConfig(
            id = row?.get("key")?.toString()?.takeIf { it.isNotBlank() } ?: "maintenance",
            maintenanceMode = (valueMap?.get("maintenanceMode") as? Boolean) ?: false,
            bannerMessage = valueMap?.get("bannerMessage")?.toString().orEmpty(),
            minSupportedVersionCode = (valueMap?.get("minSupportedVersionCode") as? Number)?.toInt() ?: 1,
            updatedBy = valueMap?.get("updatedBy")?.toString().orEmpty()
        )
    }

    fun mapStaffMember(row: Map<String, Any?>): StaffMember {
        val uidLocal = row["user_id"]?.toString().orEmpty()
        return StaffMember(
            id = row["id"]?.toString().orEmpty(),
            userId = uidLocal,
            displayName = row["display_name"]?.toString().orEmpty(),
            email = if (uidLocal.isNotBlank()) "$uidLocal@${UserIdMapper.INTERNAL_DOMAIN}" else "",
            role = row["role"]?.toString()?.takeIf { it.isNotBlank() } ?: "organiser",
            disabled = (row["disabled"] as? Boolean) ?: false,
            mustChangePassword = (row["must_change_password"] as? Boolean) ?: false,
            createdBy = row["created_by"]?.toString().orEmpty(),
            lastLoginAt = parseIsoTimestamp(row["last_login_at"]),
            createdAt = parseIsoTimestamp(row["created_at"])
        )
    }

    fun mapAuditLog(row: Map<String, Any?>): AuditLogEntry {
        val rawDetails = row["details"]
        val detailsText = when (rawDetails) {
            is Map<*, *> -> JSONObject(rawDetails.entries.associate { it.key.toString() to it.value }).toString()
            null -> null
            else -> rawDetails.toString()
        }
        return AuditLogEntry(
            id = row["id"]?.toString().orEmpty(),
            actorUid = row["actor_id"]?.toString().orEmpty(),
            action = row["action"]?.toString().orEmpty(),
            targetPath = row["target"]?.toString().orEmpty(),
            details = detailsText?.takeIf { it.isNotBlank() && it != "{}" },
            timestamp = parseIsoTimestamp(row["created_at"])
        )
    }

    fun translateError(error: Throwable?, languageCode: String = "en"): String {
        val msg = error?.message.orEmpty()
        val httpCode = (error as? SupabaseHttpException)?.statusCode
        val isHi = languageCode == "hi"
        return when {
            httpCode == 403 || msg.contains("42501") || msg.contains("permission denied", ignoreCase = true) ||
                msg.contains("row-level security", ignoreCase = true) ->
                if (isHi) "आपको यह बदलाव करने की अनुमति नहीं है। कृपया अपनी भूमिका जांचें या पुनः लॉगिन करें।"
                else "You don't have permission to change this. Please check your role or sign in again."
            httpCode == 401 || msg.contains("jwt", ignoreCase = true) || msg.contains("expired", ignoreCase = true) ->
                if (isHi) "सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
                else "Your session expired. Please sign in again."
            msg.contains("network", ignoreCase = true) || msg.contains("timeout", ignoreCase = true) ||
                msg.contains("connect", ignoreCase = true) ->
                if (isHi) "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया पुनः प्रयास करें।"
                else "Could not save. Check internet and try again."
            else ->
                if (isHi) "सहेजा नहीं जा सका। कृपया पुनः प्रयास करें।"
                else "Could not save. Please try again."
        }
    }
}
