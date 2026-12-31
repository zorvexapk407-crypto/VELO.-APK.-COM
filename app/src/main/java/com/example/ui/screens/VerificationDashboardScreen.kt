package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppGlobalConfig
import com.example.data.NameAnimationStyle
import com.example.data.UserProfile
import com.example.data.VELO_EASYPAISA_NUMBER
import com.example.data.VELO_EASYPAISA_TITLE
import com.example.data.VerificationPlan
import com.example.data.VerifiedCountry
import com.example.data.VerificationRequest
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.VeloRegionBadgeCrest
import com.example.ui.components.VeloVerifiedBadge
import com.example.ui.components.persistPickedMediaLocally
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationDashboardScreen(
    profile: UserProfile?,
    appConfig: AppGlobalConfig,
    myRequests: List<VerificationRequest>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitRequest: (
        plan: VerificationPlan,
        transactionId: String,
        senderNumber: String,
        animation: NameAnimationStyle,
        country: VerifiedCountry,
        paymentProofKey: String,
        note: String,
        onDone: () -> Unit
    ) -> Unit,
    onToggleHideAds: (Boolean) -> Unit,
    onSelectMyAnimation: (NameAnimationStyle) -> Unit,
    onSelectMyCountry: (VerifiedCountry) -> Unit = {},
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedPlan by remember { mutableStateOf(VerificationPlan.THREE_MONTHS) }
    var selectedAnim by remember(profile?.nameAnimation) {
        mutableStateOf(
            profile?.activeAnimation?.takeIf { it != NameAnimationStyle.NONE }
                ?: NameAnimationStyle.RAINBOW_SHIMMER
        )
    }
    var selectedCountry by remember(profile?.verifiedCountry) {
        mutableStateOf(
            if (profile?.verifiedCountry.isNullOrBlank()) VerifiedCountry.PK
            else VerifiedCountry.fromWire(profile?.verifiedCountry)
        )
    }
    var transactionId by remember { mutableStateOf("") }
    var senderNumber by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var paymentProofKey by remember { mutableStateOf("") }

    val pickProofLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            paymentProofKey = persistPickedMediaLocally(context, uri)
            onToast("Payment screenshot attached")
        }
    }

    val easyPaisaNumber = appConfig.easyPaisaNumber.ifBlank { VELO_EASYPAISA_NUMBER }
    val isVerifiedActive = profile?.isVerifiedActive == true

    val expiryLabel = remember(profile?.verifiedUntilMs) {
        val ms = profile?.verifiedUntilMs ?: 0L
        if (ms > 0L) SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
        else "Active"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VeloVerifiedBadge(size = 20.dp)
                        Text("Verified Badge", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("verification_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Status Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isVerifiedActive) Color(0xFF38BDF8).copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF1A1B3A),
                                            Color(0xFF16161F),
                                            Color(0xFF0F2537)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val previewCountry = if (isVerifiedActive) profile?.countryEnum ?: selectedCountry else selectedCountry
                                VeloRegionBadgeCrest(
                                    country = previewCountry,
                                    size = 116.dp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimatedProfileName(
                                        name = profile?.displayName ?: "Your Name",
                                        animationStyle = if (isVerifiedActive) profile?.activeAnimation ?: NameAnimationStyle.NONE else selectedAnim,
                                        isVerified = true,
                                        verifiedCountry = previewCountry,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        badgeSize = 20.dp
                                    )
                                }
                                Text(
                                    text = if (isVerifiedActive) {
                                        "Verified ${previewCountry.flagEmoji} ${previewCountry.label} • Valid until $expiryLabel"
                                    } else {
                                        "Live preview: ${previewCountry.flagEmoji} ${previewCountry.label} Crest • ${selectedAnim.label}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFBAE6FD)
                                )
                                Text(
                                    text = if (isVerifiedActive) {
                                        "Enjoy zero ads, exclusive animated display names, and your country-colored crown badge across Profile, Feed & Sparks."
                                    } else {
                                        "Choose your country below! After payment approval, your flag-colored royal crown badge appears next to your name everywhere — including Sparks videos."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }

                // Verified Account Ad-Free Toggle
                if (isVerifiedActive && profile != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Ad-Free Experience (Hide Ads)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Turn off App-Open, Feed, and Banner ads on your verified account.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = profile.hideAds,
                                        onCheckedChange = onToggleHideAds,
                                        modifier = Modifier.testTag("verified_hide_ads_switch")
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    "Switch Your Active Name Animation",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(NameAnimationStyle.entries) { anim ->
                                        val active = profile.activeAnimation == anim
                                        Surface(
                                            onClick = { onSelectMyAnimation(anim) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                AnimatedProfileName(
                                                    name = profile.displayName.take(14),
                                                    animationStyle = anim,
                                                    isVerified = false,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    anim.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    "Switch Your Country Badge Region",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VerifiedCountry.entries) { country ->
                                        val active = profile.countryEnum == country
                                        Surface(
                                            onClick = { onSelectMyCountry(country) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) Color(country.primaryHex).copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                if (active) 2.dp else 1.dp,
                                                if (active) Color(country.secondaryHex) else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                VeloVerifiedBadge(size = 16.dp, country = country)
                                                Text(
                                                    "${country.flagEmoji} ${country.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Unique Features Included
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Exclusive Verified Features",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FeatureRow(Icons.Filled.Block, Color(0xFF34D399), "100% Ad-Free Experience", "Skip every App-Open, Banner, Feed & Spark promo ad automatically.")
                            FeatureRow(Icons.Filled.AutoAwesome, Color(0xFFFBBF24), "Unique Animated Profile Names", "Unlock Rainbow Shimmer, Electric Glow, Royal Gold, Cyber Pulse, Neon Fire & Aurora.")
                            FeatureRow(Icons.Filled.Verified, Color(0xFF38BDF8), "Glowing Verified Checkmark", "Displayed on Profile, Feed, Sparks, Stories, Comments & Inbox chats.")
                            FeatureRow(Icons.Filled.TrendingUp, Color(0xFF818CF8), "Priority Discovery Boost", "Verified creators stand out first in Explore and creator search.")
                            FeatureRow(Icons.Filled.PushPin, Color(0xFFF472B6), "Creator Pinning & Control", "Highlight your top Sparks & comments with elevated creator trust.")
                            FeatureRow(Icons.Filled.SupportAgent, Color(0xFF22D3EE), "Priority Admin Support", "Faster review on appeals, reports, and account recovery.")
                        }
                    }
                }

                // Plans Selector
                item {
                    Text(
                        "Choose Your Plan (PKR)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        VerificationPlan.entries.forEach { plan ->
                            val selected = selectedPlan == plan
                            Surface(
                                onClick = { selectedPlan = plan },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("plan_${plan.wireValue}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                plan.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (plan.badgeTag.isNotBlank()) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (plan == VerificationPlan.ONE_YEAR) Color(0xFFFBBF24).copy(alpha = 0.22f)
                                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                                ) {
                                                    Text(
                                                        plan.badgeTag,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (plan == VerificationPlan.ONE_YEAR) Color(0xFFFBBF24)
                                                        else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            "${plan.durationLabel} • Ad-Free + Animated Name + Badge",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Rs ${plan.amountPkr}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Name Animation Picker
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Pick Your Unique Name Animation",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(NameAnimationStyle.entries.filter { it != NameAnimationStyle.NONE }) { anim ->
                                    val chosen = selectedAnim == anim
                                    Surface(
                                        onClick = { selectedAnim = anim },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            if (chosen) 2.dp else 1.dp,
                                            if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.testTag("anim_pick_${anim.wireValue}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            AnimatedProfileName(
                                                name = profile?.displayName?.take(14) ?: "Velo Star",
                                                animationStyle = anim,
                                                isVerified = true,
                                                verifiedCountry = selectedCountry,
                                                style = MaterialTheme.typography.titleSmall,
                                                badgeSize = 15.dp
                                            )
                                            Text(
                                                anim.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Country / Region Flag Badge Picker
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Pick Your Country Flag Badge",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Select Pakistan, India, Bangladesh, USA, UK & more — your verified badge matches your country's flag colors!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(VerifiedCountry.entries) { country ->
                                    val chosen = selectedCountry == country
                                    Surface(
                                        onClick = { selectedCountry = country },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (chosen) Color(country.primaryHex).copy(alpha = 0.25f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            if (chosen) 2.dp else 1.dp,
                                            if (chosen) Color(country.secondaryHex) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.testTag("country_pick_${country.wireValue}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            VeloRegionBadgeCrest(country = country, size = 66.dp)
                                            Text(
                                                "${country.flagEmoji} ${country.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // EasyPaisa Payment Instructions Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF0A2619),
                        border = BorderStroke(1.5.dp, Color(0xFF10B981).copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = Color(0xFF34D399))
                                Text(
                                    "Pay via EasyPaisa",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFECFDF5)
                                )
                            }
                            Text(
                                "Send exactly Rs ${selectedPlan.amountPkr} for the ${selectedPlan.label} Verified plan to:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA7F3D0)
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF061B12),
                                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            VELO_EASYPAISA_TITLE,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF6EE7B7)
                                        )
                                        Text(
                                            easyPaisaNumber,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(easyPaisaNumber))
                                            onToast("EasyPaisa number copied: $easyPaisaNumber")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("copy_easypaisa_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy")
                                    }
                                }
                            }
                            Text(
                                "After sending payment, enter your Transaction ID & sender number below. Admin will approve your badge directly from your profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1FAE5)
                            )
                        }
                    }
                }

                // Submission Form
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Submit Payment Proof",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = transactionId,
                                onValueChange = { transactionId = it },
                                label = { Text("EasyPaisa Transaction ID (TID)") },
                                placeholder = { Text("e.g. 29481029384") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verify_txn_id_input")
                            )
                            OutlinedTextField(
                                value = senderNumber,
                                onValueChange = { senderNumber = it },
                                label = { Text("Your EasyPaisa Account Number") },
                                placeholder = { Text("e.g. 03XXXXXXXXX") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verify_sender_input")
                            )
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("Optional Note for Admin") },
                                placeholder = { Text("Any extra detail or account name") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedButton(
                                onClick = {
                                    pickProofLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verify_pick_proof_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (paymentProofKey.isBlank()) "Attach Payment Screenshot (Optional)" else "Change Payment Screenshot")
                            }

                            if (paymentProofKey.isNotBlank()) {
                                VeloMediaImage(
                                    mediaKey = paymentProofKey,
                                    contentDescription = "Payment screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Button(
                                onClick = {
                                    onSubmitRequest(
                                        selectedPlan,
                                        transactionId,
                                        senderNumber,
                                        selectedAnim,
                                        selectedCountry,
                                        paymentProofKey,
                                        note
                                    ) {
                                        transactionId = ""
                                        senderNumber = ""
                                        note = ""
                                        paymentProofKey = ""
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("verify_submit_button")
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isBusy) "Submitting..." else "Apply for ${selectedPlan.label} — Rs ${selectedPlan.amountPkr}",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Request History
                if (myRequests.isNotEmpty()) {
                    item {
                        Text(
                            "Your Verification Requests",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(myRequests, key = { it.id }) { req ->
                        val statusColor = when (req.status) {
                            "approved" -> Color(0xFF34D399)
                            "rejected" -> MaterialTheme.colorScheme.error
                            else -> Color(0xFFFBBF24)
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${req.planEnum.label} • Rs ${req.amountPkr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = statusColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            req.status.uppercase(),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                }
                                Text(
                                    "TID: ${req.transactionId} • From: ${req.senderNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Style: ${req.animationEnum.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (req.adminNote.isNotBlank()) {
                                    Text(
                                        "Admin note: ${req.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
