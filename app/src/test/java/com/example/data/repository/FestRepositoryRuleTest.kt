package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.FestEvent
import com.example.data.model.Notice
import com.example.data.model.Performer
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class FestRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun publicVisitor_canObservePublicEvents_inDebugMode() = runBlocking {
        auth.signOut()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = FestRepository(firestore, context, enableDebugFallback = true)

        val events = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeEvents().first()
        }
        assertTrue(events.isNotEmpty())
    }

    @Test
    fun releaseEmptyMode_showsEmptyListsWithoutSampleFallback() = runBlocking {
        auth.signOut()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = FestRepository(firestore, context, enableDebugFallback = false)

        val events = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeEvents().first()
        }
        val venues = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeVenues().first()
        }
        assertTrue("Release empty mode must not return bundled sample events when DB is empty", events.isEmpty())
        assertTrue("Release empty mode must not return bundled sample venues when DB is empty", venues.isEmpty())
    }

    @Test
    fun publicVisitor_canObserveEventPerformers_withoutAuth() = runBlocking {
        auth.signOut()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = FestRepository(firestore, context, enableDebugFallback = true)

        val performers = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeEventPerformers("ev_classical_vocal").first()
        }
        assertTrue(performers.isNotEmpty())
        assertTrue(performers.any { it.status == "live" })
    }

    @Test
    fun nonStaffUser_cannotWriteEvent_failsWithPermissionDenied() = runBlocking {
        signInTestUser("visitor_${UUID.randomUUID()}@test.com")
        val repo = FestRepository(firestore)

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.upsertEvent(
                FestEvent(
                    id = "ev_${UUID.randomUUID()}",
                    title = "Unauthorized Event",
                    description = "Desc",
                    category = "Music",
                    day = 1,
                    startTime = "10:00 AM",
                    durationMin = 60,
                    venueId = "swatantrata_bhawan",
                    rules = "Sample rules",
                    judgingCriteria = "Criteria",
                    coordinatorName = "Test",
                    coordinatorPhone = "+919999999999"
                )
            )
        }
        assertTrue(result.isFailure)
        val firestoreErr = result.exceptionOrNull()?.unwrapFirestoreException()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreErr?.code)
    }

    @Test
    fun nonStaffUser_cannotWritePerformer_failsWithPermissionDenied() = runBlocking {
        signInTestUser("visitor_perf_${UUID.randomUUID()}@test.com")
        val repo = FestRepository(firestore)

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.upsertPerformer(
                eventId = "ev_classical_vocal",
                performer = Performer(
                    id = "p_${UUID.randomUUID()}",
                    order = 99,
                    name = "Unauthorized Performer",
                    university = "Test Univ",
                    startTime = "11:00 AM",
                    endTime = "11:10 AM",
                    status = "upcoming",
                    notes = ""
                )
            )
        }
        assertTrue(result.isFailure)
        val firestoreErr = result.exceptionOrNull()?.unwrapFirestoreException()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreErr?.code)
    }

    @Test
    fun nonStaffUser_cannotPostNotice_failsWithPermissionDenied() = runBlocking {
        val uid = signInTestUser("visitor2_${UUID.randomUUID()}@test.com")
        val repo = FestRepository(firestore)

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.postNotice(
                Notice(
                    id = "notice_${UUID.randomUUID()}",
                    title = "Unauthorized Notice",
                    body = "Should be blocked",
                    type = "general",
                    createdBy = uid,
                    pinned = false
                )
            )
        }
        assertTrue(result.isFailure)
        val firestoreErr = result.exceptionOrNull()?.unwrapFirestoreException()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreErr?.code)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
