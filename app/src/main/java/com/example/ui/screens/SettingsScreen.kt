package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MotionPhotosOff
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.Coil
import com.example.data.CommentPrivacy
import com.example.data.DmPrivacy
import com.example.data.LanguageMode
import com.example.data.StoryPrivacy
import com.example.data.ThemeMode
import com.example.ui.components.VeloGlassCard
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.VeloUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    uiState: VeloUiState,
    currentUserId: String,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onPrivateAccountChange: (Boolean) -> Unit,
    onToggleSetting: (field: String, value: Boolean, label: String) -> Unit,
    onWhoCanDmChange: (DmPrivacy) -> Unit,
    onWhoCanCommentChange: (CommentPrivacy) -> Unit,
    onWhoCanViewStoriesChange: (StoryPrivacy) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageModeChange: (LanguageMode) -> Unit,
    onUnblockUser: (String, String) -> Unit,
    onToggleRestrict: (String, String) -> Unit,
    onAddMutedWord: (String) -> Unit,
    onRemoveMutedWord: (String) -> Unit,
    onSubmitProblem: (String, String, () -> Unit) -> Unit,
    onResetPreferences: () -> Unit,
    onToast: (String) -> Unit,
    onSignOut: () -> Unit,
    backendConfig: com.example.data.ResolvedBackendConfig = com.example.data.ResolvedBackendConfig(com.example.data.BackendMode.CLOUD, null, "Default"),
    backendStatus: com.example.data.BackendStatus = com.example.data.BackendStatus.CloudOnly,
    isTestingBackend: Boolean = false,
    settingsSyncBanner: com.example.viewmodel.SettingsSyncBanner? = null,
    onSaveBackendConfig: (com.example.data.BackendMode, String) -> Unit = { _, _ -> },
    onTestBackendConnection: () -> Unit = {},
    onResetBackendConfig: () -> Unit = {},
    isAdmin: Boolean = false,
    onOpenVerification: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onToggleHideAds: (Boolean) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val settings = uiState.settings
    val profile = uiState.profile
    var searchQuery by remember { mutableStateOf("") }

    var showBlocked by remember { mutableStateOf(false) }
    var showRestricted by remember { mutableStateOf(false) }
    var showMutedWords by remember { mutableStateOf(false) }
    var showReportProblem by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showDashboard by remember { mutableStateOf(false) }
    var showSessions by remember { mutableStateOf(false) }
    var showBackendDialog by remember { mutableStateOf(false) }
    var showDeactivateConfirm by remember { mutableStateOf(false) }
    var showPasswordInfo by remember { mutableStateOf(false) }

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isBlank() || keywords.any { it.lowercase().contains(q) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                        Text("All controls persist live to Cloud Firestore", style = MaterialTheme.typography.bodySmall, color = LocalVeloColors.current.textTertiary)
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = LocalVeloColors.current.glassBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
                )
            }
        }

        // Backend Connection Test Banner (GET /health & PUT /api/settings/u1 status)
        item {
            BackendConnectionBanner(
                config = backendConfig,
                status = backendStatus,
                isTesting = isTestingBackend,
                syncBanner = settingsSyncBanner,
                onTestHealth = onTestBackendConnection,
                onConfigure = { showBackendDialog = true }
            )
        }

        // Verified Badge & Admin Controls
        if (matches("verified", "badge", "animation", "ads", "ad free", "easypaisa", "admin", "panel")) {
            item {
                SettingsGroupHeader("Verification & Platform")
                VeloGlassCard {
                    SettingsActionRow(
                        Icons.Filled.Verified,
                        Color(0xFF38BDF8),
                        if (profile?.isVerifiedActive == true) "Verified Badge (Active)" else "Get Verified Badge",
                        "Rs 250 / 550 / 2,250 • EasyPaisa • Animated Name & Ad-Free",
                        onOpenVerification,
                        "setting_open_verification"
                    )
                    if (profile?.isVerifiedActive == true) {
                        HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                        SettingsToggleRow(
                            Icons.Filled.VisibilityOff,
                            Color(0xFF34D399),
                            "Hide Ads (Verified Perk)",
                            "Block App-Open, Feed & Banner ads across Velo",
                            profile.hideAds,
                            onToggleHideAds,
                            "setting_hide_ads"
                        )
                    }
                    if (isAdmin) {
                        HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                        SettingsActionRow(
                            Icons.Filled.AdminPanelSettings,
                            Color(0xFFFBBF24),
                            "Admin Panel",
                            "Users, Verify Approvals, Ads Manager (10s–3m) & Reports",
                            onOpenAdminPanel,
                            "setting_open_admin_panel"
                        )
                    }
                }
            }
        }

        // 1. Account Center
        if (matches("account", "edit profile", "privacy", "password", "linked", "download", "export", "deactivate", "delete")) {
            item {
                SettingsGroupHeader("Account Center")
                VeloGlassCard {
                    SettingsActionRow(Icons.Filled.Person, MaterialTheme.colorScheme.primary, "Edit Profile", "Avatar, cover, bio, links & details", onOpenEditProfile, "setting_edit_profile")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Lock, LocalVeloColors.current.amber, "Private Account", "Hide posts from non-followers", profile?.privateAccount ?: false, onPrivateAccountChange, "setting_private_account")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.Security, LocalVeloColors.current.cyan, "Change Password & Sign-In", Firebase.auth.currentUser?.email ?: "Managed by Google Sign-In", { showPasswordInfo = true }, "setting_password_info")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.Link, LocalVeloColors.current.violet, "Linked Accounts", "Google Account connected", { onToast("Google account is linked & verified") }, "setting_linked_accounts")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.Download, LocalVeloColors.current.emerald, "Download My Data", "Export JSON of profile, posts & settings", {
                        shareUserDataExport(context, uiState)
                        onToast("Data export ready")
                    }, "setting_download_data")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.DeleteForever, LocalVeloColors.current.rose, "Deactivate Account", if (settings.accountDeactivated) "Marked deactivated" else "Temporarily hide account", { showDeactivateConfirm = true }, "setting_deactivate")
                }
            }
        }

        // 2. Privacy & Safety
        if (matches("privacy", "safety", "dm", "comment", "story", "activity", "online", "like count", "block", "restrict", "muted")) {
            item {
                SettingsGroupHeader("Privacy & Safety")
                VeloGlassCard {
                    SettingsToggleRow(Icons.Filled.Person, LocalVeloColors.current.emerald, "Show Activity Status", "Show online dot on Inbox & chats", settings.showActivityStatus, { onToggleSetting("showActivityStatus", it, "Activity Status") }, "setting_activity_status")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.VisibilityOff, LocalVeloColors.current.violet, "Hide Like Counts", "Hide counts across feeds by default", settings.hideLikeCountsDefault, { onToggleSetting("hideLikeCountsDefault", it, "Hide Like Counts") }, "setting_hide_likes")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.Block, LocalVeloColors.current.rose, "Blocked Users", "${uiState.blockedUsers.size} blocked", { showBlocked = true }, "setting_blocked_users")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.Shield, LocalVeloColors.current.amber, "Restricted Accounts", "${settings.restrictedUserIds.size} restricted", { showRestricted = true }, "setting_restricted_users")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsActionRow(Icons.Filled.FilterAltOff, LocalVeloColors.current.cyan, "Muted Words Filter", "${settings.mutedWords.size} muted words", { showMutedWords = true }, "setting_muted_words")
                }
                Spacer(Modifier.height(10.dp))
                SegmentedSettingCard("Who Can DM", DmPrivacy.entries, settings.dmPrivacy, { it.label }, { it.description }, onWhoCanDmChange, "setting_dm")
                Spacer(Modifier.height(10.dp))
                SegmentedSettingCard("Who Can Comment", CommentPrivacy.entries, settings.commentPrivacy, { it.label }, { it.description }, onWhoCanCommentChange, "setting_comment")
                Spacer(Modifier.height(10.dp))
                SegmentedSettingCard("Who Can View My Stories", StoryPrivacy.entries, settings.storyPrivacy, { it.label }, { it.description }, onWhoCanViewStoriesChange, "setting_story_privacy")
            }
        }

        // 3. Content & Display
        if (matches("content", "display", "theme", "light", "dark", "obsidian", "language", "urdu", "rtl", "autoplay", "data saver", "hd", "motion", "captions", "subtitle")) {
            item {
                SettingsGroupHeader("Content & Display")
                SegmentedSettingCard("App Theme", ThemeMode.entries, settings.theme, { it.label }, { "Switches live across Velo" }, onThemeModeChange, "setting_theme")
                Spacer(Modifier.height(10.dp))
                SegmentedSettingCard("Language & Direction", LanguageMode.entries, settings.language, { it.label }, { if (settings.language == LanguageMode.URDU) "RTL direction active" else "LTR direction active" }, onLanguageModeChange, "setting_language")
                Spacer(Modifier.height(10.dp))
                VeloGlassCard {
                    SettingsToggleRow(Icons.Filled.PlayArrow, MaterialTheme.colorScheme.primary, "Autoplay Videos", "Auto-start Sparks motion playback", settings.autoplayVideos, { onToggleSetting("autoplayVideos", it, "Autoplay Videos") }, "setting_autoplay")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.DataSaverOn, LocalVeloColors.current.cyan, "Data Saver", "Pause Sparks autoplay & lower previews", settings.dataSaver, { onToggleSetting("dataSaver", it, "Data Saver") }, "setting_data_saver")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Hd, MaterialTheme.colorScheme.primary, "HD Uploads", "Publish new posts in 1080p HD", settings.hdUpload, { onToggleSetting("hdUpload", it, "HD Upload") }, "setting_hd_upload")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.MotionPhotosOff, LocalVeloColors.current.amber, "Reduce Motion", "Calm animations across Sparks & UI", settings.reduceMotion, { onToggleSetting("reduceMotion", it, "Reduce Motion") }, "setting_reduce_motion")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.ClosedCaption, LocalVeloColors.current.violet, "Captions Default", "Show CC badge on Sparks & Videos", settings.captionsDefault, { onToggleSetting("captionsDefault", it, "Captions Default") }, "setting_captions")
                }
            }
        }

        // 4. Notifications
        if (matches("notification", "mute", "like", "comment", "follow", "dm", "story", "mention")) {
            item {
                SettingsGroupHeader("Notifications")
                VeloGlassCard {
                    SettingsToggleRow(Icons.Filled.NotificationsOff, LocalVeloColors.current.rose, "Master Mute", "Silence all unread badges & alerts", settings.notifyMasterMute, { onToggleSetting("notifyMasterMute", it, "Master Mute") }, "setting_notify_mute")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Favorite, LocalVeloColors.current.rose, "Likes", "Post and Spark likes", settings.notifyLikes, { onToggleSetting("notifyLikes", it, "Like alerts") }, "setting_notify_likes")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.ChatBubble, MaterialTheme.colorScheme.primary, "Comments", "Replies & threads on your posts", settings.notifyComments, { onToggleSetting("notifyComments", it, "Comment alerts") }, "setting_notify_comments")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.PersonAdd, LocalVeloColors.current.emerald, "New Followers", "When creators follow you", settings.notifyFollows, { onToggleSetting("notifyFollows", it, "Follow alerts") }, "setting_notify_follows")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.ChatBubble, LocalVeloColors.current.cyan, "Direct Messages", "Incoming Inbox chats", settings.notifyDms, { onToggleSetting("notifyDms", it, "DM alerts") }, "setting_notify_dms")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Brightness6, LocalVeloColors.current.amber, "Story Replies", "Replies to your 24h stories", settings.notifyStoryReplies, { onToggleSetting("notifyStoryReplies", it, "Story reply alerts") }, "setting_notify_story_replies")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Person, LocalVeloColors.current.violet, "Live & Mentions", "@username mentions & remixes", settings.notifyMentions, { onToggleSetting("notifyMentions", it, "Mention alerts") }, "setting_notify_mentions")
                }
            }
        }

        // 5. Security & Login
        if (matches("security", "login", "session", "2fa", "two-factor", "alert")) {
            item {
                SettingsGroupHeader("Security & Login")
                VeloGlassCard {
                    SettingsActionRow(Icons.Filled.Security, LocalVeloColors.current.cyan, "Active Sessions", "${Build.MODEL} • Active now", { showSessions = true }, "setting_sessions")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Shield, LocalVeloColors.current.emerald, "Two-Factor Auth (2FA)", "Extra verification state enabled", settings.twoFactorEnabled, { onToggleSetting("twoFactorEnabled", it, "Two-Factor Auth") }, "setting_2fa")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Lock, LocalVeloColors.current.amber, "Login Alerts", "Alert when signing in on new devices", settings.loginAlerts, { onToggleSetting("loginAlerts", it, "Login Alerts") }, "setting_login_alerts")
                }
            }
        }

        // 6. Creator & Monetization Tools
        if (matches("creator", "dashboard", "monetization", "save original", "remix", "duet")) {
            item {
                SettingsGroupHeader("Creator & Monetization Tools")
                VeloGlassCard {
                    SettingsActionRow(Icons.Filled.Analytics, MaterialTheme.colorScheme.primary, "Creator Dashboard", "${uiState.myPosts.size} posts • ${uiState.totalMyLikes} likes", { showDashboard = true }, "setting_creator_dashboard")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Save, LocalVeloColors.current.cyan, "Save Original Posts", "Keep copies in Velo studio cache", settings.saveOriginalPosts, { onToggleSetting("saveOriginalPosts", it, "Save Original Posts") }, "setting_save_original")
                    HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                    SettingsToggleRow(Icons.Filled.Repeat, LocalVeloColors.current.violet, "Allow Sparks Remix / Duet", "Default permission for new Sparks", settings.allowSparksRemix, { onToggleSetting("allowSparksRemix", it, "Allow Sparks Remix") }, "setting_allow_remix")
                }
            }
        }

        // 7. Help & Legal + Log Out
        item {
            SettingsGroupHeader("Help & Legal")
            VeloGlassCard {
                SettingsActionRow(Icons.Filled.BugReport, LocalVeloColors.current.amber, "Report a Problem", "${uiState.problemReports.size} submitted reports", { showReportProblem = true }, "setting_report_problem")
                HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                SettingsActionRow(Icons.Filled.Policy, LocalVeloColors.current.cyan, "Terms & Privacy", "Read Velo data & safety rules", { showTerms = true }, "setting_terms")
                HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                SettingsActionRow(Icons.Filled.CleaningServices, LocalVeloColors.current.emerald, "Clear Cache", "Clears local image cache & refreshes", {
                    runCatching { Coil.imageLoader(context).memoryCache?.clear() }
                    onToast("Local cache cleared")
                }, "setting_clear_cache")
                HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                val backendSubtitle = when (backendStatus) {
                    is com.example.data.BackendStatus.CloudOnly -> "Cloud (Firestore) • Default"
                    is com.example.data.BackendStatus.LocalConnected -> "Local connected: ${backendStatus.baseUrl}"
                    is com.example.data.BackendStatus.FallbackActive -> "Fallback (Firestore) • ${backendStatus.baseUrl}"
                }
                SettingsActionRow(
                    Icons.Filled.Link,
                    LocalVeloColors.current.violet,
                    "Backend & Self-Hosted API",
                    backendSubtitle,
                    { showBackendDialog = true },
                    "setting_backend_api"
                )
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onResetPreferences,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("setting_reset_preferences")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset Preferences to Defaults", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalVeloColors.current.rose.copy(alpha = 0.2f),
                    contentColor = LocalVeloColors.current.rose
                ),
                border = BorderStroke(1.dp, LocalVeloColors.current.rose.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("setting_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Log Out", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showBlocked) BlockedUsersDialog(uiState.blockedUsers, onUnblockUser) { showBlocked = false }
    if (showRestricted) RestrictedUsersDialog(uiState.allProfiles, currentUserId, settings.restrictedUserIds, onToggleRestrict) { showRestricted = false }
    if (showMutedWords) MutedWordsDialog(settings.mutedWords, onAddMutedWord, onRemoveMutedWord) { showMutedWords = false }
    if (showReportProblem) ReportProblemDialog(uiState.problemReports, onSubmitProblem) { showReportProblem = false }
    if (showTerms) TermsPrivacyDialog { showTerms = false }
    if (showDashboard) CreatorDashboardDialog(uiState) { showDashboard = false }
    if (showBackendDialog) {
        BackendServerDialog(
            config = backendConfig,
            status = backendStatus,
            onSave = onSaveBackendConfig,
            onTest = onTestBackendConnection,
            onReset = onResetBackendConfig,
            onDismiss = { showBackendDialog = false }
        )
    }
    if (showSessions) {
        AlertDialog(
            onDismissRequest = { showSessions = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Active Sessions") },
            text = { Text("${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})\nSigned in with Google • Current device session.") },
            confirmButton = { TextButton(onClick = { showSessions = false }) { Text("Done") } }
        )
    }
    if (showPasswordInfo) {
        AlertDialog(
            onDismissRequest = { showPasswordInfo = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Account Sign-In Security") },
            text = { Text("Your Velo account uses Google Sign-In via Android Credential Manager. Manage or change your password directly in your Google Account security settings.") },
            confirmButton = { TextButton(onClick = { showPasswordInfo = false }) { Text("Got it") } }
        )
    }
    if (showDeactivateConfirm) {
        AlertDialog(
            onDismissRequest = { showDeactivateConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(if (settings.accountDeactivated) "Reactivate Account?" else "Deactivate Account?") },
            text = { Text(if (settings.accountDeactivated) "Your profile will return to normal visibility." else "Marks your account as deactivated and enables Private Account mode so your posts stay hidden.") },
            confirmButton = {
                Button(
                    onClick = {
                        val next = !settings.accountDeactivated
                        onToggleSetting("accountDeactivated", next, "Account Deactivation")
                        if (next) onPrivateAccountChange(true)
                        showDeactivateConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalVeloColors.current.rose)
                ) { Text(if (settings.accountDeactivated) "Reactivate" else "Deactivate") }
            },
            dismissButton = { TextButton(onClick = { showDeactivateConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BackendConnectionBanner(
    config: com.example.data.ResolvedBackendConfig,
    status: com.example.data.BackendStatus,
    isTesting: Boolean,
    syncBanner: com.example.viewmodel.SettingsSyncBanner?,
    onTestHealth: () -> Unit,
    onConfigure: () -> Unit
) {
    val (dotColor, title, subtitle) = when (status) {
        is com.example.data.BackendStatus.LocalConnected -> Triple(
            LocalVeloColors.current.emerald,
            "Local Backend: Connected",
            "GET ${status.baseUrl}/health • Saving via PUT /api/settings/u1"
        )
        is com.example.data.BackendStatus.FallbackActive -> Triple(
            LocalVeloColors.current.amber,
            "Local Backend: Unreachable",
            "${status.baseUrl} (${status.reason}) • Using Firestore fallback"
        )
        is com.example.data.BackendStatus.CloudOnly -> Triple(
            MaterialTheme.colorScheme.primary,
            "Cloud Mode (Firestore)",
            "VITE_BACKEND_MODE is cloud • Tap Configure for local API"
        )
    }

    VeloGlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .testTag("settings_backend_banner"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (config.mode == com.example.data.BackendMode.LOCAL) {
                        Text(
                            text = "URL source: ${config.source} (${config.baseUrl ?: com.example.data.DEFAULT_LOCAL_API_URL})",
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalVeloColors.current.textTertiary
                        )
                    }
                }
            }

            if (syncBanner != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (syncBanner.isError) {
                        LocalVeloColors.current.rose.copy(alpha = 0.14f)
                    } else {
                        LocalVeloColors.current.emerald.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (syncBanner.isError) LocalVeloColors.current.rose.copy(alpha = 0.45f)
                        else LocalVeloColors.current.emerald.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("settings_sync_status_banner")
                ) {
                    Text(
                        text = syncBanner.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncBanner.isError) LocalVeloColors.current.rose else LocalVeloColors.current.emerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTestHealth,
                    enabled = !isTesting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_test_health_button")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Testing...")
                    } else {
                        Text("Test /health")
                    }
                }
                OutlinedButton(
                    onClick = onConfigure,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_configure_backend_button")
                ) {
                    Text("Configure")
                }
            }
        }
    }
}

@Composable
private fun <T> SegmentedSettingCard(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    description: (T) -> String,
    onSelect: (T) -> Unit,
    testTagPrefix: String
) {
    VeloGlassCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { idx, option ->
                    val active = option == selected
                    Surface(
                        onClick = { onSelect(option) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("${testTagPrefix}_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label(option),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Text(description(selected), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = LocalVeloColors.current.textTertiary)
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
