package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.StaffAuthHelper
import com.example.data.importexport.ImportValidator
import com.example.data.importexport.RegistrationField
import com.example.data.importexport.RegistrationImportPreview
import com.example.data.importexport.ScheduleField
import com.example.data.importexport.ScheduleImportPreview
import com.example.data.importexport.TabularFileParser
import com.example.data.importexport.TabularSheet
import com.example.data.local.LocalUserPrefs
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AppConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.FestEvent
import com.example.data.model.GalleryItem
import com.example.data.model.Highlight
import com.example.data.model.LostAndFoundItem
import com.example.data.model.ImportBatchRecord
import com.example.data.model.Notice
import com.example.data.model.OfficialFestContent
import com.example.data.model.ParticipantRecord
import com.example.data.model.Performer
import com.example.data.model.RoleGuard
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.Venue
import com.example.data.repository.FestImportRepository
import com.example.data.repository.FestRepository
import com.example.data.repository.OfficialContentRepository
import com.example.data.repository.SupabaseRestClient
import com.example.notifications.EventReminderScheduler
import com.example.notifications.FcmTopicManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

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
    ) : StaffSessionState {
        val requiresPasswordChange: Boolean get() = staff.mustChangePassword
    }
    data class Denied(val message: String) : StaffSessionState
}

enum class ImportMode {
    REGISTRATIONS,
    SCHEDULE
}

data class ImportUiState(
    val mode: ImportMode = ImportMode.REGISTRATIONS,
    val fileName: String = "",
    val sheet: TabularSheet? = null,
    val registrationMapping: Map<RegistrationField, Int?> = emptyMap(),
    val scheduleMapping: Map<ScheduleField, Int?> = emptyMap(),
    val registrationPreview: RegistrationImportPreview? = null,
    val schedulePreview: ScheduleImportPreview? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

data class StaffLoginBanner(
    val message: String,
    val isError: Boolean = false
)

class FestViewModel(
    private val repository: FestRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val importRepository: FestImportRepository = FestImportRepository(repository),
    private val tokenRefresher: suspend () -> Result<Unit> = { StaffAuthHelper.forceRefreshCurrentUserToken() },
    private val officialContentRepository: OfficialContentRepository = OfficialContentRepository(null)
) : ViewModel() {

    val officialContent: StateFlow<OfficialFestContent> =
        MutableStateFlow(officialContentRepository.content).asStateFlow()

    private val authOrNull: FirebaseAuth?
        get() = runCatching { Firebase.auth }.getOrNull()
    private var staffObserveJob: Job? = null
    private var adminStreamsJob: Job? = null
    private var tokenRefreshJob: Job? = null
    private var recordedLoginForUid: String? = null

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

    val galleryState: StateFlow<UiState<List<GalleryItem>>> = repository.observeGallery()
        .map<List<GalleryItem>, UiState<List<GalleryItem>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractErrorMessage(err, "Failed to load gallery"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val driveGalleryUrl: StateFlow<String> = repository.observeDriveGalleryUrl()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FestRepository.DEFAULT_DRIVE_GALLERY_URL)

    fun observePerformers(eventId: String): kotlinx.coroutines.flow.Flow<List<Performer>> =
        repository.observeEventPerformers(eventId)

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            AppConfig(id = "maintenance", maintenanceMode = false, bannerMessage = "", minSupportedVersionCode = 1)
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

    private val _participantsList = MutableStateFlow<List<ParticipantRecord>>(emptyList())
    val participantsList: StateFlow<List<ParticipantRecord>> = _participantsList.asStateFlow()

    private val _importBatches = MutableStateFlow<List<ImportBatchRecord>>(emptyList())
    val importBatches: StateFlow<List<ImportBatchRecord>> = _importBatches.asStateFlow()

    private val _importUiState = MutableStateFlow(ImportUiState())
    val importUiState: StateFlow<ImportUiState> = _importUiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _staffLoginBanner = MutableStateFlow<StaffLoginBanner?>(null)
    val staffLoginBanner: StateFlow<StaffLoginBanner?> = _staffLoginBanner.asStateFlow()

    private val _prefilledStaffUserId = MutableStateFlow<String?>(null)
    val prefilledStaffUserId: StateFlow<String?> = _prefilledStaffUserId.asStateFlow()

    private val _navigateToStaffLogin = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val navigateToStaffLogin = _navigateToStaffLogin.asSharedFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        handleAuthStateChanged(firebaseAuth.currentUser)
    }

    init {
        if (SupabaseRestClient.isConfigured) {
            viewModelScope.launch {
                SupabaseRestClient.sessionFlow.collect { session ->
                    handleUidChanged(session?.uid)
                }
            }
        } else {
            runCatching {
                authOrNull?.addAuthStateListener(authStateListener)
            }.onFailure { err ->
                Log.w(TAG, "Auth state listener registration skipped", err)
            }
        }
        viewModelScope.launch {
            prefsRepo.preferences
                .catch { err ->
                    Log.w(TAG, "Preferences stream recovered with defaults", err)
                    emit(LocalUserPrefs())
                }
                .collect { localPrefs ->
                    runCatching {
                        FcmTopicManager.syncPreferencesTopics(
                            myContingentId = localPrefs.myContingentId,
                            savedEventIds = localPrefs.savedEventIds
                        )
                    }.onFailure { err ->
                        Log.w(TAG, "FCM topic sync skipped cleanly", err)
                    }
                }
        }
    }

    private fun handleAuthStateChanged(user: FirebaseUser?) {
        handleUidChanged(user?.uid)
    }

    private fun handleUidChanged(uid: String?) {
        staffObserveJob?.cancel()
        adminStreamsJob?.cancel()
        tokenRefreshJob?.cancel()
        _staffList.value = emptyList()
        _auditLogs.value = emptyList()
        _participantsList.value = emptyList()
        _importBatches.value = emptyList()

        if (uid.isNullOrBlank()) {
            recordedLoginForUid = null
            if (_staffSession.value !is StaffSessionState.Denied) {
                _staffSession.value = StaffSessionState.PublicVisitor
            }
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
                _staffSession.value = StaffSessionState.Denied("Staff session expired after 12 hours of inactivity.")
                StaffAuthHelper.signOut()
                return@launch
            }

            repository.observeCurrentStaffMember(uid).collect { member ->
                if (member == null) {
                    prefsRepo.recordFailedStaffAttempt()
                    _staffSession.value = StaffSessionState.Denied(
                        "This account is not registered as festival staff. Contact the development team."
                    )
                    StaffAuthHelper.signOut()
                } else if (member.disabled) {
                    tokenRefreshJob?.cancel()
                    _staffSession.value = StaffSessionState.Denied(
                        "Your staff account is currently disabled. Contact the development team."
                    )
                    StaffAuthHelper.signOut()
                } else {
                    prefsRepo.resetFailedAttempts()
                    prefsRepo.recordStaffActivity()
                    if (recordedLoginForUid != uid) {
                        recordedLoginForUid = uid
                        repository.recordStaffLoginTimestamp(uid)
                    }
                    val role = StaffRole.fromWire(member.role)
                    _staffSession.value = StaffSessionState.Authenticated(
                        uid = uid,
                        staff = member,
                        role = role
                    )
                    startPrivilegedStreams(role)
                    startTokenRefreshLoop()
                }
            }
        }
    }

    private fun startTokenRefreshLoop() {
        tokenRefreshJob?.cancel()
        tokenRefreshJob = viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(TOKEN_REFRESH_INTERVAL_MS)
                verifyActiveStaffToken()
            }
        }
    }

    fun onAppForegrounded() {
        if (_staffSession.value !is StaffSessionState.Authenticated) return
        viewModelScope.launch {
            verifyActiveStaffToken()
        }
    }

    internal suspend fun verifyActiveStaffToken() {
        val session = _staffSession.value as? StaffSessionState.Authenticated ?: return
        if (session.staff.disabled) return

        val localPrefs = runCatching { prefsRepo.preferences.first() }.getOrNull()
        val lastActive = localPrefs?.staffLastActiveMillis ?: 0L
        if (lastActive > 0L &&
            System.currentTimeMillis() - lastActive > UserPreferencesRepository.INACTIVITY_TIMEOUT_MS
        ) {
            staffObserveJob?.cancel()
            adminStreamsJob?.cancel()
            tokenRefreshJob?.cancel()
            prefsRepo.clearStaffSession()
            _staffSession.value = StaffSessionState.Denied("Staff session expired after 12 hours of inactivity.")
            StaffAuthHelper.signOut()
            return
        }

        val refreshRes = runCatching { tokenRefresher() }.getOrElse { err ->
            if (err is CancellationException) throw err
            Result.failure(err)
        }
        val err = refreshRes.exceptionOrNull()
        if (err is CancellationException) throw err
        if (err != null && StaffAuthHelper.isTokenInvalidationError(err)) {
            if (_staffSession.value is StaffSessionState.Authenticated) {
                forceSignOutToStaffLogin(
                    message = TOKEN_REVOKED_RELOGIN_MSG,
                    isError = true,
                    prefillUserId = null
                )
            }
        }
    }

    private suspend fun forceSignOutToStaffLogin(
        message: String,
        isError: Boolean,
        prefillUserId: String?
    ) {
        staffObserveJob?.cancel()
        adminStreamsJob?.cancel()
        tokenRefreshJob?.cancel()
        recordedLoginForUid = null
        _staffList.value = emptyList()
        _auditLogs.value = emptyList()
        _participantsList.value = emptyList()
        _importBatches.value = emptyList()
        prefsRepo.clearStaffSession()
        _prefilledStaffUserId.value = prefillUserId
        _staffLoginBanner.value = StaffLoginBanner(message = message, isError = isError)
        _staffSession.value = StaffSessionState.PublicVisitor
        StaffAuthHelper.signOut()
        _navigateToStaffLogin.tryEmit(Unit)
    }

    private fun startPrivilegedStreams(role: StaffRole) {
        adminStreamsJob?.cancel()
        adminStreamsJob = viewModelScope.launch {
            if (role == StaffRole.ORGANISER || role.isSuperAdmin()) {
                launch {
                    importRepository.observeParticipants()
                        .catch { err -> Log.w(TAG, "Participants stream error: ${err.javaClass.simpleName}") }
                        .collect { _participantsList.value = it }
                }
                launch {
                    importRepository.observeImportBatches()
                        .catch { err -> Log.w(TAG, "Imports stream error: ${err.javaClass.simpleName}") }
                        .collect { _importBatches.value = it }
                }
            }
            if (role.isSuperAdmin()) {
                launch {
                    repository.observeAllStaff()
                        .catch { err -> Log.w(TAG, "Staff list error: ${err.javaClass.simpleName}") }
                        .collect { _staffList.value = it }
                }
                launch {
                    repository.observeAuditLogs()
                        .catch { err -> Log.w(TAG, "Audit log error: ${err.javaClass.simpleName}") }
                        .collect { _auditLogs.value = it }
                }
            }
        }
    }

    suspend fun signInWithUserId(userId: String, password: String): Result<String> {
        _staffLoginBanner.value = null
        val currentPrefs = prefsRepo.preferences.first()
        if (currentPrefs.lockoutUntilMillis > System.currentTimeMillis()) {
            return Result.failure(IllegalStateException("Too many failed attempts. Please wait until lockout expires."))
        }
        val result = StaffAuthHelper.signInWithUserId(userId, password)
        if (result.isFailure) {
            prefsRepo.recordFailedStaffAttempt()
        } else {
            prefsRepo.resetFailedAttempts()
            prefsRepo.recordStaffActivity()
        }
        return result
    }

    suspend fun completePasswordChange(newPassword: String): Result<Unit> {
        val session = _staffSession.value as? StaffSessionState.Authenticated
            ?: return Result.failure(IllegalStateException("No active staff session."))
        val userIdToPrefill = session.staff.userId
        val authRes = StaffAuthHelper.updateCurrentUserPassword(newPassword)
        if (authRes.isFailure) return authRes
        val dbRes = repository.completeInitialPasswordChange(session.uid)
        if (dbRes.isSuccess) {
            forceSignOutToStaffLogin(
                message = PASSWORD_UPDATED_RELOGIN_MSG,
                isError = false,
                prefillUserId = userIdToPrefill
            )
        }
        return dbRes
    }

    fun onStaffSignedOut() {
        viewModelScope.launch {
            staffObserveJob?.cancel()
            adminStreamsJob?.cancel()
            tokenRefreshJob?.cancel()
            recordedLoginForUid = null
            _staffList.value = emptyList()
            _auditLogs.value = emptyList()
            _participantsList.value = emptyList()
            _importBatches.value = emptyList()
            _staffLoginBanner.value = null
            _prefilledStaffUserId.value = null
            StaffAuthHelper.signOut()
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

    fun clearStaffLoginBanner() {
        _staffLoginBanner.value = null
    }

    fun clearPrefilledStaffUserId() {
        _prefilledStaffUserId.value = null
    }

    // --- Admin Actions (Guarded by RoleGuard + Firestore Security Rules) ---

    private inline fun requireNoticePostAction(crossinline block: suspend () -> Unit) {
        val session = _staffSession.value as? StaffSessionState.Authenticated
        if (session == null || !RoleGuard.canPostNotices(session.role, session.staff.disabled)) {
            _snackbarMessages.tryEmit("Staff privileges required.")
            return
        }
        viewModelScope.launch {
            prefsRepo.recordStaffActivity()
            block()
        }
    }

    private inline fun requireOrganiserAction(crossinline block: suspend () -> Unit) {
        val session = _staffSession.value as? StaffSessionState.Authenticated
        if (session == null || !RoleGuard.canManageFestivalContent(session.role, session.staff.disabled)) {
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

    fun postNotice(notice: Notice) = requireNoticePostAction {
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

    fun createStaffAccount(
        userId: String,
        displayName: String,
        password: String,
        role: String
    ) = requireDeveloperAction {
        repository.createStaffAccount(userId, displayName, password, role).onSuccess {
            _snackbarMessages.tryEmit("Staff account created: $userId")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to create staff account")
        }
    }

    fun saveStaffMember(member: StaffMember) = requireDeveloperAction {
        repository.upsertStaffMember(member).onSuccess {
            _snackbarMessages.tryEmit("Staff record updated: ${member.userId}")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to update staff")
        }
    }

    fun resetStaffPassword(staffId: String, newPassword: String) = requireDeveloperAction {
        repository.resetStaffPassword(staffId, newPassword).onSuccess {
            _snackbarMessages.tryEmit("Staff password reset successfully")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to reset password")
        }
    }

    fun deleteStaffMember(staffId: String) = requireDeveloperAction {
        repository.deleteStaffMember(staffId).onSuccess {
            _snackbarMessages.tryEmit("Staff account removed")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Cannot delete staff account")
        }
    }

    fun updateAppConfig(maintenanceMode: Boolean, bannerMessage: String, minSupportedVersionCode: Int) =
        requireDeveloperAction {
            repository.updateAppConfig(maintenanceMode, bannerMessage, minSupportedVersionCode).onSuccess {
                _snackbarMessages.tryEmit("App configuration updated")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to update config")
            }
        }

    fun seedSampleDataToCloud() = requireDeveloperAction {
        repository.seedSampleDataToFirestore().onSuccess {
            _snackbarMessages.tryEmit("Kashi Yuva Mahotsav 2027 dataset synced to Firestore")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Seed sync failed")
        }
    }

    fun saveDriveGalleryUrl(url: String) = requireOrganiserAction {
        repository.saveDriveGalleryUrl(url).onSuccess {
            _snackbarMessages.tryEmit("Google Drive URL saved")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to save Drive URL")
        }
    }

    fun uploadGalleryImageToDrive(
        context: Context,
        uri: Uri,
        day: Int,
        caption: String,
        featured: Boolean
    ) = requireOrganiserAction {
        val driveUrl = driveGalleryUrl.value.trim()
        if (driveUrl.isBlank()) {
            _snackbarMessages.tryEmit("Google Drive Web App URL is not set. Configure it in Admin -> Gallery.")
            return@requireOrganiserAction
        }
        val fileName = resolveFileName(context, uri)
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
        if (bytes == null || bytes.isEmpty()) {
            _snackbarMessages.tryEmit("Could not read selected image")
            return@requireOrganiserAction
        }
        repository.uploadGalleryImageToDrive(
            webAppUrl = driveUrl,
            bytes = bytes,
            fileName = fileName,
            mimeType = mimeType,
            day = day,
            caption = caption,
            featured = featured
        ).onSuccess {
            _snackbarMessages.tryEmit("Uploaded to Google Drive & added to Gallery")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Google Drive upload failed")
        }
    }

    fun syncGalleryFromDrive() = requireOrganiserAction {
        val driveUrl = driveGalleryUrl.value.trim()
        if (driveUrl.isBlank()) {
            _snackbarMessages.tryEmit("Google Drive Web App URL is not set. Configure it in Admin -> Gallery.")
            return@requireOrganiserAction
        }
        repository.syncDriveGalleryImages(driveUrl).onSuccess { added ->
            _snackbarMessages.tryEmit(
                if (added > 0) "Synced $added new images from Google Drive"
                else "Gallery is already up to date with Google Drive"
            )
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Google Drive sync failed")
        }
    }

    fun deleteGalleryImage(id: String) = requireOrganiserAction {
        repository.deleteGalleryImage(id).onSuccess {
            _snackbarMessages.tryEmit("Gallery image deleted")
        }.onFailure { err ->
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to delete gallery image")
        }
    }

    suspend fun fetchDriveGalleryImages(): List<GalleryItem> {
        val driveUrl = driveGalleryUrl.value.trim()
        if (driveUrl.isBlank()) return emptyList()
        return runCatching { repository.fetchDriveGalleryImages(driveUrl) }.getOrDefault(emptyList())
    }

    fun getCachedLostAndFoundItems(): List<LostAndFoundItem> =
        repository.getCachedLostAndFoundItems()

    suspend fun fetchLostAndFoundItems(): List<LostAndFoundItem> {
        val driveUrl = driveGalleryUrl.value.trim()
        if (driveUrl.isBlank()) return emptyList()
        return repository.fetchLostAndFoundItems(driveUrl)
    }

    fun uploadLostAndFoundToDrive(
        context: Context,
        uri: Uri,
        status: String,
        description: String,
        contactName: String,
        contactPhone: String,
        onUploaded: (LostAndFoundItem) -> Unit
    ) {
        viewModelScope.launch {
            val driveUrl = driveGalleryUrl.value.trim()
            if (driveUrl.isBlank()) {
                _snackbarMessages.tryEmit("Google Drive Web App URL is not configured.")
                return@launch
            }
            val fileName = resolveFileName(context, uri)
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null || bytes.isEmpty()) {
                _snackbarMessages.tryEmit("Could not read selected image")
                return@launch
            }
            repository.uploadLostAndFoundToDrive(
                webAppUrl = driveUrl,
                bytes = bytes,
                fileName = fileName,
                mimeType = mimeType,
                status = status,
                description = description,
                contactName = contactName,
                contactPhone = contactPhone
            ).onSuccess { item ->
                _snackbarMessages.tryEmit("Uploaded to Lost & Found")
                onUploaded(item)
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Upload failed")
            }
        }
    }

    // --- Data Import (Organiser & Developer only) ---

    fun setImportMode(mode: ImportMode) {
        _importUiState.value = ImportUiState(mode = mode)
    }

    fun loadImportFile(context: Context, uri: Uri) = requireOrganiserAction {
        _importUiState.value = _importUiState.value.copy(isBusy = true, statusMessage = null)
        val fileName = resolveFileName(context, uri)
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    TabularFileParser.parse(fileName, stream)
                } ?: throw IllegalStateException("Could not open selected file.")
            }
        }
        parsed.onSuccess { sheet ->
            if (sheet.headers.isEmpty()) {
                _importUiState.value = _importUiState.value.copy(
                    isBusy = false,
                    statusMessage = "Selected file appears empty."
                )
                return@onSuccess
            }
            val mode = _importUiState.value.mode
            val regMap = ImportValidator.detectRegistrationColumns(sheet.headers)
            val schedMap = ImportValidator.detectScheduleColumns(sheet.headers)
            _importUiState.value = _importUiState.value.copy(
                fileName = fileName,
                sheet = sheet,
                registrationMapping = regMap,
                scheduleMapping = schedMap,
                isBusy = false
            )
            recomputeImportPreview()
        }.onFailure { err ->
            _importUiState.value = _importUiState.value.copy(
                isBusy = false,
                statusMessage = err.localizedMessage ?: "Failed to parse file"
            )
        }
    }

    fun updateRegistrationColumn(field: RegistrationField, colIndex: Int?) {
        val updated = _importUiState.value.registrationMapping.toMutableMap()
        updated[field] = colIndex
        _importUiState.value = _importUiState.value.copy(registrationMapping = updated)
        recomputeImportPreview()
    }

    fun updateScheduleColumn(field: ScheduleField, colIndex: Int?) {
        val updated = _importUiState.value.scheduleMapping.toMutableMap()
        updated[field] = colIndex
        _importUiState.value = _importUiState.value.copy(scheduleMapping = updated)
        recomputeImportPreview()
    }

    private fun recomputeImportPreview() {
        val state = _importUiState.value
        val sheet = state.sheet ?: return
        viewModelScope.launch {
            val events = (eventsState.value as? UiState.Success)?.data.orEmpty()
            val venues = (venuesState.value as? UiState.Success)?.data.orEmpty()
            val existingParticipants = _participantsList.value
            when (state.mode) {
                ImportMode.REGISTRATIONS -> {
                    val preview = withContext(Dispatchers.Default) {
                        ImportValidator.validateRegistrations(
                            sheet = sheet,
                            mapping = state.registrationMapping,
                            existingParticipants = existingParticipants,
                            existingEvents = events
                        ).copy(fileName = state.fileName)
                    }
                    _importUiState.value = _importUiState.value.copy(
                        registrationPreview = preview,
                        schedulePreview = null
                    )
                }
                ImportMode.SCHEDULE -> {
                    val preview = withContext(Dispatchers.Default) {
                        ImportValidator.validateSchedule(
                            sheet = sheet,
                            mapping = state.scheduleMapping,
                            existingVenues = venues
                        ).copy(fileName = state.fileName)
                    }
                    _importUiState.value = _importUiState.value.copy(
                        schedulePreview = preview,
                        registrationPreview = null
                    )
                }
            }
        }
    }

    fun commitCurrentImport() = requireOrganiserAction {
        val state = _importUiState.value
        _importUiState.value = state.copy(isBusy = true, statusMessage = null)
        val events = (eventsState.value as? UiState.Success)?.data.orEmpty()
        val venues = (venuesState.value as? UiState.Success)?.data.orEmpty()
        val contingents = (contingentsState.value as? UiState.Success)?.data.orEmpty()

        val result: Result<ImportBatchRecord> = withContext(Dispatchers.IO) {
            when (state.mode) {
                ImportMode.REGISTRATIONS -> {
                    val preview = state.registrationPreview
                        ?: return@withContext Result.failure(IllegalStateException("Select a file first."))
                    importRepository.commitRegistrationImport(preview, contingents)
                }
                ImportMode.SCHEDULE -> {
                    val preview = state.schedulePreview
                        ?: return@withContext Result.failure(IllegalStateException("Select a file first."))
                    importRepository.commitScheduleImport(preview, events, venues)
                }
            }
        }
        result.onSuccess { batch ->
            val msg = "Imported ${batch.createdCount} ${batch.importType} records (batch ${batch.id})"
            _importUiState.value = ImportUiState(mode = state.mode, statusMessage = msg)
            _snackbarMessages.tryEmit(msg)
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Import failed"
            _importUiState.value = state.copy(isBusy = false, statusMessage = msg)
            _snackbarMessages.tryEmit(msg)
        }
    }

    fun undoLastImport() = requireOrganiserAction {
        val latest = _importBatches.value.firstOrNull()
        if (latest == null) {
            _snackbarMessages.tryEmit("No recent import batch to undo.")
            return@requireOrganiserAction
        }
        _importUiState.value = _importUiState.value.copy(isBusy = true)
        val res = withContext(Dispatchers.IO) { importRepository.undoImportBatch(latest) }
        res.onSuccess { count ->
            val msg = "Undid last import (${latest.fileName}): removed $count records"
            _importUiState.value = _importUiState.value.copy(isBusy = false, statusMessage = msg)
            _snackbarMessages.tryEmit(msg)
        }.onFailure { err ->
            _importUiState.value = _importUiState.value.copy(isBusy = false, statusMessage = err.localizedMessage)
            _snackbarMessages.tryEmit(err.localizedMessage ?: "Failed to undo import")
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "import.csv"
            }
        }
        return uri.lastPathSegment ?: "import.csv"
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
        tokenRefreshJob?.cancel()
        runCatching { authOrNull?.removeAuthStateListener(authStateListener) }
    }

    private companion object {
        const val TAG = "FestVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val TOKEN_REFRESH_INTERVAL_MS = 15L * 60L * 1000L
        const val PASSWORD_UPDATED_RELOGIN_MSG =
            "Password updated. Please sign in again with your new password."
        const val TOKEN_REVOKED_RELOGIN_MSG =
            "Your password was changed or your account was updated. Please sign in again."
    }
}
