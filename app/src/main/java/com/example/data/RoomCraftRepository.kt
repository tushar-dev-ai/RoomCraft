package com.example.data

import com.example.security.AuditChain
import com.example.security.FieldCipher
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RoomCraftRepository(
    private val db: FirebaseFirestore,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing RoomCraft data."
        }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProjects(userId: String): Flow<List<RoomProject>> = flow {
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { project ->
                        // Transparently decrypt AES-256-GCM notes on device
                        project.copy(notes = FieldCipher.decrypt(project.notes))
                    }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedIdeas(userId: String): Flow<List<SavedIdea>> = flow {
        val path = "users/$userId/saved_ideas"
        emitAll(
            db.collection("users").document(userId).collection("saved_ideas")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedIdea::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<DeviceSession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DeviceSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.lastSeenAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLogEntry>> = flow {
        val path = "users/$userId/audit_logs"
        emitAll(
            db.collection("users").document(userId).collection("audit_logs")
                .orderBy("seq", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuditLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkspaceSummary(userId: String): Flow<WorkspaceSummary?> = flow {
        val path = "users/$userId/meta/summary"
        emitAll(
            db.collection("users").document(userId).collection("meta").document("summary")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WorkspaceSummary::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertWorkspaceSummary(
        activeCount: Int,
        archivedCount: Int,
        favoriteCount: Int,
        savedIdeasCount: Int,
        totalAreaSqm: Double,
        totalBudgetUsd: Long,
    ): Result<Unit> {
        var path = "users/unknown/meta/summary"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("meta").document("summary")
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "activeCount" to activeCount.coerceIn(0, 500),
                    "archivedCount" to archivedCount.coerceIn(0, 500),
                    "favoriteCount" to favoriteCount.coerceIn(0, 500),
                    "savedIdeasCount" to savedIdeasCount.coerceIn(0, 500),
                    "totalAreaSqm" to totalAreaSqm.coerceIn(0.0, 50000.0),
                    "totalBudgetUsd" to totalBudgetUsd.coerceIn(0L, 50_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkAdminAccess(userId: String): Boolean {
        val path = "admins/$userId"
        return try {
            val uid = requireUserId()
            if (uid != userId) return false
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    suspend fun registerCurrentDeviceSession(
        sessionId: String,
        deviceName: String,
        platform: String,
    ): Result<Unit> {
        var path = "users/unknown/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "deviceName" to deviceName.take(80),
                        "platform" to platform.take(40),
                        "active" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "deviceName" to deviceName.take(80),
                        "platform" to platform.take(40),
                        "active" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeDeviceSession(sessionId: String, deviceName: String): Result<Unit> {
        var path = "users/unknown/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("sessions").document(sessionId)
            path = ref.path
            ref.update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            appendAuditLog(AuditEventType.DEVICE_REVOKED, "Signed out $deviceName")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendAuditLog(eventType: AuditEventType, summary: String): Result<Unit> {
        var path = "users/unknown/audit_logs"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("audit_logs")
            val latest = col.orderBy("seq", Query.Direction.DESCENDING).limit(1).get().await()
                .documents.firstOrNull()
            val prevSeq = latest?.getLong("seq") ?: 0L
            val prevHash = latest?.getString("entryHash") ?: AuditChain.GENESIS_HASH
            val nextSeq = (prevSeq + 1L).coerceAtMost(1_000_000L)
            val safeSummary = summary.trim().ifEmpty { eventType.label }.take(200)
            val entryHash = AuditChain.computeEntryHash(
                prevHash = prevHash,
                userId = uid,
                eventType = eventType.name,
                summary = safeSummary,
                seq = nextSeq,
            )
            val logId = "log_${nextSeq}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
            val ref = col.document(logId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "eventType" to eventType.name,
                    "summary" to safeSummary,
                    "prevHash" to prevHash,
                    "entryHash" to entryHash,
                    "seq" to nextSeq,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifEmpty { "Designer" }.take(80)
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "unitSystem" to UnitSystem.METRIC.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, unitSystem: UnitSystem): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifEmpty { "Designer" }.take(80)
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "unitSystem" to unitSystem.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "unitSystem" to unitSystem.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            appendAuditLog(AuditEventType.PREFERENCES_UPDATED, "Updated studio units to ${unitSystem.label}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createProject(
        name: String,
        roomType: RoomType,
        stylePreset: StylePreset,
        widthMeters: Double,
        lengthMeters: Double,
        floorFinish: FloorFinish,
        wallHex: String,
        heroKey: HeroKey,
        budgetEstimateUsd: Int,
        notes: String,
        furniture: List<FurnitureItem>,
    ): Result<String> {
        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("projects").document()
            path = ref.path
            val safeName = name.trim().ifEmpty { "${roomType.label} Concept" }.take(80)
            val safeHex = wallHex.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) } ?: "#F7F5F0"
            val encryptedNotes = FieldCipher.encrypt(notes.take(600)).take(2048).ifEmpty { null }
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "name" to safeName,
                "roomType" to roomType.name,
                "stylePreset" to stylePreset.name,
                "widthMeters" to widthMeters.coerceIn(2.0, 18.0),
                "lengthMeters" to lengthMeters.coerceIn(2.0, 18.0),
                "floorFinish" to floorFinish.name,
                "wallHex" to safeHex,
                "heroKey" to heroKey.name,
                "budgetEstimateUsd" to budgetEstimateUsd.coerceIn(0, 1_000_000),
                "favorite" to false,
                "archived" to false,
                "notes" to encryptedNotes,
                "furniture" to furniture.take(40).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            @Suppress("UNCHECKED_CAST")
            ref.set(payload as Map<String, Any>).await()
            appendAuditLog(AuditEventType.PROJECT_CREATED, "Created layout \"$safeName\"")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProject(
        projectId: String,
        name: String,
        roomType: RoomType,
        stylePreset: StylePreset,
        widthMeters: Double,
        lengthMeters: Double,
        floorFinish: FloorFinish,
        wallHex: String,
        heroKey: HeroKey,
        budgetEstimateUsd: Int,
        favorite: Boolean,
        archived: Boolean,
        notes: String,
        furniture: List<FurnitureItem>,
    ): Result<Unit> {
        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            val safeName = name.trim().ifEmpty { "${roomType.label} Concept" }.take(80)
            val safeHex = wallHex.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) } ?: "#F7F5F0"
            val encryptedNotes = FieldCipher.encrypt(notes.take(600)).take(2048)
            val payload = linkedMapOf<String, Any>(
                "name" to safeName,
                "roomType" to roomType.name,
                "stylePreset" to stylePreset.name,
                "widthMeters" to widthMeters.coerceIn(2.0, 18.0),
                "lengthMeters" to lengthMeters.coerceIn(2.0, 18.0),
                "floorFinish" to floorFinish.name,
                "wallHex" to safeHex,
                "heroKey" to heroKey.name,
                "budgetEstimateUsd" to budgetEstimateUsd.coerceIn(0, 1_000_000),
                "favorite" to favorite,
                "archived" to archived,
                "notes" to encryptedNotes,
                "furniture" to furniture.take(40).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(payload).await()
            appendAuditLog(AuditEventType.PROJECT_UPDATED, "Saved layout \"$safeName\"")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(projectId: String, favorite: Boolean): Result<Unit> {
        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            ref.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProjectArchived(projectId: String, archived: Boolean): Result<Unit> {
        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            ref.update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            appendAuditLog(
                AuditEventType.PROJECT_ARCHIVED,
                if (archived) "Archived layout" else "Restored layout",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkSetFavorite(projectIds: Set<String>, favorite: Boolean): Result<Unit> {
        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("projects")
            path = col.path
            val batch = db.batch()
            projectIds.filter { it.isNotBlank() }.take(50).forEach { id ->
                batch.update(
                    col.document(id),
                    mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
            appendAuditLog(
                AuditEventType.BULK_ACTION,
                if (favorite) "Starred ${projectIds.size} layouts" else "Unstarred ${projectIds.size} layouts",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkSetArchived(projectIds: Set<String>, archived: Boolean): Result<Unit> {
        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("projects")
            path = col.path
            val batch = db.batch()
            projectIds.filter { it.isNotBlank() }.take(50).forEach { id ->
                batch.update(
                    col.document(id),
                    mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp()),
                )
            }
            batch.commit().await()
            appendAuditLog(
                AuditEventType.BULK_ACTION,
                if (archived) "Archived ${projectIds.size} layouts" else "Restored ${projectIds.size} layouts",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkDeleteProjects(projectIds: Set<String>): Result<Unit> {
        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("projects")
            path = col.path
            val batch = db.batch()
            projectIds.filter { it.isNotBlank() }.take(50).forEach { id ->
                batch.delete(col.document(id))
            }
            batch.commit().await()
            appendAuditLog(AuditEventType.BULK_ACTION, "Deleted ${projectIds.size} layouts")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            ref.delete().await()
            appendAuditLog(AuditEventType.PROJECT_DELETED, "Deleted room layout")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveIdea(inspiration: DesignInspiration, note: String = ""): Result<String> {
        var path = "users/unknown/saved_ideas"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("saved_ideas").document("idea_${inspiration.key}")
            path = ref.path
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "title" to inspiration.title.take(80),
                "category" to inspiration.category.name,
                "styleTag" to inspiration.stylePreset.name.take(40),
                "heroKey" to inspiration.heroKey.name,
                "paletteHexes" to inspiration.paletteHexes.take(6),
                "note" to note.ifBlank { inspiration.subtitle }.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            @Suppress("UNCHECKED_CAST")
            ref.set(payload as Map<String, Any>).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteIdea(ideaId: String): Result<Unit> {
        var path = "users/unknown/saved_ideas/$ideaId"
        return try {
            val uid = requireUserId()
            require(ideaId.isNotBlank()) { "Idea ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("saved_ideas").document(ideaId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
