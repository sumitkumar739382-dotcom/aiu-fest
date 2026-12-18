package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.AppConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.FestEvent
import com.example.data.model.GalleryItem
import com.example.data.model.Highlight
import com.example.data.model.Notice
import com.example.data.model.Performer
import com.example.data.model.StaffMember
import com.example.data.model.Venue
import com.example.data.model.VenueDirection
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.Date

data class SampleFestBundle(
    val events: List<FestEvent>,
    val venues: List<Venue>,
    val notices: List<Notice>,
    val contingents: List<Contingent>,
    val emergencyContacts: List<EmergencyContact>,
    val highlights: List<Highlight>,
    val gallery: List<GalleryItem> = emptyList(),
    val performersByEvent: Map<String, List<Performer>> = emptyMap()
)

class FestRepository(
    internal val db: FirebaseFirestore?,
    private val context: Context? = null,
    private val enableDebugFallback: Boolean = BuildConfig.DEBUG
) {
    init {
        if (db != null) {
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                db.firestoreSettings = settings
            } catch (_: Exception) {
                // Settings already locked by Firestore instance (e.g., in tests)
            }
        }
    }

    private val authOrNull get() = runCatching { Firebase.auth }.getOrNull()

    val bundledSample: SampleFestBundle by lazy {
        if (enableDebugFallback) loadSampleBundle() else emptySampleBundle()
    }

    private fun emptySampleBundle() = SampleFestBundle(
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
    )

    private fun loadSampleBundle(): SampleFestBundle {
        val ctx = context ?: return emptySampleBundle()
        return try {
            val raw = ctx.assets.open("official_fest_data.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)

            val venuesJson = root.optJSONArray("venues")
            val venues = buildList {
                if (venuesJson != null) {
                    for (i in 0 until venuesJson.length()) {
                        val obj = venuesJson.getJSONObject(i)
                        val facArr = obj.optJSONArray("facilities")
                        val facilities = buildList {
                            if (facArr != null) {
                                for (j in 0 until facArr.length()) add(facArr.getString(j))
                            }
                        }
                        val dirArr = obj.optJSONArray("directions")
                        val directions = buildList {
                            if (dirArr != null) {
                                for (j in 0 until dirArr.length()) {
                                    val dObj = dirArr.getJSONObject(j)
                                    val stepsArr = dObj.optJSONArray("steps")
                                    val steps = buildList {
                                        if (stepsArr != null) {
                                            for (k in 0 until stepsArr.length()) add(stepsArr.getString(k))
                                        }
                                    }
                                    add(VenueDirection(from = dObj.getString("from"), steps = steps))
                                }
                            }
                        }
                        val hasCoords = obj.optBoolean("hasCoordinates", obj.has("lat") && obj.has("lng"))
                        add(
                            Venue(
                                id = obj.getString("id"),
                                name = obj.getString("name"),
                                description = obj.optString("description", ""),
                                capacity = obj.optInt("capacity", 0),
                                facilities = facilities,
                                liveStatus = obj.optString("liveStatus", ""),
                                lat = obj.optDouble("lat", 25.2677),
                                lng = obj.optDouble("lng", 82.9913),
                                mapX = obj.optDouble("mapX", 0.5).coerceIn(0.0, 1.0),
                                mapY = obj.optDouble("mapY", 0.5).coerceIn(0.0, 1.0),
                                howToReach = obj.optString("howToReach", ""),
                                directions = directions,
                                qrOnBrochure = obj.optBoolean("qrOnBrochure", false),
                                hasCoordinates = hasCoords
                            )
                        )
                    }
                }
            }

            val eventsJson = root.optJSONArray("events")
            val events = buildList {
                if (eventsJson != null) {
                    for (i in 0 until eventsJson.length()) {
                        val obj = eventsJson.getJSONObject(i)
                        add(
                            FestEvent(
                                id = obj.getString("id"),
                                title = obj.getString("title"),
                                description = obj.optString("description", ""),
                                category = obj.optString("category", "Music"),
                                day = obj.optInt("day", 0),
                                startTime = obj.optString("startTime", ""),
                                durationMin = obj.optInt("durationMin", 0),
                                venueId = obj.optString("venueId", ""),
                                rules = obj.optString("rules", ""),
                                judgingCriteria = obj.optString("judgingCriteria", ""),
                                coordinatorName = obj.optString("coordinatorName", ""),
                                coordinatorPhone = obj.optString("coordinatorPhone", ""),
                                hindiName = if (obj.isNull("hindiName")) null else obj.optString("hindiName").takeIf { it.isNotBlank() },
                                maxParticipants = obj.optInt("maxParticipants", 0),
                                maxAccompanists = obj.optInt("maxAccompanists", 0),
                                maxTotal = obj.optInt("maxTotal", 0),
                                minMinutes = if (obj.has("minMinutes") && !obj.isNull("minMinutes")) obj.optInt("minMinutes") else null,
                                maxMinutes = if (obj.has("maxMinutes") && !obj.isNull("maxMinutes")) obj.optInt("maxMinutes") else null,
                                setupMinutes = if (obj.has("setupMinutes") && !obj.isNull("setupMinutes")) obj.optInt("setupMinutes") else null,
                                entriesPerUniversity = obj.optInt("entriesPerUniversity", 0)
                            )
                        )
                    }
                }
            }

            val noticesJson = root.optJSONArray("notices")
            val notices = buildList {
                if (noticesJson != null) {
                    for (i in 0 until noticesJson.length()) {
                        val obj = noticesJson.getJSONObject(i)
                        val millis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        add(
                            Notice(
                                id = obj.getString("id"),
                                title = obj.getString("title"),
                                body = obj.getString("body"),
                                type = obj.getString("type"),
                                eventId = if (obj.isNull("eventId")) null else obj.optString("eventId"),
                                createdBy = obj.optString("createdBy", "organiser_bhu"),
                                createdAt = Timestamp(Date(millis)),
                                pinned = obj.optBoolean("pinned", false)
                            )
                        )
                    }
                }
            }

            val contJson = root.optJSONArray("contingents")
            val contingents = buildList {
                if (contJson != null) {
                    for (i in 0 until contJson.length()) {
                        val obj = contJson.getJSONObject(i)
                        add(
                            Contingent(
                                id = obj.getString("id"),
                                universityName = obj.getString("universityName"),
                                state = obj.getString("state"),
                                contactPerson = obj.getString("contactPerson")
                            )
                        )
                    }
                }
            }

            val ecJson = root.optJSONArray("emergencyContacts")
            val emergencyContacts = buildList {
                if (ecJson != null) {
                    for (i in 0 until ecJson.length()) {
                        val obj = ecJson.getJSONObject(i)
                        add(
                            EmergencyContact(
                                id = obj.getString("id"),
                                label = obj.getString("label"),
                                phone = obj.getString("phone"),
                                order = obj.getInt("order")
                            )
                        )
                    }
                }
            }

            val hlJson = root.optJSONArray("highlights")
            val highlights = buildList {
                if (hlJson != null) {
                    for (i in 0 until hlJson.length()) {
                        val obj = hlJson.getJSONObject(i)
                        add(
                            Highlight(
                                id = obj.getString("id"),
                                title = obj.getString("title"),
                                subtitle = obj.getString("subtitle"),
                                eventId = obj.getString("eventId"),
                                order = obj.getInt("order")
                            )
                        )
                    }
                }
            }

            val performersJson = root.optJSONObject("performers")
            val performersByEvent = buildMap<String, List<Performer>> {
                if (performersJson != null) {
                    val keys = performersJson.keys()
                    while (keys.hasNext()) {
                        val eventId = keys.next()
                        val arr = performersJson.optJSONArray(eventId) ?: continue
                        val list = buildList {
                            for (i in 0 until arr.length()) {
                                val p = arr.getJSONObject(i)
                                add(
                                    Performer(
                                        id = p.getString("id"),
                                        order = p.optInt("order", i + 1),
                                        name = p.optString("name", ""),
                                        university = p.optString("university", ""),
                                        startTime = p.optString("startTime", ""),
                                        endTime = p.optString("endTime", ""),
                                        status = p.optString("status", "upcoming")
                                    )
                                )
                            }
                        }.sortedBy { it.order }
                        put(eventId, list)
                    }
                }
            }

            val galJson = root.optJSONArray("gallery")
            val gallery = buildList {
                if (galJson != null) {
                    for (i in 0 until galJson.length()) {
                        val obj = galJson.getJSONObject(i)
                        add(
                            GalleryItem(
                                id = obj.optString("id", "gal_${i + 1}"),
                                title = obj.optString("title"),
                                caption = obj.optString("caption"),
                                day = obj.optInt("day", 1),
                                imageKey = obj.optString("imageKey", "bhu_hero"),
                                featured = obj.optBoolean("featured", false),
                                order = obj.optInt("order", i + 1)
                            )
                        )
                    }
                }
            }

            SampleFestBundle(events, venues, notices, contingents, emergencyContacts, highlights, gallery, performersByEvent)
        } catch (_: Exception) {
            emptySampleBundle()
        }
    }

    internal fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Cloud database unavailable.")

    internal fun requireUserId(): String =
        authOrNull?.currentUser?.uid ?: throw IllegalStateException("Staff sign-in required for write operations.")

    private fun <T> observePublicCollection(
        collectionPath: String,
        fallback: List<T>,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> List<T>
    ): Flow<List<T>> {
        val activeDb = db ?: return flow {
            emit(if (enableDebugFallback) fallback else emptyList())
        }
        return activeDb.collection(collectionPath)
            .snapshots()
            .map { snapshot ->
                val remote = mapper(snapshot)
                remote.ifEmpty { if (enableDebugFallback) fallback else emptyList() }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, collectionPath)
                emit(if (enableDebugFallback) fallback else emptyList())
            }
    }

    private fun isLegacySpandanText(vararg values: String?): Boolean {
        return values.any { raw ->
            val v = raw?.lowercase().orEmpty()
            v.contains("spandan") ||
                v.contains("9415200108") ||
                v.contains("94152 00108") ||
                v.contains("support@aiubhu-fest.org") ||
                v.contains("singh dwar")
        }
    }

    private fun isLegacySpandanEvent(event: FestEvent): Boolean {
        if (isLegacySpandanText(
                event.title,
                event.description,
                event.rules,
                event.judgingCriteria,
                event.coordinatorName,
                event.coordinatorPhone
            )
        ) {
            return true
        }
        if (event.coordinatorName.contains("rajeshwar mishra", ignoreCase = true)) {
            return true
        }
        return false
    }

    private fun reconcileEvents(remote: List<FestEvent>): List<FestEvent> {
        val nonSpandanRemote = remote.filterNot(::isLegacySpandanEvent)
        if (!enableDebugFallback || bundledSample.events.isEmpty()) {
            return nonSpandanRemote
        }

        val officialById = bundledSample.events.associateBy { it.id }
        val officialByTitle = bundledSample.events.associateBy { it.title.trim().lowercase() }

        val hasModernDatasetSignal = nonSpandanRemote.any { ev ->
            officialById.containsKey(ev.id) ||
                officialByTitle.containsKey(ev.title.trim().lowercase()) ||
                ev.description.contains("Kashi Yuva Mahotsav", ignoreCase = true) ||
                ev.description.contains("UNIFEST", ignoreCase = true) ||
                ev.coordinatorPhone.contains("")
        }

        if (!hasModernDatasetSignal) {
            return bundledSample.events
        }

        val remoteById = nonSpandanRemote.associateBy { it.id }
        val remoteByTitle = nonSpandanRemote.associateBy { it.title.trim().lowercase() }
        val matchedRemoteIds = mutableSetOf<String>()

        val mergedOfficial = bundledSample.events.map { base ->
            val match = remoteById[base.id] ?: remoteByTitle[base.title.trim().lowercase()]
            if (match != null) {
                matchedRemoteIds.add(match.id)
                base.copy(
                    day = if (match.day > 0) match.day else base.day,
                    startTime = match.startTime.ifBlank { base.startTime },
                    durationMin = if (match.durationMin > 0) match.durationMin else base.durationMin,
                    venueId = match.venueId.ifBlank { base.venueId },
                    description = match.description.ifBlank { base.description },
                    rules = match.rules.ifBlank { base.rules },
                    judgingCriteria = match.judgingCriteria.ifBlank { base.judgingCriteria },
                    coordinatorName = match.coordinatorName.ifBlank { base.coordinatorName },
                    coordinatorPhone = match.coordinatorPhone.ifBlank { base.coordinatorPhone },
                    createdAt = match.createdAt ?: base.createdAt,
                    updatedAt = match.updatedAt ?: base.updatedAt
                )
            } else {
                base
            }
        }

        val extraModernEvents = nonSpandanRemote.filter { ev ->
            !matchedRemoteIds.contains(ev.id) &&
                !LEGACY_SPANDAN_EVENT_ID_REGEX.matches(ev.id)
        }

        return (mergedOfficial + extraModernEvents)
            .sortedWith(compareBy<FestEvent> { it.day }.thenBy { startTimeToMinutes(it.startTime) })
    }

    private fun reconcileVenues(remote: List<Venue>): List<Venue> {
        val nonSpandanRemote = remote.filterNot { v ->
            val directionsText = v.directions.joinToString(" ") { dir ->
                "${dir.from} ${dir.steps.joinToString(" ")}"
            }
            isLegacySpandanText(v.name, v.description, v.howToReach, directionsText)
        }
        if (!enableDebugFallback || bundledSample.venues.isEmpty()) {
            return nonSpandanRemote
        }

        val officialIds = bundledSample.venues.map { it.id }.toSet()
        val hasModernVenuesSignal = nonSpandanRemote.any { v ->
            v.id == "pt_onkar_nath_thakur_prekshagrih" ||
                v.id == "faculty_lounge_faculty_of_law" ||
                v.description.contains("Kashi Yuva Mahotsav", ignoreCase = true)
        }

        if (!hasModernVenuesSignal) {
            return bundledSample.venues
        }

        val remoteById = nonSpandanRemote.associateBy { it.id }
        val mergedOfficial = bundledSample.venues.map { base ->
            val match = remoteById[base.id]
            if (match != null) {
                val hasCustomCoords = match.lat != 25.2677 || match.lng != 82.9913
                base.copy(
                    description = match.description.ifBlank { base.description },
                    capacity = if (match.capacity > 0) match.capacity else base.capacity,
                    facilities = match.facilities.ifEmpty { base.facilities },
                    liveStatus = match.liveStatus.ifBlank { base.liveStatus },
                    lat = match.lat,
                    lng = match.lng,
                    mapX = match.mapX,
                    mapY = match.mapY,
                    howToReach = match.howToReach.ifBlank { base.howToReach },
                    directions = match.directions.ifEmpty { base.directions },
                    hasCoordinates = base.hasCoordinates || hasCustomCoords,
                    createdAt = match.createdAt ?: base.createdAt,
                    updatedAt = match.updatedAt ?: base.updatedAt
                )
            } else {
                base
            }
        }

        val extraModernVenues = nonSpandanRemote.filter { v ->
            !officialIds.contains(v.id) &&
                !LEGACY_SPANDAN_VENUE_IDS.contains(v.id)
        }

        return mergedOfficial + extraModernVenues
    }

    fun observeEvents(): Flow<List<FestEvent>> =
        observePublicCollection("events", bundledSample.events) { snap ->
            val remote = snap.toObjects(FestEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            reconcileEvents(remote)
                .sortedWith(compareBy<FestEvent> { it.day }.thenBy { startTimeToMinutes(it.startTime) })
        }

    fun observeEventPerformers(eventId: String): Flow<List<Performer>> {
        if (eventId.isBlank()) return flow { emit(emptyList()) }
        val fallback = if (enableDebugFallback) bundledSample.performersByEvent[eventId].orEmpty() else emptyList()
        val activeDb = db ?: return flow { emit(fallback) }
        val path = "events/$eventId/performers"
        return activeDb.collection("events").document(eventId).collection("performers")
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(Performer::class.java).sortedBy { it.order }
                remote.ifEmpty { fallback }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                emit(fallback)
            }
    }

    fun observeVenues(): Flow<List<Venue>> =
        observePublicCollection("venues", bundledSample.venues) { snap ->
            val remote = snap.toObjects(Venue::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            reconcileVenues(remote).sortedBy { it.name }
        }

    fun observeNotices(): Flow<List<Notice>> =
        observePublicCollection("notices", bundledSample.notices) { snap ->
            snap.toObjects(Notice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot { isLegacySpandanText(it.title, it.body) }
                .sortedWith(
                    compareByDescending<Notice> { it.pinned }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
        }

    fun observeContingents(): Flow<List<Contingent>> =
        observePublicCollection("contingents", bundledSample.contingents) { snap ->
            snap.toObjects(Contingent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot { isLegacySpandanText(it.universityName, it.state, it.contactPerson) }
                .sortedBy { it.universityName }
        }

    fun observeEmergencyContacts(): Flow<List<EmergencyContact>> =
        observePublicCollection("emergencyContacts", bundledSample.emergencyContacts) { snap ->
            snap.toObjects(EmergencyContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot { isLegacySpandanText(it.label, it.phone) }
                .sortedBy { it.order }
        }

    fun observeHighlights(): Flow<List<Highlight>> =
        observePublicCollection("highlights", bundledSample.highlights) { snap ->
            snap.toObjects(Highlight::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot {
                    isLegacySpandanText(it.title, it.subtitle) ||
                        LEGACY_SPANDAN_EVENT_ID_REGEX.matches(it.eventId)
                }
                .sortedBy { it.order }
        }

    fun observeGallery(): Flow<List<GalleryItem>> =
        observePublicCollection("gallery", bundledSample.gallery) { snap ->
            snap.toObjects(GalleryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<GalleryItem> { it.day }.thenBy { it.order })
        }

    private companion object {
        val LEGACY_SPANDAN_EVENT_ID_REGEX = Regex("^ev_[a-z_]+$")
        val LEGACY_SPANDAN_VENUE_IDS = setOf(
            "amphitheatre",
            "amphitheatre_ground",
            "malaviya_bhawan",
            "holkar_bhawan",
            "faculty_of_arts",
            "sanskrit_vidya"
        )
    }

    fun observeAppConfig(): Flow<AppConfig> {
        val defaultConfig = AppConfig(id = "maintenance", maintenanceMode = false, bannerMessage = "", minSupportedVersionCode = 1)
        val activeDb = db ?: return flow { emit(defaultConfig) }
        return activeDb.collection("appConfig").document("maintenance")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: defaultConfig
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.GET, "appConfig/maintenance")
                emit(defaultConfig)
            }
    }

    fun observeCurrentStaffMember(uid: String): Flow<StaffMember?> {
        val activeDb = db ?: return flow { emit(null) }
        return activeDb.collection("staff").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.GET, "staff/$uid")
                emit(null)
            }
    }

    fun observeAllStaff(): Flow<List<StaffMember>> = flow {
        requireUserId()
        emitAll(
            requireDb().collection("staff")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.userId }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "staff")
                    throw error
                }
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        requireUserId()
        emitAll(
            requireDb().collection("auditLog")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.timestamp ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "auditLog")
                    throw error
                }
        )
    }

    suspend fun recordStaffLoginTimestamp(uid: String) {
        try {
            val now = FieldValue.serverTimestamp()
            requireDb().collection("staff").document(uid)
                .update(mapOf("lastLoginAt" to now, "updatedAt" to now))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "staff/$uid")
        }
    }

    suspend fun completeInitialPasswordChange(uid: String): Result<Unit> {
        val docRef = db?.collection("staff")?.document(uid)
            ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
        return try {
            docRef.update(
                mapOf(
                    "mustChangePassword" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("CHANGE_INITIAL_PASSWORD", docRef.path, "Staff completed first-login password change")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    internal suspend fun writeAuditLog(action: String, targetPath: String, details: String? = null) {
        val activeDb = db ?: return
        val actorUid = requireUserId()
        val logRef = activeDb.collection("auditLog").document()
        val payload = buildMap<String, Any> {
            put("actorUid", actorUid)
            put("action", action)
            put("targetPath", targetPath)
            if (!details.isNullOrBlank()) put("details", details.take(1000))
            put("timestamp", FieldValue.serverTimestamp())
        }
        try {
            logRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logRef.path)
        }
    }

    suspend fun upsertEvent(event: FestEvent): Result<String> {
        requireUserId()
        val activeDb = db ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
        val isCreate = event.id.isBlank()
        val docRef = if (isCreate) activeDb.collection("events").document() else activeDb.collection("events").document(event.id)
        val payload = buildMap<String, Any> {
            put("title", event.title.trim())
            put("description", event.description.trim())
            put("category", event.category)
            put("day", event.day)
            put("startTime", event.startTime.trim())
            put("durationMin", event.durationMin)
            put("venueId", event.venueId)
            put("rules", event.rules.trim())
            put("judgingCriteria", event.judgingCriteria.trim())
            put("coordinatorName", event.coordinatorName.trim())
            put("coordinatorPhone", event.coordinatorPhone.trim())
            put("createdAt", event.createdAt ?: FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            docRef.set(payload).await()
            writeAuditLog(if (isCreate) "CREATE_EVENT" else "UPDATE_EVENT", docRef.path, event.title)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertPerformer(eventId: String, performer: Performer): Result<String> {
        requireUserId()
        require(eventId.isNotBlank()) { "Event ID must not be blank" }
        val isCreate = performer.id.isBlank()
        val colRef = requireDb().collection("events").document(eventId).collection("performers")
        val docRef = if (isCreate) colRef.document() else colRef.document(performer.id)
        val safeStatus = when (performer.status.lowercase()) {
            "live", "done", "upcoming" -> performer.status.lowercase()
            else -> "upcoming"
        }
        val payload = buildMap<String, Any> {
            put("order", performer.order.coerceIn(1, 500))
            put("name", performer.name.trim())
            put("university", performer.university.trim())
            put("startTime", performer.startTime.trim())
            put("endTime", performer.endTime.trim())
            put("status", safeStatus)
        }
        return try {
            docRef.set(payload).await()
            writeAuditLog(
                if (isCreate) "CREATE_PERFORMER" else "UPDATE_PERFORMER",
                docRef.path,
                "#${performer.order} ${performer.name} ($safeStatus)"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePerformer(eventId: String, performerId: String): Result<Unit> {
        requireUserId()
        val docRef = requireDb().collection("events").document(eventId).collection("performers").document(performerId)
        return try {
            docRef.delete().await()
            writeAuditLog("DELETE_PERFORMER", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reorderPerformers(eventId: String, orderedPerformers: List<Performer>): Result<Unit> {
        requireUserId()
        val colRef = requireDb().collection("events").document(eventId).collection("performers")
        return try {
            val batch = requireDb().batch()
            orderedPerformers.forEachIndexed { index, perf ->
                if (perf.id.isNotBlank()) {
                    batch.update(colRef.document(perf.id), "order", index + 1)
                }
            }
            batch.commit().await()
            writeAuditLog("REORDER_PERFORMERS", "events/$eventId/performers", "Reordered ${orderedPerformers.size} slots")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "events/$eventId/performers")
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        requireUserId()
        val docRef = requireDb().collection("events").document(eventId)
        return try {
            docRef.delete().await()
            writeAuditLog("DELETE_EVENT", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertVenue(venue: Venue): Result<String> {
        requireUserId()
        val isCreate = venue.id.isBlank()
        val docRef = if (isCreate) requireDb().collection("venues").document() else requireDb().collection("venues").document(venue.id)
        val directionsPayload = venue.directions.map { dir ->
            mapOf("from" to dir.from, "steps" to dir.steps)
        }
        val payload = mapOf(
            "name" to venue.name.trim(),
            "description" to venue.description.trim(),
            "capacity" to venue.capacity,
            "facilities" to venue.facilities,
            "liveStatus" to venue.liveStatus,
            "lat" to venue.lat,
            "lng" to venue.lng,
            "mapX" to venue.mapX.coerceIn(0.0, 1.0),
            "mapY" to venue.mapY.coerceIn(0.0, 1.0),
            "howToReach" to venue.howToReach.trim(),
            "directions" to directionsPayload,
            "createdAt" to (venue.createdAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            writeAuditLog(if (isCreate) "CREATE_VENUE" else "UPDATE_VENUE", docRef.path, venue.name)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateVenueLiveStatus(venue: Venue, newStatus: String): Result<Unit> =
        upsertVenue(venue.copy(liveStatus = newStatus)).map { }

    suspend fun deleteVenue(venueId: String): Result<Unit> {
        requireUserId()
        val docRef = requireDb().collection("venues").document(venueId)
        return try {
            docRef.delete().await()
            writeAuditLog("DELETE_VENUE", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun postNotice(notice: Notice): Result<String> {
        val uid = requireUserId()
        val isCreate = notice.id.isBlank()
        val docRef = if (isCreate) requireDb().collection("notices").document() else requireDb().collection("notices").document(notice.id)
        val payload = buildMap<String, Any> {
            put("title", notice.title.trim())
            put("body", notice.body.trim())
            put("type", notice.type)
            if (!notice.eventId.isNullOrBlank()) put("eventId", notice.eventId)
            put("createdBy", notice.createdBy.ifBlank { uid })
            put("createdAt", notice.createdAt ?: FieldValue.serverTimestamp())
            put("pinned", notice.pinned)
        }
        return try {
            docRef.set(payload).await()
            writeAuditLog(if (isCreate) "POST_NOTICE" else "UPDATE_NOTICE", docRef.path, "${notice.type}: ${notice.title}")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        requireUserId()
        val docRef = requireDb().collection("notices").document(noticeId)
        return try {
            docRef.delete().await()
            writeAuditLog("DELETE_NOTICE", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertContingent(contingent: Contingent): Result<String> {
        requireUserId()
        val isCreate = contingent.id.isBlank()
        val docRef = if (isCreate) requireDb().collection("contingents").document() else requireDb().collection("contingents").document(contingent.id)
        val payload = mapOf(
            "universityName" to contingent.universityName.trim(),
            "state" to contingent.state.trim(),
            "contactPerson" to contingent.contactPerson.trim(),
            "createdAt" to (contingent.createdAt ?: FieldValue.serverTimestamp())
        )
        return try {
            docRef.set(payload).await()
            writeAuditLog(if (isCreate) "CREATE_CONTINGENT" else "UPDATE_CONTINGENT", docRef.path, contingent.universityName)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteContingent(contingentId: String): Result<Unit> {
        requireUserId()
        val docRef = requireDb().collection("contingents").document(contingentId)
        return try {
            docRef.delete().await()
            writeAuditLog("DELETE_CONTINGENT", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertHighlight(highlight: Highlight): Result<String> {
        requireUserId()
        val isCreate = highlight.id.isBlank()
        val docRef = if (isCreate) requireDb().collection("highlights").document() else requireDb().collection("highlights").document(highlight.id)
        val payload = mapOf(
            "title" to highlight.title.trim(),
            "subtitle" to highlight.subtitle.trim(),
            "eventId" to highlight.eventId,
            "order" to highlight.order
        )
        return try {
            docRef.set(payload).await()
            writeAuditLog(if (isCreate) "CREATE_HIGHLIGHT" else "UPDATE_HIGHLIGHT", docRef.path, highlight.title)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteHighlight(highlightId: String): Result<Unit> {
        requireUserId()
        val docRef = requireDb().collection("highlights").document(highlightId)
        return try {
            docRef.delete().await()
            writeAuditLog("DELETE_HIGHLIGHT", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertEmergencyContact(contact: EmergencyContact): Result<String> {
        requireUserId()
        val isCreate = contact.id.isBlank()
        val docRef = if (isCreate) requireDb().collection("emergencyContacts").document() else requireDb().collection("emergencyContacts").document(contact.id)
        val payload = mapOf(
            "label" to contact.label.trim(),
            "phone" to contact.phone.trim(),
            "order" to contact.order
        )
        return try {
            docRef.set(payload).await()
            writeAuditLog(if (isCreate) "CREATE_EMERGENCY" else "UPDATE_EMERGENCY", docRef.path, contact.label)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertStaffMember(staff: StaffMember): Result<String> {
        val actorUid = requireUserId()
        val docId = staff.id.ifBlank { requireDb().collection("staff").document().id }
        val normalizedRole = staff.role.lowercase().let {
            if (it in setOf("official", "organiser", "developer")) it else "organiser"
        }
        val normalizedUserId = staff.userId.trim().lowercase()
        val docRef = requireDb().collection("staff").document(docId)
        val metaRef = requireDb().collection("staffMeta").document("developers")

        return try {
            val allStaff = requireDb().collection("staff").get().await().toObjects(StaffMember::class.java)
            val existingSelf = allStaff.find { it.id == docId }
            val wasActiveDev = existingSelf != null && existingSelf.role == "developer" && !existingSelf.disabled
            val willBeActiveDev = normalizedRole == "developer" && !staff.disabled

            if (docId == actorUid && wasActiveDev && !willBeActiveDev) {
                return Result.failure(IllegalStateException("Developers cannot demote or disable their own account."))
            }

            val updatedActiveDevs = allStaff
                .filter { it.id != docId && it.role == "developer" && !it.disabled }
                .map { it.id }
                .let { others -> if (willBeActiveDev) (others + docId).distinct() else others }

            if (wasActiveDev && !willBeActiveDev && updatedActiveDevs.isEmpty()) {
                return Result.failure(IllegalStateException("Cannot demote or disable the last active developer."))
            }

            val payload = buildMap<String, Any> {
                put("userId", normalizedUserId)
                put("displayName", staff.displayName.trim())
                if (staff.email.isNotBlank()) put("email", staff.email.trim().lowercase())
                put("role", normalizedRole)
                put("disabled", staff.disabled)
                put("mustChangePassword", staff.mustChangePassword)
                put("createdBy", staff.createdBy.ifBlank { actorUid })
                if (staff.lastLoginAt != null) put("lastLoginAt", staff.lastLoginAt)
                put("createdAt", staff.createdAt ?: FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = requireDb().batch()
            if (updatedActiveDevs.isNotEmpty()) {
                batch.set(
                    metaRef,
                    mapOf("activeUids" to updatedActiveDevs, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.set(docRef, payload)
            batch.commit().await()

            writeAuditLog("UPSERT_STAFF", docRef.path, "$normalizedUserId -> $normalizedRole (disabled=${staff.disabled})")
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffMember(staffId: String): Result<Unit> {
        val actorUid = requireUserId()
        if (staffId == actorUid) {
            return Result.failure(IllegalStateException("Cannot delete your own active developer account."))
        }
        val docRef = requireDb().collection("staff").document(staffId)
        val metaRef = requireDb().collection("staffMeta").document("developers")

        return try {
            val allStaff = requireDb().collection("staff").get().await().toObjects(StaffMember::class.java)
            val target = allStaff.find { it.id == staffId }
            val wasActiveDev = target != null && target.role == "developer" && !target.disabled
            val remainingActiveDevs = allStaff
                .filter { it.id != staffId && it.role == "developer" && !it.disabled }
                .map { it.id }

            if (wasActiveDev && remainingActiveDevs.isEmpty()) {
                return Result.failure(IllegalStateException("Cannot delete the last active developer."))
            }

            val batch = requireDb().batch()
            if (remainingActiveDevs.isNotEmpty()) {
                batch.set(
                    metaRef,
                    mapOf("activeUids" to remainingActiveDevs, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.delete(docRef)
            batch.commit().await()

            writeAuditLog("DELETE_STAFF", docRef.path)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(
        maintenanceMode: Boolean,
        bannerMessage: String,
        minSupportedVersionCode: Int
    ): Result<Unit> {
        val actorUid = requireUserId()
        val docRef = requireDb().collection("appConfig").document("maintenance")
        val payload = mapOf(
            "maintenanceMode" to maintenanceMode,
            "bannerMessage" to bannerMessage.trim(),
            "minSupportedVersionCode" to minSupportedVersionCode.coerceIn(1, 100000),
            "updatedBy" to actorUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            writeAuditLog(
                "UPDATE_APP_CONFIG",
                docRef.path,
                "maintenance=$maintenanceMode, minVer=${minSupportedVersionCode.coerceIn(1, 100000)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setMaintenanceMode(enabled: Boolean, bannerMessage: String, minVersion: Int = 1): Result<Unit> =
        updateAppConfig(enabled, bannerMessage, minVersion)

    suspend fun seedSampleDataToFirestore(): Result<Unit> {
        val actorUid = requireUserId()
        return try {
            val bundle = loadSampleBundle()
            bundle.venues.forEach { venue -> upsertVenue(venue) }
            bundle.events.forEach { event -> upsertEvent(event) }
            bundle.performersByEvent.forEach { (eventId, performers) ->
                performers.forEach { perf -> upsertPerformer(eventId, perf) }
            }
            bundle.notices.forEach { notice -> postNotice(notice.copy(createdBy = actorUid, createdAt = null)) }
            bundle.contingents.forEach { cont -> upsertContingent(cont) }
            bundle.emergencyContacts.forEach { ec -> upsertEmergencyContact(ec) }
            bundle.highlights.forEach { hl -> upsertHighlight(hl) }
            writeAuditLog("SEED_SAMPLE_DATA", "firestore/all", "Seeded Kashi Yuva Mahotsav 2027 dataset")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    private fun startTimeToMinutes(time: String): Int {
        val m = Regex("""^(\d{1,2}):(\d{2})\s*(AM|PM)$""", RegexOption.IGNORE_CASE).find(time.trim())
            ?: return Int.MAX_VALUE
        val hRaw = m.groupValues[1].toIntOrNull() ?: return Int.MAX_VALUE
        val min = m.groupValues[2].toIntOrNull() ?: return Int.MAX_VALUE
        val amPm = m.groupValues[3].uppercase()
        val h24 = when {
            amPm == "AM" && hRaw == 12 -> 0
            amPm == "PM" && hRaw != 12 -> hRaw + 12
            else -> hRaw
        }
        return h24 * 60 + min
    }
    private fun startTimeToMinutes(time: String): Int {
        val m = Regex("""^(\d{1,2}):(\d{2})\s*(AM|PM)$""", RegexOption.IGNORE_CASE).find(time.trim())
            ?: return Int.MAX_VALUE
        val hRaw = m.groupValues[1].toIntOrNull() ?: return Int.MAX_VALUE
        val min = m.groupValues[2].toIntOrNull() ?: return Int.MAX_VALUE
        val amPm = m.groupValues[3].uppercase()
        val h24 = when {
            amPm == "AM" && hRaw == 12 -> 0
            amPm == "PM" && hRaw != 12 -> hRaw + 12
            else -> hRaw
        }
        return h24 * 60 + min
    }
}
