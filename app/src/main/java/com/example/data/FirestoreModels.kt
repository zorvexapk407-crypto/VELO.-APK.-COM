package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PostType(val wireValue: String, val label: String) {
    SPARK("spark", "Spark"),
    VIDEO("video", "Video"),
    PHOTO("photo", "Photo");

    companion object {
        fun fromWire(raw: String?): PostType =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: PHOTO
    }
}

enum class CreateFormat(val label: String, val subtitle: String) {
    PHOTO("Photo", "4:3 Crisp"),
    SPARK("Spark", "9:16 Vertical"),
    VIDEO("Video", "16:9 Long"),
    STORY("Story", "24h Moment")
}

enum class MediaFilter(val wireValue: String, val label: String) {
    NORMAL("normal", "Normal"),
    VIVID("vivid", "Vivid"),
    NOIR("noir", "Noir"),
    WARM("warm", "Warm"),
    COOL("cool", "Cool"),
    VINTAGE("vintage", "Vintage"),
    NEON("neon", "Neon"),
    CINEMATIC("cinematic", "Cinematic");

    companion object {
        fun fromWire(raw: String?): MediaFilter =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: NORMAL
    }
}

enum class DmPrivacy(val wireValue: String, val label: String, val description: String) {
    EVERYONE("everyone", "Everyone", "Anyone on Velo can message you"),
    FRIENDS("friends", "Friends", "Only creators you follow back"),
    NOBODY("nobody", "Nobody", "Direct messages turned off");

    companion object {
        fun fromWire(raw: String?): DmPrivacy =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: EVERYONE
    }
}

enum class CommentPrivacy(val wireValue: String, val label: String, val description: String) {
    EVERYONE("everyone", "Everyone", "Anyone on Velo can reply to your posts"),
    FOLLOWERS("followers", "Followers", "Only people following you can comment"),
    NOBODY("nobody", "Nobody", "Comments disabled across your posts");

    companion object {
        fun fromWire(raw: String?): CommentPrivacy =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: EVERYONE
    }
}

enum class StoryPrivacy(val wireValue: String, val label: String, val description: String) {
    EVERYONE("everyone", "Everyone", "Visible to all Velo creators"),
    FOLLOWERS("followers", "Followers", "Only your followers can view"),
    NOBODY("nobody", "Only Me", "Private draft stories");

    companion object {
        fun fromWire(raw: String?): StoryPrivacy =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: EVERYONE
    }
}

enum class ThemeMode(val wireValue: String, val label: String) {
    OBSIDIAN("obsidian", "Obsidian"),
    DARK("dark", "Slate Dark"),
    LIGHT("light", "Light");

    companion object {
        fun fromWire(raw: String?): ThemeMode =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: OBSIDIAN
    }
}

enum class LanguageMode(val wireValue: String, val label: String) {
    ENGLISH("en", "English (LTR)"),
    URDU("ur", "اردو (RTL)");

    companion object {
        fun fromWire(raw: String?): LanguageMode =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: ENGLISH
    }
}

enum class CommentReaction(val wireValue: String, val emoji: String, val fieldName: String) {
    HEART("heart", "❤️", "likesCount"),
    LAUGH("laugh", "😂", "laughCount"),
    WOW("wow", "😮", "wowCount"),
    SAD("sad", "😢", "sadCount"),
    FIRE("fire", "🔥", "fireCount");

    companion object {
        fun fromWire(raw: String?): CommentReaction? =
            entries.firstOrNull { it.wireValue == raw?.lowercase() }
    }
}

enum class DuetLayout(val wireValue: String, val label: String) {
    SIDE_BY_SIDE("side_by_side", "Side by Side"),
    TOP_BOTTOM("top_bottom", "Top & Bottom"),
    PIP("pip", "React PiP");

    companion object {
        fun fromWire(raw: String?): DuetLayout =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: SIDE_BY_SIDE
    }
}

enum class DuetFilter(val wireValue: String, val label: String) {
    NONE("none", "Original"),
    INDIGO("indigo", "Indigo"),
    NOIR("noir", "Noir"),
    CYBER("cyber", "Cyber"),
    WARM("warm", "Warm");

    companion object {
        fun fromWire(raw: String?): DuetFilter =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: NONE
    }
}

data class SoundTrack(
    val id: String,
    val title: String,
    val artist: String
)

val VeloSoundCatalog = listOf(
    SoundTrack("sound_midnight_pulse", "Midnight Pulse", "Velo Originals"),
    SoundTrack("sound_indigo_drift", "Indigo Drift (Slowed)", "Kairo Synth"),
    SoundTrack("sound_neon_rain", "Neon Rain Loop", "Shibuya Lo-Fi"),
    SoundTrack("sound_obsidian_echo", "Obsidian Echo", "Velo Studio")
)

fun resolveSoundTrack(soundId: String, soundTitle: String): SoundTrack {
    return VeloSoundCatalog.firstOrNull { it.id == soundId }
        ?: SoundTrack(
            id = soundId.ifBlank { "sound_midnight_pulse" },
            title = soundTitle.ifBlank { "Midnight Pulse" },
            artist = "Velo Original Audio"
        )
}

const val VELO_ADMIN_EMAIL = "zorvexapk407@gmail.com"
const val VELO_EASYPAISA_NUMBER = "03195198684"
const val VELO_EASYPAISA_TITLE = "Velo Official"

enum class NameAnimationStyle(
    val wireValue: String,
    val label: String,
    val description: String,
    val verifiedOnly: Boolean = true
) {
    NONE("none", "Classic", "Clean static display name", false),
    RAINBOW_SHIMMER("rainbow_shimmer", "Rainbow Shimmer", "Flowing prism gradient sweep", true),
    ELECTRIC_GLOW("electric_glow", "Electric Glow", "Pulsing indigo & cyan aura", true),
    GOLD_MARQUEE("gold_marquee", "Royal Gold", "Polished metallic gold shimmer", true),
    CYBER_PULSE("cyber_pulse", "Cyber Pulse", "Kinetic neon violet strobe", true),
    NEON_FIRE("neon_fire", "Neon Fire", "Molten coral-amber gradient wave", true),
    ROYAL_AURORA("royal_aurora", "Royal Aurora", "Northern lights emerald-indigo flow", true);

    companion object {
        fun fromWire(raw: String?): NameAnimationStyle =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: NONE
    }
}

enum class VerificationPlan(
    val wireValue: String,
    val label: String,
    val durationLabel: String,
    val amountPkr: Int,
    val durationDays: Long,
    val badgeTag: String = ""
) {
    ONE_MONTH("1_month", "1 Month", "30 Days", 250, 30L, "Starter"),
    THREE_MONTHS("3_months", "3 Months", "90 Days", 550, 90L, "Save Rs 200"),
    ONE_YEAR("1_year", "1 Year", "365 Days", 2250, 365L, "Best Value");

    companion object {
        fun fromWire(raw: String?): VerificationPlan =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: ONE_MONTH
    }
}

enum class VerifiedCountry(
    val wireValue: String,
    val label: String,
    val flagEmoji: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val crownHex: Long,
    val verticalStripes: Boolean = false,
    val emblemType: String = "none" // crescent, circle, maple, diamond, union, stars
) {
    GLOBAL("global", "Global", "🌐", 0xFF6366F1, 0xFF22D3EE, 0xFFA855F7, 0xFFFACC15, false, "none"),
    PK("pk", "Pakistan", "🇵🇰", 0xFF01411C, 0xFF16A34A, 0xFFFFFFFF, 0xFFFACC15, false, "crescent"),
    IN("in", "India", "🇮🇳", 0xFFF97316, 0xFFFFFFFF, 0xFF16A34A, 0xFFFACC15, false, "wheel"),
    BD("bd", "Bangladesh", "🇧🇩", 0xFF006A4E, 0xFF10B981, 0xFFF42A41, 0xFFFACC15, false, "circle"),
    US("us", "USA", "🇺🇸", 0xFF1E3A8A, 0xFFDC2626, 0xFFFFFFFF, 0xFFE2E8F0, false, "stars"),
    GB("gb", "UK", "🇬🇧", 0xFF1D4ED8, 0xFFDC2626, 0xFFFFFFFF, 0xFFFACC15, false, "union"),
    CA("ca", "Canada", "🇨🇦", 0xFFEF4444, 0xFFFFFFFF, 0xFFB91C1C, 0xFFE2E8F0, true, "maple"),
    DE("de", "Germany", "🇩🇪", 0xFF18181B, 0xFFDC2626, 0xFFFACC15, 0xFFFACC15, false, "none"),
    FR("fr", "France", "🇫🇷", 0xFF2563EB, 0xFFFFFFFF, 0xFFEF4444, 0xFFE2E8F0, true, "none"),
    TR("tr", "Türkiye", "🇹🇷", 0xFFE11D48, 0xFF991B1B, 0xFFFFFFFF, 0xFFFACC15, false, "crescent"),
    AE("ae", "U.A.E", "🇦🇪", 0xFF16A34A, 0xFFFFFFFF, 0xFF18181B, 0xFFFACC15, false, "bar_red"),
    SA("sa", "Saudi Arabia", "🇸🇦", 0xFF047857, 0xFF22C55E, 0xFFFFFFFF, 0xFFFACC15, false, "script"),
    CN("cn", "China", "🇨🇳", 0xFFDC2626, 0xFFEF4444, 0xFFFACC15, 0xFFFACC15, false, "stars_gold"),
    RU("ru", "Russia", "🇷🇺", 0xFFFFFFFF, 0xFF2563EB, 0xFFDC2626, 0xFFE2E8F0, false, "none"),
    JP("jp", "Japan", "🇯🇵", 0xFFFFFFFF, 0xFFF472B6, 0xFFE11D48, 0xFFE2E8F0, false, "circle"),
    AU("au", "Australia", "🇦🇺", 0xFF1E3A8A, 0xFF38BDF8, 0xFFDC2626, 0xFFFACC15, false, "stars"),
    BR("br", "Brazil", "🇧🇷", 0xFF16A34A, 0xFFFACC15, 0xFF2563EB, 0xFFFACC15, false, "diamond"),
    NL("nl", "Netherlands", "🇳🇱", 0xFFDC2626, 0xFFFFFFFF, 0xFF2563EB, 0xFFE2E8F0, false, "none");

    companion object {
        fun fromWire(raw: String?): VerifiedCountry =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: GLOBAL
    }
}

enum class AdType(val wireValue: String, val label: String, val description: String) {
    APP_OPEN("app_open", "App Open", "Full-screen on app launch with top Skip button"),
    BANNER("banner", "Banner", "Compact strip across feeds & Explore"),
    INTERSTITIAL("interstitial", "Interstitial", "Full-screen promo between sessions"),
    FEED_CARD("feed_card", "Feed Card", "Native card inside Home feed"),
    SPARK_PROMO("spark_promo", "Spark Promo", "Vertical 9:16 promo card");

    companion object {
        fun fromWire(raw: String?): AdType =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: APP_OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class MediaEditOptions(
    val filter: MediaFilter = MediaFilter.NORMAL,
    val brightness: Float = 1.0f,
    val contrast: Float = 1.0f,
    val saturation: Float = 1.0f,
    val vignette: Boolean = false,
    val softBlur: Boolean = false,
    val overlayText: String = "",
    val stickerEmoji: String = "",
    val locationTag: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarKey: String = "img_spark_kinetic_studio",
    val coverKey: String = "img_photo_midnight_horizon",
    val pronouns: String = "",
    val category: String = "",
    val website: String = "",
    val location: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val socialYoutube: String = "",
    val socialInstagram: String = "",
    val socialTiktok: String = "",
    val socialX: String = "",
    val onlineStatus: Boolean = true,
    val privateAccount: Boolean = false,
    val discoverable: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val isVerified: Boolean = false,
    val verifiedPlan: String = "",
    val verifiedUntilMs: Long = 0L,
    val verifiedCountry: String = "",
    val nameAnimation: String = NameAnimationStyle.NONE.wireValue,
    val hideAds: Boolean = true,
    val isSuspended: Boolean = false,
    val suspendedReason: String = "",
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isVerifiedActive: Boolean
        get() = isVerified && (verifiedUntilMs == 0L || verifiedUntilMs > System.currentTimeMillis())

    val activeAnimation: NameAnimationStyle
        get() = if (isVerifiedActive) NameAnimationStyle.fromWire(nameAnimation) else NameAnimationStyle.NONE

    val countryEnum: VerifiedCountry
        get() = VerifiedCountry.fromWire(verifiedCountry)

    val planEnum: VerificationPlan?
        get() = if (verifiedPlan.isNotBlank()) VerificationPlan.fromWire(verifiedPlan) else null
}

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarKey: String = "img_spark_kinetic_studio",
    val plan: String = VerificationPlan.ONE_MONTH.wireValue,
    val amountPkr: Long = 250L,
    val transactionId: String = "",
    val senderNumber: String = "",
    val paymentProofKey: String = "",
    val requestedAnimation: String = NameAnimationStyle.RAINBOW_SHIMMER.wireValue,
    val verifiedCountry: String = VerifiedCountry.PK.wireValue,
    val note: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val planEnum: VerificationPlan
        get() = VerificationPlan.fromWire(plan)
    val animationEnum: NameAnimationStyle
        get() = NameAnimationStyle.fromWire(requestedAnimation)
    val countryEnum: VerifiedCountry
        get() = VerifiedCountry.fromWire(verifiedCountry)
}

@Keep
@IgnoreExtraProperties
data class VeloAd(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val adType: String = AdType.APP_OPEN.wireValue,
    val mediaKey: String = "img_spark_neon_city",
    val ctaLabel: String = "Learn More",
    val ctaUrl: String = "",
    val durationSec: Long = 15L,
    val active: Boolean = true,
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val skipsCount: Long = 0L,
    val clicksCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AdType
        get() = AdType.fromWire(adType)
    val clampedDurationSec: Int
        get() = durationSec.toInt().coerceIn(10, 180)
}

@Keep
@IgnoreExtraProperties
data class AppGlobalConfig(
    @DocumentId val id: String = "global",
    val adsEnabled: Boolean = true,
    val verifiedAdFree: Boolean = true,
    val easyPaisaNumber: String = VELO_EASYPAISA_NUMBER,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dataSaver: Boolean = false,
    val hdUpload: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollows: Boolean = true,
    val whoCanDm: String = DmPrivacy.EVERYONE.wireValue,
    val whoCanComment: String = CommentPrivacy.EVERYONE.wireValue,
    val whoCanViewStories: String = StoryPrivacy.EVERYONE.wireValue,
    val showActivityStatus: Boolean = true,
    val hideLikeCountsDefault: Boolean = false,
    val themeMode: String = ThemeMode.OBSIDIAN.wireValue,
    val languageCode: String = LanguageMode.ENGLISH.wireValue,
    val autoplayVideos: Boolean = true,
    val reduceMotion: Boolean = false,
    val captionsDefault: Boolean = false,
    val notifyMasterMute: Boolean = false,
    val notifyDms: Boolean = true,
    val notifyStoryReplies: Boolean = true,
    val notifyMentions: Boolean = true,
    val twoFactorEnabled: Boolean = false,
    val loginAlerts: Boolean = true,
    val saveOriginalPosts: Boolean = false,
    val allowSparksRemix: Boolean = true,
    val mutedWords: List<String> = emptyList(),
    val restrictedUserIds: List<String> = emptyList(),
    val accountDeactivated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val dmPrivacy: DmPrivacy
        get() = DmPrivacy.fromWire(whoCanDm)
    val commentPrivacy: CommentPrivacy
        get() = CommentPrivacy.fromWire(whoCanComment)
    val storyPrivacy: StoryPrivacy
        get() = StoryPrivacy.fromWire(whoCanViewStories)
    val theme: ThemeMode
        get() = ThemeMode.fromWire(themeMode)
    val language: LanguageMode
        get() = LanguageMode.fromWire(languageCode)
}

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarKey: String = "img_spark_kinetic_studio",
    val authorPrivate: Boolean = false,
    val postType: String = PostType.PHOTO.wireValue,
    val caption: String = "",
    val mediaKey: String = "img_photo_midnight_horizon",
    val mediaQuality: String = "HD",
    val mediaFilter: String = MediaFilter.NORMAL.wireValue,
    val brightness: Double = 1.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val vignette: Boolean = false,
    val softBlur: Boolean = false,
    val overlayText: String = "",
    val stickerEmoji: String = "",
    val locationTag: String = "",
    val hashtags: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val durationSec: Long = 0L,
    val publicVisible: Boolean = true,
    val allowComments: Boolean = true,
    val hideLikeCount: Boolean = false,
    val pinnedOnProfile: Boolean = false,
    val allowDuet: Boolean = true,
    val duetOfPostId: String = "",
    val duetOfUsername: String = "",
    val duetLayout: String = "",
    val duetFilter: String = "",
    val soundId: String = "sound_midnight_pulse",
    val soundTitle: String = "Midnight Pulse",
    val repostsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val authorWhoCanComment: String = CommentPrivacy.EVERYONE.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val type: PostType
        get() = PostType.fromWire(postType)
    val hasDuetOrigin: Boolean
        get() = duetOfPostId.isNotBlank() && duetOfUsername.isNotBlank()
    val editOptions: MediaEditOptions
        get() = MediaEditOptions(
            filter = MediaFilter.fromWire(mediaFilter),
            brightness = brightness.toFloat().coerceIn(0.4f, 1.6f),
            contrast = contrast.toFloat().coerceIn(0.4f, 1.6f),
            saturation = saturation.toFloat().coerceIn(0f, 2.2f),
            vignette = vignette,
            softBlur = softBlur,
            overlayText = overlayText,
            stickerEmoji = stickerEmoji,
            locationTag = locationTag
        )
}

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarKey: String = "img_spark_kinetic_studio",
    val mediaKey: String = "img_spark_neon_city",
    val mediaType: String = "photo",
    val caption: String = "",
    val overlayText: String = "",
    val stickerEmoji: String = "",
    val filterName: String = MediaFilter.NORMAL.wireValue,
    val brightness: Double = 1.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val vignette: Boolean = false,
    val softBlur: Boolean = false,
    val likesCount: Long = 0L,
    val publicVisible: Boolean = true,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isExpired: Boolean
        get() {
            val exp = expiresAt?.seconds ?: return false
            return exp <= (System.currentTimeMillis() / 1000L)
        }
    val editOptions: MediaEditOptions
        get() = MediaEditOptions(
            filter = MediaFilter.fromWire(filterName),
            brightness = brightness.toFloat().coerceIn(0.4f, 1.6f),
            contrast = contrast.toFloat().coerceIn(0.4f, 1.6f),
            saturation = saturation.toFloat().coerceIn(0f, 2.2f),
            vignette = vignette,
            softBlur = softBlur,
            overlayText = overlayText,
            stickerEmoji = stickerEmoji
        )
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantUsernames: Map<String, String> = emptyMap(),
    val participantAvatars: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val unreadBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUserId(currentUserId: String): String =
        participantIds.firstOrNull { it != currentUserId } ?: ""
    fun otherName(currentUserId: String): String {
        val id = otherUserId(currentUserId)
        return participantNames[id]?.takeIf { it.isNotBlank() } ?: "Velo Creator"
    }
    fun otherUsername(currentUserId: String): String {
        val id = otherUserId(currentUserId)
        return participantUsernames[id]?.takeIf { it.isNotBlank() } ?: "creator"
    }
    fun otherAvatar(currentUserId: String): String {
        val id = otherUserId(currentUserId)
        return participantAvatars[id]?.takeIf { it.isNotBlank() } ?: "img_spark_kinetic_studio"
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val recipientId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val mediaKey: String = "",
    val mediaType: String = "text",
    val storyId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUserId: String = "",
    val targetUsername: String = "",
    val targetDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProblemReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Bug",
    val description: String = "",
    val status: String = "submitted",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val postAuthorId: String = "",
    val text: String = "",
    val parentCommentId: String = "",
    val replyToUsername: String = "",
    val stickerTag: String = "",
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val likesCount: Long = 0L,
    val laughCount: Long = 0L,
    val wowCount: Long = 0L,
    val sadCount: Long = 0L,
    val fireCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun countFor(reaction: CommentReaction): Long = when (reaction) {
        CommentReaction.HEART -> likesCount
        CommentReaction.LAUGH -> laughCount
        CommentReaction.WOW -> wowCount
        CommentReaction.SAD -> sadCount
        CommentReaction.FIRE -> fireCount
    }

    val totalReactions: Long
        get() = likesCount + laughCount + wowCount + sadCount + fireCount
}

@Keep
@IgnoreExtraProperties
data class SavedCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val postIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorDisplayName: String = "",
    val type: String = "like",
    val postId: String = "",
    val message: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val targetUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPostEdge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
