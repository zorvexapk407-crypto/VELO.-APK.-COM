package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class VeloExtendedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Velo.")

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "id_${System.currentTimeMillis()}" }
    }

    fun conversationIdFor(uidA: String, uidB: String): String {
        val pair = listOf(sanitizeId(uidA), sanitizeId(uidB)).sorted()
        return "${pair[0]}_${pair[1]}".take(120)
    }

    private fun <T> Flow<T>.logFirestoreError(
        op: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- Real-time streams ---

    fun observePublicStories(currentUserId: String): Flow<List<Story>> =
        db.collection("stories")
            .whereEqualTo("publicVisible", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filterNot { it.isExpired }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "stories?publicVisible=true", currentUserId)

    fun observeMyStories(userId: String): Flow<List<Story>> =
        db.collection("stories")
            .whereEqualTo("authorId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filterNot { it.isExpired }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "stories?authorId=$userId", userId)

    fun observeStoryLikes(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("story_likes")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreError(OperationType.LIST, "users/$userId/story_likes", userId)

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "conversations?participantIds=$userId", userId)

    fun observeMessages(conversationId: String, currentUserId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(sanitizeId(conversationId))
            .collection("messages")
            .whereArrayContains("participantIds", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .logFirestoreError(OperationType.LIST, "conversations/$conversationId/messages", currentUserId)

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> =
        db.collection("users").document(userId).collection("blocked_users")
            .snapshots()
            .map { snap ->
                snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "users/$userId/blocked_users", userId)

    fun observeProblemReports(userId: String): Flow<List<ProblemReport>> =
        db.collection("users").document(userId).collection("problem_reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ProblemReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "users/$userId/problem_reports", userId)

    // --- Stories ---

    suspend fun createStory(
        author: UserProfile,
        settings: UserSettings,
        mediaKey: String,
        mediaType: String,
        caption: String,
        edit: MediaEditOptions
    ): Result<String> = try {
        val uid = requireUserId()
        val storyRef = db.collection("stories").document()
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
        val isPublic = !author.privateAccount && settings.storyPrivacy != StoryPrivacy.NOBODY
        storyRef.set(
            mapOf(
                "authorId" to uid,
                "authorUsername" to author.username.ifBlank { "velo_creator" }.take(30),
                "authorDisplayName" to author.displayName.ifBlank { "Velo Creator" }.take(50),
                "authorAvatarKey" to author.avatarKey.ifBlank { "img_spark_kinetic_studio" }.take(500),
                "mediaKey" to mediaKey.ifBlank { "img_spark_neon_city" }.take(1000),
                "mediaType" to if (mediaType == "video") "video" else "photo",
                "caption" to caption.trim().take(240),
                "overlayText" to edit.overlayText.trim().take(120),
                "stickerEmoji" to edit.stickerEmoji.trim().take(40),
                "filterName" to edit.filter.wireValue,
                "brightness" to edit.brightness.toDouble().coerceIn(0.4, 1.6),
                "contrast" to edit.contrast.toDouble().coerceIn(0.4, 1.6),
                "saturation" to edit.saturation.toDouble().coerceIn(0.0, 2.2),
                "vignette" to edit.vignette,
                "softBlur" to edit.softBlur,
                "likesCount" to 0L,
                "publicVisible" to isPublic,
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(storyRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "stories")
        Result.failure(e)
    }

    suspend fun toggleStoryLike(story: Story, actor: UserProfile): Result<Boolean> = try {
        val uid = requireUserId()
        val storyId = sanitizeId(story.id)
        val edgeRef = db.collection("users").document(uid).collection("story_likes").document(storyId)
        val storyRef = db.collection("stories").document(storyId)
        val becameLiked = db.runTransaction { txn ->
            val storySnap = txn.get(storyRef)
            val edgeSnap = txn.get(edgeRef)
            if (!storySnap.exists()) return@runTransaction false
            val current = (storySnap.getLong("likesCount") ?: 0L).coerceAtLeast(0L)
            if (edgeSnap.exists()) {
                txn.delete(edgeRef)
                if (current > 0L) {
                    txn.update(storyRef, mapOf("likesCount" to current - 1L, "updatedAt" to FieldValue.serverTimestamp()))
                }
                false
            } else {
                txn.set(edgeRef, mapOf("userId" to uid, "postId" to storyId, "createdAt" to FieldValue.serverTimestamp()))
                txn.update(storyRef, mapOf("likesCount" to current + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                true
            }
        }.await()
        if (becameLiked && story.authorId != uid) {
            runCatching {
                db.collection("users").document(sanitizeId(story.authorId))
                    .collection("notifications").document()
                    .set(
                        mapOf(
                            "recipientId" to sanitizeId(story.authorId),
                            "actorId" to uid,
                            "actorUsername" to actor.username.ifBlank { "creator" }.take(30),
                            "actorDisplayName" to actor.displayName.ifBlank { "Creator" }.take(50),
                            "type" to "story_like",
                            "postId" to storyId,
                            "message" to "liked your story",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }
        Result.success(becameLiked)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "stories/${story.id}/like")
        Result.failure(e)
    }

    suspend fun deleteStory(storyId: String): Result<Unit> = runMutation(OperationType.DELETE, "stories/$storyId") {
        db.collection("stories").document(sanitizeId(storyId)).delete().await()
    }

    // --- Direct Messages / Inbox ---

    suspend fun sendChatMessage(
        sender: UserProfile,
        recipient: UserProfile,
        text: String,
        mediaKey: String = "",
        mediaType: String = "text",
        storyId: String = "",
        postId: String = ""
    ): Result<String> = try {
        val uid = requireUserId()
        val otherId = sanitizeId(recipient.userId)
        require(uid != otherId) { "You cannot message yourself" }
        val convId = conversationIdFor(uid, otherId)
        val convRef = db.collection("conversations").document(convId)
        val msgRef = convRef.collection("messages").document()
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty() || mediaKey.isNotBlank()) { "Message cannot be empty" }
        val participants = listOf(uid, otherId).sorted()
        val preview = when {
            mediaType == "photo" && cleanText.isBlank() -> "Sent a photo"
            mediaType == "video" && cleanText.isBlank() -> "Sent a video"
            mediaType == "story_reply" -> "Replied to story: ${cleanText.take(60)}"
            mediaType == "post_share" -> "Shared a post: ${cleanText.take(60)}"
            else -> cleanText.take(120)
        }

        val namesMap = mapOf(
            uid to sender.displayName.ifBlank { "Velo Creator" }.take(50),
            otherId to recipient.displayName.ifBlank { "Velo Creator" }.take(50)
        )
        val usernamesMap = mapOf(
            uid to sender.username.ifBlank { "creator" }.take(30),
            otherId to recipient.username.ifBlank { "creator" }.take(30)
        )
        val avatarsMap = mapOf(
            uid to sender.avatarKey.ifBlank { "img_spark_kinetic_studio" }.take(500),
            otherId to recipient.avatarKey.ifBlank { "img_spark_kinetic_studio" }.take(500)
        )

        db.runTransaction { txn ->
            val convSnap = txn.get(convRef)
            if (!convSnap.exists()) {
                txn.set(
                    convRef,
                    mapOf(
                        "participantIds" to participants,
                        "participantNames" to namesMap,
                        "participantUsernames" to usernamesMap,
                        "participantAvatars" to avatarsMap,
                        "lastMessageText" to preview.take(400),
                        "lastMessageSenderId" to uid,
                        "unreadBy" to listOf(otherId),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                txn.update(
                    convRef,
                    mapOf(
                        "participantNames" to namesMap,
                        "participantUsernames" to usernamesMap,
                        "participantAvatars" to avatarsMap,
                        "lastMessageText" to preview.take(400),
                        "lastMessageSenderId" to uid,
                        "unreadBy" to listOf(otherId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            txn.set(
                msgRef,
                mapOf(
                    "conversationId" to convId,
                    "senderId" to uid,
                    "recipientId" to otherId,
                    "participantIds" to participants,
                    "text" to cleanText,
                    "mediaKey" to mediaKey.trim().take(1000),
                    "mediaType" to mediaType.takeIf { it in setOf("text", "photo", "video", "story_reply", "post_share") }.orEmpty().ifBlank { "text" },
                    "storyId" to storyId.take(128),
                    "postId" to postId.take(128),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        runCatching {
            val notifType = if (mediaType == "story_reply") "story_reply" else "dm"
            db.collection("users").document(otherId)
                .collection("notifications").document()
                .set(
                    mapOf(
                        "recipientId" to otherId,
                        "actorId" to uid,
                        "actorUsername" to sender.username.ifBlank { "creator" }.take(30),
                        "actorDisplayName" to sender.displayName.ifBlank { "Creator" }.take(50),
                        "type" to notifType,
                        "postId" to (storyId.ifBlank { postId }).take(128),
                        "message" to preview.take(240),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
        Result.success(convId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "conversations/messages")
        Result.failure(e)
    }

    suspend fun markConversationRead(conversationId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/$conversationId/read") { uid ->
            val convRef = db.collection("conversations").document(sanitizeId(conversationId))
            db.runTransaction { txn ->
                val snap = txn.get(convRef)
                if (!snap.exists()) return@runTransaction null
                val unread = (snap.get("unreadBy") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                if (uid in unread) {
                    txn.update(
                        convRef,
                        mapOf(
                            "unreadBy" to unread.filterNot { it == uid },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }

    suspend fun deleteChatMessage(conversationId: String, messageId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "conversations/$conversationId/messages/$messageId") {
            db.collection("conversations").document(sanitizeId(conversationId))
                .collection("messages").document(sanitizeId(messageId))
                .delete().await()
        }

    // --- Safety: Blocked Users & Problem Reports ---

    suspend fun blockUser(target: UserProfile): Result<Unit> =
        runMutation(OperationType.CREATE, "blocked_users/${target.userId}") { uid ->
            val targetId = sanitizeId(target.userId)
            require(uid != targetId) { "Cannot block yourself" }
            db.collection("users").document(uid).collection("blocked_users").document(targetId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "targetUserId" to targetId,
                        "targetUsername" to target.username.ifBlank { "creator" }.take(30),
                        "targetDisplayName" to target.displayName.ifBlank { "Creator" }.take(50),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun unblockUser(targetUserId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "blocked_users/$targetUserId") { uid ->
            db.collection("users").document(uid).collection("blocked_users")
                .document(sanitizeId(targetUserId)).delete().await()
        }

    suspend fun submitProblemReport(category: String, description: String): Result<Unit> =
        runMutation(OperationType.CREATE, "problem_reports") { uid ->
            val cleanDesc = description.trim().take(600)
            require(cleanDesc.isNotEmpty()) { "Please describe the problem" }
            db.collection("users").document(uid).collection("problem_reports").document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.trim().ifBlank { "Bug" }.take(40),
                        "description" to cleanDesc,
                        "status" to "submitted",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    private suspend inline fun runMutation(
        op: OperationType,
        path: String,
        crossinline block: suspend (String) -> Unit
    ): Result<Unit> = try {
        val uid = requireUserId()
        block(uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
