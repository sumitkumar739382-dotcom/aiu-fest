package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.LocalUserPrefs
import com.example.data.model.FestEvent
import com.example.data.model.Performer
import com.example.data.model.Venue
import com.example.ui.screens.EventDetailScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.StaffAuthScreen
import com.example.ui.theme.AiuYouthFestTheme
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FestComposeUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun eventsScreen_filtersByCategoryChip() {
        val sampleEvents = listOf(
            FestEvent(id = "e1", title = "Classical Vocal Solo", category = "Music", day = 1, startTime = "09:30 AM", venueId = "v1"),
            FestEvent(id = "e2", title = "One-Act Play", category = "Theatre", day = 2, startTime = "01:30 PM", venueId = "v1")
        )
        val sampleVenues = listOf(Venue(id = "v1", name = "Swatantrata Bhawan"))

        composeTestRule.setContent {
            AiuYouthFestTheme {
                EventsScreen(
                    eventsState = UiState.Success(sampleEvents),
                    venuesState = UiState.Success(sampleVenues),
                    savedEventIds = emptySet(),
                    onEventClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Classical Vocal Solo").assertIsDisplayed()
        composeTestRule.onNodeWithText("One-Act Play").assertIsDisplayed()

        composeTestRule.onNodeWithTag("cat_chip_theatre").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("One-Act Play").assertIsDisplayed()
        composeTestRule.onNodeWithText("Classical Vocal Solo").assertDoesNotExist()
    }

    @Test
    fun staffAuthScreen_showsSignInAndForgotHelpDialog() {
        composeTestRule.setContent {
            AiuYouthFestTheme {
                StaffAuthScreen(
                    staffSession = StaffSessionState.PublicVisitor,
                    prefs = LocalUserPrefs(),
                    onBack = {},
                    onAuthenticated = {},
                    onClearDenied = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("staff_google_signin_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("staff_forgot_help_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Staff Access & Password Reset").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [29]) // Android 10 (API 29)
    fun eventDetailScreen_missingVenueData_rendersSafelyWithoutCrashOnAndroid10() {
        val sampleEvent = FestEvent(
            id = "ev_classical_vocal",
            title = "Classical Vocal Solo",
            description = "Hindustani and Carnatic solo vocal competition.",
            category = "Music",
            day = 1,
            startTime = "09:30 AM",
            durationMin = 120,
            venueId = "missing_venue_id",
            rules = "Max 10 minutes per participant.",
            judgingCriteria = "Swara, Tala, Raga purity.",
            coordinatorName = "Dr. Rajeshwar Mishra",
            coordinatorPhone = "+919415200108"
        )
        val performers = listOf(
            Performer(
                id = "p1",
                order = 1,
                name = "Aarav Kulkarni",
                university = "University of Pune",
                startTime = "09:30 AM",
                endTime = "09:42 AM",
                status = "done",
                notes = "Hindustani Khayal • Raga Ahir Bhairav"
            ),
            Performer(
                id = "p2",
                order = 2,
                name = "Meenakshi Iyer",
                university = "University of Madras",
                startTime = "09:45 AM",
                endTime = "09:57 AM",
                status = "live",
                notes = "Hindustani Khayal • Raga Todi (Banaras Gharana)"
            )
        )
        var saveTriggered = false

        composeTestRule.setContent {
            AiuYouthFestTheme {
                EventDetailScreen(
                    eventsState = UiState.Success(listOf(sampleEvent)),
                    event = sampleEvent,
                    venue = null, // Deliberately missing venue data
                    performers = performers,
                    isSaved = false,
                    onBack = {},
                    onOpenVenue = {},
                    onToggleSave = { _, _ -> saveTriggered = true },
                    onShowMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Classical Vocal Solo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_detail_list").performScrollToNode(androidx.compose.ui.test.hasText("About this event"))
        composeTestRule.onNodeWithText("About this event").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_detail_list").performScrollToNode(androidx.compose.ui.test.hasText("Program schedule"))
        composeTestRule.onNodeWithText("Program schedule").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_detail_list").performScrollToNode(androidx.compose.ui.test.hasTestTag("performer_row_p2"))
        composeTestRule.onNodeWithText("Aarav Kulkarni").assertIsDisplayed()
        composeTestRule.onNodeWithText("University of Pune").assertIsDisplayed()
        composeTestRule.onNodeWithText("09:30 AM to 09:42 AM").assertIsDisplayed()
        composeTestRule.onNodeWithText("Done").assertIsDisplayed()
        composeTestRule.onNodeWithText("Meenakshi Iyer").assertIsDisplayed()
        composeTestRule.onNodeWithText("University of Madras").assertIsDisplayed()
        composeTestRule.onNodeWithText("09:45 AM to 09:57 AM").assertIsDisplayed()
        composeTestRule.onNodeWithText("Performing now").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hindustani Khayal", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Raga", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("event_detail_list").performScrollToNode(androidx.compose.ui.test.hasText("Venue and map"))
        composeTestRule.onNodeWithText("Venue and map").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_detail_list").performScrollToNode(androidx.compose.ui.test.hasTestTag("event_get_directions_button"))
        composeTestRule.onNodeWithTag("event_get_directions_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_detail_list").performScrollToNode(androidx.compose.ui.test.hasTestTag("save_schedule_button"))
        composeTestRule.onNodeWithTag("save_schedule_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue("Saving to schedule on Android 10 should trigger without POST_NOTIFICATIONS crash", saveTriggered)
    }

    @Test
    fun eventDetailScreen_missingEvent_showsErrorBoundaryAndGoBack() {
        var backClicked = false

        composeTestRule.setContent {
            AiuYouthFestTheme {
                EventDetailScreen(
                    eventsState = UiState.Success(emptyList()),
                    event = null,
                    venue = null,
                    performers = emptyList(),
                    isSaved = false,
                    onBack = { backClicked = true },
                    onOpenVenue = {},
                    onToggleSave = { _, _ -> },
                    onShowMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("event_error_boundary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Something went wrong").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_error_go_back").performClick()
        assertTrue(backClicked)
    }
}
