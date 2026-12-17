package com.example.data.repository

import com.example.data.model.Contingent
import com.example.data.model.FestEvent
import com.example.data.model.Venue

object SupabaseConfig {
    const val STAFF_SYNTHETIC_EMAIL_DOMAIN = "staff.aiufest.local"

    fun toSyntheticStaffEmail(userId: String): String {
        val clean = userId.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "")
        return "$clean@$STAFF_SYNTHETIC_EMAIL_DOMAIN"
    }
}

object SupabaseMappers {
    fun mapVenue(row: Map<String, Any?>): Venue {
        return Venue(
            id = row["id"]?.toString().orEmpty(),
            name = row["name"]?.toString().orEmpty(),
            description = row["description"]?.toString().orEmpty(),
            capacity = (row["capacity"] as? Number)?.toInt() ?: 0,
            facilities = (row["facilities"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList(),
            liveStatus = row["live_status"]?.toString() ?: "Open",
            howToReach = row["how_to_reach"]?.toString().orEmpty(),
            mapsUrl = row["maps_url"]?.toString().orEmpty()
        )
    }

    fun mapEvent(row: Map<String, Any?>): FestEvent {
        return FestEvent(
            id = row["id"]?.toString().orEmpty(),
            title = row["title"]?.toString().orEmpty(),
            hindiName = row["hindi_name"]?.toString().orEmpty(),
            category = row["category"]?.toString() ?: "Music",
            description = row["description"]?.toString().orEmpty(),
            rules = row["rules"]?.toString().orEmpty(),
            judgingCriteria = row["judging_criteria"]?.toString().orEmpty(),
            day = 0,
            startTime = "",
            endTime = "",
            venueId = "",
            maxParticipants = (row["max_participants"] as? Number)?.toInt() ?: 0,
            maxAccompanists = (row["max_accompanists"] as? Number)?.toInt() ?: 0,
            maxTotal = (row["max_total"] as? Number)?.toInt() ?: 0,
            minMinutes = (row["min_minutes"] as? Number)?.toInt() ?: 0,
            maxMinutes = (row["max_minutes"] as? Number)?.toInt() ?: 0,
            setupMinutes = (row["setup_minutes"] as? Number)?.toInt() ?: 0,
            entriesPerUniversity = (row["entries_per_university"] as? Number)?.toInt() ?: 1,
            coordinatorName = row["venue_coordinator_name"]?.toString().orEmpty(),
            coordinatorPhone = row["venue_coordinator_phone"]?.toString().orEmpty()
        )
    }

    fun mapContingent(row: Map<String, Any?>): Contingent {
        return Contingent(
            id = row["id"]?.toString().orEmpty(),
            universityName = row["university_name"]?.toString().orEmpty(),
            state = row["state"]?.toString().orEmpty(),
            contactPerson = row["professor_name"]?.toString().orEmpty(),
            contactPhone = "",
            totalParticipants = 0
        )
    }

    fun translateError(error: Throwable?, languageCode: String = "en"): String {
        val msg = error?.message.orEmpty()
        val isHi = languageCode == "hi"
        return when {
            msg.contains("42501") || msg.contains("permission denied", ignoreCase = true) ||
                msg.contains("row-level security", ignoreCase = true) ->
                if (isHi) "आपको यह बदलाव करने की अनुमति नहीं है। कृपया अपनी भूमिका जांचें या पुनः लॉगिन करें।"
                else "You don't have permission to change this. Please check your role or sign in again."
            msg.contains("jwt", ignoreCase = true) || msg.contains("expired", ignoreCase = true) ->
                if (isHi) "सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
                else "Your session expired. Please sign in again."
            msg.contains("network", ignoreCase = true) || msg.contains("timeout", ignoreCase = true) ->
                if (isHi) "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया पुनः प्रयास करें।"
                else "Could not save. Check internet and try again."
            else ->
                if (isHi) "सहेजा नहीं जा सका। कृपया पुनः प्रयास करें।"
                else "Could not save. Please try again."
        }
    }
}
