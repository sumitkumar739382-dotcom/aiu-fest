package com.example.data

import com.example.data.importexport.ImportRowStatus
import com.example.data.importexport.ImportValidator
import com.example.data.importexport.TabularFileParser
import com.example.data.model.FestEvent
import com.example.data.model.ParticipantRecord
import com.example.data.model.Venue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CsvAndImportUnitTest {

    @Test
    fun parseCsv_handlesBomHindiTextAndQuotedCommas() {
        val csv = "\uFEFFName,University,Event,Phone,Team Size\n" +
            "\"अभिनव मिश्रा (Abhinav)\",\"Banaras Hindu University, Varanasi\",Classical Vocal Solo,+919839100201,1\n" +
            "\"Team \"\"Rangmanch\"\", DU\",\"University of Delhi, New Delhi\",One Act Play,,9\n"

        val sheet = TabularFileParser.parseCsvString(csv)
        assertEquals(listOf("Name", "University", "Event", "Phone", "Team Size"), sheet.headers)
        assertEquals(2, sheet.rows.size)
        assertEquals("अभिनव मिश्रा (Abhinav)", sheet.rows[0][0])
        assertEquals("Banaras Hindu University, Varanasi", sheet.rows[0][1])
        assertEquals("Team \"Rangmanch\", DU", sheet.rows[1][0])
        assertEquals("9", sheet.rows[1][4])
    }

    @Test
    fun parseCsv_5000RowsParsesQuickly() {
        val sb = StringBuilder("Name,University,Event\n")
        repeat(5000) { i ->
            sb.append("Participant $i,University $i,Classical Vocal Solo\n")
        }
        val startMs = System.currentTimeMillis()
        val sheet = TabularFileParser.parseCsvString(sb.toString())
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(5000, sheet.rows.size)
        assertTrue("Expected < 4000ms for 5,000 CSV rows, took ${elapsedMs}ms", elapsedMs < 4000)
    }

    @Test
    fun validateRegistrations_detectsDuplicatesInvalidAndUnknownEvents() {
        val csv = "Name,University,Event,Team Size\n" +
            "Aarav,BHU,Classical Vocal Solo,1\n" +
            "aarav,bhu,classical vocal solo,1\n" +
            "Meera,Pune University,Mystery Event,2\n" +
            ",Delhi University,One Act Play,1\n"
        val sheet = TabularFileParser.parseCsvString(csv)
        val mapping = ImportValidator.detectRegistrationColumns(sheet.headers)
        val existing = listOf(
            ParticipantRecord(id = "p0", name = "Existing", university = "LU", event = "Debate")
        )
        val knownEvents = listOf(FestEvent(id = "ev_vocal", title = "Classical Vocal Solo"))

        val preview = ImportValidator.validateRegistrations(sheet, mapping, existing, knownEvents)
        assertEquals(4, preview.totalRows)
        assertEquals(2, preview.validCount)
        assertEquals(1, preview.duplicateCount)
        assertEquals(1, preview.invalidCount)
        assertEquals(1, preview.unknownEventCount)
        assertEquals(ImportRowStatus.DUPLICATE, preview.rows[1].status)
        assertTrue(preview.rows[2].unknownEvent)
        assertEquals(ImportRowStatus.INVALID, preview.rows[3].status)
    }

    @Test
    fun validateSchedule_flagsUnmatchedVenuesAndMatchesCaseInsensitively() {
        val csv = "Event,Day,Start Time,End Time,Venue,Order,Performer or Team Name,University\n" +
            "Classical Vocal Solo,1,09:30 AM,09:42 AM,swatantrata bhawan,1,Abhinav,BHU\n" +
            "One Act Play,2,10:00 AM,10:35 AM,New Unknown Auditorium,1,Rangmanch,DU\n"
        val sheet = TabularFileParser.parseCsvString(csv)
        val mapping = ImportValidator.detectScheduleColumns(sheet.headers)
        val venues = listOf(Venue(id = "swatantrata_bhawan", name = "Swatantrata Bhawan"))

        val preview = ImportValidator.validateSchedule(sheet, mapping, venues)
        assertEquals(2, preview.validCount)
        assertEquals(listOf("New Unknown Auditorium"), preview.unmatchedVenues)
        assertEquals("swatantrata_bhawan", preview.rows[0].matchedVenueId)
        assertEquals(null, preview.rows[1].matchedVenueId)
    }

    @Test
    fun parseXlsx_readsSharedStringsAndWorksheetCells() {
        val sharedStringsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <si><t>Name</t></si>
              <si><t>University</t></si>
              <si><t>Event</t></si>
              <si><t>Nandini</t></si>
              <si><t>Kerala University</t></si>
              <si><t>Classical Vocal Solo</t></si>
            </sst>""".trimIndent()
        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="s"><v>0</v></c>
                  <c r="B1" t="s"><v>1</v></c>
                  <c r="C1" t="s"><v>2</v></c>
                </row>
                <row r="2">
                  <c r="A2" t="s"><v>3</v></c>
                  <c r="B2" t="s"><v>4</v></c>
                  <c r="C2" t="s"><v>5</v></c>
                </row>
              </sheetData>
            </worksheet>""".trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zip.write(sharedStringsXml.toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write(sheetXml.toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
        }

        val sheet = TabularFileParser.parse("registrations.xlsx", ByteArrayInputStream(baos.toByteArray()))
        assertEquals(listOf("Name", "University", "Event"), sheet.headers)
        assertEquals(listOf("Nandini", "Kerala University", "Classical Vocal Solo"), sheet.rows.single())
    }
}
