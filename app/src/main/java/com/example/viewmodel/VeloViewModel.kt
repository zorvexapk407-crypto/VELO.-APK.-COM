package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdType
import com.example.data.AppGlobalConfig
import com.example.data.AppNotification
import com.example.data.BackendMode
import com.example.data.BackendStatus
import com.example.data.BlockedUser
import com.example.data.NameAnimationStyle
import com.example.data.ResolvedBackendConfig
import com.example.data.SettingSyncResult
import com.example.data.ChatMessage
import com.example.data.Comment
import com.example.data.CommentPrivacy
import com.example.data.CommentReaction
import com.example.data.Conversation
import com.example.data.DmPrivacy
import com.example.data.DuetFilter
import com.example.data.DuetLayout
import com.example.data.LanguageMode
import com.example.data.MediaEditOptions
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ProblemReport
import com.example.data.SavedCollection
import com.example.data.SoundTrack
import com.example.data.Story
import com.example.data.StoryPrivacy
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.data.VELO_ADMIN_EMAIL
import com.example.data.VeloAd
import com.example.data.VeloAdminRepository
import com.example.data.VeloExtendedRepository
import com.example.data.VeloRepository
import com.example.data.VeloSoundCatalog
import com.example.data.VerificationPlan
import com.example.data.VerifiedCountry
import com.example.data.VerificationRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeFeedTab(val label: String) { FOR_YOU("For You"), FOLLOWING("Following") }
enum class HomeFilter(val label: String) { ALL("All"), PHOTOS("Photos"), VIDEOS("Videos") }
enum class SparksFeedTab(val label: String) { FOR_YOU("For You"), FOLLOWING("Following") }
enum class ProfileContentTab(val label: String) { SPARKS("Sparks"), VIDEOS("Videos"), PHOTOS("Photos"), SAVED("Saved"), REPOSTS("Reposts") }

data class StoryAuthorGroup(
    val authorId: String,
    val authorUsername: String,
    val authorDisplayName: String,
    val authorAvatarKey: String,
    val stories: List<Story>
)

data class SettingsSyncBanner(
    val message: String,
    val isError: Boolean
)

data class VeloUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: UserProfile? = null,
    val settings: UserSettings = UserSettings(),
    val allProfiles: List<UserProfile> = emptyList(),
    val publicPosts: List<Post> = emptyList(),
    val myPosts: List<Post> = emptyList(),
    val followedIds: Set<String> = emptySet(),
    val likedPostIds: Set<String> = emptySet(),
    val savedPostIds: Set<String> = emptySet(),
    val repostedPostIds: Set<String> = emptySet(),
    val hiddenPostIds: Set<String> = emptySet(),
    val savedCollections: List<SavedCollection> = emptyList(),
    val myCommentReactions: Map<String, String> = emptyMap(),
    val notifications: List<AppNotification> = emptyList(),
    val publicStories: List<Story> = emptyList(),
    val myStories: List<Story> = emptyList(),
    val likedStoryIds: Set<String> = emptySet(),
    val conversations: List<Conversation> = emptyList(),
    val blockedUsers: List<BlockedUser> = emptyList(),
    val problemReports: List<ProblemReport> = emptyList()
) {
    val blockedUserIds: Set<String>
        get() = blockedUsers.map { it.targetUserId }.toSet()

    private fun containsMutedWord(text: String): Boolean {
        val words = settings.mutedWords
        if (words.isEmpty()) return false
        val lower = text.lowercase()
        return words.any { it.isNotBlank() && lower.contains(it.lowercase()) }
    }

    val combinedVisiblePosts: List<Post>
        get() = (publicPosts + myPosts).distinctBy { it.id }
            .filterNot { hiddenPostIds.contains(it.id) }
            .filterNot { blockedUserIds.contains(it.authorId) }
            .filterNot { it.authorId != profile?.userId && containsMutedWord(it.caption) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }

    val sparksFeed: List<Post>
        get() = combinedVisiblePosts
            .filter { it.type == PostType.SPARK }
            .sortedByDescending { (it.likesCount * 2L) + (it.createdAt?.seconds ?: 0L) / 1000L }

    val homeFeedPosts: List<Post>
        get() = combinedVisiblePosts.filter { it.type != PostType.SPARK }

    val savedPosts: List<Post>
        get() = combinedVisiblePosts.filter { savedPostIds.contains(it.id) }

    val repostedPosts: List<Post>
        get() = combinedVisiblePosts.filter { repostedPostIds.contains(it.id) }

    val unreadNotificationsCount: Int
        get() = if (settings.notifyMasterMute) 0 else notifications.count { !it.read }

    val allActiveStories: List<Story>
        get() = (myStories + publicStories).distinctBy { it.id }
            .filterNot { it.isExpired }
            .filterNot { blockedUserIds.contains(it.authorId) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }

    val storyGroups: List<StoryAuthorGroup>
        get() {
            val myId = profile?.userId
            return allActiveStories
                .groupBy { it.authorId }
                .map { (authorId, list) ->
                    val first = list.first()
                    StoryAuthorGroup(
                        authorId = authorId,
                        authorUsername = first.authorUsername,
                        authorDisplayName = first.authorDisplayName,
                        authorAvatarKey = first.authorAvatarKey,
                        stories = list.sortedBy { it.createdAt?.seconds ?: 0L }
                    )
                }
                .sortedWith(
                    compareByDescending<StoryAuthorGroup> { it.authorId == myId }
                        .thenByDescending { it.stories.maxOfOrNull { s -> s.createdAt?.seconds ?: 0L } ?: 0L }
                )
        }

    fun unreadDmCount(currentUserId: String): Int =
        conversations.count { currentUserId in it.unreadBy }

    fun canReceiveDmFrom(targetProfile: UserProfile): Boolean {
        if (blockedUserIds.contains(targetProfile.userId)) return false
        return settings.dmPrivacy != DmPrivacy.NOBODY
    }

    val totalMyLikes: Long
        get() = myPosts.sumOf { it.likesCount }

    val totalMyComments: Long
        get() = myPosts.sumOf { it.commentsCount }

    val totalMyShares: Long
        get() = myPosts.sumOf { it.sharesCount + it.repostsCount }

    val profileById: Map<String, UserProfile>
        get() = buildMap {
            allProfiles.forEach { put(it.userId, it) }
            profile?.let { put(it.userId, it) }
        }
}

class VeloViewModel(
    private val repository: VeloRepository,
    private val extendedRepo: VeloExtendedRepository,
    private val adminRepo: VeloAdminRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    val activeCommentPostId: StateFlow<String?> = _activeCommentPostId.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val backendStatus: StateFlow<BackendStatus> =
        repository.apiClient?.status ?: MutableStateFlow<BackendStatus>(BackendStatus.CloudOnly).asStateFlow()

    val backendConfig: StateFlow<ResolvedBackendConfig> =
        repository.apiClient?.config?.configFlow
            ?: MutableStateFlow(ResolvedBackendConfig(BackendMode.CLOUD, null, "Default")).asStateFlow()

    private val _isTestingBackend = MutableStateFlow(false)
    val isTestingBackend: StateFlow<Boolean> = _isTestingBackend.asStateFlow()

    private val _settingsSyncBanner = MutableStateFlow<SettingsSyncBanner?>(null)
    val settingsSyncBanner: StateFlow<SettingsSyncBanner?> = _settingsSyncBanner.asStateFlow()

    fun saveBackendConfig(mode: BackendMode, customUrl: String) {
        val client = repository.apiClient ?: return
        client.config.saveOverride(mode, customUrl)
        repository.refreshLocalBackend()
        _settingsSyncBanner.value = null
        if (mode == BackendMode.LOCAL) {
            testBackendConnection()
        } else {
            val msg = "Switched to Cloud (Firestore) mode"
            _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = false)
            emitToast(msg)
        }
    }

    fun resetBackendConfig() {
        val client = repository.apiClient ?: return
        client.config.clearOverride()
        repository.refreshLocalBackend()
        val msg = "Backend config reset to environment defaults"
        _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = false)
        emitToast(msg)
    }

    fun testBackendConnection() {
        val client = repository.apiClient ?: return
        viewModelScope.launch {
            _isTestingBackend.value = true
            val status = client.testConnection()
            _isTestingBackend.value = false
            when (status) {
                is BackendStatus.CloudOnly -> {
                    val msg = "Cloud mode active (Firestore). Tap Configure to test a local backend."
                    _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = false)
                    emitToast(msg)
                }
                is BackendStatus.LocalConnected -> {
                    val msg = "GET ${status.baseUrl}/health — Connected"
                    _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = false)
                    emitToast(msg)
                }
                is BackendStatus.FallbackActive -> {
                    val msg = "GET ${status.baseUrl}/health unreachable (${status.reason}) — using Firestore fallback"
                    _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = true)
                    emitToast(msg)
                }
            }
        }
    }

    val isAdminUser: Boolean
        get() {
            val email = Firebase.auth.currentUser?.email
            return email.equals(VELO_ADMIN_EMAIL, ignoreCase = true)
        }

    private val _appOpenAdDismissed = MutableStateFlow(false)
    val appOpenAdDismissed: StateFlow<Boolean> = _appOpenAdDismissed.asStateFlow()

    fun dismissAppOpenAd() {
        _appOpenAdDismissed.value = true
    }

    val appConfig: StateFlow<AppGlobalConfig> = adminRepo.observeAppConfig()
        .catch { emit(AppGlobalConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppGlobalConfig())

    val activeAds: StateFlow<List<VeloAd>> = adminRepo.observeActiveAds()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myAdLikes: StateFlow<Set<String>> = adminRepo.observeMyAdLikes(currentUserId)
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val myVerificationRequests: StateFlow<List<VerificationRequest>> =
        adminRepo.observeMyVerificationRequests(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _isAdminPanelOpen = MutableStateFlow(false)

    fun setAdminPanelOpen(open: Boolean) {
        _isAdminPanelOpen.value = open
    }

    @Suppress("OPT_IN_USAGE")
    val allAdsAdmin: StateFlow<List<VeloAd>> = _isAdminPanelOpen
        .flatMapLatest { open ->
            if (isAdminUser && open) adminRepo.observeAllAdsAdmin() else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @Suppress("OPT_IN_USAGE")
    val allVerificationRequestsAdmin: StateFlow<List<VerificationRequest>> = _isAdminPanelOpen
        .flatMapLatest { open ->
            if (isAdminUser && open) adminRepo.observeAllVerificationRequests() else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @Suppress("OPT_IN_USAGE")
    val allProfilesAdmin: StateFlow<List<UserProfile>> = _isAdminPanelOpen
        .flatMapLatest { open ->
            if (isAdminUser && open) adminRepo.observeAllProfilesAdmin() else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @Suppress("OPT_IN_USAGE")
    val allPostsAdmin: StateFlow<List<Post>> = _isAdminPanelOpen
        .flatMapLatest { open ->
            if (isAdminUser && open) adminRepo.observeAllPostsAdmin() else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @Suppress("OPT_IN_USAGE")
    val allProblemReportsAdmin: StateFlow<List<ProblemReport>> = _isAdminPanelOpen
        .flatMapLatest { open ->
            if (isAdminUser && open) adminRepo.observeAllProblemReportsAdmin() else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @Suppress("OPT_IN_USAGE")
    val allModerationReportsAdmin: StateFlow<List<Pair<String, Map<String, Any?>>>> = _isAdminPanelOpen
        .flatMapLatest { open ->
            if (isAdminUser && open) adminRepo.observeAllModerationReportsAdmin() else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        val currentUser = Firebase.auth.currentUser
        if (currentUser != null && currentUser.uid == currentUserId) {
            viewModelScope.launch {
                repository.ensureUserInitialized(currentUser)
                    .onFailure { emitToast("Could not sync account: ${it.localizedMessage ?: "Retry"}") }
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val profileState = repository.observeProfile(currentUserId).toUiState("profile")
    private val settingsState = repository.observeSettings(currentUserId).toUiState("settings")
    private val allProfilesState = repository.observeAllProfiles(currentUserId).toUiState("creators")
    private val publicPostsState = repository.observePublicPosts(currentUserId).toUiState("feed")
    private val myPostsState = repository.observeMyPosts(currentUserId).toUiState("my posts")
    private val followsState = repository.observeFollows(currentUserId).toUiState("follows")
    private val likesState = repository.observeLikes(currentUserId).toUiState("likes")
    private val savedState = repository.observeSaved(currentUserId).toUiState("saved")
    private val repostsState = repository.observeReposts(currentUserId).toUiState("reposts")
    private val hiddenState = repository.observeHiddenPosts(currentUserId).toUiState("hidden")
    private val collectionsState = repository.observeSavedCollections(currentUserId).toUiState("collections")
    private val reactionsState = repository.observeCommentReactions(currentUserId).toUiState("reactions")
    private val notificationsState = repository.observeNotifications(currentUserId).toUiState("notifications")
    private val publicStoriesState = extendedRepo.observePublicStories(currentUserId).toUiState("stories")
    private val myStoriesState = extendedRepo.observeMyStories(currentUserId).toUiState("my stories")
    private val storyLikesState = extendedRepo.observeStoryLikes(currentUserId).toUiState("story likes")
    private val conversationsState = extendedRepo.observeConversations(currentUserId).toUiState("conversations")
    private val blockedUsersState = extendedRepo.observeBlockedUsers(currentUserId).toUiState("blocked users")
    private val problemReportsState = extendedRepo.observeProblemReports(currentUserId).toUiState("problem reports")

    private val b1 = combine(profileState, settingsState, allProfilesState, publicPostsState) { a, b, c, d -> B1(a, b, c, d) }
    private val b2 = combine(myPostsState, followsState, likesState, savedState) { a, b, c, d -> B2(a, b, c, d) }
    private val b3 = combine(repostsState, hiddenState, collectionsState, reactionsState, notificationsState) { a, b, c, d, e -> B3(a, b, c, d, e) }
    private val b4 = combine(publicStoriesState, myStoriesState, storyLikesState, conversationsState) { a, b, c, d -> B4(a, b, c, d) }
    private val b5 = combine(blockedUsersState, problemReportsState) { a, b -> B5(a, b) }

    val uiState: StateFlow<VeloUiState> = combine(b1, b2, b3, b4, b5) { first, second, third, fourth, fifth ->
        val errors = listOfNotNull(
            (first.profile as? UiState.Error)?.message,
            (first.publicPosts as? UiState.Error)?.message
        )
        val loading = first.profile is UiState.Loading || first.publicPosts is UiState.Loading
        VeloUiState(
            isLoading = loading && first.publicPosts !is UiState.Success,
            errorMessage = errors.firstOrNull(),
            profile = (first.profile as? UiState.Success)?.data,
            settings = (first.settings as? UiState.Success)?.data ?: UserSettings(userId = currentUserId),
            allProfiles = (first.allProfiles as? UiState.Success)?.data ?: emptyList(),
            publicPosts = (first.publicPosts as? UiState.Success)?.data ?: emptyList(),
            myPosts = (second.myPosts as? UiState.Success)?.data ?: emptyList(),
            followedIds = (second.follows as? UiState.Success)?.data ?: emptySet(),
            likedPostIds = (second.likes as? UiState.Success)?.data ?: emptySet(),
            savedPostIds = (second.saved as? UiState.Success)?.data ?: emptySet(),
            repostedPostIds = (third.reposts as? UiState.Success)?.data ?: emptySet(),
            hiddenPostIds = (third.hidden as? UiState.Success)?.data ?: emptySet(),
            savedCollections = (third.collections as? UiState.Success)?.data ?: emptyList(),
            myCommentReactions = (third.reactions as? UiState.Success)?.data ?: emptyMap(),
            notifications = (third.notifications as? UiState.Success)?.data ?: emptyList(),
            publicStories = (fourth.publicStories as? UiState.Success)?.data ?: emptyList(),
            myStories = (fourth.myStories as? UiState.Success)?.data ?: emptyList(),
            likedStoryIds = (fourth.storyLikes as? UiState.Success)?.data ?: emptySet(),
            conversations = (fourth.conversations as? UiState.Success)?.data ?: emptyList(),
            blockedUsers = (fifth.blockedUsers as? UiState.Success)?.data ?: emptyList(),
            problemReports = (fifth.problemReports as? UiState.Success)?.data ?: emptyList()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = VeloUiState(isLoading = true)
    )

    @Suppress("OPT_IN_USAGE")
    val activeComments: StateFlow<UiState<List<Comment>>> = _activeCommentPostId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf<UiState<List<Comment>>>(UiState.Success(emptyList()))
            else repository.observeComments(postId, currentUserId)
                .map<List<Comment>, UiState<List<Comment>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load comments"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    @Suppress("OPT_IN_USAGE")
    val activeMessages: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            else extendedRepo.observeMessages(convId, currentUserId)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load messages"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    fun openComments(postId: String) { _activeCommentPostId.value = postId }
    fun closeComments() { _activeCommentPostId.value = null }
    fun emitToast(message: String) { _toastEvents.tryEmit(message) }

    private val viewedPostIdsThisSession = mutableSetOf<String>()

    fun recordPostView(postId: String) {
        if (postId.isBlank() || !viewedPostIdsThisSession.add(postId)) return
        viewModelScope.launch {
            repository.incrementViewCount(postId)
        }
    }

    fun openConversationWith(targetUserId: String): String {
        val convId = extendedRepo.conversationIdFor(currentUserId, targetUserId)
        _activeConversationId.value = convId
        viewModelScope.launch { extendedRepo.markConversationRead(convId) }
        return convId
    }

    fun closeConversation() { _activeConversationId.value = null }

    private fun currentActor(): UserProfile = uiState.value.profile ?: UserProfile(
        userId = currentUserId,
        username = "velo_creator",
        displayName = "Velo Creator"
    )

    // --- Posts & Stories ---

    fun createPost(
        postType: PostType,
        caption: String,
        mediaKey: String,
        durationSec: Long,
        sound: SoundTrack = VeloSoundCatalog.first(),
        allowComments: Boolean = true,
        allowDuet: Boolean = true,
        editOptions: MediaEditOptions = MediaEditOptions(),
        onCreated: () -> Unit
    ) {
        val state = uiState.value
        val author = currentActor()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPost(
                author = author,
                settings = state.settings,
                postType = postType,
                caption = caption,
                mediaKey = mediaKey,
                durationSec = durationSec,
                sound = sound,
                allowComments = allowComments,
                allowDuet = allowDuet,
                editOptions = editOptions
            )
            _isBusy.value = false
            result.onSuccess {
                emitToast("${postType.label} published in ${if (state.settings.hdUpload) "HD" else "SD"}")
                onCreated()
            }.onFailure { emitToast("Failed to publish: ${it.localizedMessage ?: "Retry"}") }
        }
    }

    fun createStory(
        mediaKey: String,
        mediaType: String,
        caption: String,
        editOptions: MediaEditOptions,
        onCreated: () -> Unit
    ) {
        val state = uiState.value
        val author = currentActor()
        viewModelScope.launch {
            _isBusy.value = true
            val result = extendedRepo.createStory(
                author = author,
                settings = state.settings,
                mediaKey = mediaKey,
                mediaType = mediaType,
                caption = caption,
                edit = editOptions
            )
            _isBusy.value = false
            result.onSuccess {
                emitToast("Story posted! Expires in 24h")
                onCreated()
            }.onFailure { emitToast("Failed to post story: ${it.localizedMessage ?: "Retry"}") }
        }
    }

    fun toggleStoryLike(story: Story) {
        viewModelScope.launch {
            extendedRepo.toggleStoryLike(story, currentActor())
                .onFailure { emitToast("Couldn't like story") }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            extendedRepo.deleteStory(storyId)
                .onSuccess { emitToast("Story deleted") }
                .onFailure { emitToast("Couldn't delete story") }
        }
    }

    fun replyToStory(story: Story, text: String, onSent: () -> Unit) {
        val recipient = uiState.value.allProfiles.firstOrNull { it.userId == story.authorId }
            ?: UserProfile(
                userId = story.authorId,
                username = story.authorUsername,
                displayName = story.authorDisplayName,
                avatarKey = story.authorAvatarKey
            )
        viewModelScope.launch {
            extendedRepo.sendChatMessage(
                sender = currentActor(),
                recipient = recipient,
                text = text,
                mediaKey = story.mediaKey,
                mediaType = "story_reply",
                storyId = story.id
            ).onSuccess {
                emitToast("Reply sent to @${recipient.username}'s inbox")
                onSent()
            }.onFailure { emitToast("Couldn't send reply") }
        }
    }

    fun sendChatMessage(
        recipient: UserProfile,
        text: String,
        mediaKey: String = "",
        mediaType: String = "text",
        postId: String = "",
        onSent: () -> Unit = {}
    ) {
        val state = uiState.value
        if (state.settings.dmPrivacy == DmPrivacy.NOBODY) {
            emitToast("Direct messages are turned off in Settings")
            return
        }
        if (state.blockedUserIds.contains(recipient.userId)) {
            emitToast("Unblock @${recipient.username} before messaging")
            return
        }
        viewModelScope.launch {
            extendedRepo.sendChatMessage(
                sender = currentActor(),
                recipient = recipient,
                text = text,
                mediaKey = mediaKey,
                mediaType = mediaType,
                postId = postId
            ).onSuccess { convId ->
                _activeConversationId.value = convId
                onSent()
            }.onFailure { emitToast("Couldn't send message") }
        }
    }

    fun deleteChatMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            extendedRepo.deleteChatMessage(conversationId, messageId)
                .onSuccess { emitToast("Message deleted") }
                .onFailure { emitToast("Couldn't delete message") }
        }
    }

    fun sharePostToStory(post: Post) {
        createStory(
            mediaKey = post.mediaKey,
            mediaType = if (post.type == PostType.PHOTO) "photo" else "video",
            caption = "Shared from @${post.authorUsername}: ${post.caption.take(120)}",
            editOptions = post.editOptions.copy(overlayText = "@${post.authorUsername}"),
            onCreated = {}
        )
    }

    fun publishDuetSpark(
        original: Post,
        caption: String,
        mediaKey: String,
        layout: DuetLayout,
        filter: DuetFilter,
        onPublished: () -> Unit
    ) {
        val state = uiState.value
        val author = currentActor()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPost(
                author = author,
                settings = state.settings,
                postType = PostType.SPARK,
                caption = caption.ifBlank { "Duet with @${original.authorUsername} #duet #velo" },
                mediaKey = mediaKey,
                durationSec = original.durationSec.takeIf { it > 0L } ?: 20L,
                sound = SoundTrack(original.soundId.ifBlank { "sound_midnight_pulse" }, original.soundTitle.ifBlank { "Midnight Pulse" }, original.authorDisplayName),
                allowComments = true,
                allowDuet = true,
                duetOfPost = original,
                duetLayout = layout,
                duetFilter = filter
            )
            _isBusy.value = false
            result.onSuccess {
                emitToast("Duet Spark published with @${original.authorUsername}!")
                onPublished()
            }.onFailure { emitToast("Duet publish failed: ${it.localizedMessage ?: "Retry"}") }
        }
    }

    fun seedStarterShowcase() {
        val state = uiState.value
        val author = state.profile ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterShowcase(author, state.settings)
                .onSuccess { emitToast("Published starter Sparks, Video & Photo") }
                .onFailure { emitToast("Could not add starter posts") }
            _isBusy.value = false
        }
    }

    fun updatePostManagement(
        postId: String,
        caption: String,
        allowComments: Boolean,
        hideLikeCount: Boolean,
        pinnedOnProfile: Boolean,
        allowDuet: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updatePostManagement(postId, caption, allowComments, hideLikeCount, pinnedOnProfile, allowDuet)
                .onSuccess {
                    emitToast("Post settings updated")
                    onDone()
                }
                .onFailure { emitToast("Could not update post") }
            _isBusy.value = false
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { emitToast("Post deleted") }
                .onFailure { emitToast("Delete failed") }
        }
    }

    fun toggleLike(post: Post) {
        val liked = uiState.value.likedPostIds.contains(post.id)
        viewModelScope.launch {
            repository.toggleLike(post, currentActor(), liked)
                .onFailure { emitToast("Couldn't update like") }
        }
    }

    fun toggleSave(postId: String) {
        val saved = uiState.value.savedPostIds.contains(postId)
        viewModelScope.launch {
            repository.toggleSave(postId, saved)
                .onSuccess { emitToast(if (saved) "Removed from Saved" else "Saved to Profile") }
                .onFailure { emitToast("Couldn't save") }
        }
    }

    fun toggleRepost(post: Post) {
        val reposted = uiState.value.repostedPostIds.contains(post.id)
        viewModelScope.launch {
            repository.toggleRepost(post, currentActor(), reposted)
                .onSuccess { emitToast(if (reposted) "Repost removed" else "Reposted to your profile") }
                .onFailure { emitToast("Couldn't update repost") }
        }
    }

    fun markNotInterested(postId: String) {
        viewModelScope.launch {
            repository.hidePost(postId)
                .onSuccess { emitToast("Hidden from your feed") }
                .onFailure { emitToast("Couldn't hide post") }
        }
    }

    fun recordShare(post: Post) {
        viewModelScope.launch { repository.incrementShareCount(post) }
    }

    fun sendToDm(recipient: UserProfile, post: Post, note: String) {
        viewModelScope.launch {
            repository.sendPostToDm(recipient, post, note)
            extendedRepo.sendChatMessage(
                sender = currentActor(),
                recipient = recipient,
                text = note,
                mediaKey = post.mediaKey,
                mediaType = "post_share",
                postId = post.id
            ).onSuccess {
                recordShare(post)
                emitToast("Sent to @${recipient.username}'s inbox")
            }.onFailure { emitToast("Couldn't send message") }
        }
    }

    fun reportItem(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, reason)
                .onSuccess { emitToast("Report submitted. Thank you.") }
                .onFailure { emitToast("Couldn't submit report") }
        }
    }

    fun createCollection(name: String, initialPostId: String? = null) {
        viewModelScope.launch {
            repository.createCollection(name, initialPostId)
                .onSuccess { emitToast("Collection \"$name\" created") }
                .onFailure { emitToast("Couldn't create collection") }
        }
    }

    fun togglePostInCollection(collection: SavedCollection, postId: String) {
        viewModelScope.launch {
            repository.togglePostInCollection(collection, postId)
                .onSuccess {
                    val has = collection.postIds.contains(postId)
                    emitToast(if (has) "Removed from ${collection.name}" else "Added to ${collection.name}")
                }
                .onFailure { emitToast("Couldn't update collection") }
        }
    }

    fun toggleFollow(target: UserProfile) {
        val me = uiState.value.profile ?: return
        val currentlyFollowing = uiState.value.followedIds.contains(target.userId)
        viewModelScope.launch {
            repository.toggleFollow(me, target, currentlyFollowing)
                .onSuccess { emitToast(if (currentlyFollowing) "Unfollowed @${target.username}" else "Following @${target.username}") }
                .onFailure { emitToast("Couldn't update follow") }
        }
    }

    fun toggleFollowByAuthor(authorId: String, authorUsername: String) {
        val existing = uiState.value.allProfiles.firstOrNull { it.userId == authorId }
            ?: UserProfile(userId = authorId, username = authorUsername)
        toggleFollow(existing)
    }

    fun markAllNotificationsRead() {
        val unread = uiState.value.notifications.filter { !it.read }.map { it.id }
        if (unread.isEmpty()) {
            emitToast("All caught up")
            return
        }
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unread)
                .onSuccess { emitToast("Marked all notifications read") }
        }
    }

    // --- Comments ---

    fun addComment(
        post: Post,
        text: String,
        parentCommentId: String = "",
        replyToUsername: String = "",
        stickerTag: String = "",
        onDone: () -> Unit
    ) {
        val author = currentActor()
        viewModelScope.launch {
            repository.addComment(post, author, text, parentCommentId, replyToUsername, stickerTag)
                .onSuccess {
                    onDone()
                    emitToast(if (parentCommentId.isNotBlank()) "Reply posted" else "Comment posted")
                }
                .onFailure { emitToast("Couldn't post comment") }
        }
    }

    fun editComment(postId: String, commentId: String, newText: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.editComment(postId, commentId, newText)
                .onSuccess {
                    onDone()
                    emitToast("Comment updated")
                }
                .onFailure { emitToast("Couldn't edit comment") }
        }
    }

    fun pinComment(postId: String, commentId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.pinComment(postId, commentId, pinned)
                .onSuccess { emitToast(if (pinned) "Comment pinned" else "Comment unpinned") }
                .onFailure { emitToast("Couldn't pin comment") }
        }
    }

    fun deleteComment(post: Post, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(post, commentId)
                .onSuccess { emitToast("Comment deleted") }
                .onFailure { emitToast("Couldn't delete comment") }
        }
    }

    fun toggleCommentReaction(comment: Comment, reaction: CommentReaction) {
        val prev = uiState.value.myCommentReactions[comment.id]
        viewModelScope.launch {
            repository.toggleCommentReaction(comment, reaction, prev)
                .onFailure { emitToast("Couldn't react") }
        }
    }

    // --- Complete Edit Profile ---

    fun updateProfileFull(
        displayName: String,
        username: String,
        bio: String,
        avatarKey: String,
        coverKey: String,
        pronouns: String,
        category: String,
        website: String,
        location: String,
        dateOfBirth: String,
        gender: String,
        socialYoutube: String,
        socialInstagram: String,
        socialTiktok: String,
        socialX: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(
                displayName = displayName,
                username = username,
                bio = bio,
                avatarKey = avatarKey,
                coverKey = coverKey,
                pronouns = pronouns,
                category = category,
                website = website,
                location = location,
                dateOfBirth = dateOfBirth,
                gender = gender,
                socialYoutube = socialYoutube,
                socialInstagram = socialInstagram,
                socialTiktok = socialTiktok,
                socialX = socialX
            ).onSuccess {
                emitToast("Profile saved")
                onDone()
            }.onFailure {
                emitToast(it.message ?: "Update failed")
            }
            _isBusy.value = false
        }
    }

    // --- Safety & Problem Reports ---

    fun blockUser(target: UserProfile) {
        viewModelScope.launch {
            extendedRepo.blockUser(target)
                .onSuccess { emitToast("Blocked @${target.username}") }
                .onFailure { emitToast("Couldn't block user") }
        }
    }

    fun unblockUser(targetUserId: String, username: String) {
        viewModelScope.launch {
            extendedRepo.unblockUser(targetUserId)
                .onSuccess { emitToast("Unblocked @$username") }
                .onFailure { emitToast("Couldn't unblock user") }
        }
    }

    fun toggleRestrictUser(targetUserId: String, label: String) {
        val current = uiState.value.settings.restrictedUserIds
        val updated = if (targetUserId in current) current - targetUserId else (current + targetUserId).take(50)
        viewModelScope.launch {
            repository.updateSettingField("restrictedUserIds", updated)
                .onSuccess { emitToast(if (targetUserId in current) "Unrestricted $label" else "Restricted $label") }
        }
    }

    fun addMutedWord(word: String) {
        val clean = word.trim().lowercase().take(32)
        if (clean.isBlank()) return
        val current = uiState.value.settings.mutedWords
        if (clean in current) {
            emitToast("\"$clean\" is already muted")
            return
        }
        viewModelScope.launch {
            repository.updateSettingField("mutedWords", (current + clean).take(40))
                .onSuccess { emitToast("Muted word \"$clean\"") }
        }
    }

    fun removeMutedWord(word: String) {
        val current = uiState.value.settings.mutedWords
        viewModelScope.launch {
            repository.updateSettingField("mutedWords", current - word)
                .onSuccess { emitToast("Removed muted word \"$word\"") }
        }
    }

    fun submitProblemReport(category: String, description: String, onDone: () -> Unit) {
        viewModelScope.launch {
            extendedRepo.submitProblemReport(category, description)
                .onSuccess {
                    emitToast("Problem report submitted. Thank you!")
                    onDone()
                }
                .onFailure { emitToast(it.message ?: "Couldn't submit report") }
        }
    }

    // --- Live Persisted Settings ---

    private fun reportSettingResult(label: String, result: Result<SettingSyncResult>) {
        result.onSuccess { sync ->
            when {
                sync.savedToLocal -> {
                    val msg = "$label saved via PUT /api/settings/u1"
                    _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = false)
                    emitToast(msg)
                }
                sync.localError != null -> {
                    val msg = "PUT /api/settings/u1 failed for $label: ${sync.localError} — using Firestore fallback"
                    _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = true)
                    emitToast(msg)
                }
                else -> {
                    emitToast(label)
                }
            }
        }.onFailure { err ->
            val reason = err.localizedMessage?.ifBlank { null } ?: err.javaClass.simpleName
            val msg = "Failed to save $label: $reason"
            _settingsSyncBanner.value = SettingsSyncBanner(msg, isError = true)
            emitToast(msg)
        }
    }

    fun setSettingBoolean(field: String, value: Boolean, label: String) {
        viewModelScope.launch {
            val res = repository.updateSettingField(field, value)
            reportSettingResult("$label ${if (value) "ON" else "OFF"}", res)
        }
    }

    fun setPrivateAccount(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPrivateAccount(enabled)
                .onSuccess { emitToast(if (enabled) "Private Account ON — posts hidden" else "Private Account OFF — public") }
        }
    }

    fun setDataSaver(enabled: Boolean) = setSettingBoolean("dataSaver", enabled, "Data Saver")
    fun setHdUpload(enabled: Boolean) = setSettingBoolean("hdUpload", enabled, "HD Upload")
    fun setNotifyLikes(enabled: Boolean) = setSettingBoolean("notifyLikes", enabled, "Like notifications")
    fun setNotifyComments(enabled: Boolean) = setSettingBoolean("notifyComments", enabled, "Comment notifications")
    fun setNotifyFollows(enabled: Boolean) = setSettingBoolean("notifyFollows", enabled, "Follow notifications")

    fun setWhoCanDm(privacy: DmPrivacy) {
        viewModelScope.launch {
            val res = repository.updateSettingField("whoCanDm", privacy.wireValue)
            reportSettingResult("Who can DM: ${privacy.label}", res)
        }
    }

    fun setWhoCanComment(privacy: CommentPrivacy) {
        viewModelScope.launch {
            repository.updateWhoCanComment(privacy)
                .onSuccess { emitToast("Who can comment: ${privacy.label}") }
        }
    }

    fun setWhoCanViewStories(privacy: StoryPrivacy) {
        viewModelScope.launch {
            val res = repository.updateSettingField("whoCanViewStories", privacy.wireValue)
            reportSettingResult("Story audience: ${privacy.label}", res)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val res = repository.updateSettingField("themeMode", mode.wireValue)
            reportSettingResult("Theme: ${mode.label}", res)
        }
    }

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            val res = repository.updateSettingField("languageCode", mode.wireValue)
            reportSettingResult("Language: ${mode.label}", res)
        }
    }

    fun resetPreferences() {
        viewModelScope.launch {
            repository.resetPreferences()
                .onSuccess { emitToast("Preferences reset to defaults") }
        }
    }

    // --- Paid Verification, Animated Names, Ads & Admin Controls ---

    fun shouldShowAds(profile: UserProfile?, config: AppGlobalConfig): Boolean {
        if (!config.adsEnabled) return false
        if (profile != null && config.verifiedAdFree && profile.isVerifiedActive && profile.hideAds) return false
        return true
    }

    fun submitVerificationRequest(
        plan: VerificationPlan,
        transactionId: String,
        senderNumber: String,
        requestedAnimation: NameAnimationStyle,
        requestedCountry: VerifiedCountry,
        paymentProofKey: String,
        note: String,
        onSubmitted: () -> Unit
    ) {
        val actor = uiState.value.profile ?: return
        if (transactionId.trim().length < 3) {
            emitToast("Enter a valid EasyPaisa Transaction ID")
            return
        }
        if (senderNumber.trim().length < 7) {
            emitToast("Enter your EasyPaisa sender phone number")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.submitVerificationRequest(
                profile = actor,
                plan = plan,
                transactionId = transactionId,
                senderNumber = senderNumber,
                requestedAnimation = requestedAnimation,
                requestedCountry = requestedCountry,
                paymentProofKey = paymentProofKey,
                note = note
            ).onSuccess {
                emitToast("Verification request (${requestedCountry.flagEmoji} ${requestedCountry.label}) submitted!")
                onSubmitted()
            }.onFailure {
                emitToast("Submit failed: ${it.localizedMessage ?: "Retry"}")
            }
            _isBusy.value = false
        }
    }

    fun setMyHideAds(hideAds: Boolean) {
        viewModelScope.launch {
            adminRepo.setMyHideAds(currentUserId, hideAds)
                .onSuccess { emitToast(if (hideAds) "Ad-Free mode ON" else "Ads re-enabled") }
                .onFailure { emitToast("Could not update ad preference") }
        }
    }

    fun setMyNameAnimation(style: NameAnimationStyle) {
        val profile = uiState.value.profile
        if (style.verifiedOnly && profile?.isVerifiedActive != true) {
            emitToast("Get Verified to unlock ${style.label} name animation!")
            return
        }
        viewModelScope.launch {
            adminRepo.setMyNameAnimation(currentUserId, style)
                .onSuccess { emitToast("Name style set to ${style.label}") }
                .onFailure { emitToast("Could not update name animation") }
        }
    }

    fun setMyVerifiedCountry(country: VerifiedCountry) {
        viewModelScope.launch {
            adminRepo.setMyVerifiedCountry(currentUserId, country)
                .onSuccess { emitToast("Badge region set to ${country.flagEmoji} ${country.label}") }
                .onFailure { emitToast("Could not update badge region") }
        }
    }

    fun approveVerificationRequest(
        req: VerificationRequest,
        overridePlan: VerificationPlan = req.planEnum,
        overrideAnimation: NameAnimationStyle = req.animationEnum,
        overrideCountry: VerifiedCountry = req.countryEnum,
        adminNote: String = "Approved via Admin Panel",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.approveVerificationRequest(currentActor(), req, overridePlan, overrideAnimation, overrideCountry, adminNote)
                .onSuccess {
                    emitToast("@${req.username} is now Verified (${overrideCountry.flagEmoji} ${overridePlan.label})!")
                    onDone()
                }
                .onFailure { emitToast("Approve failed: ${it.localizedMessage ?: "Retry"}") }
            _isBusy.value = false
        }
    }

    fun rejectVerificationRequest(
        req: VerificationRequest,
        adminNote: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.rejectVerificationRequest(currentActor(), req, adminNote)
                .onSuccess {
                    emitToast("Request from @${req.username} rejected")
                    onDone()
                }
                .onFailure { emitToast("Reject failed: ${it.localizedMessage ?: "Retry"}") }
            _isBusy.value = false
        }
    }

    fun setUserVerificationDirect(
        targetUserId: String,
        targetUsername: String,
        isVerified: Boolean,
        plan: VerificationPlan = VerificationPlan.ONE_MONTH,
        animation: NameAnimationStyle = NameAnimationStyle.RAINBOW_SHIMMER,
        country: VerifiedCountry = VerifiedCountry.GLOBAL,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.setUserVerificationDirect(currentActor(), targetUserId, isVerified, plan, animation, country)
                .onSuccess {
                    emitToast(
                        if (isVerified) "@$targetUsername verified (${country.flagEmoji} ${plan.label})!"
                        else "Verification revoked for @$targetUsername"
                    )
                    onDone()
                }
                .onFailure { emitToast("Update failed: ${it.localizedMessage ?: "Retry"}") }
            _isBusy.value = false
        }
    }

    fun setUserNameAnimationAdmin(targetUserId: String, targetUsername: String, animation: NameAnimationStyle) {
        viewModelScope.launch {
            adminRepo.setUserNameAnimationAdmin(targetUserId, animation)
                .onSuccess { emitToast("Updated @$targetUsername animation to ${animation.label}") }
                .onFailure { emitToast("Update failed: ${it.localizedMessage ?: "Retry"}") }
        }
    }

    fun setUserSuspended(
        targetUserId: String,
        targetUsername: String,
        suspended: Boolean,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.setUserSuspended(currentActor(), targetUserId, suspended, reason)
                .onSuccess {
                    emitToast(
                        if (suspended) "@$targetUsername suspended"
                        else "@$targetUsername recovered & restored!"
                    )
                    onDone()
                }
                .onFailure { emitToast("Action failed: ${it.localizedMessage ?: "Retry"}") }
            _isBusy.value = false
        }
    }

    fun upsertAd(
        existingId: String? = null,
        title: String,
        body: String,
        adType: AdType,
        mediaKey: String,
        ctaLabel: String,
        ctaUrl: String,
        durationSec: Int,
        active: Boolean,
        onDone: () -> Unit = {}
    ) {
        if (title.trim().isBlank()) {
            emitToast("Enter an ad title")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.upsertAd(
                adminUserId = currentUserId,
                existingId = existingId,
                title = title,
                body = body,
                adType = adType,
                mediaKey = mediaKey,
                ctaLabel = ctaLabel,
                ctaUrl = ctaUrl,
                durationSec = durationSec,
                active = active
            ).onSuccess {
                emitToast(if (existingId.isNullOrBlank()) "Ad published (${durationSec.coerceIn(10, 180)}s)" else "Ad updated")
                onDone()
            }.onFailure {
                emitToast("Ad save failed: ${it.localizedMessage ?: "Retry"}")
            }
            _isBusy.value = false
        }
    }

    fun toggleAdActive(ad: VeloAd) {
        viewModelScope.launch {
            adminRepo.toggleAdActive(ad.id, !ad.active)
                .onSuccess { emitToast(if (!ad.active) "Ad activated" else "Ad paused") }
                .onFailure { emitToast("Couldn't update ad status") }
        }
    }

    fun deleteAd(adId: String) {
        viewModelScope.launch {
            adminRepo.deleteAd(adId)
                .onSuccess { emitToast("Ad deleted") }
                .onFailure { emitToast("Couldn't delete ad") }
        }
    }

    fun recordAdView(adId: String) {
        viewModelScope.launch { adminRepo.recordAdView(adId) }
    }

    fun recordAdSkip(adId: String) {
        viewModelScope.launch { adminRepo.recordAdSkip(adId) }
    }

    fun recordAdClick(adId: String) {
        viewModelScope.launch { adminRepo.recordAdClick(adId) }
    }

    fun toggleAdLike(adId: String) {
        val liked = myAdLikes.value.contains(adId)
        viewModelScope.launch {
            adminRepo.toggleAdLike(currentUserId, adId, liked)
                .onFailure { emitToast("Couldn't update ad like") }
        }
    }

    fun updateAppConfig(adsEnabled: Boolean, verifiedAdFree: Boolean, easyPaisaNumber: String) {
        viewModelScope.launch {
            adminRepo.updateAppConfig(adsEnabled, verifiedAdFree, easyPaisaNumber)
                .onSuccess { emitToast("Global settings saved") }
                .onFailure { emitToast("Failed: ${it.localizedMessage ?: "Retry"}") }
        }
    }

    fun updateProblemReportStatus(reportUserId: String, reportId: String, status: String) {
        viewModelScope.launch {
            adminRepo.updateProblemReportStatus(reportUserId, reportId, status)
                .onSuccess { emitToast("Report marked $status") }
                .onFailure { emitToast("Couldn't update report") }
        }
    }

    fun adminDeletePost(postId: String) {
        viewModelScope.launch {
            adminRepo.adminDeletePost(postId)
                .onSuccess { emitToast("Post removed by admin") }
                .onFailure { emitToast("Couldn't remove post") }
        }
    }

    fun deleteModerationReport(reportId: String) {
        viewModelScope.launch {
            adminRepo.deleteModerationReport(reportId)
                .onSuccess { emitToast("Report dismissed") }
                .onFailure { emitToast("Couldn't dismiss report") }
        }
    }

    fun submitSuspensionAppeal(reasonText: String, onDone: () -> Unit) {
        if (reasonText.trim().length < 5) {
            emitToast("Please write a short appeal message")
            return
        }
        viewModelScope.launch {
            adminRepo.submitSuspensionAppeal(currentUserId, reasonText)
                .onSuccess {
                    emitToast("Appeal sent to Velo Admin")
                    onDone()
                }
                .onFailure { emitToast("Couldn't send appeal") }
        }
    }

    private data class B1(val profile: UiState<UserProfile?>, val settings: UiState<UserSettings?>, val allProfiles: UiState<List<UserProfile>>, val publicPosts: UiState<List<Post>>)
    private data class B2(val myPosts: UiState<List<Post>>, val follows: UiState<Set<String>>, val likes: UiState<Set<String>>, val saved: UiState<Set<String>>)
    private data class B3(val reposts: UiState<Set<String>>, val hidden: UiState<Set<String>>, val collections: UiState<List<SavedCollection>>, val reactions: UiState<Map<String, String>>, val notifications: UiState<List<AppNotification>>)
    private data class B4(val publicStories: UiState<List<Story>>, val myStories: UiState<List<Story>>, val storyLikes: UiState<Set<String>>, val conversations: UiState<List<Conversation>>)
    private data class B5(val blockedUsers: UiState<List<BlockedUser>>, val problemReports: UiState<List<ProblemReport>>)

    private companion object {
        const val TAG = "VeloVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
