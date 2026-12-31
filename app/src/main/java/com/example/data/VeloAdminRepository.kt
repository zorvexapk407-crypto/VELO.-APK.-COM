package com.example.data

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class VeloAdminRepository(private val db: FirebaseFirestore) {

    fun observeAppConfig(): Flow<AppGlobalConfig> = callbackFlow {
        val reg = db.collection("app_config").document("global")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.w("VeloAdminRepo", "app_config listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    trySend(snap.toObject(AppGlobalConfig::class.java) ?: AppGlobalConfig())
                } else {
                    trySend(AppGlobalConfig())
                }
            }
        awaitClose { reg.remove() }
    }

    fun observeActiveAds(): Flow<List<VeloAd>> = callbackFlow {
        val reg = db.collection("ads")
            .whereEqualTo("active", true)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(VeloAd::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllAdsAdmin(): Flow<List<VeloAd>> = callbackFlow {
        val reg = db.collection("ads")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(VeloAd::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyAdLikes(userId: String): Flow<Set<String>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val reg = db.collection("users").document(userId).collection("ad_likes")
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.map { it.id }?.toSet() ?: emptySet())
            }
        awaitClose { reg.remove() }
    }

    fun observeMyVerificationRequests(userId: String): Flow<List<VerificationRequest>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("verification_requests")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(VerificationRequest::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllVerificationRequests(): Flow<List<VerificationRequest>> = callbackFlow {
        val reg = db.collection("verification_requests")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(VerificationRequest::class.java) }
                    ?.sortedWith(
                        compareBy<VerificationRequest> {
                            when (it.status) {
                                "pending" -> 0
                                "approved" -> 1
                                else -> 2
                            }
                        }.thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllProfilesAdmin(): Flow<List<UserProfile>> = callbackFlow {
        val reg = db.collection("profiles")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(UserProfile::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllPostsAdmin(): Flow<List<Post>> = callbackFlow {
        val reg = db.collection("posts")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(Post::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllProblemReportsAdmin(): Flow<List<ProblemReport>> = callbackFlow {
        val reg = db.collectionGroup("problem_reports")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(ProblemReport::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllModerationReportsAdmin(): Flow<List<Pair<String, Map<String, Any?>>>> = callbackFlow {
        val reg = db.collection("reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { it.id to (it.data ?: emptyMap()) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitVerificationRequest(
        profile: UserProfile,
        plan: VerificationPlan,
        transactionId: String,
        senderNumber: String,
        requestedAnimation: NameAnimationStyle,
        requestedCountry: VerifiedCountry,
        paymentProofKey: String,
        note: String
    ): Result<Unit> = runCatching {
        val cleanTxn = transactionId.trim().take(60)
        val cleanSender = senderNumber.trim().take(20)
        require(cleanTxn.length >= 3) { "Transaction ID must be at least 3 characters" }
        require(cleanSender.length >= 7) { "Sender number must be at least 7 digits" }
        val id = "vreq_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = FieldValue.serverTimestamp()
        val data = hashMapOf<String, Any>(
            "userId" to profile.userId,
            "username" to profile.username.trim().ifBlank { "creator" }.take(30),
            "displayName" to profile.displayName.trim().ifBlank { "Velo Creator" }.take(50),
            "avatarKey" to profile.avatarKey.trim().ifBlank { "img_spark_kinetic_studio" }.take(500),
            "plan" to plan.wireValue,
            "amountPkr" to plan.amountPkr.toLong(),
            "transactionId" to cleanTxn,
            "senderNumber" to cleanSender,
            "paymentProofKey" to paymentProofKey.trim().take(1000),
            "requestedAnimation" to requestedAnimation.wireValue,
            "verifiedCountry" to requestedCountry.wireValue,
            "note" to note.trim().take(300),
            "status" to "pending",
            "adminNote" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("verification_requests").document(id).set(data).await()
    }

    suspend fun approveVerificationRequest(
        adminProfile: UserProfile,
        req: VerificationRequest,
        overridePlan: VerificationPlan = req.planEnum,
        overrideAnimation: NameAnimationStyle = req.animationEnum,
        overrideCountry: VerifiedCountry = req.countryEnum,
        adminNote: String = "Approved via Admin Panel"
    ): Result<Unit> = runCatching {
        val now = FieldValue.serverTimestamp()
        val untilMs = System.currentTimeMillis() + (overridePlan.durationDays * 24L * 60L * 60L * 1000L)
        val batch = db.batch()
        val reqRef = db.collection("verification_requests").document(req.id)
        batch.update(
            reqRef,
            mapOf(
                "status" to "approved",
                "plan" to overridePlan.wireValue,
                "requestedAnimation" to overrideAnimation.wireValue,
                "verifiedCountry" to overrideCountry.wireValue,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to now
            )
        )
        val profRef = db.collection("profiles").document(req.userId)
        batch.update(
            profRef,
            mapOf(
                "isVerified" to true,
                "verifiedPlan" to overridePlan.wireValue,
                "verifiedUntilMs" to untilMs,
                "verifiedCountry" to overrideCountry.wireValue,
                "nameAnimation" to overrideAnimation.wireValue,
                "hideAds" to true,
                "updatedAt" to now
            )
        )
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val notifRef = db.collection("users").document(req.userId).collection("notifications").document(notifId)
        batch.set(
            notifRef,
            mapOf(
                "recipientId" to req.userId,
                "actorId" to adminProfile.userId,
                "actorUsername" to adminProfile.username.ifBlank { "velo_admin" },
                "actorDisplayName" to adminProfile.displayName.ifBlank { "Velo Team" },
                "type" to "verification_approved",
                "postId" to "",
                "message" to "Your ${overrideCountry.flagEmoji} ${overridePlan.label} Verified badge is now active! Ad-Free & animated name unlocked.",
                "read" to false,
                "createdAt" to now
            )
        )
        batch.commit().await()
    }

    suspend fun rejectVerificationRequest(
        adminProfile: UserProfile,
        req: VerificationRequest,
        adminNote: String
    ): Result<Unit> = runCatching {
        val now = FieldValue.serverTimestamp()
        val cleanNote = adminNote.trim().ifBlank { "Payment proof could not be verified. Please recheck EasyPaisa Txn ID." }.take(300)
        val batch = db.batch()
        batch.update(
            db.collection("verification_requests").document(req.id),
            mapOf(
                "status" to "rejected",
                "adminNote" to cleanNote,
                "updatedAt" to now
            )
        )
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        batch.set(
            db.collection("users").document(req.userId).collection("notifications").document(notifId),
            mapOf(
                "recipientId" to req.userId,
                "actorId" to adminProfile.userId,
                "actorUsername" to adminProfile.username.ifBlank { "velo_admin" },
                "actorDisplayName" to adminProfile.displayName.ifBlank { "Velo Team" },
                "type" to "verification_rejected",
                "postId" to "",
                "message" to "Verification update: $cleanNote".take(240),
                "read" to false,
                "createdAt" to now
            )
        )
        batch.commit().await()
    }

    suspend fun setUserVerificationDirect(
        adminProfile: UserProfile,
        targetUserId: String,
        isVerified: Boolean,
        plan: VerificationPlan = VerificationPlan.ONE_MONTH,
        animation: NameAnimationStyle = NameAnimationStyle.RAINBOW_SHIMMER,
        country: VerifiedCountry = VerifiedCountry.GLOBAL
    ): Result<Unit> = runCatching {
        val now = FieldValue.serverTimestamp()
        val untilMs = if (isVerified) {
            System.currentTimeMillis() + (plan.durationDays * 24L * 60L * 60L * 1000L)
        } else 0L
        val updateMap = if (isVerified) {
            mapOf(
                "isVerified" to true,
                "verifiedPlan" to plan.wireValue,
                "verifiedUntilMs" to untilMs,
                "verifiedCountry" to country.wireValue,
                "nameAnimation" to animation.wireValue,
                "hideAds" to true,
                "updatedAt" to now
            )
        } else {
            mapOf(
                "isVerified" to false,
                "verifiedPlan" to "",
                "verifiedUntilMs" to 0L,
                "verifiedCountry" to "",
                "nameAnimation" to NameAnimationStyle.NONE.wireValue,
                "hideAds" to false,
                "updatedAt" to now
            )
        }
        db.collection("profiles").document(targetUserId).update(updateMap).await()
        if (targetUserId != adminProfile.userId) {
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("users").document(targetUserId).collection("notifications").document(notifId).set(
                mapOf(
                    "recipientId" to targetUserId,
                    "actorId" to adminProfile.userId,
                    "actorUsername" to adminProfile.username.ifBlank { "velo_admin" },
                    "actorDisplayName" to adminProfile.displayName.ifBlank { "Velo Team" },
                    "type" to if (isVerified) "verification_approved" else "verification_rejected",
                    "postId" to "",
                    "message" to if (isVerified) {
                        "Your account was Verified (${plan.label}) with ${animation.label} style!"
                    } else {
                        "Your Verified badge was removed by admin."
                    },
                    "read" to false,
                    "createdAt" to now
                )
            ).await()
        }
    }

    suspend fun setUserNameAnimationAdmin(
        targetUserId: String,
        animation: NameAnimationStyle
    ): Result<Unit> = runCatching {
        db.collection("profiles").document(targetUserId).update(
            mapOf(
                "nameAnimation" to animation.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setUserSuspended(
        adminProfile: UserProfile,
        targetUserId: String,
        suspended: Boolean,
        reason: String
    ): Result<Unit> = runCatching {
        val now = FieldValue.serverTimestamp()
        val cleanReason = if (suspended) reason.trim().ifBlank { "Policy violation — reviewed by Velo Admin." }.take(300) else ""
        db.collection("profiles").document(targetUserId).update(
            mapOf(
                "isSuspended" to suspended,
                "suspendedReason" to cleanReason,
                "updatedAt" to now
            )
        ).await()
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        db.collection("users").document(targetUserId).collection("notifications").document(notifId).set(
            mapOf(
                "recipientId" to targetUserId,
                "actorId" to adminProfile.userId,
                "actorUsername" to adminProfile.username.ifBlank { "velo_admin" },
                "actorDisplayName" to adminProfile.displayName.ifBlank { "Velo Team" },
                "type" to if (suspended) "account_suspended" else "account_recovered",
                "postId" to "",
                "message" to if (suspended) "Account suspended: $cleanReason".take(240) else "Your account has been recovered and restored by Velo Admin!",
                "read" to false,
                "createdAt" to now
            )
        ).await()
    }

    suspend fun setMyHideAds(userId: String, hideAds: Boolean): Result<Unit> = runCatching {
        db.collection("profiles").document(userId).update(
            mapOf(
                "hideAds" to hideAds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setMyNameAnimation(userId: String, animation: NameAnimationStyle): Result<Unit> = runCatching {
        db.collection("profiles").document(userId).update(
            mapOf(
                "nameAnimation" to animation.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setMyVerifiedCountry(userId: String, country: VerifiedCountry): Result<Unit> = runCatching {
        db.collection("profiles").document(userId).update(
            mapOf(
                "verifiedCountry" to country.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun upsertAd(
        adminUserId: String,
        existingId: String? = null,
        title: String,
        body: String,
        adType: AdType,
        mediaKey: String,
        ctaLabel: String,
        ctaUrl: String,
        durationSec: Int,
        active: Boolean
    ): Result<String> = runCatching {
        val now = FieldValue.serverTimestamp()
        val clampedDuration = durationSec.coerceIn(10, 180).toLong()
        val adId = existingId?.takeIf { it.isNotBlank() }
            ?: "ad_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = db.collection("ads").document(adId)
        if (existingId.isNullOrBlank()) {
            val data = hashMapOf<String, Any>(
                "title" to title.trim().take(80),
                "body" to body.trim().take(280),
                "adType" to adType.wireValue,
                "mediaKey" to mediaKey.trim().ifBlank { "img_spark_neon_city" }.take(1000),
                "ctaLabel" to ctaLabel.trim().ifBlank { "Explore" }.take(40),
                "ctaUrl" to ctaUrl.trim().take(500),
                "durationSec" to clampedDuration,
                "active" to active,
                "viewsCount" to 0L,
                "likesCount" to 0L,
                "skipsCount" to 0L,
                "clicksCount" to 0L,
                "createdBy" to adminUserId,
                "createdAt" to now,
                "updatedAt" to now
            )
            ref.set(data).await()
        } else {
            ref.update(
                mapOf(
                    "title" to title.trim().take(80),
                    "body" to body.trim().take(280),
                    "adType" to adType.wireValue,
                    "mediaKey" to mediaKey.trim().ifBlank { "img_spark_neon_city" }.take(1000),
                    "ctaLabel" to ctaLabel.trim().ifBlank { "Explore" }.take(40),
                    "ctaUrl" to ctaUrl.trim().take(500),
                    "durationSec" to clampedDuration,
                    "active" to active,
                    "updatedAt" to now
                )
            ).await()
        }
        adId
    }

    suspend fun toggleAdActive(adId: String, active: Boolean): Result<Unit> = runCatching {
        db.collection("ads").document(adId).update(
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun deleteAd(adId: String): Result<Unit> = runCatching {
        db.collection("ads").document(adId).delete().await()
    }

    suspend fun recordAdView(adId: String) {
        runCatching {
            db.collection("ads").document(adId).update(
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun recordAdSkip(adId: String) {
        runCatching {
            db.collection("ads").document(adId).update(
                mapOf(
                    "skipsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun recordAdClick(adId: String) {
        runCatching {
            db.collection("ads").document(adId).update(
                mapOf(
                    "clicksCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun toggleAdLike(userId: String, adId: String, currentlyLiked: Boolean): Result<Unit> = runCatching {
        val edgeRef = db.collection("users").document(userId).collection("ad_likes").document(adId)
        val adRef = db.collection("ads").document(adId)
        db.runTransaction { txn ->
            val adSnap = txn.get(adRef)
            if (!adSnap.exists()) return@runTransaction null
            val edgeSnap = txn.get(edgeRef)
            val currentLikes = (adSnap.getLong("likesCount") ?: 0L).coerceAtLeast(0L)
            val now = FieldValue.serverTimestamp()
            if (edgeSnap.exists()) {
                txn.delete(edgeRef)
                val nextLikes = (currentLikes - 1L).coerceAtLeast(0L)
                if (nextLikes != currentLikes) {
                    txn.update(adRef, mapOf("likesCount" to nextLikes, "updatedAt" to now))
                }
            } else {
                txn.set(edgeRef, mapOf("userId" to userId, "postId" to adId, "createdAt" to now))
                txn.update(adRef, mapOf("likesCount" to currentLikes + 1L, "updatedAt" to now))
            }
        }.await()
    }

    suspend fun updateAppConfig(
        adsEnabled: Boolean,
        verifiedAdFree: Boolean,
        easyPaisaNumber: String
    ): Result<Unit> = runCatching {
        db.collection("app_config").document("global").set(
            mapOf(
                "adsEnabled" to adsEnabled,
                "verifiedAdFree" to verifiedAdFree,
                "easyPaisaNumber" to easyPaisaNumber.trim().ifBlank { VELO_EASYPAISA_NUMBER }.take(25),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun updateProblemReportStatus(reportUserId: String, reportId: String, status: String): Result<Unit> = runCatching {
        db.collection("users").document(reportUserId).collection("problem_reports").document(reportId)
            .update("status", status)
            .await()
    }

    suspend fun adminDeletePost(postId: String): Result<Unit> = runCatching {
        db.collection("posts").document(postId).delete().await()
    }

    suspend fun deleteModerationReport(reportId: String): Result<Unit> = runCatching {
        db.collection("reports").document(reportId).delete().await()
    }

    suspend fun submitSuspensionAppeal(userId: String, appealText: String): Result<Unit> = runCatching {
        val id = "appeal_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        db.collection("users").document(userId).collection("problem_reports").document(id).set(
            mapOf(
                "userId" to userId,
                "category" to "Appeal",
                "description" to appealText.trim().take(600),
                "status" to "submitted",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
