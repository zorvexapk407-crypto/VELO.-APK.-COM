const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any Velo collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("publicVisible", "==", true).get());
  await assertFails(unauthDb.collection("user_settings").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_collections").get());
});

test("Threaded comments: replies, reactions, pin (owner only), edit (author only), report", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("spark_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_velo",
      authorDisplayName: "Alice",
      authorAvatarKey: "img_spark_neon_city",
      authorPrivate: false,
      postType: "spark",
      caption: "Neon night #velo",
      mediaKey: "img_spark_neon_city",
      mediaQuality: "HD",
      hashtags: ["velo"],
      likesCount: 0,
      commentsCount: 0,
      durationSec: 20,
      publicVisible: true,
      allowComments: true,
      hideLikeCount: false,
      pinnedOnProfile: false,
      allowDuet: true,
      duetOfPostId: "",
      duetOfUsername: "",
      duetLayout: "",
      duetFilter: "",
      soundId: "sound_midnight_pulse",
      soundTitle: "Midnight Pulse",
      repostsCount: 0,
      sharesCount: 0,
      authorWhoCanComment: "everyone",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob posts a comment and Alice posts a reply
  await assertSucceeds(
    bobDb.collection("posts").doc("spark_1").collection("comments").doc("c1").set({
      postId: "spark_1",
      authorId: BOB_UID,
      authorUsername: "bob_cam",
      authorDisplayName: "Bob",
      postAuthorId: ALICE_UID,
      text: "This transition is insane!",
      parentCommentId: "",
      replyToUsername: "",
      stickerTag: "",
      pinned: false,
      edited: false,
      likesCount: 0,
      laughCount: 0,
      wowCount: 0,
      sadCount: 0,
      fireCount: 0,
      createdAt: now,
    })
  );

  // Bob can edit his own comment; Alice cannot edit Bob's text
  await assertSucceeds(
    bobDb.collection("posts").doc("spark_1").collection("comments").doc("c1").update({
      text: "This transition is SO insane!",
      edited: true,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("spark_1").collection("comments").doc("c1").update({
      text: "Hijacked",
      edited: true,
    })
  );

  // Alice (post owner) can pin Bob's comment; Bob cannot pin it
  await assertFails(
    bobDb.collection("posts").doc("spark_1").collection("comments").doc("c1").update({ pinned: true })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("spark_1").collection("comments").doc("c1").update({ pinned: true })
  );

  // Any signed-in user can update reaction counters
  await assertSucceeds(
    aliceDb.collection("posts").doc("spark_1").collection("comments").doc("c1").update({
      fireCount: 1,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comment_reactions").doc("c1").set({
      userId: ALICE_UID,
      commentId: "c1",
      postId: "spark_1",
      reaction: "fire",
      createdAt: now,
    })
  );

  // Report comment succeeds
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "comment",
      targetId: "c1",
      reason: "Spam",
      createdAt: now,
    })
  );
});

test("Duet Spark, Reposts, Collections, Hidden Posts, Notifications, and whoCanComment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // whoCanComment setting works and rejects invalid values
  await assertSucceeds(
    aliceDb.collection("user_settings").doc(ALICE_UID).set({
      userId: ALICE_UID,
      dataSaver: false,
      hdUpload: true,
      notifyLikes: true,
      notifyComments: true,
      notifyFollows: true,
      whoCanDm: "everyone",
      whoCanComment: "followers",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("user_settings").doc(ALICE_UID).update({
      whoCanComment: "hackers",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob creates a Duet Spark linked to Alice's post
  await assertSucceeds(
    bobDb.collection("posts").doc("duet_1").set({
      authorId: BOB_UID,
      authorUsername: "bob_cam",
      authorDisplayName: "Bob",
      authorAvatarKey: "img_spark_kinetic_studio",
      authorPrivate: false,
      postType: "spark",
      caption: "Reacting to @alice_velo",
      mediaKey: "img_spark_kinetic_studio",
      mediaQuality: "HD",
      hashtags: ["duet"],
      likesCount: 0,
      commentsCount: 0,
      durationSec: 18,
      publicVisible: true,
      allowComments: true,
      hideLikeCount: false,
      pinnedOnProfile: false,
      allowDuet: true,
      duetOfPostId: "spark_1",
      duetOfUsername: "alice_velo",
      duetLayout: "side_by_side",
      duetFilter: "indigo",
      soundId: "sound_midnight_pulse",
      soundTitle: "Midnight Pulse",
      repostsCount: 0,
      sharesCount: 0,
      authorWhoCanComment: "everyone",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Repost & Hidden post edges strictly owner-only
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("reposts").doc("duet_1").set({
      userId: BOB_UID,
      postId: "duet_1",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reposts").get()
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("hidden_posts").doc("duet_1").set({
      userId: BOB_UID,
      postId: "duet_1",
      createdAt: now,
    })
  );

  // Named saved collection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_collections").doc("col_1").set({
      userId: ALICE_UID,
      name: "Night Inspo",
      postIds: ["duet_1"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notification sent from Bob to Alice; Alice reads & marks read; Bob cannot read Alice's inbox
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorUsername: "bob_cam",
      actorDisplayName: "Bob",
      type: "duet",
      postId: "duet_1",
      message: "remixed your Spark",
      read: false,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({
      read: true,
    })
  );

  // DM Share record
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("dm_messages").doc("dm_1").set({
      senderId: BOB_UID,
      recipientId: ALICE_UID,
      recipientUsername: "alice_velo",
      postId: "duet_1",
      note: "Check this out!",
      createdAt: now,
    })
  );
});

test("Stories, story likes, Conversations/Messages, blocked_users, problem_reports & extended fields", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 2000);
  const expires = new Date(Date.now() + 24 * 60 * 60 * 1000);

  // Unauthenticated denied on new collections
  await assertFails(unauthDb.collection("stories").where("publicVisible", "==", true).get());
  await assertFails(unauthDb.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get());

  // Extended profile & settings accepted
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_velo",
      displayName: "Alice",
      bio: "Creator",
      avatarKey: "img_spark_neon_city",
      coverKey: "img_photo_midnight_horizon",
      pronouns: "she/her",
      category: "Video Creator",
      website: "https://velo.app",
      location: "Tokyo",
      dateOfBirth: "1999-05-01",
      gender: "Female",
      socialYoutube: "@alice",
      socialInstagram: "@alice",
      socialTiktok: "@alice",
      socialX: "@alice",
      onlineStatus: true,
      privateAccount: false,
      discoverable: true,
      followersCount: 0,
      followingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("user_settings").doc(ALICE_UID).set({
      userId: ALICE_UID,
      dataSaver: false,
      hdUpload: true,
      notifyLikes: true,
      notifyComments: true,
      notifyFollows: true,
      whoCanDm: "everyone",
      whoCanComment: "everyone",
      whoCanViewStories: "everyone",
      showActivityStatus: true,
      hideLikeCountsDefault: false,
      restrictedUserIds: [],
      mutedWords: ["spam"],
      themeMode: "dark",
      languageCode: "ur",
      autoplayVideos: true,
      reduceMotion: false,
      captionsDefault: true,
      notifyMasterMute: false,
      notifyDms: true,
      notifyStoryReplies: true,
      notifyMentions: true,
      twoFactorEnabled: false,
      loginAlerts: true,
      saveOriginalPosts: true,
      allowSparksRemix: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Story create, read, like (+1), delete owner-only
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_velo",
      authorDisplayName: "Alice",
      authorAvatarKey: "img_spark_neon_city",
      publicVisible: true,
      mediaKey: "img_spark_neon_city",
      mediaType: "photo",
      caption: "Midnight drop",
      overlayText: "LIVE",
      stickerEmoji: "✨",
      filterName: "vivid",
      brightness: 1.0,
      contrast: 1.0,
      saturation: 1.0,
      vignette: false,
      softBlur: false,
      likesCount: 0,
      createdAt: now,
      updatedAt: now,
      expiresAt: expires,
    })
  );
  await assertSucceeds(bobDb.collection("stories").doc("story_1").update({ likesCount: 1, updatedAt: now }));
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("story_likes").doc("story_1").set({
      userId: BOB_UID,
      postId: "story_1",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("stories").doc("story_1").delete());

  // Conversation & messages: only participants can read, only sender can delete
  const convId = "alice_123__bob_456";
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantUsernames: { [ALICE_UID]: "alice_velo", [BOB_UID]: "bob_cam" },
      participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "" },
      lastMessageText: "Hey Bob!",
      lastMessageSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      updatedAt: now,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").set({
      conversationId: convId,
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      recipientId: BOB_UID,
      text: "Hey Bob!",
      mediaKey: "",
      mediaType: "text",
      storyId: "",
      postId: "",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("conversations").doc(convId).collection("messages").doc("m1").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("m1").get());
  await assertFails(bobDb.collection("conversations").doc(convId).collection("messages").doc("m1").delete());
  await assertSucceeds(aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").delete());

  // blocked_users & problem_reports strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").doc(BOB_UID).set({
      userId: ALICE_UID,
      targetUserId: BOB_UID,
      targetUsername: "bob_cam",
      targetDisplayName: "Bob",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocked_users").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("problem_reports").doc("pr1").set({
      userId: ALICE_UID,
      category: "Bug",
      description: "Testing report flow",
      status: "submitted",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("problem_reports").get());
});

test("Verification requests, Ads (10s-180s), App Config, and strict Admin Panel RBAC", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", { email: "zorvexapk407@gmail.com" }).firestore();
  const now = new Date(Date.now() - 2000);

  // Create Alice's base profile
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_velo",
      displayName: "Alice",
      privateAccount: false,
      discoverable: true,
      followersCount: 0,
      followingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user CANNOT self-verify or escalate role
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Regular user submits verification request via EasyPaisa (Rs 550 / 3 Months)
  await assertSucceeds(
    aliceDb.collection("verification_requests").doc("vreq_1").set({
      userId: ALICE_UID,
      username: "alice_velo",
      displayName: "Alice",
      avatarKey: "img_spark_neon_city",
      plan: "3_months",
      amountPkr: 550,
      transactionId: "EP294810293",
      senderNumber: "03001234567",
      paymentProofKey: "",
      requestedAnimation: "rainbow_shimmer",
      note: "Sent via EasyPaisa",
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Bob CANNOT read Alice's verification request
  await assertFails(bobDb.collection("verification_requests").doc("vreq_1").get());
  // Admin CAN read and approve Alice's request + verify her profile
  await assertSucceeds(adminDb.collection("verification_requests").doc("vreq_1").get());
  await assertSucceeds(
    adminDb.collection("verification_requests").doc("vreq_1").update({
      status: "approved",
      adminNote: "Payment confirmed",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("profiles").doc(ALICE_UID).update({
      isVerified: true,
      verifiedPlan: "3_months",
      verifiedUntilMs: Date.now() + 90 * 24 * 3600 * 1000,
      nameAnimation: "rainbow_shimmer",
      hideAds: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Now verified Alice CAN toggle hideAds and switch animation style
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      hideAds: false,
      nameAnimation: "gold_marquee",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Admin can suspend & recover user account
  await assertSucceeds(
    adminDb.collection("profiles").doc(ALICE_UID).update({
      isSuspended: true,
      suspendedReason: "Reviewing spam report",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      isSuspended: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(
    adminDb.collection("profiles").doc(ALICE_UID).update({
      isSuspended: false,
      suspendedReason: "",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Non-admin CANNOT create ads or write app_config
  const adPayload = {
    title: "Velo Launch",
    body: "Upgrade to Verified for zero ads",
    adType: "app_open",
    mediaKey: "img_spark_neon_city",
    ctaLabel: "Go Verified",
    ctaUrl: "https://velo.app",
    durationSec: 180,
    active: true,
    viewsCount: 0,
    likesCount: 0,
    skipsCount: 0,
    clicksCount: 0,
    createdBy: "admin_uid",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("ads").doc("ad_1").set({ ...adPayload, createdBy: ALICE_UID }));
  await assertSucceeds(adminDb.collection("ads").doc("ad_1").set(adPayload));

  // Regular user can increment view, skip, click, and like counters on active ad
  await assertSucceeds(bobDb.collection("ads").doc("ad_1").update({ viewsCount: 1, updatedAt: now }));
  await assertSucceeds(bobDb.collection("ads").doc("ad_1").update({ skipsCount: 1, updatedAt: now }));
  await assertSucceeds(bobDb.collection("ads").doc("ad_1").update({ clicksCount: 1, updatedAt: now }));
  await assertSucceeds(bobDb.collection("ads").doc("ad_1").update({ likesCount: 1, updatedAt: now }));
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("ad_likes").doc("ad_1").set({
      userId: BOB_UID,
      postId: "ad_1",
      createdAt: now,
    })
  );

  // App global config: non-admin denied write, admin allowed write
  await assertFails(
    aliceDb.collection("app_config").doc("global").set({
      adsEnabled: false,
      verifiedAdFree: true,
      easyPaisaNumber: "03195198684",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      adsEnabled: true,
      verifiedAdFree: true,
      easyPaisaNumber: "03195198684",
      updatedAt: now,
    })
  );
});


