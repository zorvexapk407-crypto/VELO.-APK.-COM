package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class VeloRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    val apiClient: VeloApiClient? = null
) {
    private val localFeedRevision = MutableStateFlow(0)
    private val localCommentsRevision = MutableStateFlow(0)
    private val localSettingsRevision = MutableStateFlow(0)

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        apiClient = VeloApiClient(
            config = VeloBackendConfig(context.applicationContext),
            auth = Firebase.auth,
            appContext = context.applicationContext
        )
    )

    fun refreshLocalBackend() {
        apiClient?.refreshStatusFromConfig()
        localFeedRevision.value += 1
        localCommentsRevision.value += 1
        localSettingsRevision.value += 1
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Velo.")

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "id_${System.currentTimeMillis()}" }
    }

    private fun makeUsernameFromUser(user: FirebaseUser): String {
        val seed = (user.displayName ?: user.email?.substringBefore("@") ?: "creator")
            .lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
        val suffix = user.uid.takeLast(4).lowercase().replace(Regex("[^a-z0-9]"), "x")
        val base = if (seed.length >= 3) seed.take(22) else "velo_user"
        return "${base}_$suffix".take(30)
    }

    // --- Real-time streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("profiles").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreError(OperationType.GET, "profiles/$userId", userId)

    fun observeAllProfiles(currentUserId: String): Flow<List<UserProfile>> =
        db.collection("profiles")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.followersCount }
            }
            .logFirestoreError(OperationType.LIST, "profiles", currentUserId)

    fun observeSettings(userId: String): Flow<UserSettings?> {
        val firestoreFlow = db.collection("user_settings").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreError(OperationType.GET, "user_settings/$userId", userId)

        val client = apiClient ?: return firestoreFlow
        return localSettingsRevision.flatMapLatest {
            if (!client.config.isLocalEnabled()) {
                firestoreFlow
            } else {
                flow {
                    val local = client.fetchSettings(LOCAL_SETTINGS_USER_ID)
                    if (local.isSuccess && local.getOrNull() != null) {
                        emit(local.getOrNull())
                    } else {
                        firestoreFlow.collect { emit(it) }
                    }
                }
            }
        }
    }

    fun observePublicPosts(currentUserId: String): Flow<List<Post>> {
        val firestoreFlow = db.collection("posts")
            .whereEqualTo("publicVisible", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { (it.createdAt?.seconds ?: 0L) }
            }
            .logFirestoreError(OperationType.LIST, "posts?publicVisible=true", currentUserId)

        val client = apiClient ?: return firestoreFlow
        return localFeedRevision.flatMapLatest {
            if (!client.config.isLocalEnabled()) {
                firestoreFlow
            } else {
                flow {
                    val local = client.fetchFeed(userId = currentUserId)
                    if (local.isSuccess) {
                        emit(local.getOrDefault(emptyList()))
                    } else {
                        firestoreFlow.collect { emit(it) }
                    }
                }
            }
        }
    }

    fun observeMyPosts(userId: String): Flow<List<Post>> =
        db.collection("posts")
            .whereEqualTo("authorId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<Post> { it.pinnedOnProfile }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .logFirestoreError(OperationType.LIST, "posts?authorId=$userId", userId)

    fun observeFollows(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("follows")
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.getString("followingId") ?: it.id }.toSet() }
            .logFirestoreError(OperationType.LIST, "users/$userId/follows", userId)

    fun observeLikes(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("likes")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreError(OperationType.LIST, "users/$userId/likes", userId)

    fun observeSaved(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("saved")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreError(OperationType.LIST, "users/$userId/saved", userId)

    fun observeReposts(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("reposts")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreError(OperationType.LIST, "users/$userId/reposts", userId)

    fun observeHiddenPosts(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("hidden_posts")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreError(OperationType.LIST, "users/$userId/hidden_posts", userId)

    fun observeSavedCollections(userId: String): Flow<List<SavedCollection>> =
        db.collection("users").document(userId).collection("saved_collections")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "users/$userId/saved_collections", userId)

    fun observeCommentReactions(userId: String): Flow<Map<String, String>> =
        db.collection("users").document(userId).collection("comment_reactions")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val r = doc.getString("reaction")
                    if (r != null) doc.id to r else null
                }.toMap()
            }
            .logFirestoreError(OperationType.LIST, "users/$userId/comment_reactions", userId)

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreError(OperationType.LIST, "users/$userId/notifications", userId)

    fun observeComments(postId: String, currentUserId: String): Flow<List<Comment>> {
        val firestoreFlow = db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreError(OperationType.LIST, "posts/$postId/comments", currentUserId)

        val client = apiClient ?: return firestoreFlow
        return localCommentsRevision.flatMapLatest {
            if (!client.config.isLocalEnabled()) {
                firestoreFlow
            } else {
                flow {
                    val local = client.fetchComments(postId)
                    if (local.isSuccess) {
                        emit(local.getOrDefault(emptyList()))
                    } else {
                        firestoreFlow.collect { emit(it) }
                    }
                }
            }
        }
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

    // --- Init ---

    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val profileRef = db.collection("profiles").document(uid)
            if (!profileRef.get().await().exists()) {
                val username = makeUsernameFromUser(user)
                val displayName = (user.displayName ?: "Velo Creator").trim().take(50).ifBlank { "Velo Creator" }
                profileRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to username,
                        "displayName" to displayName,
                        "bio" to "Creating Sparks, Videos & Photos on Velo.",
                        "avatarKey" to "img_spark_kinetic_studio",
                        "coverKey" to "img_photo_midnight_horizon",
                        "onlineStatus" to true,
                        "privateAccount" to false,
                        "discoverable" to true,
                        "followersCount" to 0L,
                        "followingCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            ensureSettingsDocExists(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "profiles/$uid")
            Result.failure(e)
        }
    }

    // --- Notifications helper ---

    private suspend fun sendNotification(
        recipientId: String,
        actor: UserProfile,
        type: String,
        postId: String,
        message: String
    ) {
        if (recipientId.isBlank() || recipientId == actor.userId) return
        try {
            val ref = db.collection("users").document(sanitizeId(recipientId))
                .collection("notifications").document()
            ref.set(
                mapOf(
                    "recipientId" to sanitizeId(recipientId),
                    "actorId" to actor.userId,
                    "actorUsername" to actor.username.ifBlank { "creator" }.take(30),
                    "actorDisplayName" to actor.displayName.ifBlank { "Creator" }.take(50),
                    "type" to type,
                    "postId" to postId.take(128),
                    "message" to message.take(240),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking notification write
        }
    }

    suspend fun markAllNotificationsRead(userId: String, unreadIds: List<String>): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (uid != userId || unreadIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unreadIds.take(40).forEach { id ->
                val ref = db.collection("users").document(uid).collection("notifications").document(id)
                batch.update(ref, mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications")
            Result.failure(e)
        }
    }

    // --- Profile & Settings Mutations ---

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarKey: String,
        coverKey: String = "img_photo_midnight_horizon",
        pronouns: String = "",
        category: String = "",
        website: String = "",
        location: String = "",
        dateOfBirth: String = "",
        gender: String = "",
        socialYoutube: String = "",
        socialInstagram: String = "",
        socialTiktok: String = "",
        socialX: String = ""
    ): Result<Unit> = runMutation(OperationType.UPDATE, "profiles") { uid ->
        val cleanDisplay = displayName.trim().take(50).ifBlank { "Velo Creator" }
        val cleanUsername = username.trim().lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_").trim('_').take(30)
            .ifBlank { "velo_user" }
            .let { if (it.length < 3) "${it}_velo" else it }
        val cleanBio = bio.trim().take(220)

        val currentDoc = db.collection("profiles").document(uid).get().await()
        val currentUsername = currentDoc.getString("username").orEmpty()
        if (!cleanUsername.equals(currentUsername, ignoreCase = true)) {
            val taken = runCatching {
                db.collection("profiles")
                    .whereEqualTo("discoverable", true)
                    .get().await()
                    .documents
                    .any {
                        it.id != uid &&
                            it.getString("username")?.equals(cleanUsername, ignoreCase = true) == true
                    }
            }.getOrDefault(false)
            if (taken) {
                throw IllegalArgumentException("Username @$cleanUsername is already taken")
            }
        }

        val safeAvatar = avatarKey.trim().ifBlank { "img_spark_kinetic_studio" }.take(500)
        val safeCover = coverKey.trim().ifBlank { "img_photo_midnight_horizon" }.take(500)

        db.collection("profiles").document(uid).update(
            mapOf(
                "displayName" to cleanDisplay,
                "username" to cleanUsername,
                "bio" to cleanBio,
                "avatarKey" to safeAvatar,
                "coverKey" to safeCover,
                "pronouns" to pronouns.trim().take(40),
                "category" to category.trim().take(60),
                "website" to website.trim().take(200),
                "location" to location.trim().take(100),
                "dateOfBirth" to dateOfBirth.trim().take(30),
                "gender" to gender.trim().take(40),
                "socialYoutube" to socialYoutube.trim().take(150),
                "socialInstagram" to socialInstagram.trim().take(150),
                "socialTiktok" to socialTiktok.trim().take(150),
                "socialX" to socialX.trim().take(150),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        runCatching {
            val myPosts = db.collection("posts").whereEqualTo("authorId", uid).get().await()
            if (!myPosts.isEmpty) {
                myPosts.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "authorDisplayName" to cleanDisplay,
                                "authorUsername" to cleanUsername,
                                "authorAvatarKey" to safeAvatar,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
        }
    }

    suspend fun setPrivateAccount(privateAccount: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "profiles/privacy") { uid ->
            db.collection("profiles").document(uid).update(
                mapOf("privateAccount" to privateAccount, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            runCatching {
                val myPosts = db.collection("posts").whereEqualTo("authorId", uid).get().await()
                if (!myPosts.isEmpty) {
                    myPosts.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { doc ->
                            batch.update(
                                doc.reference,
                                mapOf(
                                    "authorPrivate" to privateAccount,
                                    "publicVisible" to !privateAccount,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        batch.commit().await()
                    }
                }
            }
        }

    private suspend fun ensureSettingsDocExists(uid: String) {
        val ref = db.collection("user_settings").document(uid)
        if (!ref.get().await().exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "dataSaver" to false,
                    "hdUpload" to true,
                    "notifyLikes" to true,
                    "notifyComments" to true,
                    "notifyFollows" to true,
                    "whoCanDm" to DmPrivacy.EVERYONE.wireValue,
                    "whoCanComment" to CommentPrivacy.EVERYONE.wireValue,
                    "whoCanViewStories" to StoryPrivacy.EVERYONE.wireValue,
                    "showActivityStatus" to true,
                    "hideLikeCountsDefault" to false,
                    "themeMode" to ThemeMode.OBSIDIAN.wireValue,
                    "languageCode" to LanguageMode.ENGLISH.wireValue,
                    "autoplayVideos" to true,
                    "reduceMotion" to false,
                    "captionsDefault" to false,
                    "notifyMasterMute" to false,
                    "notifyDms" to true,
                    "notifyStoryReplies" to true,
                    "notifyMentions" to true,
                    "twoFactorEnabled" to false,
                    "loginAlerts" to true,
                    "saveOriginalPosts" to false,
                    "allowSparksRemix" to true,
                    "mutedWords" to emptyList<String>(),
                    "restrictedUserIds" to emptyList<String>(),
                    "accountDeactivated" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateWhoCanComment(privacy: CommentPrivacy): Result<Unit> =
        runMutation(OperationType.UPDATE, "user_settings/whoCanComment") { uid ->
            ensureSettingsDocExists(uid)
            db.collection("user_settings").document(uid).update(
                mapOf("whoCanComment" to privacy.wireValue, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            runCatching {
                val myPosts = db.collection("posts").whereEqualTo("authorId", uid).get().await()
                if (!myPosts.isEmpty) {
                    myPosts.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { doc ->
                            batch.update(
                                doc.reference,
                                mapOf("authorWhoCanComment" to privacy.wireValue, "updatedAt" to FieldValue.serverTimestamp())
                            )
                        }
                        batch.commit().await()
                    }
                }
            }
        }

    suspend fun updateSettingField(field: String, value: Any): Result<SettingSyncResult> {
        return try {
            val uid = requireUserId()
            val client = apiClient
            var localError: String? = null
            if (client != null && client.config.isLocalEnabled()) {
                val localRes = client.updateSettings(LOCAL_SETTINGS_USER_ID, mapOf(field to value))
                if (localRes.isSuccess) {
                    localSettingsRevision.value += 1
                    return Result.success(SettingSyncResult(savedToLocal = true))
                } else {
                    val err = localRes.exceptionOrNull()
                    localError = err?.localizedMessage?.ifBlank { null }
                        ?: err?.javaClass?.simpleName
                        ?: "Unknown error"
                }
            }
            ensureSettingsDocExists(uid)
            db.collection("user_settings").document(uid).update(
                mapOf(field to value, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (field == "showActivityStatus" && value is Boolean) {
                db.collection("profiles").document(uid).update(
                    mapOf("onlineStatus" to value, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(
                SettingSyncResult(
                    savedToLocal = false,
                    localError = localError,
                    fallbackSaved = localError != null
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "user_settings/$field")
            Result.failure(e)
        }
    }

    suspend fun resetPreferences(): Result<Unit> =
        runMutation(OperationType.UPDATE, "user_settings/reset") { uid ->
            ensureSettingsDocExists(uid)
            db.collection("user_settings").document(uid).update(
                mapOf(
                    "dataSaver" to false,
                    "hdUpload" to true,
                    "notifyLikes" to true,
                    "notifyComments" to true,
                    "notifyFollows" to true,
                    "whoCanDm" to DmPrivacy.EVERYONE.wireValue,
                    "whoCanComment" to CommentPrivacy.EVERYONE.wireValue,
                    "whoCanViewStories" to StoryPrivacy.EVERYONE.wireValue,
                    "showActivityStatus" to true,
                    "hideLikeCountsDefault" to false,
                    "themeMode" to ThemeMode.OBSIDIAN.wireValue,
                    "languageCode" to LanguageMode.ENGLISH.wireValue,
                    "autoplayVideos" to true,
                    "reduceMotion" to false,
                    "captionsDefault" to false,
                    "notifyMasterMute" to false,
                    "notifyDms" to true,
                    "notifyStoryReplies" to true,
                    "notifyMentions" to true,
                    "twoFactorEnabled" to false,
                    "loginAlerts" to true,
                    "saveOriginalPosts" to false,
                    "allowSparksRemix" to true,
                    "mutedWords" to emptyList<String>(),
                    "restrictedUserIds" to emptyList<String>(),
                    "accountDeactivated" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Posts & Duet/Remix ---

    suspend fun createPost(
        author: UserProfile,
        settings: UserSettings,
        postType: PostType,
        caption: String,
        mediaKey: String,
        durationSec: Long,
        sound: SoundTrack = VeloSoundCatalog.first(),
        allowComments: Boolean = true,
        allowDuet: Boolean = true,
        duetOfPost: Post? = null,
        duetLayout: DuetLayout? = null,
        duetFilter: DuetFilter? = null,
        editOptions: MediaEditOptions = MediaEditOptions()
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(500)
            val tags = Regex("#([a-zA-Z0-9_]+)")
                .findAll(cleanCaption)
                .map { it.groupValues[1].lowercase().take(24) }
                .distinct()
                .take(10)
                .toList()

            var resolvedMediaKey = mediaKey.ifBlank { "img_photo_midnight_horizon" }.take(1000)
            val client = apiClient
            if (client != null && client.config.isLocalEnabled()) {
                val uploadRes = client.uploadMedia(resolvedMediaKey, postType.wireValue)
                if (uploadRes.isSuccess) {
                    resolvedMediaKey = uploadRes.getOrDefault(resolvedMediaKey)
                }
                val localPayload = mapOf(
                    "authorId" to uid,
                    "authorUsername" to author.username.ifBlank { "velo_creator" }.take(30),
                    "authorDisplayName" to author.displayName.ifBlank { "Velo Creator" }.take(50),
                    "authorAvatarKey" to author.avatarKey.ifBlank { "img_spark_kinetic_studio" }.take(500),
                    "postType" to postType.wireValue,
                    "caption" to cleanCaption,
                    "mediaKey" to resolvedMediaKey,
                    "mediaQuality" to if (settings.hdUpload) "HD" else "SD",
                    "mediaFilter" to editOptions.filter.wireValue,
                    "brightness" to editOptions.brightness.toDouble().coerceIn(0.4, 1.6),
                    "contrast" to editOptions.contrast.toDouble().coerceIn(0.4, 1.6),
                    "saturation" to editOptions.saturation.toDouble().coerceIn(0.0, 2.2),
                    "vignette" to editOptions.vignette,
                    "softBlur" to editOptions.softBlur,
                    "overlayText" to editOptions.overlayText.trim().take(120),
                    "stickerEmoji" to editOptions.stickerEmoji.trim().take(40),
                    "locationTag" to editOptions.locationTag.trim().take(80),
                    "hashtags" to tags,
                    "durationSec" to durationSec.coerceIn(0L, 36000L),
                    "publicVisible" to !author.privateAccount,
                    "allowComments" to allowComments,
                    "allowDuet" to (allowDuet && settings.allowSparksRemix),
                    "soundId" to sound.id.take(80),
                    "soundTitle" to sound.title.take(80)
                )
                val localCreateRes = client.createPost(localPayload)
                if (localCreateRes.isSuccess) {
                    localFeedRevision.value += 1
                    return Result.success(localCreateRes.getOrThrow())
                }
            }

            val postRef = db.collection("posts").document()
            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to author.username.ifBlank { "velo_creator" }.take(30),
                "authorDisplayName" to author.displayName.ifBlank { "Velo Creator" }.take(50),
                "authorAvatarKey" to author.avatarKey.ifBlank { "img_spark_kinetic_studio" }.take(500),
                "authorPrivate" to author.privateAccount,
                "postType" to postType.wireValue,
                "caption" to cleanCaption,
                "mediaKey" to resolvedMediaKey,
                "mediaQuality" to if (settings.hdUpload) "HD" else "SD",
                "mediaFilter" to editOptions.filter.wireValue,
                "brightness" to editOptions.brightness.toDouble().coerceIn(0.4, 1.6),
                "contrast" to editOptions.contrast.toDouble().coerceIn(0.4, 1.6),
                "saturation" to editOptions.saturation.toDouble().coerceIn(0.0, 2.2),
                "vignette" to editOptions.vignette,
                "softBlur" to editOptions.softBlur,
                "overlayText" to editOptions.overlayText.trim().take(120),
                "stickerEmoji" to editOptions.stickerEmoji.trim().take(40),
                "locationTag" to editOptions.locationTag.trim().take(80),
                "hashtags" to tags,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "durationSec" to durationSec.coerceIn(0L, 36000L),
                "publicVisible" to !author.privateAccount,
                "allowComments" to allowComments,
                "hideLikeCount" to settings.hideLikeCountsDefault,
                "pinnedOnProfile" to false,
                "allowDuet" to (allowDuet && settings.allowSparksRemix),
                "duetOfPostId" to (duetOfPost?.id ?: "").take(128),
                "duetOfUsername" to (duetOfPost?.authorUsername ?: "").take(30),
                "duetLayout" to (duetLayout?.wireValue ?: ""),
                "duetFilter" to (duetFilter?.wireValue ?: ""),
                "soundId" to sound.id.take(80),
                "soundTitle" to sound.title.take(80),
                "repostsCount" to 0L,
                "sharesCount" to 0L,
                "viewsCount" to 0L,
                "authorWhoCanComment" to settings.commentPrivacy.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            postRef.set(payload).await()

            if (duetOfPost != null) {
                sendNotification(
                    recipientId = duetOfPost.authorId,
                    actor = author,
                    type = "duet",
                    postId = postRef.id,
                    message = "created a Duet with your ${duetOfPost.type.label}"
                )
            }
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    suspend fun seedStarterShowcase(author: UserProfile, settings: UserSettings): Result<Unit> =
        runMutation(OperationType.WRITE, "posts/seed") { uid ->
            val quality = if (settings.hdUpload) "HD" else "SD"
            val batch = db.batch()
            data class Sample(
                val type: PostType,
                val caption: String,
                val mediaKey: String,
                val tags: List<String>,
                val duration: Long,
                val sound: SoundTrack
            )
            val samples = listOf(
                Sample(PostType.SPARK, "Midnight rain reflection loop in Shibuya #neon #spark #velo", "img_spark_neon_city", listOf("neon", "spark", "velo"), 19L, VeloSoundCatalog[2]),
                Sample(PostType.SPARK, "Refraction study inside concrete studio #glass #minimal #indigo", "img_spark_kinetic_studio", listOf("glass", "minimal", "indigo"), 28L, VeloSoundCatalog[1]),
                Sample(PostType.VIDEO, "Live modular synth session — full midnight set #synth #audio #studio", "img_video_synth_stage", listOf("synth", "audio", "studio"), 412L, VeloSoundCatalog[0]),
                Sample(PostType.PHOTO, "Alpine observatory glowing above the clouds #nightsky #architecture #photo", "img_photo_midnight_horizon", listOf("nightsky", "architecture", "photo"), 0L, VeloSoundCatalog[3])
            )
            samples.forEach { sample ->
                val ref = db.collection("posts").document()
                batch.set(
                    ref,
                    mapOf(
                        "authorId" to uid,
                        "authorUsername" to author.username.ifBlank { "velo_creator" }.take(30),
                        "authorDisplayName" to author.displayName.ifBlank { "Velo Creator" }.take(50),
                        "authorAvatarKey" to author.avatarKey.ifBlank { "img_spark_kinetic_studio" }.take(500),
                        "authorPrivate" to author.privateAccount,
                        "postType" to sample.type.wireValue,
                        "caption" to sample.caption,
                        "mediaKey" to sample.mediaKey,
                        "mediaQuality" to quality,
                        "hashtags" to sample.tags,
                        "likesCount" to 0L,
                        "commentsCount" to 0L,
                        "durationSec" to sample.duration,
                        "publicVisible" to !author.privateAccount,
                        "allowComments" to true,
                        "hideLikeCount" to false,
                        "pinnedOnProfile" to false,
                        "allowDuet" to true,
                        "duetOfPostId" to "",
                        "duetOfUsername" to "",
                        "duetLayout" to "",
                        "duetFilter" to "",
                        "soundId" to sample.sound.id,
                        "soundTitle" to sample.sound.title,
                        "repostsCount" to 0L,
                        "sharesCount" to 0L,
                        "viewsCount" to 0L,
                        "authorWhoCanComment" to settings.commentPrivacy.wireValue,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun updatePostManagement(
        postId: String,
        caption: String,
        allowComments: Boolean,
        hideLikeCount: Boolean,
        pinnedOnProfile: Boolean,
        allowDuet: Boolean
    ): Result<Unit> = runMutation(OperationType.UPDATE, "posts/$postId") {
        val cleanCaption = caption.trim().take(500)
        val tags = Regex("#([a-zA-Z0-9_]+)")
            .findAll(cleanCaption)
            .map { it.groupValues[1].lowercase().take(24) }
            .distinct()
            .take(10)
            .toList()
        db.collection("posts").document(postId).update(
            mapOf(
                "caption" to cleanCaption,
                "hashtags" to tags,
                "allowComments" to allowComments,
                "hideLikeCount" to hideLikeCount,
                "pinnedOnProfile" to pinnedOnProfile,
                "allowDuet" to allowDuet,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deletePost(postId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "posts/$postId") {
            db.collection("posts").document(postId).delete().await()
        }

    // --- Social Interactions ---

    suspend fun toggleLike(post: Post, actor: UserProfile, currentlyLiked: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "likes/${post.id}") { uid ->
            val postId = sanitizeId(post.id)
            val client = apiClient
            if (client != null && client.config.isLocalEnabled()) {
                val localRes = client.toggleLike(postId, uid, currentlyLiked)
                if (localRes.isSuccess) {
                    localFeedRevision.value += 1
                    return@runMutation
                }
            }
            val edgeRef = db.collection("users").document(uid).collection("likes").document(postId)
            val postRef = db.collection("posts").document(postId)
            val becameLiked = db.runTransaction { txn ->
                val postSnap = txn.get(postRef)
                val edgeSnap = txn.get(edgeRef)
                if (!postSnap.exists()) return@runTransaction false
                val currentLikes = (postSnap.getLong("likesCount") ?: 0L).coerceAtLeast(0L)
                if (edgeSnap.exists()) {
                    txn.delete(edgeRef)
                    if (currentLikes > 0L) {
                        txn.update(postRef, mapOf("likesCount" to currentLikes - 1L, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    false
                } else {
                    txn.set(edgeRef, mapOf("userId" to uid, "postId" to postId, "createdAt" to FieldValue.serverTimestamp()))
                    txn.update(postRef, mapOf("likesCount" to currentLikes + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                    true
                }
            }.await()
            if (becameLiked) {
                sendNotification(post.authorId, actor, "like", postId, "liked your ${post.type.label}")
            }
        }

    suspend fun toggleSave(postId: String, currentlySaved: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "saved/$postId") { uid ->
            val cleanId = sanitizeId(postId)
            val ref = db.collection("users").document(uid).collection("saved").document(cleanId)
            if (currentlySaved) ref.delete().await()
            else ref.set(mapOf("userId" to uid, "postId" to cleanId, "createdAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun toggleRepost(post: Post, actor: UserProfile, currentlyReposted: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "reposts/${post.id}") { uid ->
            val postId = sanitizeId(post.id)
            val ref = db.collection("users").document(uid).collection("reposts").document(postId)
            val postRef = db.collection("posts").document(postId)
            val becameReposted = db.runTransaction { txn ->
                val postSnap = txn.get(postRef)
                val edgeSnap = txn.get(ref)
                if (!postSnap.exists()) return@runTransaction false
                val current = (postSnap.getLong("repostsCount") ?: 0L).coerceAtLeast(0L)
                if (edgeSnap.exists()) {
                    txn.delete(ref)
                    if (current > 0L) {
                        txn.update(postRef, mapOf("repostsCount" to current - 1L, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    false
                } else {
                    txn.set(ref, mapOf("userId" to uid, "postId" to postId, "createdAt" to FieldValue.serverTimestamp()))
                    txn.update(postRef, mapOf("repostsCount" to current + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                    true
                }
            }.await()
            if (becameReposted) {
                sendNotification(post.authorId, actor, "repost", postId, "reposted your ${post.type.label}")
            }
        }

    suspend fun hidePost(postId: String): Result<Unit> =
        runMutation(OperationType.CREATE, "hidden_posts/$postId") { uid ->
            val cleanId = sanitizeId(postId)
            db.collection("users").document(uid).collection("hidden_posts").document(cleanId)
                .set(mapOf("userId" to uid, "postId" to cleanId, "createdAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun incrementShareCount(post: Post): Result<Unit> =
        runMutation(OperationType.UPDATE, "posts/${post.id}/shares") {
            val postRef = db.collection("posts").document(sanitizeId(post.id))
            db.runTransaction { txn ->
                val snap = txn.get(postRef)
                if (!snap.exists()) return@runTransaction null
                val current = (snap.getLong("sharesCount") ?: 0L).coerceAtLeast(0L)
                txn.update(postRef, mapOf("sharesCount" to current + 1L, "updatedAt" to FieldValue.serverTimestamp()))
            }.await()
        }

    suspend fun incrementViewCount(postId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "posts/$postId/views") {
            val postRef = db.collection("posts").document(sanitizeId(postId))
            db.runTransaction { txn ->
                val snap = txn.get(postRef)
                if (!snap.exists()) return@runTransaction null
                val current = (snap.getLong("viewsCount") ?: 0L).coerceAtLeast(0L)
                txn.update(postRef, mapOf("viewsCount" to current + 1L, "updatedAt" to FieldValue.serverTimestamp()))
            }.await()
        }

    suspend fun sendPostToDm(recipient: UserProfile, post: Post, note: String): Result<Unit> =
        runMutation(OperationType.CREATE, "dm_messages") { uid ->
            val msgRef = db.collection("users").document(uid).collection("dm_messages").document()
            msgRef.set(
                mapOf(
                    "senderId" to uid,
                    "recipientId" to sanitizeId(recipient.userId),
                    "recipientUsername" to recipient.username.ifBlank { "creator" }.take(30),
                    "postId" to sanitizeId(post.id),
                    "note" to note.trim().take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> =
        runMutation(OperationType.CREATE, "reports") { uid ->
            val ref = db.collection("reports").document()
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to sanitizeId(targetId),
                    "reason" to reason.trim().ifBlank { "Inappropriate content" }.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Bookmark Collections ---

    suspend fun createCollection(name: String, initialPostId: String? = null): Result<Unit> =
        runMutation(OperationType.CREATE, "saved_collections") { uid ->
            val cleanName = name.trim().take(40).ifBlank { "Favorites" }
            val ref = db.collection("users").document(uid).collection("saved_collections").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "postIds" to listOfNotNull(initialPostId?.let { sanitizeId(it) }),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (initialPostId != null) {
                val cleanPostId = sanitizeId(initialPostId)
                db.collection("users").document(uid).collection("saved").document(cleanPostId)
                    .set(mapOf("userId" to uid, "postId" to cleanPostId, "createdAt" to FieldValue.serverTimestamp()))
                    .await()
            }
        }

    suspend fun togglePostInCollection(collection: SavedCollection, postId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "saved_collections/${collection.id}") { uid ->
            val cleanPostId = sanitizeId(postId)
            val updated = if (collection.postIds.contains(cleanPostId)) {
                collection.postIds - cleanPostId
            } else {
                (collection.postIds + cleanPostId).take(50)
            }
            db.collection("users").document(uid).collection("saved_collections").document(collection.id)
                .update(mapOf("postIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            if (!collection.postIds.contains(cleanPostId)) {
                db.collection("users").document(uid).collection("saved").document(cleanPostId)
                    .set(mapOf("userId" to uid, "postId" to cleanPostId, "createdAt" to FieldValue.serverTimestamp()))
                    .await()
            }
        }

    // --- Follows ---

    suspend fun toggleFollow(
        me: UserProfile,
        target: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> = runMutation(OperationType.WRITE, "follows/${target.userId}") { uid ->
        if (uid == target.userId) return@runMutation
        val targetId = sanitizeId(target.userId)
        val client = apiClient
        if (client != null && client.config.isLocalEnabled()) {
            val localRes = client.toggleFollow(uid, targetId, target.username.ifBlank { "creator" }.take(30), currentlyFollowing)
            if (localRes.isSuccess) {
                localFeedRevision.value += 1
                return@runMutation
            }
        }
        val edgeRef = db.collection("users").document(uid).collection("follows").document(targetId)
        val myRef = db.collection("profiles").document(uid)
        val targetRef = db.collection("profiles").document(targetId)
        val becameFollowing = db.runTransaction { txn ->
            val edgeSnap = txn.get(edgeRef)
            val mySnap = txn.get(myRef)
            val targetSnap = txn.get(targetRef)
            val myFollowing = (mySnap.getLong("followingCount") ?: 0L).coerceAtLeast(0L)
            val targetFollowers = (targetSnap.getLong("followersCount") ?: 0L).coerceAtLeast(0L)
            if (edgeSnap.exists()) {
                txn.delete(edgeRef)
                if (mySnap.exists() && myFollowing > 0L) {
                    txn.update(myRef, mapOf("followingCount" to myFollowing - 1L, "updatedAt" to FieldValue.serverTimestamp()))
                }
                if (targetSnap.exists() && targetFollowers > 0L) {
                    txn.update(targetRef, mapOf("followersCount" to targetFollowers - 1L, "updatedAt" to FieldValue.serverTimestamp()))
                }
                false
            } else {
                txn.set(
                    edgeRef,
                    mapOf(
                        "followerId" to uid,
                        "followingId" to targetId,
                        "targetUsername" to target.username.ifBlank { "creator" }.take(30),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (mySnap.exists()) {
                    txn.update(myRef, mapOf("followingCount" to myFollowing + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                }
                if (targetSnap.exists()) {
                    txn.update(targetRef, mapOf("followersCount" to targetFollowers + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                }
                true
            }
        }.await()
        if (becameFollowing) {
            sendNotification(targetId, me, "follow", "", "started following you")
        }
    }

    // --- Full Threaded Comments System ---

    suspend fun addComment(
        post: Post,
        author: UserProfile,
        text: String,
        parentCommentId: String = "",
        replyToUsername: String = "",
        stickerTag: String = ""
    ): Result<Unit> = runMutation(OperationType.CREATE, "posts/${post.id}/comments") { uid ->
        val cleanText = text.trim().take(400).ifBlank { if (stickerTag.isNotBlank()) "[$stickerTag]" else "" }
        require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
        val postId = sanitizeId(post.id)
        val client = apiClient
        if (client != null && client.config.isLocalEnabled()) {
            val localRes = client.addComment(
                postId,
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorUsername" to author.username.ifBlank { "creator" }.take(30),
                    "authorDisplayName" to author.displayName.ifBlank { "Creator" }.take(50),
                    "text" to cleanText,
                    "parentCommentId" to parentCommentId.take(128),
                    "replyToUsername" to replyToUsername.take(30),
                    "stickerTag" to stickerTag.take(40)
                )
            )
            if (localRes.isSuccess) {
                localCommentsRevision.value += 1
                return@runMutation
            }
        }
        val commentRef = db.collection("posts").document(postId).collection("comments").document()
        val postRef = db.collection("posts").document(postId)
        db.runTransaction { txn ->
            val postSnap = txn.get(postRef)
            val currentCount = (postSnap.getLong("commentsCount") ?: 0L).coerceAtLeast(0L)
            txn.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorUsername" to author.username.ifBlank { "creator" }.take(30),
                    "authorDisplayName" to author.displayName.ifBlank { "Creator" }.take(50),
                    "postAuthorId" to post.authorId,
                    "text" to cleanText,
                    "parentCommentId" to parentCommentId.take(128),
                    "replyToUsername" to replyToUsername.take(30),
                    "stickerTag" to stickerTag.take(40),
                    "pinned" to false,
                    "edited" to false,
                    "likesCount" to 0L,
                    "laughCount" to 0L,
                    "wowCount" to 0L,
                    "sadCount" to 0L,
                    "fireCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (postSnap.exists()) {
                txn.update(
                    postRef,
                    mapOf("commentsCount" to currentCount + 1L, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
        }.await()

        val notifType = if (parentCommentId.isNotBlank()) "reply" else if (cleanText.contains("@")) "mention" else "comment"
        sendNotification(
            recipientId = post.authorId,
            actor = author,
            type = notifType,
            postId = postId,
            message = if (parentCommentId.isNotBlank()) "replied: ${cleanText.take(60)}" else "commented: ${cleanText.take(60)}"
        )
    }

    suspend fun editComment(postId: String, commentId: String, newText: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "posts/$postId/comments/$commentId") {
            val clean = newText.trim().take(400)
            require(clean.isNotEmpty()) { "Comment cannot be empty" }
            db.collection("posts").document(sanitizeId(postId)).collection("comments")
                .document(sanitizeId(commentId))
                .update(mapOf("text" to clean, "edited" to true))
                .await()
        }

    suspend fun pinComment(postId: String, commentId: String, pinned: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "posts/$postId/comments/$commentId/pin") {
            db.collection("posts").document(sanitizeId(postId)).collection("comments")
                .document(sanitizeId(commentId))
                .update(mapOf("pinned" to pinned))
                .await()
        }

    suspend fun deleteComment(post: Post, commentId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "posts/${post.id}/comments/$commentId") {
            val postId = sanitizeId(post.id)
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document(sanitizeId(commentId))
            db.runTransaction { txn ->
                val postSnap = txn.get(postRef)
                val commentSnap = txn.get(commentRef)
                if (commentSnap.exists()) {
                    txn.delete(commentRef)
                    val currentCount = (postSnap.getLong("commentsCount") ?: 0L).coerceAtLeast(0L)
                    if (postSnap.exists() && currentCount > 0L) {
                        txn.update(
                            postRef,
                            mapOf("commentsCount" to currentCount - 1L, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                }
            }.await()
        }

    suspend fun toggleCommentReaction(
        comment: Comment,
        selected: CommentReaction,
        previousReactionWire: String?
    ): Result<Unit> = runMutation(OperationType.WRITE, "comment_reactions/${comment.id}") { uid ->
        val postId = sanitizeId(comment.postId)
        val commentId = sanitizeId(comment.id)
        val edgeRef = db.collection("users").document(uid).collection("comment_reactions").document(commentId)
        val commentRef = db.collection("posts").document(postId).collection("comments").document(commentId)
        db.runTransaction { txn ->
            val commentSnap = txn.get(commentRef)
            if (!commentSnap.exists()) return@runTransaction null
            val edgeSnap = txn.get(edgeRef)
            val prev = CommentReaction.fromWire(edgeSnap.getString("reaction"))
            val updates = mutableMapOf<String, Any>()

            if (prev == selected) {
                txn.delete(edgeRef)
                val cur = (commentSnap.getLong(selected.fieldName) ?: 0L).coerceAtLeast(0L)
                updates[selected.fieldName] = (cur - 1L).coerceAtLeast(0L)
            } else {
                if (prev != null) {
                    val prevCur = (commentSnap.getLong(prev.fieldName) ?: 0L).coerceAtLeast(0L)
                    updates[prev.fieldName] = (prevCur - 1L).coerceAtLeast(0L)
                }
                val newCur = (commentSnap.getLong(selected.fieldName) ?: 0L).coerceAtLeast(0L)
                updates[selected.fieldName] = newCur + 1L
                txn.set(
                    edgeRef,
                    mapOf(
                        "userId" to uid,
                        "commentId" to commentId,
                        "postId" to postId,
                        "reaction" to selected.wireValue,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (updates.isNotEmpty()) {
                txn.update(commentRef, updates)
            }
        }.await()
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
