package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BuildConfig
import com.example.R
import com.example.data.local.LocalUserPrefs
import com.example.data.model.AppConfig
import com.example.data.model.FestEvent
import com.example.data.model.Performer
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.Venue
import com.example.ui.navigation.FestRoutes
import com.example.ui.navigation.navigateToTopLevelTab
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.EventDetailScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsAndScheduleScreen
import com.example.ui.screens.StaffAuthScreen
import com.example.ui.screens.buildReportProblemIntent
import com.example.ui.theme.AiuYouthFestTheme
import com.example.ui.viewmodel.ImportUiState
import com.example.ui.viewmodel.StaffLoginBanner
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun navigation_homeToEventsToHomeViaTab_andSystemBack_andDetailBackWithFilter() {
        val sampleEvents = listOf(
            FestEvent(id = "e1", title = "Classical Vocal Solo", category = "Music", day = 1, startTime = "09:30 AM", venueId = "v1"),
            FestEvent(id = "e2", title = "One-Act Play", category = "Theatre", day = 2, startTime = "01:30 PM", venueId = "v1")
        )
        val sampleVenues = listOf(Venue(id = "v1", name = "Swatantrata Bhawan"))
        lateinit var navRef: NavHostController
        var backDispatcher: androidx.activity.OnBackPressedDispatcher? = null

        composeTestRule.setContent {
            AiuYouthFestTheme {
                val navController = rememberNavController()
                navRef = navController
                backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route

                BackHandler(enabled = currentRoute == FestRoutes.EVENTS) {
                    navigateToTopLevelTab(navController, FestRoutes.HOME)
                }

                Scaffold(
                    bottomBar = {
                        if (currentRoute == FestRoutes.HOME || currentRoute == FestRoutes.EVENTS) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = currentRoute == FestRoutes.HOME,
                                    onClick = { navigateToTopLevelTab(navController, FestRoutes.HOME) },
                                    icon = { Text("H") },
                                    label = { Text("Home") },
                                    modifier = Modifier.testTag("bottom_tab_home")
                                )
                                NavigationBarItem(
                                    selected = currentRoute == FestRoutes.EVENTS,
                                    onClick = { navigateToTopLevelTab(navController, FestRoutes.EVENTS) },
                                    icon = { Text("E") },
                                    label = { Text("Events") },
                                    modifier = Modifier.testTag("bottom_tab_events")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        NavHost(navController = navController, startDestination = FestRoutes.HOME) {
                            composable(FestRoutes.HOME) {
                                HomeScreen(
                                    highlightsState = UiState.Success(emptyList()),
                                    emergencyContactsState = UiState.Success(emptyList()),
                                    appConfig = AppConfig(),
                                    unreadNoticesCount = 0,
                                    myContingent = null,
                                    staffSession = StaffSessionState.PublicVisitor,
                                    onNavigateToEvents = { navigateToTopLevelTab(navController, FestRoutes.EVENTS) },
                                    onNavigateToVenues = { navigateToTopLevelTab(navController, FestRoutes.VENUES) },
                                    onNavigateToNotices = { navigateToTopLevelTab(navController, FestRoutes.NOTICES) },
                                    onNavigateToHelp = { navigateToTopLevelTab(navController, FestRoutes.HELP) },
                                    onNavigateToSettings = {},
                                    onNavigateToAdmin = {},
                                    onOpenEvent = { id -> navController.navigate(FestRoutes.eventDetail(id)) }
                                )
                            }
                            composable(FestRoutes.EVENTS) {
                                EventsScreen(
                                    eventsState = UiState.Success(sampleEvents),
                                    venuesState = UiState.Success(sampleVenues),
                                    savedEventIds = emptySet(),
                                    onEventClick = { id -> navController.navigate(FestRoutes.eventDetail(id)) }
                                )
                            }
                            composable(
                                route = FestRoutes.EVENT_DETAIL,
                                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
                            ) { entry ->
                                val evId = entry.arguments?.getString("eventId").orEmpty()
                                val ev = sampleEvents.find { it.id == evId }
                                EventDetailScreen(
                                    eventsState = UiState.Success(sampleEvents),
                                    event = ev,
                                    venue = sampleVenues.firstOrNull(),
                                    performers = emptyList(),
                                    isSaved = false,
                                    onBack = { navController.popBackStack() },
                                    onOpenVenue = {},
                                    onToggleSave = { _, _ -> },
                                    onShowMessage = {}
                                )
                            }
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.HOME, navRef.currentBackStackEntry?.destination?.route)

        // 1) Home -> Events via quick-access tile -> Home via bottom tab
        composeTestRule.onNodeWithTag("tile_events").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENTS, navRef.currentBackStackEntry?.destination?.route)

        // Tap already-selected Events tab (should remain cleanly on Events)
        composeTestRule.onNodeWithTag("bottom_tab_events").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENTS, navRef.currentBackStackEntry?.destination?.route)

        // Tap Home tab -> must return to Home
        composeTestRule.onNodeWithTag("bottom_tab_home").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.HOME, navRef.currentBackStackEntry?.destination?.route)

        // 2) Home -> Events via quick-access tile -> System Back -> must return to Home
        composeTestRule.onNodeWithTag("tile_events").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENTS, navRef.currentBackStackEntry?.destination?.route)
        composeTestRule.runOnIdle { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.HOME, navRef.currentBackStackEntry?.destination?.route)

        // 3) Home -> Events -> Filter Theatre -> Event Detail -> Back (preserves filter on Events!)
        composeTestRule.onNodeWithTag("tile_events").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENTS, navRef.currentBackStackEntry?.destination?.route)

        composeTestRule.onNodeWithTag("cat_chip_theatre").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("event_card_e2").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENT_DETAIL, navRef.currentBackStackEntry?.destination?.route)

        composeTestRule.onNodeWithTag("event_detail_back").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENTS, navRef.currentBackStackEntry?.destination?.route)
        composeTestRule.onNodeWithText("One-Act Play").assertIsDisplayed()
        composeTestRule.onNodeWithText("Classical Vocal Solo").assertDoesNotExist()
    }

    @Test
    fun eventsList_scrollPositionPreserved_onDetailAndBack() {
        val manyEvents = (1..15).map { idx ->
            FestEvent(
                id = "ev_$idx",
                title = "Fest Event $idx",
                category = "Music",
                day = 1,
                startTime = "09:30 AM",
                venueId = "v1"
            )
        }
        val sampleVenues = listOf(Venue(id = "v1", name = "Swatantrata Bhawan"))
        lateinit var navRef: NavHostController

        composeTestRule.setContent {
            AiuYouthFestTheme {
                val navController = rememberNavController()
                navRef = navController
                NavHost(navController = navController, startDestination = FestRoutes.EVENTS) {
                    composable(FestRoutes.EVENTS) {
                        EventsScreen(
                            eventsState = UiState.Success(manyEvents),
                            venuesState = UiState.Success(sampleVenues),
                            savedEventIds = emptySet(),
                            onEventClick = { id -> navController.navigate(FestRoutes.eventDetail(id)) }
                        )
                    }
                    composable(
                        route = FestRoutes.EVENT_DETAIL,
                        arguments = listOf(navArgument("eventId") { type = NavType.StringType })
                    ) { entry ->
                        val evId = entry.arguments?.getString("eventId").orEmpty()
                        val ev = manyEvents.find { it.id == evId }
                        EventDetailScreen(
                            eventsState = UiState.Success(manyEvents),
                            event = ev,
                            venue = sampleVenues.firstOrNull(),
                            performers = emptyList(),
                            isSaved = false,
                            onBack = { navController.popBackStack() },
                            onOpenVenue = {},
                            onToggleSave = { _, _ -> },
                            onShowMessage = {}
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
            )
        ).performScrollToNode(androidx.compose.ui.test.hasTestTag("event_card_ev_14"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Fest Event 14").assertIsDisplayed()

        composeTestRule.onNodeWithTag("event_card_ev_14").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENT_DETAIL, navRef.currentBackStackEntry?.destination?.route)

        composeTestRule.onNodeWithTag("event_detail_back").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.EVENTS, navRef.currentBackStackEntry?.destination?.route)
        composeTestRule.onNodeWithText("Fest Event 14").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fest Event 1").assertDoesNotExist()
    }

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
    fun staffAuthScreen_showsUserIdPasswordAndHelpDialog() {
        composeTestRule.setContent {
            AiuYouthFestTheme {
                StaffAuthScreen(
                    staffSession = StaffSessionState.PublicVisitor,
                    prefs = LocalUserPrefs(),
                    onBack = {},
                    onAuthenticated = {},
                    onSignInWithUserId = { _, _ -> Result.success("uid") },
                    onCompletePasswordChange = { Result.success(Unit) },
                    onSignOut = {},
                    onClearDenied = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("staff_userid_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("staff_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("staff_signin_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("staff_forgot_help_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Staff Access & Password Reset").assertIsDisplayed()
    }

    @Test
    fun staffAuthScreen_firstLogin_showsSetNewPasswordForm() {
        val tempSession = StaffSessionState.Authenticated(
            uid = "u1",
            staff = StaffMember(
                id = "u1",
                userId = "ananya_stagecoordinator",
                displayName = "Ananya",
                role = "organiser",
                mustChangePassword = true
            ),
            role = StaffRole.ORGANISER
        )
        composeTestRule.setContent {
            AiuYouthFestTheme {
                StaffAuthScreen(
                    staffSession = tempSession,
                    prefs = LocalUserPrefs(),
                    onBack = {},
                    onAuthenticated = {},
                    onSignInWithUserId = { _, _ -> Result.success("u1") },
                    onCompletePasswordChange = { Result.success(Unit) },
                    onSignOut = {},
                    onClearDenied = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("set_new_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_new_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_new_password_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [29]) // Android 10 (API 29)
    fun eventDetailScreen_missingVenueData_rendersSafelyWithoutCrashAndHidesNotes() {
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
                    venue = null,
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

    @Test
    fun adminPanel_logoutButton_showsConfirmationAndClearsBackStackToHome() {
        val activeSession = StaffSessionState.Authenticated(
            uid = "u1",
            staff = StaffMember(
                id = "u1",
                userId = "ananya_stagecoordinator",
                displayName = "Ananya",
                role = "organiser",
                mustChangePassword = false
            ),
            role = StaffRole.ORGANISER
        )
        var signedOutCalled = false
        lateinit var navRef: NavHostController

        composeTestRule.setContent {
            AiuYouthFestTheme {
                val navController = rememberNavController()
                navRef = navController
                var sessionState by remember { mutableStateOf<StaffSessionState>(activeSession) }

                NavHost(navController = navController, startDestination = FestRoutes.HOME) {
                    composable(FestRoutes.HOME) {
                        HomeScreen(
                            highlightsState = UiState.Success(emptyList()),
                            emergencyContactsState = UiState.Success(emptyList()),
                            appConfig = AppConfig(),
                            unreadNoticesCount = 0,
                            myContingent = null,
                            staffSession = sessionState,
                            onNavigateToEvents = {},
                            onNavigateToVenues = {},
                            onNavigateToNotices = {},
                            onNavigateToHelp = {},
                            onNavigateToSettings = {},
                            onNavigateToAdmin = { navController.navigate(FestRoutes.ADMIN) },
                            onOpenEvent = {}
                        )
                    }
                    composable(FestRoutes.ADMIN) {
                        AdminPanelScreen(
                            staffSession = sessionState,
                            eventsState = UiState.Success(emptyList()),
                            venuesState = UiState.Success(emptyList()),
                            noticesState = UiState.Success(emptyList()),
                            contingentsState = UiState.Success(emptyList()),
                            participantsList = emptyList(),
                            importBatches = emptyList(),
                            importUiState = ImportUiState(),
                            staffList = emptyList(),
                            auditLogs = emptyList(),
                            appConfig = AppConfig(),
                            observePerformers = { flowOf(emptyList()) },
                            onBack = { navController.popBackStack() },
                            onOpenPasswordChange = {},
                            onSaveEvent = {},
                            onDeleteEvent = {},
                            onSavePerformer = { _, _ -> },
                            onDeletePerformer = { _, _ -> },
                            onReorderPerformers = { _, _ -> },
                            onSaveVenue = {},
                            onSetVenueStatus = { _, _ -> },
                            onPostNotice = {},
                            onDeleteNotice = {},
                            onSaveContingent = {},
                            onDeleteContingent = {},
                            onSelectImportMode = {},
                            onLoadImportFile = {},
                            onUpdateRegistrationColumn = { _, _ -> },
                            onUpdateScheduleColumn = { _, _ -> },
                            onCommitImport = {},
                            onUndoLastImport = {},
                            onSaveStaffMember = {},
                            onDeleteStaffMember = {},
                            onUpdateAppConfig = { _, _, _ -> },
                            onSeedCloud = {},
                            onLogOut = {
                                signedOutCalled = true
                                sessionState = StaffSessionState.PublicVisitor
                                navController.navigate(FestRoutes.HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { navRef.navigate(FestRoutes.ADMIN) }
        composeTestRule.waitForIdle()
        assertEquals(FestRoutes.ADMIN, navRef.currentBackStackEntry?.destination?.route)

        // Tap Log Out in Admin top app bar -> Cancel keeps user in Admin Panel
        composeTestRule.onNodeWithTag("admin_logout_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_logout_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Log out of the staff portal?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_logout_cancel").performClick()
        composeTestRule.waitForIdle()
        assertFalse(signedOutCalled)
        assertEquals(FestRoutes.ADMIN, navRef.currentBackStackEntry?.destination?.route)

        // Confirm Log Out -> returns to Home and clears Admin from back stack
        composeTestRule.onNodeWithTag("admin_logout_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_logout_confirm").performClick()
        composeTestRule.waitForIdle()
        assertTrue(signedOutCalled)
        assertEquals(FestRoutes.HOME, navRef.currentBackStackEntry?.destination?.route)
        composeTestRule.runOnIdle {
            assertFalse("Back from Home after logout must not return to Admin Panel", navRef.popBackStack())
        }
    }

    @Test
    fun staffAuthScreen_passwordChangeSuccess_signsOutPrefillsUserIdAndShowsNotice() {
        val tempSession = StaffSessionState.Authenticated(
            uid = "u1",
            staff = StaffMember(
                id = "u1",
                userId = "ananya_stagecoordinator",
                displayName = "Ananya",
                role = "organiser",
                mustChangePassword = true
            ),
            role = StaffRole.ORGANISER
        )

        composeTestRule.setContent {
            AiuYouthFestTheme {
                var session by remember { mutableStateOf<StaffSessionState>(tempSession) }
                var banner by remember { mutableStateOf<StaffLoginBanner?>(null) }
                var prefilled by remember { mutableStateOf<String?>(null) }

                StaffAuthScreen(
                    staffSession = session,
                    prefs = LocalUserPrefs(),
                    onBack = {},
                    onAuthenticated = {},
                    onSignInWithUserId = { _, _ -> Result.success("u1") },
                    onCompletePasswordChange = {
                        session = StaffSessionState.PublicVisitor
                        prefilled = "ananya_stagecoordinator"
                        banner = StaffLoginBanner("Password updated. Please sign in again with your new password.")
                        Result.success(Unit)
                    },
                    onSignOut = {},
                    onClearDenied = {},
                    loginBanner = banner,
                    prefilledUserId = prefilled,
                    onClearLoginBanner = { banner = null },
                    onClearPrefilledUserId = { prefilled = null }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("set_new_password_input").performScrollTo().performTextInput("StrongPass#2026")
        composeTestRule.onNodeWithTag("confirm_new_password_input").performScrollTo().performTextInput("StrongPass#2026")
        composeTestRule.onNodeWithTag("save_new_password_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("staff_auth_notice_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Password updated. Please sign in again with your new password.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("staff_userid_input").performScrollTo().assertTextContains("ananya_stagecoordinator")
        composeTestRule.onNodeWithTag("staff_password_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsReportProblem_usesDemogorganEmailSubjectDiagnosticsAndNoPii() {
        val intent = buildReportProblemIntent()
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:demogorgan1373@gmail.com", intent.dataString)
        assertEquals("AIU Youth Fest - Problem report", intent.getStringExtra(Intent.EXTRA_SUBJECT))
        val body = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(body.contains(BuildConfig.VERSION_NAME))
        assertTrue(body.contains(BuildConfig.VERSION_CODE.toString()))
        assertTrue(body.contains("Android version:"))
        assertTrue(body.contains("Device model:"))
        assertTrue(body.contains("\n\n"))
        assertFalse(body.contains("@aiuBHU.internal", ignoreCase = true))

        var shownFallbackMsg: String? = null
        var emailFailedString = ""
        composeTestRule.setContent {
            val ctx = LocalContext.current
            emailFailedString = ctx.getString(R.string.email_open_failed)
            AiuYouthFestTheme {
                SettingsAndScheduleScreen(
                    prefs = LocalUserPrefs(),
                    eventsState = UiState.Success(emptyList()),
                    venuesState = UiState.Success(emptyList()),
                    contingentsState = UiState.Success(emptyList()),
                    staffSession = StaffSessionState.PublicVisitor,
                    onBack = {},
                    onOpenEvent = {},
                    onRemoveSavedEvent = { _, _ -> },
                    onLanguageChange = {},
                    onThemeChange = {},
                    onContingentChange = {},
                    onOpenStaffLogin = {},
                    onOpenAdmin = {},
                    onStaffSignedOut = {},
                    onShowMessage = { shownFallbackMsg = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        assertTrue(emailFailedString.contains("demogorgan1373@gmail.com"))
        assertFalse(emailFailedString.contains("support@aiubhu-fest.org"))
        composeTestRule.onNode(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
            )
        ).performScrollToNode(androidx.compose.ui.test.hasTestTag("settings_report_problem_button"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_report_problem_button").performClick()
        composeTestRule.waitForIdle()
        // Under Robolectric without an installed email client, startActivity throws and triggers the fallback message
        if (shownFallbackMsg != null) {
            assertTrue(shownFallbackMsg!!.contains("demogorgan1373@gmail.com"))
        }
    }
}
