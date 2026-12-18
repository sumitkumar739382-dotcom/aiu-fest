package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.AppConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.FestEvent
import com.example.data.model.GalleryItem
import com.example.data.model.Highlight
import com.example.data.model.LostAndFoundItem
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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
                                coordinatorName = obj.optString("coordinatorName", ""),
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
        if (SupabaseRestClient.isConfigured) {
            SupabaseRestClient.currentUserId
                ?: throw IllegalStateException("Staff sign-in required for write operations.")
        } else {
            authOrNull?.currentUser?.uid
                ?: throw IllegalStateException("Staff sign-in required for write operations.")
        }

    private fun <T> observeSupabasePolling(
        intervalMs: Long = 15_000L,
        fetcher: suspend () -> T
    ): Flow<T> {
        val ticker = flow {
            emit(Unit)
            while (currentCoroutineContext().isActive) {
                delay(intervalMs)
                emit(Unit)
            }
        }
        return merge(ticker, SupabaseRestClient.syncPulse)
            .map { fetcher() }
    }

    private fun <T> observePublicSupabaseList(
        fallback: List<T>,
        intervalMs: Long = 15_000L,
        fetchAndTransform: suspend () -> List<T>
    ): Flow<List<T>> {
        var lastKnown: List<T>? = null
        return observeSupabasePolling(intervalMs) {
            val remote = fetchAndTransform()
            val resolved = remote.ifEmpty { if (enableDebugFallback) fallback else emptyList() }
            lastKnown = resolved
            resolved
        }.catch { err ->
            if (err is CancellationException) throw err
            android.util.Log.w("FestRepository", "Supabase read failed, using fallback", err)
            emit(lastKnown ?: if (enableDebugFallback) fallback else emptyList())
        }
    }

    private fun slugifyId(raw: String, prefix: String): String {
        val clean = raw.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return clean.ifBlank { "${prefix}_${System.currentTimeMillis()}" }
    }

    private fun isoNowUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date())
    }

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
                    coordinatorName = match.coordinatorName.ifBlank { base.coordinatorName },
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

    fun observeEvents(): Flow<List<FestEvent>> {
        val indexMap = bundledSample.events.withIndex().associate { (i, e) -> e.id to i }
        val sortComparator = compareBy<FestEvent> { if (it.day > 0) it.day else 999 }
            .thenBy { startTimeToMinutes(it.startTime) }
            .thenBy { indexMap[it.id] ?: 999 }

        if (SupabaseRestClient.isConfigured) {
            val bundledById = bundledSample.events.associateBy { it.id }
            return observePublicSupabaseList(bundledSample.events) {
                val rows = SupabaseRestClient.fetchTableOrThrow("events", orderBy = "id", useAnonOnly = true)
                val remote = rows.map { row ->
                    val id = row["id"]?.toString().orEmpty()
                    SupabaseMappers.mapEvent(row, bundledById[id])
                }
                reconcileEvents(remote).sortedWith(sortComparator)
            }
        }
        return observePublicCollection("events", bundledSample.events) { snap ->
            val remote = snap.toObjects(FestEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            reconcileEvents(remote).sortedWith(sortComparator)
        }
    }

    fun observeEventPerformers(eventId: String): Flow<List<Performer>> {
        if (eventId.isBlank()) return flow { emit(emptyList()) }
        val fallback = if (enableDebugFallback) bundledSample.performersByEvent[eventId].orEmpty() else emptyList()
        if (SupabaseRestClient.isConfigured) {
            return observePublicSupabaseList(fallback) {
                val rows = SupabaseRestClient.fetchTableOrThrow(
                    table = "performances",
                    orderBy = "position",
                    ascending = true,
                    filterQuery = "event_id=eq.${SupabaseRestClient.urlEncode(eventId)}",
                    useAnonOnly = true
                )
                rows.map(SupabaseMappers::mapPerformer).sortedBy { it.order }
            }
        }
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

    fun observeVenues(): Flow<List<Venue>> {
        if (SupabaseRestClient.isConfigured) {
            val bundledById = bundledSample.venues.associateBy { it.id }
            return observePublicSupabaseList(bundledSample.venues) {
                val rows = SupabaseRestClient.fetchTableOrThrow("venues", orderBy = "name", useAnonOnly = true)
                val remote = rows.map { row ->
                    val id = row["id"]?.toString().orEmpty()
                    SupabaseMappers.mapVenue(row, bundledById[id])
                }
                reconcileVenues(remote).sortedBy { it.name }
            }
        }
        return observePublicCollection("venues", bundledSample.venues) { snap ->
            val remote = snap.toObjects(Venue::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            reconcileVenues(remote).sortedBy { it.name }
        }
    }

    fun observeNotices(): Flow<List<Notice>> {
        if (SupabaseRestClient.isConfigured) {
            return observePublicSupabaseList(bundledSample.notices) {
                val rows = SupabaseRestClient.fetchTableOrThrow(
                    table = "notices",
                    orderBy = "created_at",
                    ascending = false,
                    useAnonOnly = true
                )
                rows.map(SupabaseMappers::mapNotice)
                    .filterNot { isLegacySpandanText(it.title, it.body) }
                    .sortedWith(
                        compareByDescending<Notice> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
        }
        return observePublicCollection("notices", bundledSample.notices) { snap ->
            snap.toObjects(Notice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot { isLegacySpandanText(it.title, it.body) }
                .sortedWith(
                    compareByDescending<Notice> { it.pinned }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
        }
    }

    fun observeContingents(): Flow<List<Contingent>> {
        if (SupabaseRestClient.isConfigured) {
            return observePublicSupabaseList(bundledSample.contingents) {
                val rows = SupabaseRestClient.fetchTableOrThrow(
                    table = "contingents",
                    orderBy = "position",
                    ascending = true,
                    useAnonOnly = true
                )
                rows.map(SupabaseMappers::mapContingent)
                    .filterNot { isLegacySpandanText(it.universityName, it.state, it.contactPerson) }
            }
        }
        return observePublicCollection("contingents", bundledSample.contingents) { snap ->
            snap.toObjects(Contingent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot { isLegacySpandanText(it.universityName, it.state, it.contactPerson) }
                .sortedBy { it.universityName }
        }
    }

    fun observeEmergencyContacts(): Flow<List<EmergencyContact>> {
        if (SupabaseRestClient.isConfigured) {
            return observePublicSupabaseList(bundledSample.emergencyContacts) {
                val rows = SupabaseRestClient.fetchTableOrThrow(
                    table = "festival_contacts",
                    orderBy = "position",
                    ascending = true,
                    useAnonOnly = true
                )
                val remote = rows.map(SupabaseMappers::mapEmergencyContact)
                    .filterNot { isLegacySpandanText(it.label, it.phone) }
                val seen = remote.map { "${it.label.lowercase()}|${it.phone.replace(Regex("[^0-9+]"), "")}" }.toSet()
                val extras = bundledSample.emergencyContacts.filter {
                    "${it.label.lowercase()}|${it.phone.replace(Regex("[^0-9+]"), "")}" !in seen
                }
                (remote + extras).sortedBy { it.order }
            }
        }
        return observePublicCollection("emergencyContacts", bundledSample.emergencyContacts) { snap ->
            snap.toObjects(EmergencyContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot { isLegacySpandanText(it.label, it.phone) }
                .sortedBy { it.order }
        }
    }

    fun observeHighlights(): Flow<List<Highlight>> {
        if (SupabaseRestClient.isConfigured) {
            return observePublicSupabaseList(bundledSample.highlights) {
                val rows = SupabaseRestClient.fetchTableOrThrow(
                    table = "highlights",
                    orderBy = "position",
                    ascending = true,
                    useAnonOnly = true
                )
                rows.map(SupabaseMappers::mapHighlight)
                    .filterNot {
                        isLegacySpandanText(it.title, it.subtitle) ||
                            LEGACY_SPANDAN_EVENT_ID_REGEX.matches(it.eventId)
                    }
                    .sortedBy { it.order }
            }
        }
        return observePublicCollection("highlights", bundledSample.highlights) { snap ->
            snap.toObjects(Highlight::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filterNot {
                    isLegacySpandanText(it.title, it.subtitle) ||
                        LEGACY_SPANDAN_EVENT_ID_REGEX.matches(it.eventId)
                }
                .sortedBy { it.order }
        }
    }

    fun observeGallery(): Flow<List<GalleryItem>> {
        if (SupabaseRestClient.isConfigured) {
            return observePublicSupabaseList(bundledSample.gallery) {
                val rows = SupabaseRestClient.fetchTableOrThrow(
                    table = "gallery_images",
                    orderBy = "position",
                    ascending = true,
                    useAnonOnly = true
                )
                rows.map(SupabaseMappers::mapGalleryItem)
                    .sortedWith(compareBy<GalleryItem> { it.day }.thenBy { it.order })
            }
        }
        return observePublicCollection("gallery", bundledSample.gallery) { snap ->
            snap.toObjects(GalleryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<GalleryItem> { it.day }.thenBy { it.order })
        }
    }

    fun observeDriveGalleryUrl(): Flow<String> {
        val defaultUrl = DEFAULT_DRIVE_GALLERY_URL
        if (!SupabaseRestClient.isConfigured) return flow { emit(defaultUrl) }
        var lastKnown = defaultUrl
        return observeSupabasePolling {
            val row = SupabaseRestClient.fetchSingleOrThrow(
                table = "app_config",
                filterColumn = "key",
                filterValue = "gallery_drive",
                useAnonOnly = true
            )
            val valueMap = row?.get("value") as? Map<*, *>
            val url = valueMap?.get("webAppUrl")?.toString().orEmpty().trim().ifBlank { defaultUrl }
            lastKnown = url
            url
        }.catch { err ->
            if (err is CancellationException) throw err
            emit(lastKnown)
        }
    }

    suspend fun saveDriveGalleryUrl(webAppUrl: String): Result<Unit> = runCatching {
        val cleanUrl = webAppUrl.trim()
        val body = JSONObject().apply {
            put("key", "gallery_drive")
            put("value", JSONObject().put("webAppUrl", cleanUrl))
        }
        SupabaseRestClient.upsertRow("app_config", body, onConflict = "key")
        writeAuditLog("UPDATE_DRIVE_GALLERY_URL", "app_config/gallery_drive", if (cleanUrl.isNotEmpty()) "Configured Drive URL" else "Cleared Drive URL")
    }

    suspend fun fetchDriveGalleryImages(webAppUrl: String, category: String = "gallery"): List<GalleryItem> = withContext(Dispatchers.IO) {
        val url = webAppUrl.trim()
        if (url.isBlank()) return@withContext emptyList()
        val sep = if ('?' in url) "&" else "?"
        val targetUrl = "$url${sep}category=${java.net.URLEncoder.encode(category, "UTF-8")}"
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 20000
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Drive fetch failed ($code)")
            val root = JSONObject(body)
            if (!root.optBoolean("ok", false)) {
                throw IllegalStateException(root.optString("error", "Failed to list Google Drive images"))
            }
            val arr = root.optJSONArray("images") ?: return@withContext emptyList()
            cacheDriveJson("lost_and_found", arr.toString())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val itemCat = obj.optString("category", "gallery").lowercase()
                    if (itemCat != category.lowercase()) continue
                    val fileId = obj.optString("fileId")
                    val imageUrl = obj.optString("imageUrl")
                    if (imageUrl.isBlank()) continue
                    val caption = obj.optString("caption", obj.optString("name"))
                    add(
                        GalleryItem(
                            id = "gdrive_$fileId",
                            title = caption,
                            caption = caption,
                            day = obj.optInt("day", 1).coerceIn(1, 5),
                            imageKey = imageUrl,
                            featured = obj.optBoolean("featured", false),
                            order = 1000 + i
                        )
                    )
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun cacheDriveJson(category: String, jsonArrayStr: String) {
        context?.getSharedPreferences("kashi_drive_cache", Context.MODE_PRIVATE)
            ?.edit()
            ?.putString("cache_$category", jsonArrayStr)
            ?.apply()
    }

    fun getCachedLostAndFoundItems(): List<LostAndFoundItem> {
        val raw = context?.getSharedPreferences("kashi_drive_cache", Context.MODE_PRIVATE)
            ?.getString("cache_lost_and_found", null) ?: return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.optString("category", "gallery").lowercase() != "lost_and_found") continue
                    val imageUrl = obj.optString("imageUrl")
                    if (imageUrl.isBlank()) continue
                    add(
                        LostAndFoundItem(
                            fileId = obj.optString("fileId"),
                            imageUrl = imageUrl,
                            status = obj.optString("status", "Lost"),
                            description = obj.optString("description", obj.optString("caption")),
                            contactName = obj.optString("contactName"),
                            contactPhone = obj.optString("contactPhone"),
                            createdAt = obj.optString("createdAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchLostAndFoundItems(webAppUrl: String): List<LostAndFoundItem> = withContext(Dispatchers.IO) {
        val url = webAppUrl.trim()
        if (url.isBlank()) return@withContext emptyList()
        val sep = if ('?' in url) "&" else "?"
        val targetUrl = "$url${sep}category=lost_and_found"
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 20000
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Drive fetch failed ($code)")
            val root = JSONObject(body)
            if (!root.optBoolean("ok", false)) {
                throw IllegalStateException(root.optString("error", "Failed to load Lost & Found items"))
            }
            val arr = root.optJSONArray("images") ?: return@withContext emptyList()
            cacheDriveJson("lost_and_found", arr.toString())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.optString("category", "gallery").lowercase() != "lost_and_found") continue
                    val imageUrl = obj.optString("imageUrl")
                    if (imageUrl.isBlank()) continue
                    add(
                        LostAndFoundItem(
                            fileId = obj.optString("fileId"),
                            imageUrl = imageUrl,
                            status = obj.optString("status", "Lost"),
                            description = obj.optString("description", obj.optString("caption")),
                            contactName = obj.optString("contactName"),
                            contactPhone = obj.optString("contactPhone"),
                            createdAt = obj.optString("createdAt")
                        )
                    )
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun uploadLostAndFoundToDrive(
        webAppUrl: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        status: String,
        description: String,
        contactName: String,
        contactPhone: String
    ): Result<LostAndFoundItem> = runCatching {
        val url = webAppUrl.trim()
        require(url.isNotBlank()) { "Google Drive Web App URL is not configured." }
        val cleanDesc = description.trim()
        val cleanName = contactName.trim()
        val cleanPhone = contactPhone.trim()
        require(cleanDesc.isNotBlank()) { "Description is mandatory." }
        require(cleanName.isNotBlank() && cleanPhone.isNotBlank()) { "Contact name and phone/details are mandatory." }

        val ext = fileName.substringAfterLast('.', "").lowercase().takeIf { it.length in 2..5 } ?: "jpg"
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        }.format(java.util.Date())
        val slug = cleanDesc.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
        val driveFileName = "LostFound_${status}_${stamp}${if (slug.isNotEmpty()) "_$slug" else ""}.$ext"
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

        val payload = JSONObject().apply {
            put("category", "lost_and_found")
            put("fileName", driveFileName)
            put("mimeType", mimeType)
            put("base64", base64)
            put("status", status)
            put("description", cleanDesc)
            put("contactName", cleanName)
            put("contactPhone", cleanPhone)
            put("caption", cleanDesc)
        }
        val responseJson = withContext(Dispatchers.IO) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = true
                doOutput = true
                setRequestProperty("Content-Type", "text/plain;charset=utf-8")
                connectTimeout = 20000
                readTimeout = 45000
            }
            try {
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw IllegalStateException("Upload failed ($code)")
                JSONObject(body)
            } finally {
                conn.disconnect()
            }
        }
        if (!responseJson.optBoolean("ok", false)) {
            throw IllegalStateException(responseJson.optString("error", "Upload failed"))
        }
        LostAndFoundItem(
            fileId = responseJson.optString("fileId"),
            imageUrl = responseJson.optString("imageUrl"),
            status = responseJson.optString("status", status),
            description = responseJson.optString("description", cleanDesc),
            contactName = responseJson.optString("contactName", cleanName),
            contactPhone = responseJson.optString("contactPhone", cleanPhone)
        )
    }

    suspend fun uploadGalleryImageToDrive(
        webAppUrl: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        day: Int,
        caption: String,
        featured: Boolean
    ): Result<Unit> = runCatching {
        val url = webAppUrl.trim()
        require(url.isNotBlank()) { "Google Drive Web App URL is not configured. Set it in Admin -> Gallery." }
        val safeDay = day.coerceIn(1, 5)
        val ext = fileName.substringAfterLast('.', "").lowercase().takeIf { it.length in 2..5 }
            ?: when {
                mimeType.contains("png", ignoreCase = true) -> "png"
                mimeType.contains("webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        }.format(java.util.Date())
        val slug = caption.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
        val dayWiseFileName = if (slug.isNotEmpty()) "Day_${safeDay}_${stamp}_${slug}.$ext" else "Day_${safeDay}_${stamp}.$ext"
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("fileName", dayWiseFileName)
            put("mimeType", mimeType)
            put("base64", base64)
            put("day", safeDay)
            put("caption", caption.trim())
            put("featured", featured)
        }
        val responseJson = withContext(Dispatchers.IO) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = true
                doOutput = true
                setRequestProperty("Content-Type", "text/plain;charset=utf-8")
                connectTimeout = 20000
                readTimeout = 45000
            }
            try {
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw IllegalStateException("Google Drive upload failed ($code)")
                JSONObject(body)
            } finally {
                conn.disconnect()
            }
        }
        if (!responseJson.optBoolean("ok", false)) {
            throw IllegalStateException(responseJson.optString("error", "Google Drive upload failed"))
        }
        val fileId = responseJson.optString("fileId")
        val imageUrl = responseJson.optString("imageUrl")
        require(fileId.isNotBlank() && imageUrl.isNotBlank()) { "Invalid response from Google Drive script" }
        val finalCaption = responseJson.optString("caption", caption.trim())
        val finalDay = responseJson.optInt("day", day).coerceIn(1, 5)
        val isFeatured = responseJson.optBoolean("featured", featured)
        val insertBody = JSONObject().apply {
            put("storage_path", "${if (isFeatured) "gdrive:featured:" else "gdrive:"}$fileId")
            put("image_url", imageUrl)
            put("day", finalDay)
            if (finalCaption.isNotBlank()) put("caption", finalCaption)
            put("position", 0)
        }
        SupabaseRestClient.insertRow("gallery_images", insertBody)
        writeAuditLog("ADD_GALLERY_IMAGE", "gallery_images", finalCaption.ifBlank { imageUrl })
    }

    suspend fun syncDriveGalleryImages(webAppUrl: String): Result<Int> = runCatching {
        val driveImages = fetchDriveGalleryImages(webAppUrl)
        val existingRows = SupabaseRestClient.fetchTableOrThrow(table = "gallery_images", useAnonOnly = true)
        val existingUrls = existingRows.mapNotNull { it["image_url"]?.toString() }.toSet()
        var added = 0
        for (item in driveImages) {
            if (item.imageKey !in existingUrls) {
                val fileId = item.id.removePrefix("gdrive:")
                val insertBody = JSONObject().apply {
                    put("storage_path", "${if (item.featured) "gdrive:featured:" else "gdrive:"}$fileId")
                    put("image_url", item.imageKey)
                    put("day", item.day.coerceIn(1, 5))
                    if (item.caption.isNotBlank()) put("caption", item.caption)
                    put("position", item.order)
                }
                SupabaseRestClient.insertRow("gallery_images", insertBody)
                added += 1
            }
        }
        writeAuditLog("SYNC_DRIVE_GALLERY", "gallery_images", "Synced $added new images from Google Drive")
        added
    }

    suspend fun deleteGalleryImage(id: String): Result<Unit> = runCatching {
        SupabaseRestClient.deleteRows("gallery_images", "id", id)
        writeAuditLog("DELETE_GALLERY_IMAGE", "gallery_images/$id")
    }

    companion object {
        const val DEFAULT_DRIVE_GALLERY_URL =
            "https://script.google.com/macros/s/AKfycbw2NBJ1N4zywDC5E0DJuKJ31zG7Ty8ThakEPRoZULH7CHVfWwCxNWUOXzs82lfTb4WS/exec"
        private val LEGACY_SPANDAN_EVENT_ID_REGEX = Regex("^ev_[a-z_]+$")
        private val LEGACY_SPANDAN_VENUE_IDS = setOf(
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
        if (SupabaseRestClient.isConfigured) {
            var lastKnown = defaultConfig
            return observeSupabasePolling {
                val row = SupabaseRestClient.fetchSingleOrThrow(
                    table = "app_config",
                    filterColumn = "key",
                    filterValue = "maintenance",
                    useAnonOnly = true
                )
                val cfg = SupabaseMappers.mapAppConfig(row)
                lastKnown = cfg
                cfg
            }.catch { err ->
                if (err is CancellationException) throw err
                emit(lastKnown)
            }
        }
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
        if (uid.isBlank()) return flow { emit(null) }
        if (SupabaseRestClient.isConfigured) {
            var lastKnown: StaffMember? = null
            return observeSupabasePolling {
                val row = SupabaseRestClient.fetchSingleOrThrow(
                    table = "staff",
                    filterColumn = "id",
                    filterValue = uid,
                    useAnonOnly = false
                )
                val mapped = row?.let(SupabaseMappers::mapStaffMember)
                if (mapped != null) lastKnown = mapped
                mapped
            }.catch { err ->
                if (err is CancellationException) throw err
                if (err is SupabaseHttpException && (err.statusCode == 401 || err.statusCode == 403)) {
                    throw err
                }
                emit(lastKnown)
            }
        }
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

    fun observeAllStaff(): Flow<List<StaffMember>> {
        if (SupabaseRestClient.isConfigured) {
            return flow {
                requireUserId()
                emitAll(
                    observeSupabasePolling {
                        val rows = SupabaseRestClient.fetchTableOrThrow(
                            table = "staff",
                            orderBy = "created_at",
                            ascending = true,
                            useAnonOnly = false
                        )
                        rows.map(SupabaseMappers::mapStaffMember).sortedBy { it.userId }
                    }
                )
            }
        }
        return flow {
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
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> {
        if (SupabaseRestClient.isConfigured) {
            return flow {
                requireUserId()
                emitAll(
                    observeSupabasePolling {
                        val rows = SupabaseRestClient.fetchTableOrThrow(
                            table = "audit_log",
                            orderBy = "created_at",
                            ascending = false,
                            useAnonOnly = false
                        )
                        rows.map(SupabaseMappers::mapAuditLog)
                    }
                )
            }
        }
        return flow {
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
    }

    suspend fun recordStaffLoginTimestamp(uid: String) {
        if (SupabaseRestClient.isConfigured) {
            runCatching {
                SupabaseRestClient.updateRows(
                    table = "staff",
                    filterColumn = "id",
                    filterValue = uid,
                    body = JSONObject().put("last_login_at", isoNowUtc())
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }
            return
        }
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.updateRows(
                    table = "staff",
                    filterColumn = "id",
                    filterValue = uid,
                    body = JSONObject().put("must_change_password", false)
                )
                writeAuditLog("CHANGE_INITIAL_PASSWORD", "staff/$uid", "Staff completed first-login password change")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            val actorUid = SupabaseRestClient.currentUserId
            val payload = JSONObject().apply {
                if (!actorUid.isNullOrBlank()) put("actor_id", actorUid)
                put("action", action)
                put("target", targetPath)
                put(
                    "details",
                    if (!details.isNullOrBlank()) JSONObject().put("note", details.take(1000)) else JSONObject()
                )
            }
            runCatching { SupabaseRestClient.insertRow("audit_log", payload) }
                .onFailure { if (it is CancellationException) throw it }
            return
        }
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
        val isCreate = event.id.isBlank()
        if (SupabaseRestClient.isConfigured) {
            val resolvedId = if (isCreate) slugifyId(event.title, "ev") else event.id
            val payload = JSONObject().apply {
                put("id", resolvedId)
                put("title", event.title.trim())
                put("hindi_name", event.hindiName?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                put("category", event.category)
                put("description", event.description.trim().ifBlank { null } ?: JSONObject.NULL)
                put("rules", event.rules.trim().ifBlank { null } ?: JSONObject.NULL)
                put("judging_criteria", event.judgingCriteria.trim().ifBlank { null } ?: JSONObject.NULL)
                put("max_participants", if (event.maxParticipants > 0) event.maxParticipants else JSONObject.NULL)
                put("max_accompanists", if (event.maxAccompanists > 0) event.maxAccompanists else JSONObject.NULL)
                put("max_total", if (event.maxTotal > 0) event.maxTotal else JSONObject.NULL)
                put("min_minutes", event.minMinutes ?: JSONObject.NULL)
                put("max_minutes", event.maxMinutes ?: JSONObject.NULL)
                put("setup_minutes", event.setupMinutes ?: JSONObject.NULL)
                put("entries_per_university", if (event.entriesPerUniversity > 0) event.entriesPerUniversity else 1)
                put("venue_coordinator_name", event.coordinatorName.trim().ifBlank { null } ?: JSONObject.NULL)
                put("venue_coordinator_phone", event.coordinatorPhone.trim().ifBlank { null } ?: JSONObject.NULL)
                put("updated_at", isoNowUtc())
            }
            return try {
                SupabaseRestClient.upsertRow("events", payload, onConflict = "id")
                writeAuditLog(if (isCreate) "CREATE_EVENT" else "UPDATE_EVENT", "events/$resolvedId", event.title)
                Result.success(resolvedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
        val activeDb = db ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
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
        val actorUid = requireUserId()
        require(eventId.isNotBlank()) { "Event ID must not be blank" }
        val isCreate = performer.id.isBlank()
        val safeStatus = when (performer.status.lowercase()) {
            "live", "done", "upcoming" -> performer.status.lowercase()
            else -> "upcoming"
        }
        if (SupabaseRestClient.isConfigured) {
            val uniName = performer.university.trim().ifBlank { performer.name.trim() }
            val payload = JSONObject().apply {
                if (!isCreate) put("id", performer.id)
                put("event_id", eventId)
                put("university_name", uniName)
                put("position", performer.order.coerceIn(1, 500))
                put("status", safeStatus)
                put("notes", performer.notes.trim().ifBlank { null } ?: JSONObject.NULL)
                put("updated_by", actorUid)
                put("updated_at", isoNowUtc())
            }
            return try {
                val saved = if (isCreate) {
                    SupabaseRestClient.insertRow("performances", payload)
                } else {
                    SupabaseRestClient.upsertRow("performances", payload, onConflict = "id")
                }
                val savedId = saved?.get("id")?.toString().orEmpty().ifBlank { performer.id }
                writeAuditLog(
                    if (isCreate) "CREATE_PERFORMER" else "UPDATE_PERFORMER",
                    "performances/$savedId",
                    "#${performer.order} $uniName ($safeStatus)"
                )
                Result.success(savedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
        val colRef = requireDb().collection("events").document(eventId).collection("performers")
        val docRef = if (isCreate) colRef.document() else colRef.document(performer.id)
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.deleteRows("performances", "id", performerId)
                writeAuditLog("DELETE_PERFORMER", "performances/$performerId")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                val ids = JSONArray(orderedPerformers.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } })
                val body = JSONObject().apply {
                    put("p_event_id", eventId)
                    put("p_ids", ids)
                }
                SupabaseRestClient.callRpc("reorder_performances", body)
                writeAuditLog("REORDER_PERFORMERS", "events/$eventId/performances", "Reordered ${orderedPerformers.size} slots")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.deleteRows("events", "id", eventId)
                writeAuditLog("DELETE_EVENT", "events/$eventId")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            val resolvedId = if (isCreate) slugifyId(venue.name, "venue") else venue.id
            val dirsJson = JSONArray().apply {
                venue.directions.forEach { dir ->
                    put(JSONObject().put("from", dir.from).put("steps", JSONArray(dir.steps)))
                }
            }
            val payload = JSONObject().apply {
                put("id", resolvedId)
                put("name", venue.name.trim())
                put("description", venue.description.trim().ifBlank { null } ?: JSONObject.NULL)
                put("capacity", if (venue.capacity > 0) venue.capacity else JSONObject.NULL)
                put("facilities", JSONArray(venue.facilities))
                put("live_status", venue.liveStatus)
                put("coordinator_name", venue.coordinatorName.trim().ifBlank { null } ?: JSONObject.NULL)
                put("maps_url", venue.mapsUrl.trim().ifBlank { null } ?: JSONObject.NULL)
                put("how_to_reach", venue.howToReach.trim().ifBlank { null } ?: JSONObject.NULL)
                put("directions", dirsJson)
                put("updated_at", isoNowUtc())
            }
            return try {
                SupabaseRestClient.upsertRow("venues", payload, onConflict = "id")
                writeAuditLog(if (isCreate) "CREATE_VENUE" else "UPDATE_VENUE", "venues/$resolvedId", venue.name)
                Result.success(resolvedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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

    suspend fun updateVenueLiveStatus(venue: Venue, newStatus: String): Result<Unit> {
        if (SupabaseRestClient.isConfigured && venue.id.isNotBlank()) {
            requireUserId()
            return try {
                val updated = SupabaseRestClient.updateRows(
                    table = "venues",
                    filterColumn = "id",
                    filterValue = venue.id,
                    body = JSONObject().put("live_status", newStatus).put("updated_at", isoNowUtc())
                )
                if (updated.isEmpty()) {
                    return upsertVenue(venue.copy(liveStatus = newStatus)).map { }
                }
                writeAuditLog("UPDATE_VENUE_STATUS", "venues/${venue.id}", "${venue.name} -> $newStatus")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
        return upsertVenue(venue.copy(liveStatus = newStatus)).map { }
    }

    suspend fun deleteVenue(venueId: String): Result<Unit> {
        requireUserId()
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.deleteRows("venues", "id", venueId)
                writeAuditLog("DELETE_VENUE", "venues/$venueId")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            val payload = JSONObject().apply {
                if (!isCreate) put("id", notice.id)
                put("title", notice.title.trim())
                put("body", notice.body.trim())
                put("type", if (notice.type in setOf("general", "event", "alert")) notice.type else "general")
                put("event_id", notice.eventId?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                put("pinned", notice.pinned)
                put("created_by", uid)
            }
            return try {
                val saved = if (isCreate) {
                    SupabaseRestClient.insertRow("notices", payload)
                } else {
                    SupabaseRestClient.upsertRow("notices", payload, onConflict = "id")
                }
                val savedId = saved?.get("id")?.toString().orEmpty().ifBlank { notice.id }
                writeAuditLog(if (isCreate) "POST_NOTICE" else "UPDATE_NOTICE", "notices/$savedId", "${notice.type}: ${notice.title}")
                Result.success(savedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.deleteRows("notices", "id", noticeId)
                writeAuditLog("DELETE_NOTICE", "notices/$noticeId")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            val resolvedId = if (isCreate) slugifyId(contingent.universityName, "cont") else contingent.id
            val payload = JSONObject().apply {
                put("id", resolvedId)
                put("university_name", contingent.universityName.trim())
                put("professor_name", contingent.contactPerson.trim().ifBlank { null } ?: JSONObject.NULL)
                put("state", contingent.state.trim().ifBlank { null } ?: JSONObject.NULL)
                put("position", 0)
                put("updated_at", isoNowUtc())
            }
            return try {
                SupabaseRestClient.upsertRow("contingents", payload, onConflict = "id")
                writeAuditLog(if (isCreate) "CREATE_CONTINGENT" else "UPDATE_CONTINGENT", "contingents/$resolvedId", contingent.universityName)
                Result.success(resolvedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.deleteRows("contingents", "id", contingentId)
                writeAuditLog("DELETE_CONTINGENT", "contingents/$contingentId")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            val resolvedId = if (isCreate) slugifyId(highlight.title, "hl") else highlight.id
            val payload = JSONObject().apply {
                put("id", resolvedId)
                put("title", highlight.title.trim())
                put("subtitle", highlight.subtitle.trim().ifBlank { null } ?: JSONObject.NULL)
                put("event_id", highlight.eventId.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                put("position", highlight.order)
            }
            return try {
                SupabaseRestClient.upsertRow("highlights", payload, onConflict = "id")
                writeAuditLog(if (isCreate) "CREATE_HIGHLIGHT" else "UPDATE_HIGHLIGHT", "highlights/$resolvedId", highlight.title)
                Result.success(resolvedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            return try {
                SupabaseRestClient.deleteRows("highlights", "id", highlightId)
                writeAuditLog("DELETE_HIGHLIGHT", "highlights/$highlightId")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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
        if (SupabaseRestClient.isConfigured) {
            val resolvedId = if (isCreate) slugifyId(contact.label, "ec") else contact.id
            val payload = JSONObject().apply {
                put("id", resolvedId)
                put("label", contact.label.trim())
                put("phone", contact.phone.trim())
                put("position", contact.order)
            }
            return try {
                SupabaseRestClient.upsertRow("festival_contacts", payload, onConflict = "id")
                writeAuditLog(if (isCreate) "CREATE_EMERGENCY" else "UPDATE_EMERGENCY", "festival_contacts/$resolvedId", contact.label)
                Result.success(resolvedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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

    suspend fun createStaffAccount(
        userId: String,
        displayName: String,
        password: String,
        role: String
    ): Result<Unit> {
        requireUserId()
        val normalizedUserId = userId.trim().lowercase().substringBefore("@")
        val normalizedRole = role.lowercase().let {
            if (it in setOf("official", "organiser", "super_admin", "developer", "volunteer")) it else "organiser"
        }
        if (!SupabaseRestClient.isConfigured) {
            return Result.failure(IllegalStateException("Staff creation requires Supabase backend."))
        }
        val body = JSONObject().apply {
            put("p_user_id", normalizedUserId)
            put("p_display_name", displayName.trim())
            put("p_password", password)
            put("p_role", normalizedRole)
        }
        return try {
            SupabaseRestClient.callRpc("create_staff_account", body)
            writeAuditLog("CREATE_STAFF", "staff/$normalizedUserId", "$normalizedUserId -> $normalizedRole")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = (e as? SupabaseHttpException)?.message ?: SupabaseMappers.translateError(e)
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun upsertStaffMember(staff: StaffMember): Result<String> {
        val actorUid = requireUserId()
        if (SupabaseRestClient.isConfigured) {
            val docId = staff.id
            if (docId.isBlank()) {
                return Result.failure(IllegalStateException("Use Create Admin Account (with password) to add new staff."))
            }
            val normalizedRole = staff.role.lowercase().let {
                if (it in setOf("official", "organiser", "super_admin", "developer")) it else "organiser"
            }
            val normalizedUserId = staff.userId.trim().lowercase()
            return try {
                val allStaff = SupabaseRestClient.fetchTableOrThrow("staff", orderBy = "created_at")
                    .map(SupabaseMappers::mapStaffMember)
                val existingSelf = allStaff.find { it.id == docId }
                val wasActiveSuper = existingSelf != null &&
                    com.example.data.model.StaffRole.fromWire(existingSelf.role).isSuperAdmin() &&
                    !existingSelf.disabled
                val willBeActiveSuper = com.example.data.model.StaffRole.fromWire(normalizedRole).isSuperAdmin() && !staff.disabled

                if (docId == actorUid && wasActiveSuper && !willBeActiveSuper) {
                    return Result.failure(IllegalStateException("Super Admins cannot demote or disable their own account."))
                }

                val otherActiveSupers = allStaff.count {
                    it.id != docId &&
                        com.example.data.model.StaffRole.fromWire(it.role).isSuperAdmin() &&
                        !it.disabled
                }
                if (wasActiveSuper && !willBeActiveSuper && otherActiveSupers == 0) {
                    return Result.failure(IllegalStateException("Cannot demote or disable the last active Super Admin."))
                }

                val payload = JSONObject().apply {
                    put("id", docId)
                    put("user_id", normalizedUserId)
                    put("display_name", staff.displayName.trim())
                    put("role", normalizedRole)
                    put("disabled", staff.disabled)
                    put("must_change_password", staff.mustChangePassword)
                }
                SupabaseRestClient.upsertRow("staff", payload, onConflict = "id")
                writeAuditLog("UPSERT_STAFF", "staff/$docId", "$normalizedUserId -> $normalizedRole (disabled=${staff.disabled})")
                Result.success(docId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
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

    suspend fun resetStaffPassword(staffId: String, newPassword: String): Result<Unit> {
        val actorUid = requireUserId()
        if (staffId == actorUid) {
            return Result.failure(IllegalStateException("Use Change Password to update your own password."))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
        }
        if (!SupabaseRestClient.isConfigured) {
            return Result.failure(IllegalStateException("Staff password reset requires Supabase backend."))
        }
        val body = JSONObject().apply {
            put("p_staff_id", staffId)
            put("p_new_password", newPassword)
        }
        return try {
            SupabaseRestClient.callRpc("reset_staff_password", body)
            writeAuditLog("RESET_STAFF_PASSWORD", "staff/$staffId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = (e as? SupabaseHttpException)?.message ?: SupabaseMappers.translateError(e)
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun deleteStaffMember(staffId: String): Result<Unit> {
        val actorUid = requireUserId()
        if (staffId == actorUid) {
            return Result.failure(IllegalStateException("Cannot delete your own active super admin account."))
        }
        if (SupabaseRestClient.isConfigured) {
            return try {
                val allStaff = SupabaseRestClient.fetchTableOrThrow("staff", orderBy = "created_at")
                    .map(SupabaseMappers::mapStaffMember)
                val target = allStaff.find { it.id == staffId }
                val wasActiveSuper = target != null &&
                    com.example.data.model.StaffRole.fromWire(target.role).isSuperAdmin() &&
                    !target.disabled
                val remainingActiveSupers = allStaff.count {
                    it.id != staffId &&
                        com.example.data.model.StaffRole.fromWire(it.role).isSuperAdmin() &&
                        !it.disabled
                }
                if (wasActiveSuper && remainingActiveSupers == 0) {
                    return Result.failure(IllegalStateException("Cannot delete the last active Super Admin."))
                }
                SupabaseRestClient.callRpc(
                    "delete_staff_account",
                    JSONObject().put("p_staff_id", staffId)
                )
                writeAuditLog("DELETE_STAFF", "staff/$staffId", target?.userId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = (e as? SupabaseHttpException)?.message ?: SupabaseMappers.translateError(e)
                Result.failure(Exception(msg, e))
            }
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
        val safeMinVer = minSupportedVersionCode.coerceIn(1, 100000)
        if (SupabaseRestClient.isConfigured) {
            val valObj = JSONObject().apply {
                put("maintenanceMode", maintenanceMode)
                put("bannerMessage", bannerMessage.trim())
                put("minSupportedVersionCode", safeMinVer)
                put("updatedBy", actorUid)
            }
            val payload = JSONObject().apply {
                put("key", "maintenance")
                put("value", valObj)
            }
            return try {
                SupabaseRestClient.upsertRow("app_config", payload, onConflict = "key")
                writeAuditLog("UPDATE_APP_CONFIG", "app_config/maintenance", "maintenance=$maintenanceMode, minVer=$safeMinVer")
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(SupabaseMappers.translateError(e), e))
            }
        }
        val docRef = requireDb().collection("appConfig").document("maintenance")
        val payload = mapOf(
            "maintenanceMode" to maintenanceMode,
            "bannerMessage" to bannerMessage.trim(),
            "minSupportedVersionCode" to safeMinVer,
            "updatedBy" to actorUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            writeAuditLog(
                "UPDATE_APP_CONFIG",
                docRef.path,
                "maintenance=$maintenanceMode, minVer=$safeMinVer"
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
            writeAuditLog("SEED_SAMPLE_DATA", "supabase/all", "Seeded Kashi Yuva Mahotsav 2027 dataset")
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
}
