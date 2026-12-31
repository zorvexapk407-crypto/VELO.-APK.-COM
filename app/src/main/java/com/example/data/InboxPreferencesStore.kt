package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ChatWallpaperPreset(
    val wireValue: String,
    val label: String,
    val gradientStartHex: Long,
    val gradientMidHex: Long,
    val gradientEndHex: Long,
    val accentHex: Long
) {
    VELO_MIDNIGHT("velo_midnight", "Velo Midnight", 0xFF0A0A14, 0xFF151633, 0xFF0E0F1F, 0xFF6366F1),
    OBSIDIAN_MINIMAL("obsidian", "Obsidian", 0xFF07070B, 0xFF101018, 0xFF07070B, 0xFF818CF8),
    AURORA_GRID("aurora", "Aurora", 0xFF081421, 0xFF12233E, 0xFF1A1236, 0xFF22D3EE),
    NEON_CYBER("neon_cyber", "Neon Cyber", 0xFF0D081D, 0xFF1D103D, 0xFF091B2B, 0xFFA855F7),
    ROYAL_GOLD("royal_gold", "Royal Gold", 0xFF120F08, 0xFF261D0D, 0xFF0E0B07, 0xFFF59E0B),
    DEEP_OCEAN("deep_ocean", "Deep Ocean", 0xFF05131B, 0xFF0B2738, 0xFF081726, 0xFF10B981),
    CUSTOM("custom", "Custom", 0xFF0A0A0F, 0xFF16161F, 0xFF0A0A0F, 0xFF6366F1);

    companion object {
        fun fromWire(value: String?): ChatWallpaperPreset =
            entries.firstOrNull { it.wireValue == value } ?: VELO_MIDNIGHT

        val builtInPresets: List<ChatWallpaperPreset> = entries.filter { it != CUSTOM }
    }
}

enum class ChatBubbleTheme(
    val wireValue: String,
    val label: String,
    val colorHex: Long
) {
    INDIGO("indigo", "Indigo", 0xFF6366F1),
    CYAN("cyan", "Cyan", 0xFF06B6D4),
    EMERALD("emerald", "Emerald", 0xFF10B981),
    AMBER("amber", "Amber", 0xFFF59E0B),
    ROSE("rose", "Rose", 0xFFF43F5E),
    VIOLET("violet", "Violet", 0xFF8B5CF6);

    val color: Color get() = Color(colorHex)

    companion object {
        fun fromWire(value: String?): ChatBubbleTheme =
            entries.firstOrNull { it.wireValue == value } ?: INDIGO
    }
}

enum class ChatFontSize(
    val wireValue: String,
    val label: String,
    val bodySp: TextUnit
) {
    COMPACT("compact", "Compact", 13.sp),
    STANDARD("standard", "Standard", 15.sp),
    LARGE("large", "Large", 17.sp);

    companion object {
        fun fromWire(value: String?): ChatFontSize =
            entries.firstOrNull { it.wireValue == value } ?: STANDARD
    }
}

data class InboxPrefs(
    val wallpaperPreset: ChatWallpaperPreset = ChatWallpaperPreset.VELO_MIDNIGHT,
    val customWallpaperUri: String = "",
    val wallpaperDim: Float = 0.35f,
    val showVeloWatermark: Boolean = true,
    val bubbleTheme: ChatBubbleTheme = ChatBubbleTheme.INDIGO,
    val fontSize: ChatFontSize = ChatFontSize.STANDARD,
    val readReceipts: Boolean = true,
    val typingIndicator: Boolean = true,
    val enterToSend: Boolean = true,
    val autoDownloadMedia: Boolean = true,
    val muteNotificationSound: Boolean = false,
    val pinnedConversationIds: Set<String> = emptySet(),
    val mutedConversationIds: Set<String> = emptySet()
)

class InboxPreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readPrefs())
    val state: StateFlow<InboxPrefs> = _state.asStateFlow()

    private fun readPrefs(): InboxPrefs {
        return InboxPrefs(
            wallpaperPreset = ChatWallpaperPreset.fromWire(prefs.getString(KEY_WALLPAPER_PRESET, null)),
            customWallpaperUri = prefs.getString(KEY_CUSTOM_WALLPAPER, "").orEmpty(),
            wallpaperDim = prefs.getFloat(KEY_WALLPAPER_DIM, 0.35f).coerceIn(0.05f, 0.85f),
            showVeloWatermark = prefs.getBoolean(KEY_SHOW_WATERMARK, true),
            bubbleTheme = ChatBubbleTheme.fromWire(prefs.getString(KEY_BUBBLE_THEME, null)),
            fontSize = ChatFontSize.fromWire(prefs.getString(KEY_FONT_SIZE, null)),
            readReceipts = prefs.getBoolean(KEY_READ_RECEIPTS, true),
            typingIndicator = prefs.getBoolean(KEY_TYPING_INDICATOR, true),
            enterToSend = prefs.getBoolean(KEY_ENTER_TO_SEND, true),
            autoDownloadMedia = prefs.getBoolean(KEY_AUTO_DOWNLOAD, true),
            muteNotificationSound = prefs.getBoolean(KEY_MUTE_SOUND, false),
            pinnedConversationIds = prefs.getStringSet(KEY_PINNED_CONVS, emptySet())?.toSet() ?: emptySet(),
            mutedConversationIds = prefs.getStringSet(KEY_MUTED_CONVS, emptySet())?.toSet() ?: emptySet()
        )
    }

    fun update(transform: (InboxPrefs) -> InboxPrefs) {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit()
            .putString(KEY_WALLPAPER_PRESET, next.wallpaperPreset.wireValue)
            .putString(KEY_CUSTOM_WALLPAPER, next.customWallpaperUri)
            .putFloat(KEY_WALLPAPER_DIM, next.wallpaperDim.coerceIn(0.05f, 0.85f))
            .putBoolean(KEY_SHOW_WATERMARK, next.showVeloWatermark)
            .putString(KEY_BUBBLE_THEME, next.bubbleTheme.wireValue)
            .putString(KEY_FONT_SIZE, next.fontSize.wireValue)
            .putBoolean(KEY_READ_RECEIPTS, next.readReceipts)
            .putBoolean(KEY_TYPING_INDICATOR, next.typingIndicator)
            .putBoolean(KEY_ENTER_TO_SEND, next.enterToSend)
            .putBoolean(KEY_AUTO_DOWNLOAD, next.autoDownloadMedia)
            .putBoolean(KEY_MUTE_SOUND, next.muteNotificationSound)
            .putStringSet(KEY_PINNED_CONVS, HashSet(next.pinnedConversationIds))
            .putStringSet(KEY_MUTED_CONVS, HashSet(next.mutedConversationIds))
            .apply()
    }

    fun togglePinned(conversationId: String) {
        if (conversationId.isBlank()) return
        update { cur ->
            val nextSet = cur.pinnedConversationIds.toMutableSet()
            if (!nextSet.add(conversationId)) nextSet.remove(conversationId)
            cur.copy(pinnedConversationIds = nextSet)
        }
    }

    fun toggleMuted(conversationId: String) {
        if (conversationId.isBlank()) return
        update { cur ->
            val nextSet = cur.mutedConversationIds.toMutableSet()
            if (!nextSet.add(conversationId)) nextSet.remove(conversationId)
            cur.copy(mutedConversationIds = nextSet)
        }
    }

    fun resetWallpaper() {
        update {
            it.copy(
                wallpaperPreset = ChatWallpaperPreset.VELO_MIDNIGHT,
                customWallpaperUri = "",
                wallpaperDim = 0.35f,
                showVeloWatermark = true
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "velo_inbox_prefs"
        private const val KEY_WALLPAPER_PRESET = "wallpaper_preset"
        private const val KEY_CUSTOM_WALLPAPER = "custom_wallpaper_uri"
        private const val KEY_WALLPAPER_DIM = "wallpaper_dim"
        private const val KEY_SHOW_WATERMARK = "show_velo_watermark"
        private const val KEY_BUBBLE_THEME = "bubble_theme"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_READ_RECEIPTS = "read_receipts"
        private const val KEY_TYPING_INDICATOR = "typing_indicator"
        private const val KEY_ENTER_TO_SEND = "enter_to_send"
        private const val KEY_AUTO_DOWNLOAD = "auto_download_media"
        private const val KEY_MUTE_SOUND = "mute_notification_sound"
        private const val KEY_PINNED_CONVS = "pinned_conversation_ids"
        private const val KEY_MUTED_CONVS = "muted_conversation_ids"
    }
}
