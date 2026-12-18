package com.example.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.Help
import androidx.compose.material.icons.sharp.BookmarkAdded
import androidx.compose.material.icons.sharp.Campaign
import androidx.compose.material.icons.sharp.Event
import androidx.compose.material.icons.sharp.Home
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.AboutFestivalScreen
import com.example.ui.screens.AccommodationScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CommitteeScreen
import com.example.ui.screens.EventDetailScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LostAndFoundScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NoticeDetailScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.RulesAndLogisticsScreen
import com.example.ui.screens.SettingsAndScheduleScreen
import com.example.ui.screens.StaffAuthScreen
import com.example.ui.screens.VenueDetailScreen
import com.example.ui.screens.VenuesScreen
import com.example.ui.theme.AiuYouthFestTheme
import com.example.ui.theme.LocalFestDarkTheme
import com.example.ui.viewmodel.FestViewModel
import com.example.ui.viewmodel.UiState
import java.util.Locale
import kotlinx.coroutines.delay

object FestRoutes {
    const val HOME = "home"
    const val EVENTS = "events"
    const val EVENT_DETAIL = "event_detail/{eventId}"
    const val VENUES = "venues"
    const val VENUE_DETAIL = "venue_detail/{venueId}"
    const val NOTICES = "notices"
    const val NOTICE_DETAIL = "notice_detail/{noticeId}"
    const val HELP = "help"
    const val SETTINGS = "settings"
    const val COMMITTEE = "committee"
    const val RULES_INFO = "rules_info"
    const val ABOUT = "about"
    const val ACCOMMODATION = "accommodation"
    const val MESSAGES = "messages"
    const val GALLERY = "gallery"
    const val LOST_AND_FOUND = "lost_and_found"
    const val STAFF_LOGIN = "staff_login"
    const val ADMIN = "admin"

    fun eventDetail(eventId: String) = "event_detail/$eventId"
    fun venueDetail(venueId: String) = "venue_detail/$venueId"
    fun noticeDetail(noticeId: String) = "notice_detail/$noticeId"
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

private val MAIN_TABS = listOf(
    BottomTab(FestRoutes.HOME, R.string.nav_home, Icons.Sharp.Home),
    BottomTab(FestRoutes.EVENTS, R.string.nav_events, Icons.Sharp.Event),
    BottomTab(FestRoutes.VENUES, R.string.nav_venues, Icons.Sharp.LocationOn),
    BottomTab(FestRoutes.NOTICES, R.string.nav_notices, Icons.Sharp.Campaign),
    BottomTab(FestRoutes.HELP, R.string.nav_help, Icons.AutoMirrored.Sharp.Help)
)

private val SECONDARY_MAIN_TABS = setOf(
    FestRoutes.EVENTS,
    FestRoutes.VENUES,
    FestRoutes.NOTICES,
    FestRoutes.HELP
)

fun navigateToTopLevelTab(navController: NavHostController, route: String) {
    val currentRoute = navController.currentBackStackEntry?.destination?.route
    if (currentRoute == route) return
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiuYouthFestApp(viewModel: FestViewModel) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val venuesState by viewModel.venuesState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val contingentsState by viewModel.contingentsState.collectAsStateWithLifecycle()
    val emergencyContactsState by viewModel.emergencyContactsState.collectAsStateWithLifecycle()
    val highlightsState by viewModel.highlightsState.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val unreadNoticesCount by viewModel.unreadNoticesCount.collectAsStateWithLifecycle()
    val staffSession by viewModel.staffSession.collectAsStateWithLifecycle()
    val staffList by viewModel.staffList.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val participantsList by viewModel.participantsList.collectAsStateWithLifecycle()
    val importBatches by viewModel.importBatches.collectAsStateWithLifecycle()
    val importUiState by viewModel.importUiState.collectAsStateWithLifecycle()
    val staffLoginBanner by viewModel.staffLoginBanner.collectAsStateWithLifecycle()
    val prefilledStaffUserId by viewModel.prefilledStaffUserId.collectAsStateWithLifecycle()
    val officialContent by viewModel.officialContent.collectAsStateWithLifecycle()
    val driveGalleryUrl by viewModel.driveGalleryUrl.collectAsStateWithLifecycle()

    val baseContext = LocalContext.current
    val existingRegistryOwner = LocalActivityResultRegistryOwner.current

    val localizedContext = remember(baseContext, prefs.languageCode) {
        val locale = Locale.forLanguageTag(prefs.languageCode)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
        val configContext = baseContext.createConfigurationContext(config)
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = configContext.resources
            override fun getAssets(): AssetManager = configContext.assets
        }
    }
    val activityRegistryOwner = remember(existingRegistryOwner, baseContext) {
        existingRegistryOwner ?: (baseContext.findActivity() as? ActivityResultRegistryOwner)
    }

    val providedLocals = buildList {
        add(LocalContext provides localizedContext)
        if (activityRegistryOwner != null) {
            add(LocalActivityResultRegistryOwner provides activityRegistryOwner)
        }
    }.toTypedArray()

    CompositionLocalProvider(*providedLocals) {
        AiuYouthFestTheme(themeMode = prefs.themeMode) {
            val isDark = LocalFestDarkTheme.current
            var showSplash by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(1500L)
                showSplash = false
            }

            if (showSplash) {
                val view = LocalView.current
                val activity = remember(baseContext) { baseContext.findActivity() }
                DisposableEffect(view, activity, isDark) {
                    val window = activity?.window
                    if (window != null) {
                        val controller = WindowInsetsControllerCompat(window, view)
                        controller.isAppearanceLightStatusBars = true
                        controller.isAppearanceLightNavigationBars = true
                    }
                    onDispose {
                        if (window != null) {
                            val controller = WindowInsetsControllerCompat(window, view)
                            controller.isAppearanceLightStatusBars = !isDark
                            controller.isAppearanceLightNavigationBars = !isDark
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFEFDF4)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.official_header_home),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    Button(
                        onClick = { showSplash = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF7941D),
                            contentColor = Color(0xFF3A1A1A)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .testTag("skip_poster_button")
                    ) {
                        Text(text = stringResource(R.string.skip_intro), fontWeight = FontWeight.Bold)
                    }
                }
                return@AiuYouthFestTheme
            }

            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val currentRoute = currentDestination?.route
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner, viewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_START) {
                        viewModel.onAppForegrounded()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(Unit) {
                viewModel.snackbarMessages.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.navigateToStaffLogin.collect {
                    val activeRoute = navController.currentBackStackEntry?.destination?.route
                    if (activeRoute != FestRoutes.STAFF_LOGIN) {
                        navController.navigate(FestRoutes.STAFF_LOGIN) {
                            popUpTo(FestRoutes.ADMIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }

            // System Back from any secondary top-level tab always returns to Home first
            BackHandler(enabled = currentRoute in SECONDARY_MAIN_TABS) {
                navigateToTopLevelTab(navController, FestRoutes.HOME)
            }

            val isMainTab = MAIN_TABS.any { it.route == currentRoute }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isMainTab && useNavRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            val railColors = if (isDark) {
                                NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF241415),
                                    selectedTextColor = Color(0xFFD5B369),
                                    indicatorColor = Color(0xFFD5B369),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF7E1616),
                                    selectedTextColor = Color(0xFF7E1616),
                                    indicatorColor = Color(0xFFF7941D).copy(alpha = 0.24f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            MAIN_TABS.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevelTab(navController, tab.route) },
                                    colors = railColors,
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            unreadCount = if (tab.route == FestRoutes.NOTICES) unreadNoticesCount else 0
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) }
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            if (false) {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        titleContentColor = MaterialTheme.colorScheme.onBackground
                                    ),
                                    title = {
                                        val titleRes = MAIN_TABS.find { it.route == currentRoute }?.labelRes ?: R.string.app_name
                                        Text(
                                            text = if (currentRoute == FestRoutes.HOME) {
                                                stringResource(R.string.app_name)
                                            } else {
                                                stringResource(titleRes)
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = { navController.navigate(FestRoutes.SETTINGS) },
                                            modifier = Modifier.testTag("topbar_schedule_settings")
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (prefs.savedEventIds.isNotEmpty()) {
                                                        Badge { Text(prefs.savedEventIds.size.toString()) }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Sharp.BookmarkAdded,
                                                    contentDescription = stringResource(R.string.my_schedule_title)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { navController.navigate(FestRoutes.SETTINGS) },
                                            modifier = Modifier.testTag("topbar_settings")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Sharp.Settings,
                                                contentDescription = stringResource(R.string.tile_settings)
                                            )
                                        }
                                    }
                                )
                            }
                        },
                        ) { innerPadding ->
                        var showFooter by remember { mutableStateOf(true) }
                        var headerHeightPx by remember { mutableIntStateOf(0) }
                        var headerOffsetPx by remember { mutableFloatStateOf(0f) }
                        LaunchedEffect(currentRoute) {
                            headerOffsetPx = 0f
                        }
                        val footerScrollConnection = remember {
                            object : NestedScrollConnection {
                                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                    if (available.y < -4f) showFooter = false
                                    else if (available.y > 4f) showFooter = true
                                    if (headerHeightPx > 0 && available.y < 0f && headerOffsetPx > -headerHeightPx) {
                                        val oldOffset = headerOffsetPx
                                        val newOffset = (oldOffset + available.y).coerceIn(-headerHeightPx.toFloat(), 0f)
                                        headerOffsetPx = newOffset
                                        return Offset(0f, newOffset - oldOffset)
                                    }
                                    return Offset.Zero
                                }

                                override fun onPostScroll(
                                    consumed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    if (headerHeightPx > 0 && available.y > 0f && headerOffsetPx < 0f) {
                                        val oldOffset = headerOffsetPx
                                        val newOffset = (oldOffset + available.y).coerceIn(-headerHeightPx.toFloat(), 0f)
                                        headerOffsetPx = newOffset
                                        return Offset(0f, newOffset - oldOffset)
                                    }
                                    return Offset.Zero
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(innerPadding)
                                .nestedScroll(footerScrollConnection),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(
                                    id = if (currentRoute == FestRoutes.HOME) {
                                        R.drawable.official_header_home
                                    } else {
                                        R.drawable.official_header
                                    }
                                ),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clipToBounds()
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints)
                                        headerHeightPx = placeable.height
                                        val visibleHeight = (placeable.height + headerOffsetPx.roundToInt()).coerceAtLeast(0)
                                        layout(placeable.width, visibleHeight) {
                                            placeable.placeRelative(0, headerOffsetPx.roundToInt())
                                        }
                                    },
                                contentScale = ContentScale.FillWidth
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                NavHost(
                                navController = navController,
                                startDestination = FestRoutes.HOME,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 900.dp)
                            ) {
                                composable(FestRoutes.HOME) {
                                    val myContingent = (contingentsState as? UiState.Success)?.data
                                        ?.find { it.id == prefs.myContingentId }
                                    HomeScreen(
                                        highlightsState = highlightsState,
                                        emergencyContactsState = emergencyContactsState,
                                        appConfig = appConfig,
                                        unreadNoticesCount = unreadNoticesCount,
                                        myContingent = myContingent,
                                        staffSession = staffSession,
                                        onNavigateToEvents = { navigateToTopLevelTab(navController, FestRoutes.EVENTS) },
                                        onNavigateToVenues = { navigateToTopLevelTab(navController, FestRoutes.VENUES) },
                                        onNavigateToNotices = { navigateToTopLevelTab(navController, FestRoutes.NOTICES) },
                                        onNavigateToHelp = { navigateToTopLevelTab(navController, FestRoutes.HELP) },
                                        onNavigateToSettings = { navController.navigate(FestRoutes.SETTINGS) },
                                        onNavigateToAdmin = { navController.navigate(FestRoutes.ADMIN) },
                                        onOpenEvent = { eventId -> navController.navigate(FestRoutes.eventDetail(eventId)) },
                                        officialContent = officialContent,
                                        onNavigateToCommittee = { navController.navigate(FestRoutes.COMMITTEE) },
                                        onNavigateToRulesInfo = { navController.navigate(FestRoutes.RULES_INFO) },
                                        onNavigateToAbout = { navController.navigate(FestRoutes.ABOUT) },
                                        onNavigateToAccommodation = { navController.navigate(FestRoutes.ACCOMMODATION) },
                                        onNavigateToMessages = { navController.navigate(FestRoutes.MESSAGES) },
                                        galleryState = galleryState,
                                        onNavigateToGallery = { navController.navigate(FestRoutes.GALLERY) },
                                        onNavigateToLostAndFound = { navController.navigate(FestRoutes.LOST_AND_FOUND) },
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(FestRoutes.EVENTS) {
                                    EventsScreen(
                                        eventsState = eventsState,
                                        venuesState = venuesState,
                                        savedEventIds = prefs.savedEventIds,
                                        onEventClick = { id -> navController.navigate(FestRoutes.eventDetail(id)) },
                                        onToggleSave = { ev, vName ->
                                            viewModel.toggleSavedEvent(localizedContext, ev, vName)
                                        }
                                    )
                                }

                                composable(
                                    route = FestRoutes.EVENT_DETAIL,
                                    arguments = listOf(navArgument("eventId") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val eventId = backStackEntry.arguments?.getString("eventId").orEmpty()
                                    val event = (eventsState as? UiState.Success)?.data?.find { it.id == eventId }
                                    val venue = (venuesState as? UiState.Success)?.data?.find { it.id == event?.venueId }
                                    val performers by remember(eventId) {
                                        viewModel.observePerformers(eventId)
                                    }.collectAsStateWithLifecycle(initialValue = emptyList())

                                    EventDetailScreen(
                                        eventsState = eventsState,
                                        event = event,
                                        venue = venue,
                                        performers = performers,
                                        isSaved = prefs.savedEventIds.contains(eventId),
                                        onBack = { navController.popBackStack() },
                                        onOpenVenue = { vId -> navController.navigate(FestRoutes.venueDetail(vId)) },
                                        onToggleSave = { ev, vName ->
                                            viewModel.toggleSavedEvent(localizedContext, ev, vName)
                                        },
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(FestRoutes.VENUES) {
                                    VenuesScreen(
                                        venuesState = venuesState,
                                        onVenueClick = { id -> navController.navigate(FestRoutes.venueDetail(id)) },
                                        officialContent = officialContent
                                    )
                                }

                                composable(
                                    route = FestRoutes.VENUE_DETAIL,
                                    arguments = listOf(navArgument("venueId") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val venueId = backStackEntry.arguments?.getString("venueId").orEmpty()
                                    val venues = (venuesState as? UiState.Success)?.data.orEmpty()
                                    val venue = venues.find { it.id == venueId }
                                    VenueDetailScreen(
                                        venuesState = venuesState,
                                        venue = venue,
                                        allVenues = venues,
                                        onBack = { navController.popBackStack() },
                                        onSelectOtherVenue = { newId ->
                                            navController.navigate(FestRoutes.venueDetail(newId)) {
                                                popUpTo(FestRoutes.VENUE_DETAIL) { inclusive = true }
                                            }
                                        },
                                        onShowMessage = viewModel::showMessage,
                                        officialContent = officialContent
                                    )
                                }

                                composable(FestRoutes.NOTICES) {
                                    NoticesScreen(
                                        noticesState = noticesState,
                                        readNoticeIds = prefs.readNoticeIds,
                                        onMarkRead = viewModel::markNoticeRead,
                                        onMarkAllRead = viewModel::markAllNoticesRead,
                                        onOpenNotice = { noticeId -> navController.navigate(FestRoutes.noticeDetail(noticeId)) }
                                    )
                                }

                                composable(
                                    route = FestRoutes.NOTICE_DETAIL,
                                    arguments = listOf(navArgument("noticeId") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val noticeId = backStackEntry.arguments?.getString("noticeId").orEmpty()
                                    val notice = (noticesState as? UiState.Success)?.data?.find { it.id == noticeId }
                                    NoticeDetailScreen(
                                        noticesState = noticesState,
                                        notice = notice,
                                        onBack = { navController.popBackStack() },
                                        onOpenEvent = { evId -> navController.navigate(FestRoutes.eventDetail(evId)) }
                                    )
                                }

                                composable(FestRoutes.HELP) {
                                    HelpScreen(
                                        emergencyContactsState = emergencyContactsState,
                                        contingentsState = contingentsState,
                                        myContingentId = prefs.myContingentId,
                                        staffSession = staffSession,
                                        onSelectMyContingent = viewModel::setMyContingent,
                                        onOpenSettings = { navController.navigate(FestRoutes.SETTINGS) },
                                        onOpenStaffLogin = { navController.navigate(FestRoutes.STAFF_LOGIN) },
                                        onOpenAdmin = { navController.navigate(FestRoutes.ADMIN) },
                                        officialContent = officialContent,
                                        onOpenCommittee = { navController.navigate(FestRoutes.COMMITTEE) },
                                        onOpenRulesInfo = { navController.navigate(FestRoutes.RULES_INFO) },
                                        onOpenAbout = { navController.navigate(FestRoutes.ABOUT) },
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(FestRoutes.COMMITTEE) {
                                    CommitteeScreen(
                                        content = officialContent,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(FestRoutes.RULES_INFO) {
                                    RulesAndLogisticsScreen(
                                        content = officialContent,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(FestRoutes.ABOUT) {
                                    AboutFestivalScreen(
                                        content = officialContent,
                                        onBack = { navController.popBackStack() },
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(FestRoutes.GALLERY) {
                                    val canUpload = (staffSession as? com.example.ui.viewmodel.StaffSessionState.Authenticated)?.let {
                                        com.example.data.model.RoleGuard.canManageFestivalContent(it.role, it.staff.disabled)
                                    } == true
                                    GalleryScreen(
                                        galleryState = galleryState,
                                        onBack = { navController.popBackStack() },
                                        canUpload = canUpload,
                                        driveGalleryUrl = driveGalleryUrl,
                                        onFetchDriveImages = viewModel::fetchDriveGalleryImages,
                                        onUploadToDrive = { uri, day, caption, featured ->
                                            viewModel.uploadGalleryImageToDrive(baseContext, uri, day, caption, featured)
                                        }
                                    )
                                }

                                composable(FestRoutes.LOST_AND_FOUND) {
                                    val isAdmin = (staffSession as? com.example.ui.viewmodel.StaffSessionState.Authenticated)?.let {
                                        com.example.data.model.RoleGuard.canAccessAdmin(it.role, it.staff.disabled)
                                    } == true
                                    LostAndFoundScreen(
                                        driveGalleryUrl = driveGalleryUrl,
                                        isAdmin = isAdmin,
                                        initialCachedItems = viewModel.getCachedLostAndFoundItems(),
                                        onFetchItems = viewModel::fetchLostAndFoundItems,
                                        onUploadItem = { uri, status, description, contactName, contactPhone, onDone ->
                                            viewModel.uploadLostAndFoundToDrive(
                                                context = baseContext,
                                                uri = uri,
                                                status = status,
                                                description = description,
                                                contactName = contactName,
                                                contactPhone = contactPhone,
                                                onUploaded = onDone
                                            )
                                        },
                                        onBack = { navController.popBackStack() },
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(FestRoutes.MESSAGES) {
                                    MessagesScreen(onBack = { navController.popBackStack() })
                                }
                                composable(FestRoutes.ACCOMMODATION) {
                                    AccommodationScreen(onBack = { navController.popBackStack() })
                                }

                                composable(FestRoutes.SETTINGS) {
                                    SettingsAndScheduleScreen(
                                        prefs = prefs,
                                        eventsState = eventsState,
                                        venuesState = venuesState,
                                        contingentsState = contingentsState,
                                        staffSession = staffSession,
                                        onBack = { navController.popBackStack() },
                                        onOpenEvent = { id -> navController.navigate(FestRoutes.eventDetail(id)) },
                                        onRemoveSavedEvent = { ev, vName ->
                                            viewModel.toggleSavedEvent(localizedContext, ev, vName)
                                        },
                                        onLanguageChange = viewModel::setLanguage,
                                        onThemeChange = viewModel::setThemeMode,
                                        onContingentChange = viewModel::setMyContingent,
                                        onOpenStaffLogin = { navController.navigate(FestRoutes.STAFF_LOGIN) },
                                        onOpenAdmin = { navController.navigate(FestRoutes.ADMIN) },
                                        onStaffSignedOut = viewModel::onStaffSignedOut,
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(FestRoutes.STAFF_LOGIN) {
                                    StaffAuthScreen(
                                        staffSession = staffSession,
                                        prefs = prefs,
                                        onBack = { navController.popBackStack() },
                                        onAuthenticated = {
                                            navController.navigate(FestRoutes.ADMIN) {
                                                popUpTo(FestRoutes.STAFF_LOGIN) { inclusive = true }
                                            }
                                        },
                                        onSignInWithUserId = viewModel::signInWithUserId,
                                        onCompletePasswordChange = viewModel::completePasswordChange,
                                        onSignOut = viewModel::onStaffSignedOut,
                                        onClearDenied = viewModel::clearDeniedState,
                                        loginBanner = staffLoginBanner,
                                        prefilledUserId = prefilledStaffUserId,
                                        onClearLoginBanner = viewModel::clearStaffLoginBanner,
                                        onClearPrefilledUserId = viewModel::clearPrefilledStaffUserId
                                    )
                                }

                                composable(FestRoutes.ADMIN) {
                                    AdminPanelScreen(
                                        staffSession = staffSession,
                                        eventsState = eventsState,
                                        venuesState = venuesState,
                                        noticesState = noticesState,
                                        contingentsState = contingentsState,
                                        participantsList = participantsList,
                                        importBatches = importBatches,
                                        importUiState = importUiState,
                                        staffList = staffList,
                                        auditLogs = auditLogs,
                                        appConfig = appConfig,
                                        observePerformers = viewModel::observePerformers,
                                        onBack = { navController.popBackStack() },
                                        onOpenPasswordChange = {
                                            navController.navigate(FestRoutes.STAFF_LOGIN) {
                                                popUpTo(FestRoutes.ADMIN) { inclusive = true }
                                            }
                                        },
                                        onSaveEvent = viewModel::saveEvent,
                                        onDeleteEvent = viewModel::deleteEvent,
                                        onSavePerformer = viewModel::savePerformer,
                                        onDeletePerformer = viewModel::deletePerformer,
                                        onReorderPerformers = viewModel::reorderPerformers,
                                        onSaveVenue = viewModel::saveVenue,
                                        onSetVenueStatus = viewModel::setVenueLiveStatus,
                                        onPostNotice = viewModel::postNotice,
                                        onDeleteNotice = viewModel::deleteNotice,
                                        onSaveContingent = viewModel::saveContingent,
                                        onDeleteContingent = viewModel::deleteContingent,
                                        onSelectImportMode = viewModel::setImportMode,
                                        onLoadImportFile = { uri -> viewModel.loadImportFile(baseContext, uri) },
                                        onUpdateRegistrationColumn = viewModel::updateRegistrationColumn,
                                        onUpdateScheduleColumn = viewModel::updateScheduleColumn,
                                        onCommitImport = viewModel::commitCurrentImport,
                                        onUndoLastImport = viewModel::undoLastImport,
                                        onSaveStaffMember = viewModel::saveStaffMember,
                                        onDeleteStaffMember = viewModel::deleteStaffMember,
                                        onUpdateAppConfig = viewModel::updateAppConfig,
                                        onSeedCloud = viewModel::seedSampleDataToCloud,
                                        onCreateStaffAccount = viewModel::createStaffAccount,
                                        onResetStaffPassword = viewModel::resetStaffPassword,
                                        onLogOut = {
                                            viewModel.onStaffSignedOut()
                                            navController.navigate(FestRoutes.HOME) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    inclusive = true
                                                }
                                                launchSingleTop = true
                                            }
                                        },
                                        galleryState = galleryState,
                                        driveGalleryUrl = driveGalleryUrl,
                                        onSaveDriveDriveUrl = viewModel::saveDriveGalleryUrl,
                                        onUploadGalleryToDrive = { uri, day, caption, featured ->
                                            viewModel.uploadGalleryImageToDrive(baseContext, uri, day, caption, featured)
                                        },
                                        onSyncGalleryFromDrive = viewModel::syncGalleryFromDrive,
                                        onDeleteGalleryImage = viewModel::deleteGalleryImage
                                    )
                                }
                            }
                            }
                            if (isMainTab && !useNavRail) {
                                FestDock(
                                    tabs = MAIN_TABS.map { DockTab(it.route, it.labelRes, it.icon) },
                                    currentRoute = currentRoute,
                                    unreadNoticesCount = unreadNoticesCount,
                                    visible = showFooter,
                                    onSelectTab = { route -> navigateToTopLevelTab(navController, route) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: BottomTab,
    selected: Boolean,
    unreadCount: Int
) {
    BadgedBox(
        badge = {
            if (unreadCount > 0) {
                Badge { Text(unreadCount.toString()) }
            }
        }
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = stringResource(tab.labelRes)
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
