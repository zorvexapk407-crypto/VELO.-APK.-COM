package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.VeloStudioPresets
import com.example.ui.components.persistPickedImageOptimized
import com.example.ui.components.persistPickedMediaLocally
import com.example.ui.theme.LocalVeloColors
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileSheet(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
        socialX: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val authEmail = remember { Firebase.auth.currentUser?.email ?: "Linked Google Account" }

    var displayName by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var pronouns by remember { mutableStateOf(profile.pronouns) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarKey by remember { mutableStateOf(profile.avatarKey) }
    var coverKey by remember { mutableStateOf(profile.coverKey.ifBlank { "img_photo_midnight_horizon" }) }
    var category by remember { mutableStateOf(profile.category) }
    var website by remember { mutableStateOf(profile.website) }
    var location by remember { mutableStateOf(profile.location) }
    var dateOfBirth by remember { mutableStateOf(profile.dateOfBirth) }
    var gender by remember { mutableStateOf(profile.gender) }
    var socialYoutube by remember { mutableStateOf(profile.socialYoutube) }
    var socialInstagram by remember { mutableStateOf(profile.socialInstagram) }
    var socialTiktok by remember { mutableStateOf(profile.socialTiktok) }
    var socialX by remember { mutableStateOf(profile.socialX) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarKey = persistPickedImageOptimized(context, uri, maxDimension = 1024, jpegQuality = 90)
                ?: persistPickedMediaLocally(context, uri)
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverKey = persistPickedImageOptimized(context, uri, maxDimension = 1600, jpegQuality = 88)
                ?: persistPickedMediaLocally(context, uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit Profile", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Edit Profile")
                }
            }

            // Cover banner + Avatar picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, LocalVeloColors.current.glassBorderStrong, RoundedCornerShape(18.dp))
            ) {
                VeloMediaImage(coverKey, "Cover banner", Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).testTag("edit_cover_picker")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cover", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clickable { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        .testTag("edit_avatar_picker")
                ) {
                    VeloAvatar(avatarKey, displayName, size = 68.dp, ringAccent = true)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = "Change avatar", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }

            Text("Quick Studio Avatars", style = MaterialTheme.typography.labelMedium, color = LocalVeloColors.current.textTertiary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VeloStudioPresets, key = { it.key }) { preset ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                if (avatarKey == preset.key) 2.dp else 1.dp,
                                if (avatarKey == preset.key) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { avatarKey = preset.key }
                    ) {
                        VeloMediaImage(preset.key, preset.label, Modifier.fillMaxSize())
                    }
                }
            }

            Text("BASIC INFO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(displayName, { displayName = it.take(50) }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input"))
            OutlinedTextField(username, { username = it.take(30) }, label = { Text("Username (unique)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_username_input"))
            OutlinedTextField(pronouns, { pronouns = it.take(40) }, label = { Text("Pronouns (e.g., she/her, he/him, they/them)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(220) },
                label = { Text("Bio") },
                supportingText = { Text("${bio.length} / 220") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("edit_bio_input")
            )
            OutlinedTextField(category, { category = it.take(60) }, label = { Text("Category / Creator Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(website, { website = it.take(200) }, label = { Text("Website / Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(location, { location = it.take(100) }, label = { Text("Location / City") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("PERSONAL DETAILS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(authEmail, {}, readOnly = true, enabled = false, label = { Text("Email (Read-only from Auth)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(dateOfBirth, { dateOfBirth = it.take(30) }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(gender, { gender = it.take(40) }, label = { Text("Gender") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("SOCIAL LINKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(socialYoutube, { socialYoutube = it.take(150) }, label = { Text("YouTube URL or @handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(socialInstagram, { socialInstagram = it.take(150) }, label = { Text("Instagram @handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(socialTiktok, { socialTiktok = it.take(150) }, label = { Text("TikTok @handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(socialX, { socialX = it.take(150) }, label = { Text("X / Twitter @handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    onSave(
                        displayName, username, bio, avatarKey, coverKey,
                        pronouns, category, website, location, dateOfBirth, gender,
                        socialYoutube, socialInstagram, socialTiktok, socialX
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Save Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
