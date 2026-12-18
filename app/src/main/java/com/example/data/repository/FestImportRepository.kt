package com.example.data.repository

import com.example.data.importexport.RegistrationImportPreview
import com.example.data.importexport.ScheduleImportPreview
import com.example.data.model.Contingent
import com.example.data.model.FestEvent
import com.example.data.model.ImportBatchRecord
import com.example.data.model.ParticipantRecord
import com.example.data.model.Venue
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FestImportRepository(private val base: FestRepository) {

    fun observeParticipants(): Flow<List<ParticipantRecord>> = flow {
        if (SupabaseRestClient.isConfigured) {
            emit(emptyList())
            return@flow
        }
        base.requireUserId()
        emitAll(
            base.requireDb().collection("participants")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ParticipantRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<ParticipantRecord> { it.university }.thenBy { it.name })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "participants")
                    throw error
                }
        )
    }

    fun observeImportBatches(): Flow<List<ImportBatchRecord>> = flow {
        if (SupabaseRestClient.isConfigured) {
            base.requireUserId()
            val rows = runCatching {
                SupabaseRestClient.fetchTableOrThrow(
                    table = "imports",
                    orderBy = "created_at",
                    ascending = false,
                    useAnonOnly = false
                )
            }.getOrDefault(emptyList())
            emit(
                rows.map { row ->
                    ImportBatchRecord(
                        id = row["id"]?.toString().orEmpty(),
                        importType = row["import_type"]?.toString().orEmpty().ifBlank { "universities" },
                        fileName = row["file_name"]?.toString().orEmpty(),
                        createdCount = (row["created_count"] as? Number)?.toInt() ?: 0,
                        createdBy = row["created_by"]?.toString().orEmpty(),
                        createdAt = SupabaseMappers.parseIsoTimestamp(row["created_at"])
                    )
                }
            )
            return@flow
        }
        base.requireUserId()
        emitAll(
            base.requireDb().collection("imports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ImportBatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "imports")
                    throw error
                }
        )
    }

    suspend fun commitRegistrationImport(
        preview: RegistrationImportPreview,
        existingContingents: List<Contingent>
    ): Result<ImportBatchRecord> {
        val actorUid = base.requireUserId()
        val validRows = preview.validRows
        if (validRows.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid non-duplicate rows to import."))
        }

        val importId = "imp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val existingUniNames = existingContingents.map { it.universityName.trim().lowercase() }.toMutableSet()
        val createdParticipantIds = ArrayList<String>(validRows.size)
        val createdContingentIds = ArrayList<String>()
        val ops = ArrayList<(WriteBatch) -> Unit>(validRows.size + 32)

        validRows.forEach { row ->
            val partRef = base.requireDb().collection("participants").document()
            createdParticipantIds.add(partRef.id)
            val payload = buildMap<String, Any> {
                put("name", row.name.take(160))
                put("university", row.university.take(200))
                put("event", row.event.take(160))
                put("category", row.category.take(60))
                if (row.phone.isNotBlank()) put("phone", row.phone.take(30))
                if (row.email.isNotBlank()) put("email", row.email.take(150))
                put("teamSize", row.teamSize.coerceIn(1, 100))
                put("importId", importId)
                put("createdBy", actorUid)
                put("createdAt", FieldValue.serverTimestamp())
            }
            ops.add { batch -> batch.set(partRef, payload) }

            val uniNorm = row.university.trim().lowercase()
            if (uniNorm.isNotBlank() && existingUniNames.add(uniNorm)) {
                val contingentId = slugId("cont", row.university)
                val contingentRef = base.requireDb().collection("contingents").document(contingentId)
                createdContingentIds.add(contingentId)
                // Contingent directory intentionally contains zero participant PII
                val contingentPayload = mapOf(
                    "universityName" to row.university.trim().take(200),
                    "state" to "Participating Contingent",
                    "contactPerson" to "Contingent Coordinator",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ops.add { batch -> batch.set(contingentRef, contingentPayload) }
            }
        }

        val importRef = base.requireDb().collection("imports").document(importId)
        val importPayload = mapOf(
            "importType" to "registrations",
            "fileName" to preview.fileName.take(180),
            "createdCount" to createdParticipantIds.size,
            "createdParticipantIds" to createdParticipantIds,
            "createdContingentIds" to createdContingentIds,
            "createdEventIds" to emptyList<String>(),
            "createdPerformerPaths" to emptyList<String>(),
            "createdBy" to actorUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        ops.add { batch -> batch.set(importRef, importPayload) }

        return try {
            commitInBatches(ops)
            base.writeAuditLog(
                "IMPORT_REGISTRATIONS",
                "imports/$importId",
                "Imported ${createdParticipantIds.size} participants, ${createdContingentIds.size} new contingents from ${preview.fileName}"
            )
            Result.success(
                ImportBatchRecord(
                    id = importId,
                    importType = "registrations",
                    fileName = preview.fileName,
                    createdCount = createdParticipantIds.size,
                    createdParticipantIds = createdParticipantIds,
                    createdContingentIds = createdContingentIds,
                    createdBy = actorUid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "imports/$importId")
            Result.failure(e)
        }
    }

    suspend fun commitScheduleImport(
        preview: ScheduleImportPreview,
        existingEvents: List<FestEvent>,
        existingVenues: List<Venue>
    ): Result<ImportBatchRecord> {
        val actorUid = base.requireUserId()
        val validRows = preview.validRows
        if (validRows.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid schedule rows to import."))
        }

        val importId = "imp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val eventsByTitle = existingEvents.associateBy { it.title.trim().lowercase() }.toMutableMap()
        val venuesByName = existingVenues.associateBy { it.name.trim().lowercase() }
        val fallbackVenueId = existingVenues.firstOrNull()?.id ?: "bhu_main_stage"

        val createdEventIds = ArrayList<String>()
        val createdPerformerPaths = ArrayList<String>()
        val ops = ArrayList<(WriteBatch) -> Unit>(validRows.size + 24)

        validRows.groupBy { it.eventTitle.trim() }.forEach { (title, rowsForEvent) ->
            val existingEvent = eventsByTitle[title.lowercase()]
            val firstRow = rowsForEvent.first()
            val resolvedVenueId = firstRow.matchedVenueId
                ?: venuesByName[firstRow.venueName.lowercase()]?.id
                ?: fallbackVenueId

            val eventRef: DocumentReference
            if (existingEvent != null) {
                eventRef = base.requireDb().collection("events").document(existingEvent.id)
            } else {
                val newEventId = slugId("ev", title)
                eventRef = base.requireDb().collection("events").document(newEventId)
                createdEventIds.add(newEventId)
                val newEvent = FestEvent(
                    id = newEventId,
                    title = title.take(160),
                    description = "AIU 40th NCZ Youth Festival (Kashi Yuva Mahotsav 2027) at BHU.",
                    category = "Music",
                    day = firstRow.day.coerceIn(1, 10),
                    startTime = firstRow.startTime.take(40),
                    durationMin = 90,
                    venueId = resolvedVenueId,
                    rules = "Standard Kashi Yuva Mahotsav competition rules apply.",
                    judgingCriteria = "Technique, presentation, and stage adherence.",
                    coordinatorName = "Cultural Co-ordinator Desk",
                    coordinatorPhone = "7985735729"
                )
                eventsByTitle[title.lowercase()] = newEvent
                val eventPayload = mapOf(
                    "title" to newEvent.title,
                    "description" to newEvent.description,
                    "category" to newEvent.category,
                    "day" to newEvent.day,
                    "startTime" to newEvent.startTime,
                    "durationMin" to newEvent.durationMin,
                    "venueId" to newEvent.venueId,
                    "rules" to newEvent.rules,
                    "judgingCriteria" to newEvent.judgingCriteria,
                    "coordinatorName" to newEvent.coordinatorName,
                    "coordinatorPhone" to newEvent.coordinatorPhone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops.add { batch -> batch.set(eventRef, eventPayload) }
            }

            rowsForEvent.forEach { slot ->
                val perfRef = eventRef.collection("performers").document()
                createdPerformerPaths.add(perfRef.path)
                val perfPayload = mapOf(
                    "order" to slot.order.coerceIn(1, 500),
                    "name" to slot.performerName.trim().take(160),
                    "university" to slot.university.trim().take(200),
                    "startTime" to slot.startTime.trim().take(40),
                    "endTime" to slot.endTime.trim().take(40),
                    "status" to "upcoming"
                )
                ops.add { batch -> batch.set(perfRef, perfPayload) }
            }
        }

        val importRef = base.requireDb().collection("imports").document(importId)
        val importPayload = mapOf(
            "importType" to "schedule",
            "fileName" to preview.fileName.take(180),
            "createdCount" to createdPerformerPaths.size,
            "createdParticipantIds" to emptyList<String>(),
            "createdContingentIds" to emptyList<String>(),
            "createdEventIds" to createdEventIds,
            "createdPerformerPaths" to createdPerformerPaths,
            "createdBy" to actorUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        ops.add { batch -> batch.set(importRef, importPayload) }

        return try {
            commitInBatches(ops)
            base.writeAuditLog(
                "IMPORT_SCHEDULE",
                "imports/$importId",
                "Imported ${createdPerformerPaths.size} performer slots across ${validRows.groupBy { it.eventTitle }.size} events"
            )
            Result.success(
                ImportBatchRecord(
                    id = importId,
                    importType = "schedule",
                    fileName = preview.fileName,
                    createdCount = createdPerformerPaths.size,
                    createdEventIds = createdEventIds,
                    createdPerformerPaths = createdPerformerPaths,
                    createdBy = actorUid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "imports/$importId")
            Result.failure(e)
        }
    }

    suspend fun undoImportBatch(batchRecord: ImportBatchRecord): Result<Int> {
        base.requireUserId()
        val ops = ArrayList<(WriteBatch) -> Unit>()

        batchRecord.createdParticipantIds.forEach { pid ->
            if (pid.isNotBlank()) {
                val ref = base.requireDb().collection("participants").document(pid)
                ops.add { batch -> batch.delete(ref) }
            }
        }
        batchRecord.createdContingentIds.forEach { cid ->
            if (cid.isNotBlank()) {
                val ref = base.requireDb().collection("contingents").document(cid)
                ops.add { batch -> batch.delete(ref) }
            }
        }
        batchRecord.createdPerformerPaths.forEach { path ->
            if (path.isNotBlank()) {
                val ref = base.requireDb().document(path)
                ops.add { batch -> batch.delete(ref) }
            }
        }
        batchRecord.createdEventIds.forEach { eid ->
            if (eid.isNotBlank()) {
                val ref = base.requireDb().collection("events").document(eid)
                ops.add { batch -> batch.delete(ref) }
            }
        }
        if (batchRecord.id.isNotBlank()) {
            val impRef = base.requireDb().collection("imports").document(batchRecord.id)
            ops.add { batch -> batch.delete(impRef) }
        }

        return try {
            val totalOps = ops.size
            commitInBatches(ops)
            base.writeAuditLog(
                "UNDO_IMPORT",
                "imports/${batchRecord.id}",
                "Rolled back ${batchRecord.importType} import (${batchRecord.fileName}), deleted $totalOps documents"
            )
            Result.success(totalOps)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "imports/${batchRecord.id}")
            Result.failure(e)
        }
    }

    private suspend fun commitInBatches(operations: List<(WriteBatch) -> Unit>) {
        if (operations.isEmpty()) return
        operations.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
            val batch = base.requireDb().batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    private fun slugId(prefix: String, raw: String): String {
        val slug = raw.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(50)
        val suffix = UUID.randomUUID().toString().replace("-", "").take(6)
        return if (slug.isBlank()) "${prefix}_$suffix" else "${prefix}_${slug}_$suffix"
    }

    companion object {
        const val BATCH_CHUNK_SIZE = 400
    }
}
