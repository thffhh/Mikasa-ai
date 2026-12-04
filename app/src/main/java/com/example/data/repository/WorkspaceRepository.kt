package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ActionLog
import com.example.data.model.AdminConfig
import com.example.data.model.AuditLog
import com.example.data.model.CharacterProfile
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionMemory
import com.example.data.model.Conversation
import com.example.data.model.DefaultCompanions
import com.example.data.model.LibraryItem
import com.example.data.model.MediaHistoryItem
import com.example.data.model.UserProfile
import com.example.data.model.UserProject
import com.example.data.model.UserTask
import com.example.data.model.WorkspaceApp
import com.example.data.model.WorkspaceWindow
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WorkspaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.wrapFirestoreFlow(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(displayName: String, email: String, photoUrl: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "MIKASA Explorer" }.take(80),
                    "email" to email.take(160),
                    "photoUrl" to photoUrl?.take(500),
                    "activeCompanionId" to "mikasa",
                    "preferredLanguage" to "en-US",
                    "lowPerformanceMode" to false,
                    "floatingAssistantOptIn" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        activeCompanionId: String? = null,
        preferredLanguage: String? = null,
        lowPerformanceMode: Boolean? = null,
        floatingAssistantOptIn: Boolean? = null,
        displayName: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            activeCompanionId?.let { updates["activeCompanionId"] = it.take(64) }
            preferredLanguage?.let { updates["preferredLanguage"] = it.take(20) }
            lowPerformanceMode?.let { updates["lowPerformanceMode"] = it }
            floatingAssistantOptIn?.let { updates["floatingAssistantOptIn"] = it }
            displayName?.takeIf { it.isNotBlank() }?.let { updates["displayName"] = it.take(80) }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS & MESSAGES ---
    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/conversations"
        emitAll(
            userDoc(userId).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        require(userId.isNotBlank() && conversationId.isNotBlank())
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            userDoc(userId).collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun createConversation(companionId: String, title: String, temporary: Boolean = false): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("conversations").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "companionId" to companionId.take(64),
                "title" to title.ifBlank { "New Session" }.take(160),
                "lastMessage" to "",
                "archived" to false,
                "temporary" to temporary,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        companionId: String,
        role: String,
        content: String,
        emotion: String = "Neutral",
        attachmentLabel: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank() && content.isNotBlank())
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path
            val msgPayload = mapOf(
                "userId" to uid,
                "companionId" to companionId.take(64),
                "role" to role,
                "content" to content.take(15500),
                "emotion" to emotion.take(40),
                "attachmentLabel" to attachmentLabel?.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(msgPayload).await()
            convRef.update(
                mapOf(
                    "companionId" to companionId.take(64),
                    "lastMessage" to content.take(480),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("conversations").document(conversationId)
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

    // --- MEMORIES ---
    fun observeMemories(userId: String): Flow<List<CompanionMemory>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/memories"
        emitAll(
            userDoc(userId).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CompanionMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun addMemory(companionId: String, title: String, content: String, source: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && content.isNotBlank())
            val ref = userDoc(uid).collection("memories").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "companionId" to companionId.take(64),
                    "title" to title.take(140),
                    "content" to content.take(4000),
                    "source" to source.ifBlank { "Manual" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("memories").document(memoryId)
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

    // --- WORKSPACE APPS ---
    fun observeWorkspaceApps(userId: String): Flow<List<WorkspaceApp>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/workspace_apps"
        emitAll(
            userDoc(userId).collection("workspace_apps")
                .snapshots()
                .map { it.toObjects(WorkspaceApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun upsertWorkspaceApp(
        packageName: String,
        appName: String,
        category: String,
        operatingMode: String,
        compatibilityReason: String,
        webUrl: String?,
        pinned: Boolean
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docId = packageName.replace(Regex("[^a-zA-Z0-9_\\-.]"), "_").take(120)
            val ref = userDoc(uid).collection("workspace_apps").document(docId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "appName" to appName.take(120),
                    "category" to category.take(64),
                    "operatingMode" to operatingMode,
                    "compatibilityReason" to compatibilityReason.take(500),
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!webUrl.isNullOrBlank()) {
                    updates["webUrl"] = webUrl.take(500)
                }
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "packageName" to packageName.take(180),
                    "appName" to appName.take(120),
                    "category" to category.take(64),
                    "operatingMode" to operatingMode,
                    "compatibilityReason" to compatibilityReason.take(500),
                    "webUrl" to webUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "pinned" to pinned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeWorkspaceApp(appDocId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("workspace_apps").document(appDocId)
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

    // --- WORKSPACE WINDOWS ---
    fun observeWorkspaceWindows(userId: String): Flow<List<WorkspaceWindow>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/workspace_windows"
        emitAll(
            userDoc(userId).collection("workspace_windows")
                .snapshots()
                .map { it.toObjects(WorkspaceWindow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun createWindow(
        title: String,
        windowType: String,
        targetPackage: String? = null,
        urlOrPath: String? = null,
        noteContent: String? = null,
        posX: Double = 24.0,
        posY: Double = 24.0,
        zIndex: Long = 1L
    ): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("workspace_windows").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.ifBlank { "Window" }.take(100),
                "windowType" to windowType.take(40),
                "targetPackage" to targetPackage?.takeIf { it.isNotBlank() }?.take(180),
                "urlOrPath" to urlOrPath?.takeIf { it.isNotBlank() }?.take(500),
                "noteContent" to noteContent?.takeIf { it.isNotBlank() }?.take(8000),
                "minimized" to false,
                "maximized" to false,
                "posX" to posX.coerceIn(-400.0, 3000.0),
                "posY" to posY.coerceIn(-400.0, 3000.0),
                "widthDp" to 310.0,
                "heightDp" to 360.0,
                "zIndex" to zIndex.coerceIn(0L, 100000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWindow(
        windowId: String,
        minimized: Boolean? = null,
        maximized: Boolean? = null,
        posX: Double? = null,
        posY: Double? = null,
        widthDp: Double? = null,
        heightDp: Double? = null,
        zIndex: Long? = null,
        urlOrPath: String? = null,
        noteContent: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("workspace_windows").document(windowId)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            minimized?.let { updates["minimized"] = it }
            maximized?.let { updates["maximized"] = it }
            posX?.let { updates["posX"] = it.coerceIn(-400.0, 3000.0) }
            posY?.let { updates["posY"] = it.coerceIn(-400.0, 3000.0) }
            widthDp?.let { updates["widthDp"] = it.coerceIn(140.0, 1800.0) }
            heightDp?.let { updates["heightDp"] = it.coerceIn(140.0, 1800.0) }
            zIndex?.let { updates["zIndex"] = it.coerceIn(0L, 100000L) }
            urlOrPath?.let { updates["urlOrPath"] = it.take(500) }
            noteContent?.let { updates["noteContent"] = it.take(8000) }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWindow(windowId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("workspace_windows").document(windowId)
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

    // --- PROJECTS & TASKS ---
    fun observeProjects(userId: String): Flow<List<UserProject>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/projects"
        emitAll(
            userDoc(userId).collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(UserProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun createProject(title: String, description: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank())
            val ref = userDoc(uid).collection("projects").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(140),
                    "description" to description.take(2000),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateProjectStatus(projectId: String, status: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("projects").document(projectId)
            path = ref.path
            ref.update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("projects").document(projectId)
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

    fun observeTasks(userId: String): Flow<List<UserTask>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/tasks"
        emitAll(
            userDoc(userId).collection("tasks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(UserTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun addTask(
        title: String,
        notes: String,
        priority: String = "MEDIUM",
        projectId: String? = null,
        dueLabel: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank())
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "title" to title.take(200),
                "notes" to notes.take(2000),
                "priority" to if (priority in listOf("LOW", "MEDIUM", "HIGH")) priority else "MEDIUM",
                "completed" to false,
                "dueLabel" to dueLabel?.takeIf { it.isNotBlank() }?.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(taskId: String, completed: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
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

    // --- MEDIA HISTORY, ACTION LOGS, LIBRARY ---
    fun observeMediaHistory(userId: String): Flow<List<MediaHistoryItem>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/media_history"
        emitAll(
            userDoc(userId).collection("media_history")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(MediaHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveMediaHistory(
        title: String,
        sourceType: String,
        uriOrVideoId: String,
        positionMs: Long = 0L,
        favorite: Boolean = false,
        aiSummary: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("media_history").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.ifBlank { "Untitled Media" }.take(200),
                "sourceType" to sourceType,
                "uriOrVideoId" to uriOrVideoId.take(1000),
                "positionMs" to positionMs.coerceAtLeast(0L),
                "favorite" to favorite,
                "aiSummary" to aiSummary?.takeIf { it.isNotBlank() }?.take(6000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMediaFavorite(mediaId: String, favorite: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("media_history").document(mediaId)
            path = ref.path
            ref.update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeActionLogs(userId: String): Flow<List<ActionLog>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/action_logs"
        emitAll(
            userDoc(userId).collection("action_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(ActionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun logDeviceAction(
        companionId: String,
        command: String,
        toolName: String,
        status: String,
        details: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("action_logs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "companionId" to companionId.take(64),
                    "command" to command.take(500),
                    "toolName" to toolName.take(80),
                    "status" to status,
                    "details" to details.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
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

    fun observeLibraryItems(userId: String): Flow<List<LibraryItem>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/library_items"
        emitAll(
            userDoc(userId).collection("library_items")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(LibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveLibraryItem(
        title: String,
        mimeType: String,
        summary: String,
        contentSnippet: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("library_items").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(200),
                    "mimeType" to mimeType.take(120),
                    "summary" to summary.take(8000),
                    "contentSnippet" to contentSnippet.take(8000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteLibraryItem(itemId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("library_items").document(itemId)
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

    // --- GLOBAL CHARACTERS & ADMIN CONTROL CENTER ---
    fun observeCharacters(userId: String): Flow<List<CharacterProfile>> = flow {
        require(userId.isNotBlank())
        val path = "characters"
        emitAll(
            db.collection("characters")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(CharacterProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote.isEmpty()) listOf(DefaultCompanions.mikasa, DefaultCompanions.eren) else remote
                }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    fun observeAdminConfig(userId: String): Flow<AdminConfig> = flow {
        require(userId.isNotBlank())
        val path = "admin_config/global"
        emitAll(
            db.collection("admin_config").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AdminConfig(id = "global")
                }
                .wrapFirestoreFlow(userId, OperationType.GET, path)
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        require(userId.isNotBlank())
        val path = "audit_logs"
        emitAll(
            db.collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == "devineitachi6@gmail.com") return true
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun uploadCharacterAsset(
        characterId: String,
        assetType: String,
        uri: Uri,
        contentType: String
    ): Result<String> {
        val path = "characters/$characterId/$assetType"
        return try {
            requireUserId()
            require(characterId.matches(Regex("^[a-zA-Z0-9_-]{1,64}$"))) { "Invalid companion ID." }
            require(assetType == "voice") { "Only voice sample uploads are supported for companion profiles." }
            require(contentType.startsWith("audio/")) { "Choose an audio file for the voice sample." }
            val normalizedType = "voice"
            val safeContentType = contentType.take(120)
            val metadata = StorageMetadata.Builder()
                .setContentType(safeContentType)
                .build()
            val ref = FirebaseStorage.getInstance().reference.child("characters/$characterId/$normalizedType")
            ref.putFile(uri, metadata).await()
            Result.success(ref.downloadUrl.await().toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCharacterProfile(character: CharacterProfile): Result<Unit> {
        val docId = character.id.ifBlank { character.name.lowercase().replace(Regex("[^a-z0-9_]"), "_") }.take(64)
        val path = "characters/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("characters").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "name" to character.name.take(60),
                        "gender" to character.gender.take(30),
                        "tagline" to character.tagline.take(160),
                        "personality" to character.personality.take(600),
                        "systemPrompt" to character.systemPrompt.take(4000),
                        "voicePitch" to character.voicePitch.coerceIn(0.5, 2.0),
                        "voiceRate" to character.voiceRate.coerceIn(0.5, 2.0),
                        "voiceName" to character.voiceName.take(200),
                        "voiceLanguageTag" to character.voiceLanguageTag.take(20),
                        "voiceAssetUrl" to character.voiceAssetUrl.take(500).takeIf { it.startsWith("https://", true) }.orEmpty(),
                        "accentColorHex" to character.accentColorHex.take(16),
                        "enabled" to character.enabled,
                        "version" to (character.version + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to character.name.take(60),
                        "gender" to character.gender.take(30),
                        "tagline" to character.tagline.take(160),
                        "personality" to character.personality.take(600),
                        "systemPrompt" to character.systemPrompt.take(4000),
                        "voicePitch" to character.voicePitch.coerceIn(0.5, 2.0),
                        "voiceRate" to character.voiceRate.coerceIn(0.5, 2.0),
                        "voiceName" to character.voiceName.take(200),
                        "voiceLanguageTag" to character.voiceLanguageTag.take(20),
                        "voiceAssetUrl" to character.voiceAssetUrl.take(500).takeIf { it.startsWith("https://", true) }.orEmpty(),
                        "accentColorHex" to character.accentColorHex.take(16),
                        "enabled" to character.enabled,
                        "version" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(uid, auth.currentUser?.email.orEmpty(), "SAVE_CHARACTER", docId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminConfig(config: AdminConfig): Result<Unit> {
        val path = "admin_config/global"
        return try {
            val uid = requireUserId()
            val ref = db.collection("admin_config").document("global")
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "defaultModel" to config.defaultModel.take(80),
                        "fastModel" to config.fastModel.take(80),
                        "reasoningModel" to config.reasoningModel.take(80),
                        "youtubeEnabled" to config.youtubeEnabled,
                        "virtualWebEnabled" to config.virtualWebEnabled,
                        "floatingModeAllowed" to config.floatingModeAllowed,
                        "voiceEnabled" to config.voiceEnabled,
                        "maintenanceMode" to config.maintenanceMode,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "defaultModel" to config.defaultModel.take(80),
                        "fastModel" to config.fastModel.take(80),
                        "reasoningModel" to config.reasoningModel.take(80),
                        "youtubeEnabled" to config.youtubeEnabled,
                        "virtualWebEnabled" to config.virtualWebEnabled,
                        "floatingModeAllowed" to config.floatingModeAllowed,
                        "voiceEnabled" to config.voiceEnabled,
                        "maintenanceMode" to config.maintenanceMode,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(uid, auth.currentUser?.email.orEmpty(), "UPDATE_ADMIN_CONFIG", "global")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(uid: String, email: String, action: String, target: String) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email.take(160),
                    "action" to action.take(120),
                    "target" to target.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }
    /**
     * Exports only the authenticated user's own Firestore profile and workspace data.
     * Nested conversation messages are included. Secrets/tokens are excluded defensively.
     */
    suspend fun exportPersonalData(): Result<String> {
        return try {
            val uid = requireUserId()
            val root = org.json.JSONObject()
                .put("format", "mikasa-personal-data-v1")
                .put("exportedAt", java.time.Instant.now().toString())
                .put("userId", uid)

            val profile = userDoc(uid).get().await()
            if (profile.exists()) {
                root.put("profile", jsonObjectFromMap(profile.data.orEmpty()))
            }

            val collectionNames = listOf(
                "memories", "workspace_apps", "workspace_windows", "projects",
                "tasks", "media_history", "action_logs", "library_items", "communication_settings"
            )
            collectionNames.forEach { collectionName ->
                val docs = userDoc(uid).collection(collectionName).get().await()
                val array = org.json.JSONArray()
                docs.documents.forEach { doc ->
                    array.put(
                        org.json.JSONObject()
                            .put("id", doc.id)
                            .put("data", jsonObjectFromMap(doc.data.orEmpty()))
                    )
                }
                root.put(collectionName, array)
            }

            val conversations = userDoc(uid).collection("conversations").get().await()
            val conversationArray = org.json.JSONArray()
            conversations.documents.forEach { conversation ->
                val item = org.json.JSONObject()
                    .put("id", conversation.id)
                    .put("data", jsonObjectFromMap(conversation.data.orEmpty()))
                val messages = conversation.reference.collection("messages").get().await()
                val messageArray = org.json.JSONArray()
                messages.documents.forEach { message ->
                    messageArray.put(
                        org.json.JSONObject()
                            .put("id", message.id)
                            .put("data", jsonObjectFromMap(message.data.orEmpty()))
                    )
                }
                item.put("messages", messageArray)
                conversationArray.put(item)
            }
            root.put("conversations", conversationArray)
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun jsonObjectFromMap(values: Map<String, Any?>): org.json.JSONObject =
        org.json.JSONObject().apply {
            values.forEach { (key, value) ->
                val normalizedKey = key.lowercase()
                if (
                    normalizedKey.contains("password") ||
                    normalizedKey.contains("secret") ||
                    normalizedKey.contains("token") ||
                    normalizedKey.contains("apikey") ||
                    normalizedKey.contains("api_key")
                ) return@forEach
                put(key, toExportJsonValue(value))
            }
        }

    private fun toExportJsonValue(value: Any?): Any? = when (value) {
        null -> org.json.JSONObject.NULL
        is String, is Number, is Boolean -> value
        is com.google.firebase.Timestamp -> value.toDate().toInstant().toString()
        is java.util.Date -> value.toInstant().toString()
        is Map<*, *> -> jsonObjectFromMap(value.entries.associate { it.key.toString() to it.value })
        is Iterable<*> -> org.json.JSONArray().apply { value.forEach { put(toExportJsonValue(it)) } }
        is Array<*> -> org.json.JSONArray().apply { value.forEach { put(toExportJsonValue(it)) } }
        else -> value.toString()
    }

}
