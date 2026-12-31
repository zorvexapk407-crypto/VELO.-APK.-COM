package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.concurrent.TimeUnit

const val DEFAULT_LOCAL_API_URL = "http://localhost:4000"
const val EMULATOR_LOCAL_API_URL = "http://10.0.2.2:4000"
const val LOCAL_SETTINGS_USER_ID = "u1"

data class SettingSyncResult(
    val savedToLocal: Boolean = false,
    val localError: String? = null,
    val fallbackSaved: Boolean = false
)

enum class BackendMode(val wireValue: String, val label: String) {
    CLOUD("cloud", "Cloud (Firestore)"),
    LOCAL("local", "Local / Self-Hosted");

    companion object {
        fun fromWire(raw: String?): BackendMode =
            if (raw.equals("local", ignoreCase = true)) LOCAL else CLOUD
    }
}

sealed interface BackendStatus {
    data object CloudOnly : BackendStatus
    data class LocalConnected(val baseUrl: String) : BackendStatus
    data class FallbackActive(val baseUrl: String, val reason: String) : BackendStatus
}

data class ResolvedBackendConfig(
    val mode: BackendMode,
    val baseUrl: String?,
    val source: String
)

/**
 * Resolves the effective backend configuration:
 * 1. Optional runtime override saved via Settings (SharedPreferences).
 * 2. BuildConfig.VITE_API_BASE_URL (when provided via .env or environment).
 * 3. Defaults to http://localhost:4000 when BuildConfig.VITE_BACKEND_MODE=local (or mode=LOCAL).
 * 4. Otherwise null (Cloud Firestore mode).
 */
class VeloBackendConfig(
    context: Context? = null,
    private val buildMode: String = BuildConfig.VITE_BACKEND_MODE,
    private val buildBaseUrl: String = BuildConfig.VITE_API_BASE_URL
) {
    private val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _configFlow = MutableStateFlow(computeConfig())
    val configFlow: StateFlow<ResolvedBackendConfig> = _configFlow.asStateFlow()

    val current: ResolvedBackendConfig
        get() = _configFlow.value

    fun resolveBaseUrl(): String? = current.baseUrl

    fun isLocalEnabled(): Boolean = current.mode == BackendMode.LOCAL && !current.baseUrl.isNullOrBlank()

    fun saveOverride(mode: BackendMode, customBaseUrl: String) {
        val cleanedUrl = normalizeBaseUrl(customBaseUrl)
        prefs?.edit()
            ?.putBoolean(KEY_HAS_OVERRIDE, true)
            ?.putString(KEY_MODE, mode.wireValue)
            ?.putString(KEY_BASE_URL, cleanedUrl)
            ?.apply()
        _configFlow.value = computeConfig()
    }

    fun clearOverride() {
        prefs?.edit()?.clear()?.apply()
        _configFlow.value = computeConfig()
    }

    private fun computeConfig(): ResolvedBackendConfig {
        val hasOverride = prefs?.getBoolean(KEY_HAS_OVERRIDE, false) == true
        if (hasOverride) {
            val mode = BackendMode.fromWire(prefs?.getString(KEY_MODE, null))
            val urlRaw = normalizeBaseUrl(prefs?.getString(KEY_BASE_URL, "").orEmpty())
            val resolvedUrl = when {
                urlRaw.isNotBlank() -> urlRaw
                mode == BackendMode.LOCAL -> DEFAULT_LOCAL_API_URL
                else -> null
            }
            return ResolvedBackendConfig(mode = mode, baseUrl = resolvedUrl, source = "Settings")
        }

        val envUrl = normalizeBaseUrl(buildBaseUrl)
        val envLocal = buildMode.equals("local", ignoreCase = true) || envUrl.isNotBlank()
        return if (envLocal) {
            ResolvedBackendConfig(
                mode = BackendMode.LOCAL,
                baseUrl = envUrl.ifBlank { DEFAULT_LOCAL_API_URL },
                source = "Env"
            )
        } else {
            ResolvedBackendConfig(
                mode = BackendMode.CLOUD,
                baseUrl = null,
                source = "Default"
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "velo_backend_config"
        private const val KEY_HAS_OVERRIDE = "has_override"
        private const val KEY_MODE = "backend_mode"
        private const val KEY_BASE_URL = "api_base_url"

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return ""
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
        }
    }
}

/**
 * Retrofit contract for Velo's custom local/self-hosted backend.
 * Every route aligns with the web/self-hosted spec:
 * /api/feed, /api/posts, /api/upload, /api/posts/:id/like,
 * /api/posts/:id/comments, /api/follows, /api/settings/:userId
 */
interface VeloLocalApiService {
    @GET("health")
    suspend fun checkHealth(): Response<ResponseBody>

    @GET("api/feed")
    suspend fun getFeed(
        @Query("tab") tab: String? = null,
        @Query("postType") postType: String? = null,
        @Query("userId") userId: String? = null
    ): Response<ResponseBody>

    @POST("api/posts")
    suspend fun createPost(@Body body: RequestBody): Response<ResponseBody>

    @Multipart
    @POST("api/upload")
    suspend fun uploadMedia(
        @Part file: MultipartBody.Part,
        @Part("type") type: RequestBody? = null
    ): Response<ResponseBody>

    @POST("api/posts/{id}/like")
    suspend fun toggleLike(
        @Path("id") postId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("api/posts/{id}/comments")
    suspend fun getComments(@Path("id") postId: String): Response<ResponseBody>

    @POST("api/posts/{id}/comments")
    suspend fun addComment(
        @Path("id") postId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("api/follows")
    suspend fun toggleFollow(@Body body: RequestBody): Response<ResponseBody>

    @GET("api/settings/{userId}")
    suspend fun getSettings(@Path("userId") userId: String): Response<ResponseBody>

    @PUT("api/settings/{userId}")
    suspend fun updateSettings(
        @Path("userId") userId: String,
        @Body body: RequestBody
    ): Response<ResponseBody>
}

class VeloApiClient(
    val config: VeloBackendConfig,
    private val auth: FirebaseAuth? = null,
    private val appContext: Context? = null
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val _status = MutableStateFlow<BackendStatus>(
        config.resolveBaseUrl()?.takeIf { config.isLocalEnabled() }
            ?.let { BackendStatus.LocalConnected(it) }
            ?: BackendStatus.CloudOnly
    )
    val status: StateFlow<BackendStatus> = _status.asStateFlow()

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedService: VeloLocalApiService? = null

    private fun buildClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(4500, TimeUnit.MILLISECONDS)
        .writeTimeout(8000, TimeUnit.MILLISECONDS)
        .addInterceptor { chain ->
            val builder = chain.request().newBuilder()
                .header("Accept", "application/json")
            val token = runCatching {
                val user = auth?.currentUser ?: return@runCatching null
                // Best-effort token fetch only when already cached on a background thread
                var out: String? = null
                val task = user.getIdToken(false)
                if (task.isComplete && task.isSuccessful) {
                    out = task.result?.token
                }
                out
            }.getOrNull()
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
            chain.proceed(builder.build())
        }
        .build()

    private val httpClient: OkHttpClient by lazy { buildClient() }

    private fun serviceOrNull(): Pair<String, VeloLocalApiService>? {
        if (!config.isLocalEnabled()) {
            _status.value = BackendStatus.CloudOnly
            return null
        }
        val baseUrl = config.resolveBaseUrl() ?: return null
        val normalizedWithSlash = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val existing = cachedService
        if (existing != null && cachedBaseUrl == normalizedWithSlash) {
            return baseUrl to existing
        }
        return runCatching {
            val service = Retrofit.Builder()
                .baseUrl(normalizedWithSlash)
                .client(httpClient)
                .build()
                .create(VeloLocalApiService::class.java)
            cachedBaseUrl = normalizedWithSlash
            cachedService = service
            baseUrl to service
        }.getOrElse { error ->
            markFallback(baseUrl, error.localizedMessage ?: "Invalid backend URL")
            null
        }
    }

    private fun markConnected(baseUrl: String) {
        _status.value = BackendStatus.LocalConnected(baseUrl)
    }

    private fun markFallback(baseUrl: String, reason: String) {
        Log.w(TAG, "Local backend unreachable ($baseUrl): $reason — falling back to Firestore")
        _status.value = BackendStatus.FallbackActive(baseUrl, reason)
    }

    fun refreshStatusFromConfig() {
        cachedService = null
        cachedBaseUrl = null
        _status.value = config.resolveBaseUrl()?.takeIf { config.isLocalEnabled() }
            ?.let { BackendStatus.FallbackActive(it, "Not yet tested") }
            ?: BackendStatus.CloudOnly
    }

    private suspend fun <T> execute(
        block: suspend (VeloLocalApiService) -> Response<ResponseBody>,
        parser: (String) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        val pair = serviceOrNull() ?: return@withContext Result.failure(
            IllegalStateException("Local backend mode is disabled")
        )
        val (baseUrl, service) = pair
        try {
            // Best-effort refresh auth token before making local API request
            runCatching { auth?.currentUser?.getIdToken(false)?.await() }
            val response = block(service)
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                markConnected(baseUrl)
                Result.success(parser(raw))
            } else {
                val reason = "HTTP ${response.code()}"
                markFallback(baseUrl, reason)
                Result.failure(IllegalStateException(reason))
            }
        } catch (e: Exception) {
            val reason = e.localizedMessage?.take(80) ?: e::class.java.simpleName
            markFallback(baseUrl, reason)
            Result.failure(e)
        }
    }

    suspend fun checkHealth(): Result<String> = execute(
        block = { it.checkHealth() },
        parser = { raw -> raw.trim().ifBlank { "OK" } }
    )

    suspend fun testConnection(): BackendStatus {
        if (!config.isLocalEnabled()) {
            _status.value = BackendStatus.CloudOnly
            return BackendStatus.CloudOnly
        }
        val result = checkHealth()
        return if (result.isSuccess) {
            BackendStatus.LocalConnected(config.resolveBaseUrl() ?: DEFAULT_LOCAL_API_URL)
        } else {
            val err = result.exceptionOrNull()
            val reason = err?.localizedMessage?.take(120)
                ?: err?.javaClass?.simpleName
                ?: "Connection failed"
            BackendStatus.FallbackActive(config.resolveBaseUrl() ?: DEFAULT_LOCAL_API_URL, reason)
        }
    }

    // --- 1. GET /api/feed ---
    suspend fun fetchFeed(
        tab: String? = null,
        postType: String? = null,
        userId: String? = null
    ): Result<List<Post>> = execute(
        block = { it.getFeed(tab = tab, postType = postType, userId = userId) },
        parser = { raw -> parsePostsResponse(raw) }
    )

    // --- 2. POST /api/posts ---
    suspend fun createPost(payload: Map<String, Any?>): Result<String> = execute(
        block = { it.createPost(mapToJsonBody(payload)) },
        parser = { raw ->
            if (raw.isBlank()) "local_${System.currentTimeMillis()}"
            else {
                val obj = JSONObject(raw)
                obj.optString("id")
                    .ifBlank { obj.optJSONObject("post")?.optString("id").orEmpty() }
                    .ifBlank { obj.optJSONObject("data")?.optString("id").orEmpty() }
                    .ifBlank { "local_${System.currentTimeMillis()}" }
            }
        }
    )

    // --- 3. POST /api/upload ---
    suspend fun uploadMedia(mediaKeyOrUri: String, mediaType: String): Result<String> {
        val context = appContext ?: return Result.failure(IllegalStateException("No context for upload"))
        if (!mediaKeyOrUri.startsWith("content://") && !mediaKeyOrUri.startsWith("file://")) {
            return Result.success(mediaKeyOrUri)
        }
        val tempFile = withContext(Dispatchers.IO) { copyUriToTempFile(context, Uri.parse(mediaKeyOrUri)) }
            ?: return Result.failure(IllegalStateException("Could not read media file"))

        return try {
            val mime = when {
                mediaType.equals("video", true) || mediaType.equals("spark", true) -> "video/*"
                else -> "image/*"
            }.toMediaType()
            val part = MultipartBody.Part.createFormData(
                "file",
                tempFile.name,
                tempFile.asRequestBody(mime)
            )
            val typePart = mediaType.toRequestBody("text/plain".toMediaType())
            execute(
                block = { it.uploadMedia(part, typePart) },
                parser = { raw ->
                    val obj = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                    obj.optString("url")
                        .ifBlank { obj.optString("mediaUrl") }
                        .ifBlank { obj.optString("path") }
                        .ifBlank { obj.optString("mediaKey") }
                        .ifBlank { mediaKeyOrUri }
                }
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    // --- 4. POST /api/posts/:id/like ---
    suspend fun toggleLike(postId: String, userId: String, liked: Boolean): Result<Unit> = execute(
        block = {
            it.toggleLike(
                postId = postId,
                body = mapToJsonBody(mapOf("userId" to userId, "liked" to !liked))
            )
        },
        parser = { Unit }
    )

    // --- 5. GET & POST /api/posts/:id/comments ---
    suspend fun fetchComments(postId: String): Result<List<Comment>> = execute(
        block = { it.getComments(postId) },
        parser = { raw -> parseCommentsResponse(postId, raw) }
    )

    suspend fun addComment(postId: String, payload: Map<String, Any?>): Result<Unit> = execute(
        block = { it.addComment(postId, mapToJsonBody(payload)) },
        parser = { Unit }
    )

    // --- 6. POST /api/follows ---
    suspend fun toggleFollow(
        followerId: String,
        followingId: String,
        targetUsername: String,
        currentlyFollowing: Boolean
    ): Result<Unit> = execute(
        block = {
            it.toggleFollow(
                mapToJsonBody(
                    mapOf(
                        "followerId" to followerId,
                        "followingId" to followingId,
                        "targetUsername" to targetUsername,
                        "following" to !currentlyFollowing
                    )
                )
            )
        },
        parser = { Unit }
    )

    // --- 7. GET & PUT /api/settings/:userId ---
    suspend fun fetchSettings(userId: String): Result<UserSettings?> = execute(
        block = { it.getSettings(userId) },
        parser = { raw -> parseSettingsResponse(userId, raw) }
    )

    suspend fun updateSettings(userId: String, patch: Map<String, Any?>): Result<Unit> = execute(
        block = { it.updateSettings(userId, mapToJsonBody(patch)) },
        parser = { Unit }
    )

    private fun mapToJsonBody(map: Map<String, Any?>): RequestBody {
        val json = JSONObject()
        map.forEach { (k, v) ->
            when (v) {
                null -> json.put(k, JSONObject.NULL)
                is List<*> -> json.put(k, JSONArray(v))
                is Map<*, *> -> json.put(k, JSONObject(v))
                else -> json.put(k, v)
            }
        }
        return json.toString().toRequestBody(jsonMediaType)
    }

    private fun copyUriToTempFile(context: Context, uri: Uri): File? = runCatching {
        val filePath = uri.path
        if (uri.scheme == "file" && filePath != null) {
            val f = File(filePath)
            if (f.exists()) return f
        }
        val temp = File.createTempFile("velo_upload_", ".bin", context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return null
        temp
    }.getOrNull()

    companion object {
        private const val TAG = "VeloApiClient"

        internal fun parsePostsResponse(raw: String): List<Post> {
            if (raw.isBlank()) return emptyList()
            val array = when {
                raw.trimStart().startsWith("[") -> JSONArray(raw)
                else -> {
                    val obj = JSONObject(raw)
                    obj.optJSONArray("posts")
                        ?: obj.optJSONArray("items")
                        ?: obj.optJSONArray("data")
                        ?: JSONArray()
                }
            }
            return buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    add(
                        Post(
                            id = o.optString("id"),
                            authorId = o.optString("authorId").ifBlank { o.optString("author_id") },
                            authorUsername = o.optString("authorUsername").ifBlank { o.optString("author_username", "creator") },
                            authorDisplayName = o.optString("authorDisplayName").ifBlank { o.optString("author_display_name", "Creator") },
                            authorAvatarKey = o.optString("authorAvatarKey").ifBlank { o.optString("author_avatar_key") },
                            authorPrivate = o.optBoolean("authorPrivate", o.optBoolean("author_private", false)),
                            postType = o.optString("postType").ifBlank { o.optString("post_type", "spark") },
                            caption = o.optString("caption"),
                            mediaKey = o.optString("mediaKey").ifBlank { o.optString("mediaUrl", o.optString("media_url")) },
                            mediaQuality = o.optString("mediaQuality", "HD"),
                            mediaFilter = o.optString("mediaFilter", "normal"),
                            brightness = o.optDouble("brightness", 1.0),
                            contrast = o.optDouble("contrast", 1.0),
                            saturation = o.optDouble("saturation", 1.0),
                            vignette = o.optBoolean("vignette", false),
                            softBlur = o.optBoolean("softBlur", false),
                            overlayText = o.optString("overlayText"),
                            stickerEmoji = o.optString("stickerEmoji"),
                            locationTag = o.optString("locationTag"),
                            hashtags = o.optJSONArray("hashtags")?.toStringList() ?: emptyList(),
                            likesCount = o.optLong("likesCount", o.optLong("likes_count", 0L)),
                            commentsCount = o.optLong("commentsCount", o.optLong("comments_count", 0L)),
                            repostsCount = o.optLong("repostsCount", o.optLong("reposts_count", 0L)),
                            sharesCount = o.optLong("sharesCount", o.optLong("shares_count", 0L)),
                            durationSec = o.optLong("durationSec", o.optLong("duration_sec", 0L)),
                            publicVisible = o.optBoolean("publicVisible", true),
                            allowComments = o.optBoolean("allowComments", true),
                            allowDuet = o.optBoolean("allowDuet", true),
                            soundId = o.optString("soundId"),
                            soundTitle = o.optString("soundTitle"),
                            createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis())))
                        )
                    )
                }
            }
        }

        internal fun parseCommentsResponse(postId: String, raw: String): List<Comment> {
            if (raw.isBlank()) return emptyList()
            val array = when {
                raw.trimStart().startsWith("[") -> JSONArray(raw)
                else -> {
                    val obj = JSONObject(raw)
                    obj.optJSONArray("comments") ?: obj.optJSONArray("data") ?: JSONArray()
                }
            }
            return buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    add(
                        Comment(
                            id = o.optString("id"),
                            postId = o.optString("postId").ifBlank { postId },
                            authorId = o.optString("authorId").ifBlank { o.optString("author_id") },
                            authorUsername = o.optString("authorUsername").ifBlank { o.optString("author_username", "creator") },
                            authorDisplayName = o.optString("authorDisplayName").ifBlank { o.optString("author_display_name", "Creator") },
                            postAuthorId = o.optString("postAuthorId"),
                            text = o.optString("text"),
                            parentCommentId = o.optString("parentCommentId"),
                            replyToUsername = o.optString("replyToUsername"),
                            stickerTag = o.optString("stickerTag"),
                            pinned = o.optBoolean("pinned", false),
                            edited = o.optBoolean("edited", false),
                            likesCount = o.optLong("likesCount", 0L),
                            laughCount = o.optLong("laughCount", 0L),
                            wowCount = o.optLong("wowCount", 0L),
                            sadCount = o.optLong("sadCount", 0L),
                            fireCount = o.optLong("fireCount", 0L),
                            createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis())))
                        )
                    )
                }
            }
        }

        internal fun parseSettingsResponse(userId: String, raw: String): UserSettings? {
            if (raw.isBlank()) return null
            val root = JSONObject(raw)
            val o = root.optJSONObject("settings") ?: root.optJSONObject("data") ?: root
            return UserSettings(
                userId = o.optString("userId").ifBlank { userId },
                dataSaver = o.optBoolean("dataSaver", o.optBoolean("data_saver", false)),
                hdUpload = o.optBoolean("hdUpload", o.optBoolean("hd_upload", true)),
                notifyLikes = o.optBoolean("notifyLikes", o.optBoolean("notify_likes", true)),
                notifyComments = o.optBoolean("notifyComments", o.optBoolean("notify_comments", true)),
                notifyFollows = o.optBoolean("notifyFollows", o.optBoolean("notify_follows", true)),
                whoCanDm = o.optString("whoCanDm").ifBlank { o.optString("who_can_dm", "everyone") },
                whoCanComment = o.optString("whoCanComment").ifBlank { o.optString("who_can_comment", "everyone") },
                whoCanViewStories = o.optString("whoCanViewStories", "everyone"),
                showActivityStatus = o.optBoolean("showActivityStatus", true),
                hideLikeCountsDefault = o.optBoolean("hideLikeCountsDefault", false),
                themeMode = o.optString("themeMode", "obsidian"),
                languageCode = o.optString("languageCode", "en"),
                autoplayVideos = o.optBoolean("autoplayVideos", true),
                reduceMotion = o.optBoolean("reduceMotion", false),
                captionsDefault = o.optBoolean("captionsDefault", false),
                notifyMasterMute = o.optBoolean("notifyMasterMute", false),
                notifyDms = o.optBoolean("notifyDms", true),
                notifyStoryReplies = o.optBoolean("notifyStoryReplies", true),
                notifyMentions = o.optBoolean("notifyMentions", true),
                twoFactorEnabled = o.optBoolean("twoFactorEnabled", false),
                loginAlerts = o.optBoolean("loginAlerts", true),
                saveOriginalPosts = o.optBoolean("saveOriginalPosts", false),
                allowSparksRemix = o.optBoolean("allowSparksRemix", true),
                mutedWords = o.optJSONArray("mutedWords")?.toStringList() ?: emptyList(),
                restrictedUserIds = o.optJSONArray("restrictedUserIds")?.toStringList() ?: emptyList(),
                accountDeactivated = o.optBoolean("accountDeactivated", false)
            )
        }

        private fun JSONArray.toStringList(): List<String> = buildList {
            for (i in 0 until length()) {
                val item = optString(i)
                if (item.isNotBlank()) add(item)
            }
        }
    }
}
