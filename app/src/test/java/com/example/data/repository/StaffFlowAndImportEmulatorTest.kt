package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.StaffAuthHelper
import com.example.base.FirestoreEmulatorTestBase
import com.example.data.importexport.ImportValidator
import com.example.data.importexport.TabularFileParser
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.Venue
import com.example.ui.viewmodel.FestViewModel
import com.example.ui.viewmodel.StaffSessionState
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class StaffFlowAndImportEmulatorTest : FirestoreEmulatorTestBase() {

    private lateinit var context: Context

    @Before
    fun setUpContext() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun staffAuth_userIdCaseInsensitive_wrongPassword_lockout_firstLoginPasswordChange_disabled_andInactivity() = runBlocking {
        val uniqueSuffix = UUID.randomUUID().toString().take(6)
        val rawId = "Test_Org_$uniqueSuffix"
        val lowerEmail = "${rawId.lowercase()}@aiuBHU.internal"
        val uid = signInTestUser(lowerEmail) // creates with "password123"
        seedOrganiserStaffDocViaEmulatorAdmin(firestore, databaseId, uid, disabled = false)
        auth.signOut()

        val prefsRepo = UserPreferencesRepository(context)
        prefsRepo.resetFailedAttempts()
        prefsRepo.clearStaffSession()
        val repo = FestRepository(firestore, context, enableDebugFallback = false)
        val viewModelStore = androidx.lifecycle.ViewModelStore()
        val vm = androidx.lifecycle.ViewModelProvider(
            viewModelStore,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return FestViewModel(repo, prefsRepo) as T
                }
            }
        )[FestViewModel::class.java]

        try {
            // 1. Bare User ID case-insensitive login WITHOUT @aiuBHU.internal succeeds
            val okRes = withTimeout(6000L) {
                vm.signInWithUserId(rawId, "password123")
            }
            assertTrue("Expected bare User ID login to succeed, got: ${okRes.exceptionOrNull()}", okRes.isSuccess)
            assertEquals(uid, okRes.getOrNull())
            withTimeout(6000L) {
                while (vm.staffSession.value !is StaffSessionState.Authenticated) {
                    kotlinx.coroutines.delay(50)
                }
            }

            // Sign out and clear session
            vm.onStaffSignedOut()
            withTimeout(6000L) {
                while (auth.currentUser != null || vm.staffSession.value !is StaffSessionState.PublicVisitor) {
                    kotlinx.coroutines.delay(50)
                }
            }

            // 2. Wrong password fails cleanly and 5 attempts trigger lockout
            repeat(UserPreferencesRepository.MAX_FAILED_ATTEMPTS) { attempt ->
                val failRes = withTimeout(6000L) {
                    vm.signInWithUserId(rawId, "WrongPass!$attempt")
                }
                assertTrue(failRes.isFailure)
            }
            val lockedOutRes = withTimeout(6000L) {
                vm.signInWithUserId(rawId, "password123")
            }
            assertTrue("Expected 6th attempt after 5 failures to be blocked by lockout", lockedOutRes.isFailure)
            assertTrue(lockedOutRes.exceptionOrNull()?.message?.contains("Too many failed attempts", ignoreCase = true) == true)

            // Reset attempts & verify password update via StaffAuthHelper works on active user
            prefsRepo.resetFailedAttempts()
            val reLogin = withTimeout(6000L) {
                StaffAuthHelper.signInWithUserId(rawId.uppercase(), "password123")
            }
            assertTrue(reLogin.isSuccess)
            val passUpdate = withTimeout(6000L) {
                StaffAuthHelper.updateCurrentUserPassword("NewStrongPass#2026")
            }
            assertTrue(passUpdate.isSuccess)
            StaffAuthHelper.signOut()
            withTimeout(6000L) {
                while (auth.currentUser != null || vm.staffSession.value !is StaffSessionState.PublicVisitor) {
                    kotlinx.coroutines.delay(50)
                }
            }

            // New password now works, old password rejected
            assertTrue(StaffAuthHelper.signInWithUserId(rawId, "password123").isFailure)

            // 3. 12-hour inactivity timeout forces auto-sign-out via FestViewModel
            val expiredTimestamp = System.currentTimeMillis() - (UserPreferencesRepository.INACTIVITY_TIMEOUT_MS + 60_000L)
            prefsRepo.recordStaffActivity(expiredTimestamp)
            assertTrue(StaffAuthHelper.signInWithUserId(rawId, "NewStrongPass#2026").isSuccess)
            withTimeout(6000L) {
                while (vm.staffSession.value !is StaffSessionState.Denied) {
                    kotlinx.coroutines.delay(50)
                }
            }
            val expiredState = vm.staffSession.value as StaffSessionState.Denied
            assertTrue(expiredState.message.contains("12 hours", ignoreCase = true))
            withTimeout(3000L) {
                while (auth.currentUser != null) kotlinx.coroutines.delay(30)
            }
            assertEquals(null, auth.currentUser)

            // 4. Disabled staff account is automatically denied & signed out by FestViewModel
            val disabledEmail = "disabled_${uniqueSuffix}@aiuBHU.internal"
            val disabledUid = signInTestUser(disabledEmail)
            seedOrganiserStaffDocViaEmulatorAdmin(firestore, databaseId, disabledUid, disabled = true)
            vm.onStaffSignedOut()
            withTimeout(6000L) {
                while (auth.currentUser != null || vm.staffSession.value !is StaffSessionState.PublicVisitor) {
                    kotlinx.coroutines.delay(30)
                }
            }
            signInTestUser(disabledEmail)
            withTimeout(6000L) {
                while (vm.staffSession.value !is StaffSessionState.Denied) {
                    kotlinx.coroutines.delay(50)
                }
            }
            val disabledState = vm.staffSession.value as StaffSessionState.Denied
            assertTrue("Expected disabled message, got: ${disabledState.message}", disabledState.message.contains("disabled", ignoreCase = true))
            withTimeout(3000L) {
                while (auth.currentUser != null) kotlinx.coroutines.delay(30)
            }
            assertEquals(null, auth.currentUser)
        } finally {
            viewModelStore.clear()
        }
    }

    @Test
    fun organiserCsvImport_hindiScheduleWithUnmatchedVenue_registrationsAndUndo() = runBlocking {
        // Provision an organiser via Auth Emulator + Firestore emulator REST bypass (or security-rules bypass via emulator REST)
        val orgUid = signInTestUser("org_import_${UUID.randomUUID().toString().take(6)}@aiuBHU.internal")
        seedOrganiserStaffDocViaEmulatorAdmin(firestore, databaseId, orgUid)

        val repo = FestRepository(firestore, context, enableDebugFallback = false)
        val importRepo = FestImportRepository(repo)

        val existingVenues = listOf(
            Venue(id = "swatantrata_bhawan", name = "Swatantrata Bhawan")
        )

        // 1. Schedule CSV with Hindi text + unmatched venue name
        val schedCsv = "\uFEFFEvent,Order,Performer,University,Start Time,End Time,Day,Venue\n" +
            "शास्त्रीय गायन,1,मीनाक्षी अय्यर,मद्रास विश्वविद्यालय,09:30 AM,09:42 AM,1,Unmapped Auditorium\n"
        val schedSheet = TabularFileParser.parse("schedule_hi.csv", ByteArrayInputStream(schedCsv.toByteArray(Charsets.UTF_8)))
        val schedPreview = ImportValidator.validateSchedule(
            sheet = schedSheet,
            mapping = ImportValidator.detectScheduleColumns(schedSheet.headers),
            existingVenues = existingVenues
        ).copy(fileName = "schedule_hi.csv")

        assertEquals(1, schedPreview.validRows.size)
        assertTrue(schedPreview.unmatchedVenues.contains("Unmapped Auditorium"))

        val schedBatchRes = withTimeout(8000L) {
            importRepo.commitScheduleImport(schedPreview, existingEvents = emptyList(), existingVenues = existingVenues)
        }
        assertTrue("Schedule import failed: ${schedBatchRes.exceptionOrNull()}", schedBatchRes.isSuccess)
        val schedBatch = schedBatchRes.getOrThrow()
        assertEquals(1, schedBatch.createdEventIds.size)
        assertEquals(1, schedBatch.createdPerformerPaths.size)

        // Unmatched venue falls back to existingVenues.first().id ("swatantrata_bhawan")
        val createdEventSnap = firestore.collection("events").document(schedBatch.createdEventIds.first()).get().await()
        assertEquals("शास्त्रीय गायन", createdEventSnap.getString("title"))
        assertEquals("swatantrata_bhawan", createdEventSnap.getString("venueId"))

        // Undo schedule import removes created event, performer & batch
        val undoSchedRes = withTimeout(8000L) { importRepo.undoImportBatch(schedBatch) }
        assertTrue(undoSchedRes.isSuccess)
        val deletedEventSnap = firestore.collection("events").document(schedBatch.createdEventIds.first()).get().await()
        assertTrue(!deletedEventSnap.exists())

        // 2. Registrations CSV import + contingent auto-create (zero PII) + Undo
        val regCsv = "Name,University,Event,Category,Phone,Team Size\n" +
            "Aarav Sharma,University of Delhi,Classical Vocal Solo,Music,+919876543210,1\n"
        val regSheet = TabularFileParser.parse("registrations.csv", ByteArrayInputStream(regCsv.toByteArray(Charsets.UTF_8)))
        val regPreview = ImportValidator.validateRegistrations(
            sheet = regSheet,
            mapping = ImportValidator.detectRegistrationColumns(regSheet.headers),
            existingParticipants = emptyList(),
            existingEvents = emptyList()
        ).copy(fileName = "registrations.csv")

        val regBatchRes = withTimeout(8000L) {
            importRepo.commitRegistrationImport(regPreview, existingContingents = emptyList())
        }
        assertTrue("Registration import failed: ${regBatchRes.exceptionOrNull()}", regBatchRes.isSuccess)
        val regBatch = regBatchRes.getOrThrow()
        assertEquals(1, regBatch.createdParticipantIds.size)
        assertEquals(1, regBatch.createdContingentIds.size)

        val contDoc = firestore.collection("contingents").document(regBatch.createdContingentIds.first()).get().await()
        assertEquals("University of Delhi", contDoc.getString("universityName"))
        assertTrue("Contingent must NOT contain participant phone", !contDoc.contains("phone"))
        assertTrue("Contingent must NOT contain participant email", !contDoc.contains("email"))

        // Undo registration import removes participant, contingent & batch
        val undoRegRes = withTimeout(8000L) { importRepo.undoImportBatch(regBatch) }
        assertTrue(undoRegRes.isSuccess)
        assertTrue(!firestore.collection("participants").document(regBatch.createdParticipantIds.first()).get().await().exists())
        assertTrue(!firestore.collection("contingents").document(regBatch.createdContingentIds.first()).get().await().exists())
    }

    @Test
    fun passwordChange_signsOutToStaffLoginWithPrefill_andTokenRefreshFailure_forcesSignOutWithoutInterference() = runBlocking {
        val uniqueSuffix = UUID.randomUUID().toString().take(6)
        val userId = "reset_org_$uniqueSuffix"
        val email = "$userId@aiuBHU.internal"
        val uid = signInTestUser(email)
        seedOrganiserStaffDocViaEmulatorAdmin(
            db = firestore,
            databaseId = databaseId,
            uid = uid,
            disabled = false,
            userId = userId,
            mustChangePassword = true
        )
        auth.signOut()

        val prefsRepo = UserPreferencesRepository(context)
        prefsRepo.resetFailedAttempts()
        prefsRepo.clearStaffSession()
        val repo = FestRepository(firestore, context, enableDebugFallback = false)

        // Control what tokenRefresher returns to test foreground/periodic token checks deterministically
        var nextRefreshResult: Result<Unit> = Result.success(Unit)
        val store = androidx.lifecycle.ViewModelStore()
        val vm = androidx.lifecycle.ViewModelProvider(
            store,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return FestViewModel(
                        repository = repo,
                        prefsRepo = prefsRepo,
                        tokenRefresher = { nextRefreshResult }
                    ) as T
                }
            }
        )[FestViewModel::class.java]

        try {
            // Public visitor: onAppForegrounded must not call signOut or set any banner
            vm.onAppForegrounded()
            assertEquals(null, vm.staffLoginBanner.value)

            // Sign in as first-login user (mustChangePassword = true)
            assertTrue(vm.signInWithUserId(userId, "password123").isSuccess)
            withTimeout(6000L) {
                while (vm.staffSession.value !is StaffSessionState.Authenticated) {
                    kotlinx.coroutines.delay(40)
                }
            }
            assertTrue((vm.staffSession.value as StaffSessionState.Authenticated).requiresPasswordChange)

            // Complete password change -> automatically signs out, prefills User ID, sets re-login banner
            val updateRes = withTimeout(6000L) {
                vm.completePasswordChange("FreshPass#2026")
            }
            assertTrue("Expected password change to succeed: ${updateRes.exceptionOrNull()}", updateRes.isSuccess)
            assertEquals(null, auth.currentUser)
            assertEquals(StaffSessionState.PublicVisitor, vm.staffSession.value)
            assertEquals(userId, vm.prefilledStaffUserId.value)
            assertEquals(
                "Password updated. Please sign in again with your new password.",
                vm.staffLoginBanner.value?.message
            )

            // Sign back in with new password
            assertTrue(vm.signInWithUserId(userId, "FreshPass#2026").isSuccess)
            withTimeout(6000L) {
                while (vm.staffSession.value !is StaffSessionState.Authenticated) {
                    kotlinx.coroutines.delay(40)
                }
            }
            assertEquals(false, (vm.staffSession.value as StaffSessionState.Authenticated).requiresPasswordChange)

            // Network error during token refresh must NOT sign the staff user out
            nextRefreshResult = Result.failure(FirebaseNetworkException("offline"))
            vm.verifyActiveStaffToken()
            assertTrue(vm.staffSession.value is StaffSessionState.Authenticated)
            assertEquals(uid, auth.currentUser?.uid)

            // Revoked / expired token failure forces sign out & shows re-login banner
            nextRefreshResult = Result.failure(
                FirebaseAuthInvalidCredentialsException("ERROR_USER_TOKEN_EXPIRED", "user-token-expired")
            )
            vm.verifyActiveStaffToken()
            assertEquals(StaffSessionState.PublicVisitor, vm.staffSession.value)
            assertEquals(null, auth.currentUser)
            assertEquals(
                "Your password was changed or your account was updated. Please sign in again.",
                vm.staffLoginBanner.value?.message
            )
            assertEquals(true, vm.staffLoginBanner.value?.isError)
        } finally {
            store.clear()
        }
    }

    private suspend fun seedOrganiserStaffDocViaEmulatorAdmin(
        db: FirebaseFirestore,
        databaseId: String,
        uid: String,
        disabled: Boolean = false,
        userId: String = "org_import_test",
        mustChangePassword: Boolean = false
    ) = withContext(Dispatchers.IO) {
        // Use Firestore Emulator REST createDocument endpoint with "Authorization: Bearer owner" to bypass rules for test setup
        val url = URL("http://127.0.0.1:8085/v1/projects/demo-no-project/databases/$databaseId/documents/staff?documentId=$uid")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer owner")
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
        }
        val body = """
            {
              "fields": {
                "userId": {"stringValue": "$userId"},
                "displayName": {"stringValue": "Organiser Import Tester"},
                "email": {"stringValue": "$userId@aiuBHU.internal"},
                "role": {"stringValue": "organiser"},
                "disabled": {"booleanValue": $disabled},
                "mustChangePassword": {"booleanValue": $mustChangePassword},
                "createdBy": {"stringValue": "seed"},
                "createdAt": {"timestampValue": "2026-01-01T00:00:00Z"}
              }
            }
        """.trimIndent()
        conn.outputStream.use { it.write(body.toByteArray()) }
        val code = conn.responseCode
        assertTrue("Failed to seed organiser via emulator REST: HTTP $code", code in 200..299)
    }
}
