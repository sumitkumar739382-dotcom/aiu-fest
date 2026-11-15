package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalUserPrefs
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AppConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.FestEvent
import com.example.data.model.Highlight
import com.example.data.model.Notice
import com.example.data.model.Performer
import com.example.data.model.RoleGuard
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.Venue
import com.example.data.repository.FestRepository
import com.example.notifications.EventReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface StaffSessionState {
    data object PublicVisitor : StaffSessionState
    data object Checking : StaffSessionState
    data class Authenticated(
        val uid: String,
        val staff: StaffMember,
        val role: StaffRole
    ) : StaffSessionState
    data class Denied(val message: String) : StaffSessionState
}

class FestViewModel(
    private val repository: FestRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private var staffObserveJob: Job? = null
    private var adminStreamsJob: Job? = null

    val prefs: StateFlow<LocalUserPrefs> = prefsRepo.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = LocalUserPrefs()
        )

    val eventsState: StateFlow<UiState<List<FestEvent>>> = repository.observeEvents()
        .map<List<FestEvent>, UiState<List<FestEvent>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load events"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val venuesState: StateFlow<UiState<List<Venue>>> = repository.observeVenues()
        .map<List<Venue>, UiState<List<Venue>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load venues"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val noticesState: StateFlow<UiState<List<Notice>>> = repository.observeNotices()
        .map<List<Notice>, UiState<List<Notice>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load notices"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val contingentsState: StateFlow<UiState<List<Contingent>>> = repository.observeContingents()
        .map<List<Contingent>, UiState<List<Contingent>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load contingents"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val emergencyContactsState: StateFlow<UiState<List<EmergencyContact>>> = repository.observeEmergencyContacts()
        .map<List<EmergencyContact>, UiState<List<EmergencyContact>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load emergency contacts"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val highlightsState: StateFlow<UiState<List<Highlight>>> = repository.observeHighlights()
        .map<List<Highlight>, UiState<List<Highlight>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load highlights"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun observePerformers(eventId: String): kotlinx.coroutines.flow.Flow<List<Performer>> =
        repository.observeEventPerformers(eventId)

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            AppConfig(id = "maintenance", maintenanceMode = false, bannerMessage = "")
        )

    val unreadNoticesCount: StateFlow<Int> = combine(noticesState, prefs) { notices, localPrefs ->
        if (notices is UiState.Success) {
            notices.data.count { !localPrefs.readNoticeIds.contains(it.id) }
        } else 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val _staffSession = MutableStateFlow<StaffSessionState>(StaffSessionState.PublicVisitor)
    val staffSession: StateFlow<StaffSessionState> = _staffSession.asStateFlow()

    private val _staffList = MutableStateFlow<List<StaffMember>>(emptyList())
    val staffList: StateFlow<List<StaffMember>> = _staffList.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(emptyList())
    val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        handleAuthStateChanged(firebaseAuth.currentUser)
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    private fun handleAuthStateChanged(user: FirebaseUser?) {
        staffObserveJob?.cancel()
        adminStreamsJob?.cancel()
        _staffList.value = emptyList()
        _auditLogs.value = emptyList()

        if (user == null) {
            _staffSession.value = StaffSessionState.PublicVisitor
            return
        }

        _staffSession.value = StaffSessionState.Checking
        staffObserveJob = viewModelScope.launch {
            val localPrefs = prefsRepo.preferences.first()
            val lastActive = localPrefs.staffLastActiveMillis
            if (lastActive > 0L &&
                System.currentTimeMillis() - lastActive > UserPreferencesRepository.INACTIVITY_TIMEOUT_MS
            ) {
                prefsRepo.clearStaffSession()
                auth.signOut()
                _staffSession.value = StaffSessionState.Denied("Staff session expired after 12 hours of inactivity.")
                return@launch
            }

            if (user.email.equals(BOOTSTRAP_DEVELOPER_EMAIL, ignoreCase = true) && user.isEmailVerified) {
                repository.bootstrapDeveloperProfileIfMissing(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    displayName = user.displayName ?: "Lead Developer"
                )
            }

            repository.observeCurrentStaffMember(user.uid).collect { member ->
                if (member == null) {
                    prefsRepo.recordFailedStaffAttempt()
                    auth.signOut()
                    _staffSession.value = StaffSessionState.Denied(
                        "This account (${user.email ?: user.uid}) is not registered as festival staff. Contact the development team."
                    )
                } else if (member.disabled) {
                    auth.signOut()
                    _staffSession.value = StaffSessionState.Denied(
                        "Your staff account is currently disabled. Contact the development team."
                    )
                } else {
                    prefsRepo.resetFailedAttempts()
                    prefsRepo.recordStaffActivity()
                    val role = StaffRole.fromWire(member.role)
                    _staffSession.value = StaffSessionState.Authenticated(
                        uid = user.uid,
                        staff = member,
                        role = role
                    )
                    if (role == StaffRole.DEVELOPER) {
                        startDeveloperStreams()
                    }
                }
            }
        }
    }

    private fun startDeveloperStreams() {
        adminStreamsJob?.cancel()
        adminStreamsJob = viewModelScope.launch {
            launch {
                repository.observeAllStaff()
                    .catch { err -> Log.w(TAG, "Staff list error", err) }
                    .collect { _staffList.value = it }
            }
            launch {
                repository.observeAuditLogs()
                    .catch { err -> Log.w(TAG, "Audit log error", err) }
                    .collect { _auditLogs.value = it }
            }
        }
    }

    fun touchStaffActivity() {
        if (_staffSession.value is StaffSessionState.Authenticated) {
            viewModelScope.launch {
                prefsRepo.recordStaffActivity()
            }
        }
    }

    fun onStaffSignedOut() {
        viewModelScope.launch {
            prefsRepo.clearStaffSession()
            _staffSession.value = StaffSessionState.PublicVisitor
        }
    }

    fun toggleSavedEvent(context: Context, event: FestEvent, venueName: String) {
        viewModelScope.launch {
            val saved = prefsRepo.toggleSavedEvent(event.id)
            if (saved) {
                EventReminderScheduler.scheduleReminder(context, event, venueName)
                _snackbarMessages.tryEmit("Saved \"${event.title}\" to My Schedule (30-min reminder set)")
            } else {
                EventReminderScheduler.cancelReminder(context, event.id)
                _snackbarMessages.tryEmit("Removed \"${event.title}\" from My Schedule")
            }
        }
    }

    fun markNoticeRead(noticeId: String) {
        viewModelScope.launch { prefsRepo.markNoticeRead(noticeId) }
    }

    fun markAllNoticesRead(notices: List<Notice>) {
        viewModelScope.launch { prefsRepo.markAllNoticesRead(notices.map { it.id }) }
    }

    fun setLanguage(languageCode: String) {
        viewModelScope.launch { prefsRepo.setLanguage(languageCode) }
    }

    fun setThemeMode(themeMode: String) {
        viewModelScope.launch { prefsRepo.setThemeMode(themeMode) }
    }

    fun setMyContingent(contingentId: String?) {
        viewModelScope.launch {
            prefsRepo.setMyContingent(contingentId)
            if (!contingentId.isNullOrBlank()) {
                _snackbarMessages.tryEmit("My Contingent updated")
            }
        }
    }

    fun clearDeniedState() {
        if (_staffSession.value is StaffSessionState.Denied) {
            _staffSession.value = StaffSessionState.PublicVisitor
        }
    }

    // --- Admin Actions (Guarded by RoleGuard + Firestore Security Rules) ---

    private inline fun requireOrganiserAction(crossinline block: suspend () -> Unit) {
        val session = _staffSession.value as? StaffSessionState.Authenticated
        if (session == null || !RoleGuard.canAccessAdmin(session.role, session.staff.disabled)) {
            _snackbarMessages.tryEmit("Organiser or Developer privileges required.")
            return
        }
        viewModelScope.launch {
            prefsRepo.recordStaffActivity()
            block()
        }
    }

    private inline fun requireDeveloperAction(crossinline block: suspend () -> Unit) {
        val session = _staffSession.value as? StaffSessionState.Authenticated
        if (session == null || !RoleGuard.canManageStaffAccounts(session.role, session.staff.disabled)) {
            _snackbarMessages.tryEmit("Developer privileges required.")
            return
        }
        viewModelScope.launch {
            prefsRepo.recordStaffActivity()
            block()
        }
    }

    fun saveEvent(event: FestEvent) = requireOrganiserAction {
        repository.upsertEvent(event).onSuccess {
            _snackbarMessages.tryEmit("Event saved: ${event.title}")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to save event")
        }
    }

    fun savePerformer(eventId: String, performer: Performer) = requireOrganiserAction {
        repository.upsertPerformer(eventId, performer).onSuccess {
            _snackbarMessages.tryEmit("Performer saved: ${performer.name}")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to save performer")
        }
    }

    fun deletePerformer(eventId: String, performerId: String) = requireOrganiserAction {
        repository.deletePerformer(eventId, performerId).onSuccess {
            _snackbarMessages.tryEmit("Performer removed")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to remove performer")
        }
    }

    fun reorderPerformers(eventId: String, ordered: List<Performer>) = requireOrganiserAction {
        repository.reorderPerformers(eventId, ordered).onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to reorder performers")
        }
    }

    fun deleteEvent(eventId: String) = requireOrganiserAction {
        repository.deleteEvent(eventId).onSuccess {
            _snackbarMessages.tryEmit("Event deleted")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to delete event")
        }
    }

    fun saveVenue(venue: Venue) = requireOrganiserAction {
        repository.upsertVenue(venue).onSuccess {
            _snackbarMessages.tryEmit("Venue saved: ${venue.name}")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to save venue")
        }
    }

    fun setVenueLiveStatus(venue: Venue, status: String) = requireOrganiserAction {
        repository.updateVenueLiveStatus(venue, status).onSuccess {
            _snackbarMessages.tryEmit("${venue.name} marked as $status")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to update venue status")
        }
    }

    fun postNotice(notice: Notice) = requireOrganiserAction {
        repository.postNotice(notice).onSuccess {
            _snackbarMessages.tryEmit("Notice published")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to publish notice")
        }
    }

    fun deleteNotice(noticeId: String) = requireOrganiserAction {
        repository.deleteNotice(noticeId).onSuccess {
            _snackbarMessages.tryEmit("Notice deleted")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to delete notice")
        }
    }

    fun saveContingent(contingent: Contingent) = requireOrganiserAction {
        repository.upsertContingent(contingent).onSuccess {
            _snackbarMessages.tryEmit("Contingent saved")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to save contingent")
        }
    }

    fun deleteContingent(contingentId: String) = requireOrganiserAction {
        repository.deleteContingent(contingentId).onSuccess {
            _snackbarMessages.tryEmit("Contingent removed")
        }
    }

    fun saveHighlight(highlight: Highlight) = requireOrganiserAction {
        repository.upsertHighlight(highlight).onSuccess {
            _snackbarMessages.tryEmit("Highlight saved")
        }
    }

    fun deleteHighlight(highlightId: String) = requireOrganiserAction {
        repository.deleteHighlight(highlightId).onSuccess {
            _snackbarMessages.tryEmit("Highlight deleted")
        }
    }

    fun saveEmergencyContact(contact: EmergencyContact) = requireDeveloperAction {
        repository.upsertEmergencyContact(contact).onSuccess {
            _snackbarMessages.tryEmit("Emergency contact saved")
        }
    }

    fun saveStaffMember(member: StaffMember) = requireDeveloperAction {
        repository.upsertStaffMember(member).onSuccess {
            _snackbarMessages.tryEmit("Staff record updated: ${member.userId}")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to update staff")
        }
    }

    fun deleteStaffMember(staffId: String) = requireDeveloperAction {
        repository.deleteStaffMember(staffId).onSuccess {
            _snackbarMessages.tryEmit("Staff account removed")
        }
    }

    fun toggleMaintenanceMode(enabled: Boolean, bannerMessage: String) = requireDeveloperAction {
        repository.setMaintenanceMode(enabled, bannerMessage).onSuccess {
            _snackbarMessages.tryEmit(if (enabled) "Maintenance mode enabled" else "Maintenance mode disabled")
        }
    }

    fun seedSampleDataToCloud() = requireDeveloperAction {
        repository.seedSampleDataToFirestore().onSuccess {
            _snackbarMessages.tryEmit("Sample Spandan BHU dataset synced to Firestore")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Seed sync failed")
        }
    }

    private fun extractErrorMessage(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return (firestoreError ?: error).message ?: fallback
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
    }

    private companion object {
        const val TAG = "FestVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val BOOTSTRAP_DEVELOPER_EMAIL = "sumitkumar739382@gmail.com"
    }
}
