package com.example.data.importexport

import android.util.Xml
import com.example.data.model.FestEvent
import com.example.data.model.ParticipantRecord
import com.example.data.model.Venue
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

data class TabularSheet(
    val headers: List<String>,
    val rows: List<List<String>>
)

enum class RegistrationField(val label: String, val required: Boolean) {
    NAME("Participant / Team Name", true),
    UNIVERSITY("University / Contingent", true),
    EVENT("Event Name", true),
    CATEGORY("Category", false),
    PHONE("Phone", false),
    EMAIL("Email", false),
    TEAM_SIZE("Team Size", false)
}

enum class ScheduleField(val label: String, val required: Boolean) {
    EVENT("Event Title", true),
    DAY("Day (1-10)", false),
    DATE("Date", false),
    START_TIME("Start Time", true),
    END_TIME("End Time", false),
    VENUE("Venue Name", true),
    ORDER("Order #", false),
    PERFORMER_NAME("Performer or Team Name", true),
    UNIVERSITY("University", true)
}

enum class ImportRowStatus {
    VALID,
    DUPLICATE,
    INVALID
}

data class ValidatedRegistrationRow(
    val rowNumber: Int,
    val name: String,
    val university: String,
    val event: String,
    val category: String,
    val phone: String,
    val email: String,
    val teamSize: Int,
    val status: ImportRowStatus,
    val warningOrError: String? = null,
    val unknownEvent: Boolean = false
)

data class RegistrationImportPreview(
    val fileName: String,
    val totalRows: Int,
    val validCount: Int,
    val duplicateCount: Int,
    val invalidCount: Int,
    val unknownEventCount: Int,
    val rows: List<ValidatedRegistrationRow>
) {
    val previewRows: List<ValidatedRegistrationRow> get() = rows.take(20)
    val validRows: List<ValidatedRegistrationRow> get() = rows.filter { it.status == ImportRowStatus.VALID }
}

data class ValidatedScheduleRow(
    val rowNumber: Int,
    val eventTitle: String,
    val day: Int,
    val date: String,
    val startTime: String,
    val endTime: String,
    val venueName: String,
    val matchedVenueId: String?,
    val order: Int,
    val performerName: String,
    val university: String,
    val status: ImportRowStatus,
    val warningOrError: String? = null
)

data class ScheduleImportPreview(
    val fileName: String,
    val totalRows: Int,
    val validCount: Int,
    val duplicateCount: Int,
    val invalidCount: Int,
    val unmatchedVenues: List<String>,
    val rows: List<ValidatedScheduleRow>
) {
    val previewRows: List<ValidatedScheduleRow> get() = rows.take(20)
    val validRows: List<ValidatedScheduleRow> get() = rows.filter { it.status == ImportRowStatus.VALID }
}

object TabularFileParser {

    fun parse(fileName: String, inputStream: InputStream): TabularSheet {
        val lower = fileName.lowercase()
        return if (lower.endsWith(".xlsx")) {
            parseXlsx(inputStream)
        } else if (lower.endsWith(".xls")) {
            throw IllegalArgumentException("Legacy .xls binary format is not supported. Please save as .csv (UTF-8) or .xlsx.")
        } else {
            parseCsv(inputStream)
        }
    }

    fun parseCsvString(content: String): TabularSheet {
        val bytes = content.toByteArray(StandardCharsets.UTF_8)
        return parseCsv(ByteArrayInputStream(bytes))
    }

    fun parseCsv(inputStream: InputStream): TabularSheet {
        val rawRows = ArrayList<List<String>>()
        val currentRow = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var seenAnyChar = false
        var pendingCr = false

        InputStreamReader(inputStream, StandardCharsets.UTF_8).buffered(16 * 1024).use { reader ->
            while (true) {
                val chInt = reader.read()
                if (chInt == -1) break
                val ch = chInt.toChar()

                // Strip UTF-8 BOM at very beginning of file
                if (!seenAnyChar && ch == '\uFEFF') {
                    seenAnyChar = true
                    continue
                }
                seenAnyChar = true

                if (pendingCr) {
                    pendingCr = false
                    if (ch == '\n') {
                        continue
                    }
                }

                if (inQuotes) {
                    if (ch == '"') {
                        reader.mark(1)
                        val next = reader.read()
                        if (next == '"'.code) {
                            field.append('"')
                        } else {
                            inQuotes = false
                            if (next != -1) reader.reset()
                        }
                    } else {
                        field.append(ch)
                    }
                } else {
                    when (ch) {
                        '"' -> inQuotes = true
                        ',' -> {
                            currentRow.add(field.toString().trim())
                            field.setLength(0)
                        }
                        '\r' -> {
                            pendingCr = true
                            currentRow.add(field.toString().trim())
                            field.setLength(0)
                            if (currentRow.any { it.isNotEmpty() }) {
                                rawRows.add(ArrayList(currentRow))
                            }
                            currentRow.clear()
                        }
                        '\n' -> {
                            currentRow.add(field.toString().trim())
                            field.setLength(0)
                            if (currentRow.any { it.isNotEmpty() }) {
                                rawRows.add(ArrayList(currentRow))
                            }
                            currentRow.clear()
                        }
                        else -> field.append(ch)
                    }
                }
            }
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                rawRows.add(currentRow)
            }
        }

        if (rawRows.isEmpty()) {
            return TabularSheet(emptyList(), emptyList())
        }
        val headers = rawRows.first()
        val dataRows = rawRows.drop(1).map { row ->
            if (row.size < headers.size) {
                row + List(headers.size - row.size) { "" }
            } else {
                row
            }
        }
        return TabularSheet(headers = headers, rows = dataRows)
    }

    fun parseXlsx(inputStream: InputStream): TabularSheet {
        var sharedStringsBytes: ByteArray? = null
        var sheet1Bytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> sharedStringsBytes = zip.readBytes()
                    "xl/worksheets/sheet1.xml" -> sheet1Bytes = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sheetBytes = sheet1Bytes
            ?: throw IllegalArgumentException("Could not find worksheet data inside .xlsx file. Export as CSV (UTF-8) if issue persists.")
        val sharedStrings = sharedStringsBytes?.let(::parseSharedStrings) ?: emptyList()
        val rawRows = parseWorksheetRows(sheetBytes, sharedStrings)
        if (rawRows.isEmpty()) return TabularSheet(emptyList(), emptyList())

        val headers = rawRows.first().map { it.trim() }
        val dataRows = rawRows.drop(1)
            .filter { row -> row.any { it.isNotBlank() } }
            .map { row ->
                if (row.size < headers.size) row + List(headers.size - row.size) { "" } else row
            }
        return TabularSheet(headers, dataRows)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val result = ArrayList<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var insideSi = false
        var insideT = false
        val current = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        insideSi = true
                        current.setLength(0)
                    }
                    "t" -> if (insideSi) insideT = true
                }
                XmlPullParser.TEXT -> if (insideSi && insideT) {
                    current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> insideT = false
                    "si" -> {
                        result.add(current.toString())
                        insideSi = false
                    }
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun parseWorksheetRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var currentRow: MutableList<String>? = null
        var cellType: String? = null
        var cellRef: String? = null
        var readingValue = false
        var readingInline = false
        val textBuf = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = ArrayList()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t")
                        cellRef = parser.getAttributeValue(null, "r")
                        textBuf.setLength(0)
                    }
                    "v" -> readingValue = true
                    "t" -> if (cellType == "inlineStr") readingInline = true
                }
                XmlPullParser.TEXT -> if (readingValue || readingInline) {
                    textBuf.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> readingValue = false
                    "t" -> readingInline = false
                    "c" -> {
                        val row = currentRow
                        if (row != null) {
                            val rawVal = textBuf.toString()
                            val decoded = when (cellType) {
                                "s" -> rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                else -> rawVal
                            }.trim()
                            val colIdx = columnRefToIndex(cellRef)
                            if (colIdx >= 0) {
                                while (row.size < colIdx) row.add("")
                                row.add(decoded)
                            } else {
                                row.add(decoded)
                            }
                        }
                        cellType = null
                        cellRef = null
                    }
                    "row" -> {
                        currentRow?.let { if (it.any { cell -> cell.isNotBlank() }) rows.add(it) }
                        currentRow = null
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    private fun columnRefToIndex(ref: String?): Int {
        if (ref.isNullOrBlank()) return -1
        var index = 0
        for (ch in ref) {
            if (!ch.isLetter()) break
            index = index * 26 + (ch.uppercaseChar() - 'A' + 1)
        }
        return index - 1
    }
}

object ImportValidator {

    private fun normalizeHeader(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9]"), "")

    fun detectRegistrationColumns(headers: List<String>): Map<RegistrationField, Int?> {
        val normalized = headers.mapIndexed { idx, h -> idx to normalizeHeader(h) }
        fun findCol(vararg candidates: String): Int? =
            normalized.firstOrNull { (_, norm) -> candidates.any { c -> norm == c || norm.contains(c) } }?.first

        return mapOf(
            RegistrationField.NAME to findCol("name", "participantname", "teamname", "participant"),
            RegistrationField.UNIVERSITY to findCol("university", "contingent", "institution", "college"),
            RegistrationField.EVENT to findCol("event", "eventname", "competition"),
            RegistrationField.CATEGORY to findCol("category", "discipline"),
            RegistrationField.PHONE to findCol("phone", "mobile", "contact", "phonenumber"),
            RegistrationField.EMAIL to findCol("email", "mail"),
            RegistrationField.TEAM_SIZE to findCol("teamsize", "members", "size", "participants")
        )
    }

    fun detectScheduleColumns(headers: List<String>): Map<ScheduleField, Int?> {
        val normalized = headers.mapIndexed { idx, h -> idx to normalizeHeader(h) }
        fun findCol(vararg candidates: String): Int? =
            normalized.firstOrNull { (_, norm) -> candidates.any { c -> norm == c || norm.contains(c) } }?.first

        return mapOf(
            ScheduleField.EVENT to findCol("event", "eventtitle", "eventname", "competition"),
            ScheduleField.DAY to findCol("day", "festday"),
            ScheduleField.DATE to findCol("date"),
            ScheduleField.START_TIME to findCol("starttime", "start", "fromtime"),
            ScheduleField.END_TIME to findCol("endtime", "end", "totime"),
            ScheduleField.VENUE to findCol("venue", "stage", "hall", "location"),
            ScheduleField.ORDER to findCol("order", "slot", "seq", "serial", "no"),
            ScheduleField.PERFORMER_NAME to findCol("performerorteamname", "performer", "teamname", "participant", "name"),
            ScheduleField.UNIVERSITY to findCol("university", "contingent", "institution")
        )
    }

    fun registrationDedupeKey(name: String, university: String, event: String): String =
        "${name.trim().lowercase()}|${university.trim().lowercase()}|${event.trim().lowercase()}"

    fun validateRegistrations(
        sheet: TabularSheet,
        mapping: Map<RegistrationField, Int?>,
        existingParticipants: List<ParticipantRecord>,
        existingEvents: List<FestEvent>
    ): RegistrationImportPreview {
        val existingKeys = HashSet<String>(existingParticipants.size + 16)
        existingParticipants.forEach { p ->
            existingKeys.add(registrationDedupeKey(p.name, p.university, p.event))
        }
        val knownEventTitles = existingEvents.map { it.title.trim().lowercase() }.toSet() +
            existingEvents.map { it.id.trim().lowercase() }.toSet()

        val seenInFile = HashSet<String>()
        var validCount = 0
        var duplicateCount = 0
        var invalidCount = 0
        var unknownEventCount = 0

        val validated = sheet.rows.mapIndexed { idx, row ->
            val rowNum = idx + 2 // 1-indexed + header row
            fun cell(field: RegistrationField): String =
                mapping[field]?.let { col -> row.getOrNull(col)?.trim().orEmpty() }.orEmpty()

            val name = cell(RegistrationField.NAME)
            val university = cell(RegistrationField.UNIVERSITY)
            val event = cell(RegistrationField.EVENT)
            val category = cell(RegistrationField.CATEGORY).ifBlank { "Music" }
            val phone = cell(RegistrationField.PHONE)
            val email = cell(RegistrationField.EMAIL)
            val teamSize = cell(RegistrationField.TEAM_SIZE).toIntOrNull()?.coerceIn(1, 100) ?: 1

            val missing = buildList {
                if (name.isBlank()) add("name")
                if (university.isBlank()) add("university")
                if (event.isBlank()) add("event")
            }

            if (missing.isNotEmpty()) {
                invalidCount++
                ValidatedRegistrationRow(
                    rowNumber = rowNum,
                    name = name,
                    university = university,
                    event = event,
                    category = category,
                    phone = phone,
                    email = email,
                    teamSize = teamSize,
                    status = ImportRowStatus.INVALID,
                    warningOrError = "Missing required: ${missing.joinToString(", ")}"
                )
            } else {
                val key = registrationDedupeKey(name, university, event)
                if (existingKeys.contains(key) || !seenInFile.add(key)) {
                    duplicateCount++
                    ValidatedRegistrationRow(
                        rowNumber = rowNum,
                        name = name,
                        university = university,
                        event = event,
                        category = category,
                        phone = phone,
                        email = email,
                        teamSize = teamSize,
                        status = ImportRowStatus.DUPLICATE,
                        warningOrError = "Duplicate registration (same name, university & event)"
                    )
                } else {
                    val isUnknownEvent = knownEventTitles.isNotEmpty() && !knownEventTitles.contains(event.lowercase())
                    if (isUnknownEvent) unknownEventCount++
                    validCount++
                    ValidatedRegistrationRow(
                        rowNumber = rowNum,
                        name = name,
                        university = university,
                        event = event,
                        category = category,
                        phone = phone,
                        email = email,
                        teamSize = teamSize,
                        status = ImportRowStatus.VALID,
                        warningOrError = if (isUnknownEvent) "Unknown event (will record registration anyway)" else null,
                        unknownEvent = isUnknownEvent
                    )
                }
            }
        }

        return RegistrationImportPreview(
            fileName = "",
            totalRows = sheet.rows.size,
            validCount = validCount,
            duplicateCount = duplicateCount,
            invalidCount = invalidCount,
            unknownEventCount = unknownEventCount,
            rows = validated
        )
    }

    fun validateSchedule(
        sheet: TabularSheet,
        mapping: Map<ScheduleField, Int?>,
        existingVenues: List<Venue>
    ): ScheduleImportPreview {
        val venueByLowerName = existingVenues.associateBy { it.name.trim().lowercase() }
        val unmatchedSet = LinkedHashSet<String>()
        val seenKeys = HashSet<String>()
        var validCount = 0
        var duplicateCount = 0
        var invalidCount = 0

        val validated = sheet.rows.mapIndexed { idx, row ->
            val rowNum = idx + 2
            fun cell(field: ScheduleField): String =
                mapping[field]?.let { col -> row.getOrNull(col)?.trim().orEmpty() }.orEmpty()

            val eventTitle = cell(ScheduleField.EVENT)
            val day = cell(ScheduleField.DAY).filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 10) ?: 1
            val date = cell(ScheduleField.DATE)
            val startTime = cell(ScheduleField.START_TIME)
            val endTime = cell(ScheduleField.END_TIME).ifBlank { startTime }
            val venueName = cell(ScheduleField.VENUE)
            val order = cell(ScheduleField.ORDER).toIntOrNull()?.coerceIn(1, 500) ?: (idx + 1)
            val performerName = cell(ScheduleField.PERFORMER_NAME)
            val university = cell(ScheduleField.UNIVERSITY)

            val missing = buildList {
                if (eventTitle.isBlank()) add("event")
                if (startTime.isBlank()) add("start time")
                if (venueName.isBlank()) add("venue")
                if (performerName.isBlank()) add("performer")
                if (university.isBlank()) add("university")
            }

            val matchedVenue = venueByLowerName[venueName.lowercase()]
                ?: existingVenues.firstOrNull { it.id.equals(venueName, ignoreCase = true) }

            if (missing.isNotEmpty()) {
                invalidCount++
                ValidatedScheduleRow(
                    rowNumber = rowNum,
                    eventTitle = eventTitle,
                    day = day,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    venueName = venueName,
                    matchedVenueId = matchedVenue?.id,
                    order = order,
                    performerName = performerName,
                    university = university,
                    status = ImportRowStatus.INVALID,
                    warningOrError = "Missing required: ${missing.joinToString(", ")}"
                )
            } else {
                if (matchedVenue == null && venueName.isNotBlank()) {
                    unmatchedSet.add(venueName)
                }
                val dedupeKey = "${eventTitle.lowercase()}|$day|$order|${performerName.lowercase()}|${university.lowercase()}"
                if (!seenKeys.add(dedupeKey)) {
                    duplicateCount++
                    ValidatedScheduleRow(
                        rowNumber = rowNum,
                        eventTitle = eventTitle,
                        day = day,
                        date = date,
                        startTime = startTime,
                        endTime = endTime,
                        venueName = venueName,
                        matchedVenueId = matchedVenue?.id,
                        order = order,
                        performerName = performerName,
                        university = university,
                        status = ImportRowStatus.DUPLICATE,
                        warningOrError = "Duplicate schedule slot in file"
                    )
                } else {
                    validCount++
                    ValidatedScheduleRow(
                        rowNumber = rowNum,
                        eventTitle = eventTitle,
                        day = day,
                        date = date,
                        startTime = startTime,
                        endTime = endTime,
                        venueName = venueName,
                        matchedVenueId = matchedVenue?.id,
                        order = order,
                        performerName = performerName,
                        university = university,
                        status = ImportRowStatus.VALID,
                        warningOrError = if (matchedVenue == null) "Unmatched venue '$venueName'" else null
                    )
                }
            }
        }

        return ScheduleImportPreview(
            fileName = "",
            totalRows = sheet.rows.size,
            validCount = validCount,
            duplicateCount = duplicateCount,
            invalidCount = invalidCount,
            unmatchedVenues = unmatchedSet.toList(),
            rows = validated
        )
    }
}
