package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FestDateFormat {
    private val isoRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})""")

    fun formatDate(isoOrDate: String?, fallback: String = "Unavailable"): String {
        val raw = isoOrDate?.trim().orEmpty()
        if (raw.isEmpty()) return fallback
        val match = isoRegex.find(raw)
        if (match != null) {
            val (y, m, d) = match.destructured
            return "$d-$m-$y"
        }
        return raw
    }

    fun formatTimestamp(epochMillis: Long?, fallback: String = "Unavailable"): String {
        if (epochMillis == null || epochMillis <= 0L) return fallback
        val sdf = SimpleDateFormat("dd-MM-yyyy, hh:mm a", Locale.US)
        return sdf.format(Date(epochMillis))
    }

    fun formatRange(startIso: String?, endIso: String?, fallback: String = "Unavailable"): String {
        val s = formatDate(startIso, "")
        val e = formatDate(endIso, "")
        return if (s.isNotEmpty() && e.isNotEmpty()) "$s to $e" else fallback
    }
}
