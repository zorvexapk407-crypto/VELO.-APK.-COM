package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdType
import com.example.data.AppGlobalConfig
import com.example.data.NameAnimationStyle
import com.example.data.Post
import com.example.data.ProblemReport
import com.example.data.UserProfile
import com.example.data.VELO_ADMIN_EMAIL
import com.example.data.VeloAd
import com.example.data.VerificationPlan
import com.example.data.VerifiedCountry
import com.example.data.VerificationRequest
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.VeloVerifiedBadge

private enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    VERIFY("Verify"),
    USERS("Users"),
    ADS("Ads"),
    CONTROLS("Controls")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    appConfig: AppGlobalConfig,
    allProfiles: List<UserProfile>,
    allPosts: List<Post>,
    allVerificationRequests: List<VerificationRequest>,
    allAds: List<VeloAd>,
    allProblemReports: List<ProblemReport>,
    allModerationReports: List<Pair<String, Map<String, Any?>>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onApproveRequest: (VerificationRequest, VerificationPlan, NameAnimationStyle, VerifiedCountry, String) -> Unit,
    onRejectRequest: (VerificationRequest, String) -> Unit,
    onSetUserVerification: (String, String, Boolean, VerificationPlan, NameAnimationStyle, VerifiedCountry) -> Unit,
    onSetUserAnimation: (String, String, NameAnimationStyle) -> Unit,
    onSetUserSuspended: (String, String, Boolean, String) -> Unit,
    onUpsertAd: (String?, String, String, AdType, String, String, String, Int, Boolean, () -> Unit) -> Unit,
    onToggleAdActive: (VeloAd) -> Unit,
    onDeleteAd: (String) -> Unit,
    onUpdateAppConfig: (Boolean, Boolean, String) -> Unit,
    onUpdateProblemReportStatus: (String, String, String) -> Unit,
    onAdminDeletePost: (String) -> Unit,
    onDeleteModerationReport: (String) -> Unit,
    onOpenUserProfile: (UserProfile) -> Unit,
    onOpenPostsViewer: (title: String, posts: List<Post>, initialIndex: Int) -> Unit = { _, _, _ -> },
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Restricted") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { pad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Admin access is restricted to $VELO_ADMIN_EMAIL",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var directVerifyReq by remember { mutableStateOf<VerificationRequest?>(null) }
    var manageUser by remember { mutableStateOf<UserProfile?>(null) }
    var suspendTarget by remember { mutableStateOf<UserProfile?>(null) }

    val pendingVerifyCount = remember(allVerificationRequests) {
        allVerificationRequests.count { it.status == "pending" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24)
                        )
                        Column {
                            Text("Velo Admin Panel", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Full Platform Control",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 12.dp
            ) {
                AdminTab.entries.forEachIndexed { idx, tab ->
                    val label = if (tab == AdminTab.VERIFY && pendingVerifyCount > 0) {
                        "${tab.label} ($pendingVerifyCount)"
                    } else tab.label
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                when (AdminTab.entries[selectedTab]) {
                    AdminTab.OVERVIEW -> AdminOverviewTab(
                        allProfiles = allProfiles,
                        allPosts = allPosts,
                        allRequests = allVerificationRequests,
                        allAds = allAds,
                        allProblemReports = allProblemReports,
                        allModerationReports = allModerationReports,
                        onGoToVerify = { selectedTab = AdminTab.VERIFY.ordinal },
                        onGoToAds = { selectedTab = AdminTab.ADS.ordinal }
                    )

                    AdminTab.VERIFY -> AdminVerificationsTab(
                        requests = allVerificationRequests,
                        onClickApplicant = { directVerifyReq = it }
                    )

                    AdminTab.USERS -> AdminUsersTab(
                        profiles = allProfiles,
                        allPosts = allPosts,
                        onManageUser = { manageUser = it },
                        onOpenUserProfile = onOpenUserProfile
                    )

                    AdminTab.ADS -> AdminAdsManagerTab(
                        ads = allAds,
                        isBusy = isBusy,
                        onUpsertAd = onUpsertAd,
                        onToggleAdActive = onToggleAdActive,
                        onDeleteAd = onDeleteAd,
                        onToast = onToast
                    )

                    AdminTab.CONTROLS -> AdminControlsAndReportsTab(
                        appConfig = appConfig,
                        allPosts = allPosts,
                        allProblemReports = allProblemReports,
                        allModerationReports = allModerationReports,
                        onUpdateAppConfig = onUpdateAppConfig,
                        onUpdateProblemReportStatus = onUpdateProblemReportStatus,
                        onAdminDeletePost = onAdminDeletePost,
                        onDeleteModerationReport = onDeleteModerationReport
                    )
                }
            }
        }
    }

    // Direct Verify Dialog when Admin clicks applicant's profile name/card
    directVerifyReq?.let { req ->
        var chosenPlan by remember(req.id) { mutableStateOf(req.planEnum) }
        var chosenAnim by remember(req.id) { mutableStateOf(req.animationEnum) }
        var chosenCountry by remember(req.id) { mutableStateOf(req.countryEnum) }
        var adminNote by remember(req.id) { mutableStateOf(req.adminNote) }

        AlertDialog(
            onDismissRequest = { directVerifyReq = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AnimatedProfileName(
                        name = req.displayName,
                        animationStyle = chosenAnim,
                        isVerified = true,
                        verifiedCountry = chosenCountry,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "@${req.username} • ID: ${req.userId.take(12)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text(
                            "Plan: ${req.planEnum.label} • Amount: Rs ${req.amountPkr}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "EasyPaisa TID: ${req.transactionId}\nSender: ${req.senderNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (req.note.isNotBlank()) {
                            Text("User note: ${req.note}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (req.paymentProofKey.isNotBlank()) {
                        item {
                            VeloMediaImage(
                                mediaKey = req.paymentProofKey,
                                contentDescription = "Payment proof",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                    item {
                        Text("Confirm Plan Duration", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VerificationPlan.entries) { plan ->
                                FilterChip(
                                    selected = chosenPlan == plan,
                                    onClick = { chosenPlan = plan },
                                    label = { Text("${plan.label} (${plan.amountPkr})") }
                                )
                            }
                        }
                    }
                    item {
                        Text("Name Animation Style", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(NameAnimationStyle.entries) { anim ->
                                FilterChip(
                                    selected = chosenAnim == anim,
                                    onClick = { chosenAnim = anim },
                                    label = { Text(anim.label) }
                                )
                            }
                        }
                    }
                    item {
                        Text("Country Flag Badge", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VerifiedCountry.entries) { country ->
                                FilterChip(
                                    selected = chosenCountry == country,
                                    onClick = { chosenCountry = country },
                                    leadingIcon = { VeloVerifiedBadge(size = 14.dp, country = country) },
                                    label = { Text("${country.flagEmoji} ${country.label}") }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = adminNote,
                            onValueChange = { adminNote = it },
                            label = { Text("Admin Note (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        val applicantProfile = allProfiles.firstOrNull { it.userId == req.userId }
                        val applicantPosts = allPosts
                            .filter { it.authorId == req.userId }
                            .sortedWith(
                                compareByDescending<Post> { it.pinnedOnProfile }
                                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                            )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "📍 Location: ${applicantProfile?.location?.ifBlank { "Not specified" } ?: "Not specified"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Posts: ${applicantPosts.size} • Views: ${formatCompactCount(applicantPosts.sumOf { it.viewsCount })} • Followers: ${applicantProfile?.followersCount ?: 0L}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val target = applicantProfile
                                        ?: UserProfile(userId = req.userId, username = req.username, displayName = req.displayName, avatarKey = req.avatarKey)
                                    directVerifyReq = null
                                    onOpenUserProfile(target)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Full Profile", maxLines = 1)
                            }
                            if (applicantPosts.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        directVerifyReq = null
                                        onOpenPostsViewer("@${req.username} Videos", applicantPosts, 0)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Videos", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApproveRequest(req, chosenPlan, chosenAnim, chosenCountry, adminNote.ifBlank { "Payment verified — welcome to Velo Verified!" })
                        directVerifyReq = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier.testTag("admin_direct_approve_button")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verify Now")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            onRejectRequest(req, adminNote)
                            directVerifyReq = null
                        },
                        enabled = !isBusy
                    ) {
                        Text("Reject", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { directVerifyReq = null }) {
                        Text("Close")
                    }
                }
            }
        )
    }

    // Manage User Direct Control Sheet/Dialog
    manageUser?.let { user ->
        var chosenPlan by remember(user.userId) { mutableStateOf(user.planEnum ?: VerificationPlan.ONE_MONTH) }
        var chosenAnim by remember(user.userId) { mutableStateOf(NameAnimationStyle.fromWire(user.nameAnimation)) }
        var chosenCountry by remember(user.userId) { mutableStateOf(user.countryEnum) }
        val userPosts = remember(allPosts, user.userId) {
            allPosts
                .filter { it.authorId == user.userId }
                .sortedWith(
                    compareByDescending<Post> { it.pinnedOnProfile }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
        }
        val userTotalViews = remember(userPosts) { userPosts.sumOf { it.viewsCount } }

        AlertDialog(
            onDismissRequest = { manageUser = null },
            title = {
                Column {
                    AnimatedProfileName(
                        profile = user,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "@${user.username} • ${if (user.isSuspended) "SUSPENDED" else "ACTIVE"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.isSuspended) MaterialTheme.colorScheme.error else Color(0xFF34D399)
                    )
                }
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Detailed User Info & Location card
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("User Details & Location", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("ID: ${user.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Location: ${user.location.ifBlank { "Not specified" }}  ${user.countryEnum.flagEmoji} ${user.countryEnum.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (user.category.isNotBlank()) {
                                    Text("Category: ${user.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (user.bio.isNotBlank()) {
                                    Text("Bio: ${user.bio}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                                if (user.website.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                        Text(user.website, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatMini("Posts", "${userPosts.size}")
                                    StatMini("Views", formatCompactCount(userTotalViews))
                                    StatMini("Followers", formatCompactCount(user.followersCount))
                                    StatMini("Following", formatCompactCount(user.followingCount))
                                }
                                OutlinedButton(
                                    onClick = {
                                        manageUser = null
                                        onOpenUserProfile(user)
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Text("Open Full Profile")
                                }
                            }
                        }
                    }

                    // User's uploaded videos & posts strip (tap to watch + inspect)
                    item {
                        Text(
                            "Uploaded Videos & Posts (${userPosts.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (userPosts.isEmpty()) {
                            Text(
                                "This user hasn't uploaded any videos or posts yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                items(userPosts.size) { idx ->
                                    val p = userPosts[idx]
                                    Box(
                                        modifier = Modifier
                                            .width(86.dp)
                                            .height(120.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                manageUser = null
                                                onOpenPostsViewer("@${user.username} Videos", userPosts, idx)
                                            }
                                            .testTag("admin_user_video_${p.id}")
                                    ) {
                                        VeloMediaImage(
                                            mediaKey = p.mediaKey,
                                            contentDescription = p.caption.ifBlank { p.type.label },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.28f))
                                        )
                                        Icon(
                                            imageVector = when (p.type) {
                                                com.example.data.PostType.SPARK -> Icons.Filled.Bolt
                                                com.example.data.PostType.VIDEO -> Icons.Filled.Movie
                                                com.example.data.PostType.PHOTO -> Icons.Filled.Visibility
                                            },
                                            contentDescription = p.type.label,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp)
                                                .size(14.dp)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Views", tint = Color.White, modifier = Modifier.size(13.dp))
                                            Text(
                                                formatCompactCount(p.viewsCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                "Tap any video to watch and inspect user ID.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }

                    item {
                        Text("Verification Plan", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VerificationPlan.entries) { plan ->
                                FilterChip(
                                    selected = chosenPlan == plan,
                                    onClick = { chosenPlan = plan },
                                    label = { Text("${plan.label} Rs ${plan.amountPkr}") }
                                )
                            }
                        }
                    }
                    item {
                        Text("Name Animation", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(NameAnimationStyle.entries) { anim ->
                                FilterChip(
                                    selected = chosenAnim == anim,
                                    onClick = { chosenAnim = anim },
                                    label = { Text(anim.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                onSetUserAnimation(user.userId, user.username, chosenAnim)
                                manageUser = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply Animation Only")
                        }
                    }
                    item {
                        Text("Country Flag Badge", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VerifiedCountry.entries) { country ->
                                FilterChip(
                                    selected = chosenCountry == country,
                                    onClick = { chosenCountry = country },
                                    leadingIcon = { VeloVerifiedBadge(size = 14.dp, country = country) },
                                    label = { Text("${country.flagEmoji} ${country.label}") }
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSetUserVerification(user.userId, user.username, true, chosenPlan, chosenAnim, chosenCountry)
                                    manageUser = null
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9))
                            ) {
                                Text("Verify")
                            }
                            if (user.isVerified) {
                                OutlinedButton(
                                    onClick = {
                                        onSetUserVerification(user.userId, user.username, false, chosenPlan, NameAnimationStyle.NONE, VerifiedCountry.GLOBAL)
                                        manageUser = null
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Revoke")
                                }
                            }
                        }
                    }
                    item {
                        HorizontalDivider()
                        if (user.isSuspended) {
                            Button(
                                onClick = {
                                    onSetUserSuspended(user.userId, user.username, false, "")
                                    manageUser = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recover / Unsuspend Account")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val target = user
                                    manageUser = null
                                    suspendTarget = target
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Suspend Account")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { manageUser = null }) { Text("Done") }
            }
        )
    }

    suspendTarget?.let { target ->
        var reason by remember(target.userId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { suspendTarget = null },
            title = { Text("Suspend @${target.username}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This user will be locked out of Velo until you recover their account.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Suspension Reason") },
                        placeholder = { Text("e.g. Spam / Community guidelines") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetUserSuspended(target.userId, target.username, true, reason)
                        suspendTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm Suspend")
                }
            },
            dismissButton = {
                TextButton(onClick = { suspendTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    allProfiles: List<UserProfile>,
    allPosts: List<Post>,
    allRequests: List<VerificationRequest>,
    allAds: List<VeloAd>,
    allProblemReports: List<ProblemReport>,
    allModerationReports: List<Pair<String, Map<String, Any?>>>,
    onGoToVerify: () -> Unit,
    onGoToAds: () -> Unit
) {
    val totalViews = allAds.sumOf { it.viewsCount }
    val totalLikes = allAds.sumOf { it.likesCount }
    val totalSkips = allAds.sumOf { it.skipsCount }
    val totalClicks = allAds.sumOf { it.clicksCount }
    val verifiedCount = allProfiles.count { it.isVerifiedActive }
    val suspendedCount = allProfiles.count { it.isSuspended }
    val pendingReqs = allRequests.count { it.status == "pending" }
    val openReports = allProblemReports.count { it.status != "resolved" } + allModerationReports.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("Total Users", "${allProfiles.size}", Color(0xFF6366F1), Modifier.weight(1f))
                AdminKpiCard("Verified", "$verifiedCount", Color(0xFF38BDF8), Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("Pending Verify", "$pendingReqs", Color(0xFFFBBF24), Modifier.weight(1f), onClick = onGoToVerify)
                AdminKpiCard("Suspended", "$suspendedCount", Color(0xFFF43F5E), Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("Total Posts", "${allPosts.size}", Color(0xFFA78BFA), Modifier.weight(1f))
                AdminKpiCard("Open Reports", "$openReports", Color(0xFFFB923C), Modifier.weight(1f))
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = onGoToAds
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ads Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${allAds.count { it.active }} Active / ${allAds.size} Total", style = MaterialTheme.typography.labelMedium, color = Color(0xFF34D399))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatMini("Views", "$totalViews")
                        StatMini("Likes", "$totalLikes")
                        StatMini("Skips", "$totalSkips")
                        StatMini("Clicks", "$totalClicks")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = accent)
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AdminVerificationsTab(
    requests: List<VerificationRequest>,
    onClickApplicant: (VerificationRequest) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (requests.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No verification requests yet. Users who apply with EasyPaisa payment proof will appear here.",
                        modifier = Modifier.padding(20.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(requests, key = { it.id }) { req ->
            val statusColor = when (req.status) {
                "approved" -> Color(0xFF34D399)
                "rejected" -> MaterialTheme.colorScheme.error
                else -> Color(0xFFFBBF24)
            }
            Card(
                onClick = { onClickApplicant(req) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_verify_req_${req.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VeloMediaImage(
                        mediaKey = req.avatarKey,
                        contentDescription = req.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AnimatedProfileName(
                            name = req.displayName,
                            animationStyle = req.animationEnum,
                            isVerified = req.status == "approved",
                            verifiedCountry = req.countryEnum,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "@${req.username} • ${req.countryEnum.flagEmoji} ${req.countryEnum.label} • ID: ${req.userId.take(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${req.planEnum.label} • Rs ${req.amountPkr} • TID: ${req.transactionId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFBAE6FD)
                        )
                        Text(
                            "Tap profile to Verify or Review →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.16f)) {
                        Text(
                            req.status.uppercase(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    profiles: List<UserProfile>,
    allPosts: List<Post>,
    onManageUser: (UserProfile) -> Unit,
    onOpenUserProfile: (UserProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val postsByAuthor = remember(allPosts) { allPosts.groupBy { it.authorId } }
    val filtered = remember(profiles, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) profiles
        else profiles.filter {
            it.displayName.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                it.userId.lowercase().contains(q) ||
                it.location.lowercase().contains(q) ||
                it.verifiedCountry.lowercase().contains(q) ||
                it.countryEnum.label.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search name, @username, ID, or location") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search")
            )
        }
        items(filtered, key = { it.userId }) { user ->
            val userPosts = postsByAuthor[user.userId].orEmpty()
            val userViews = userPosts.sumOf { it.viewsCount }
            Card(
                onClick = { onManageUser(user) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    1.dp,
                    if (user.isSuspended) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VeloMediaImage(
                        mediaKey = user.avatarKey,
                        contentDescription = user.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onOpenUserProfile(user) }
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AnimatedProfileName(
                            profile = user,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "@${user.username} • ID: ${user.userId.take(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "📍 ${user.location.ifBlank { "No location" }} • ${user.countryEnum.flagEmoji} ${userPosts.size} posts • ▶ ${formatCompactCount(userViews)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBAE6FD),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (user.isSuspended) {
                                Text("SUSPENDED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                            if (user.isVerifiedActive) {
                                Text("VERIFIED (${user.planEnum?.label ?: "Active"})", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Button(
                        onClick = { onManageUser(user) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Details", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
