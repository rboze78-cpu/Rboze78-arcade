package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.firebase.CloudLeaderboardEntry
import com.example.model.firebase.FriendChallenge
import com.example.model.firebase.FriendChallengeAttempt
import com.example.model.firebase.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WhackAPeakRepository private constructor(
    dbProvider: () -> FirebaseFirestore,
    authProvider: () -> FirebaseAuth
) {
    private val db: FirebaseFirestore by lazy(dbProvider)
    private val auth: FirebaseAuth by lazy(authProvider)

    constructor(
        db: FirebaseFirestore,
        auth: FirebaseAuth
    ) : this({ db }, { auth })

    // Primary constructor resolving the named database ID lazily from firebase_applet_config.xml
    constructor(context: Context) : this(
        dbProvider = { resolveDb(context) },
        authProvider = { resolveAuth(context) }
    )

    companion object {
        private fun ensureFirebaseInitialized(context: Context) {
            if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(
                    context,
                    com.google.firebase.FirebaseOptions.Builder()
                        .setApplicationId("com.aistudio.whackapeak.mxvpqr")
                        .setProjectId("gen-lang-client-0548009135")
                        .setApiKey("fake-api-key-for-tests")
                        .build()
                )
            }
        }

        private fun resolveDb(context: Context): FirebaseFirestore {
            return try {
                FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
            } catch (e: Throwable) {
                ensureFirebaseInitialized(context)
                FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
            }
        }

        private fun resolveAuth(context: Context): FirebaseAuth {
            return try {
                Firebase.auth
            } catch (e: Throwable) {
                ensureFirebaseInitialized(context)
                Firebase.auth
            }
        }
    }

    fun currentUserIdOrNull(): String? = try {
        auth.currentUser?.uid
    } catch (_: Throwable) {
        null
    }

    fun currentUserDisplayName(): String? = try {
        auth.currentUser?.displayName
    } catch (_: Throwable) {
        null
    }

    fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud data.")
    }

    /**
     * Observes the current user's profile in real-time.
     */
    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Initializes a user profile if not yet existing, seeding any offline local progress for new accounts.
     */
    suspend fun initializeUserProfileIfMissing(
        displayName: String,
        initialCoins: Long = 100L,
        initialWildCards: Long = 1L,
        initialUndoTokens: Long = 2L,
        initialPeekTokens: Long = 1L,
        initialHighScore: Long = 0L,
        initialBossesDefeated: Long = 0L,
        initialSelectedAvatar: String = "👑",
        initialEquippedMoleSkin: String = "mole_skin_classic",
        initialUnlockedMoleSkins: List<String> = listOf("mole_skin_classic"),
        initialEquippedCardDeck: String = "deck_woodland_natural",
        initialUnlockedCardDecks: List<String> = listOf("deck_woodland_natural"),
        initialCompletedDailyDates: List<String> = emptyList(),
        initialBestDailyStreak: Long = 0L,
        initialUnlockedTrophyIds: List<String> = emptyList(),
        initialLifetimeMolesWhacked: Long = 0L,
        initialLifetimeScore: Long = 0L,
        initialBestMaxStreak: Long = 0L,
        initialLifetimeBombsDetonated: Long = 0L,
        initialUnlockedAchievementIds: List<String> = emptyList(),
        initialClaimedAchievementIds: List<String> = emptyList(),
        initialDailyMissionLogDate: String = "",
        initialDailyMissionLogEntries: List<String> = emptyList()
    ): UserProfile {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        val snapshot = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }

        if (snapshot.exists()) {
            return snapshot.toObject(
                UserProfile::class.java,
                com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(id = uid, userId = uid, displayName = displayName)
        }

        val safeName = displayName.trim().ifBlank { "Whack-A-Mole Champion" }.take(50)
        val safeAvatar = initialSelectedAvatar.trim().ifBlank { "👑" }.take(16)
        val safeSkins = (initialUnlockedMoleSkins + "mole_skin_classic")
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .take(25)
        val safeEquippedSkin = initialEquippedMoleSkin
            .takeIf { it.isNotBlank() && it.length <= 50 && safeSkins.contains(it) }
            ?: "mole_skin_classic"
        val safeDecks = (initialUnlockedCardDecks + "deck_woodland_natural")
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .take(25)
        val safeEquippedDeck = initialEquippedCardDeck
            .takeIf { it.isNotBlank() && it.length <= 50 && safeDecks.contains(it) }
            ?: "deck_woodland_natural"
        val safeDates = initialCompletedDailyDates
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .sorted()
            .takeLast(1000)
        val safeTrophies = initialUnlockedTrophyIds
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .take(50)
        val safeUnlockedAchievements = initialUnlockedAchievementIds
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .take(50)
        val safeClaimedAchievements = initialClaimedAchievementIds
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .take(50)
        val safeMissionLogDate = initialDailyMissionLogDate.trim().take(10)
        val safeMissionLogEntries = initialDailyMissionLogEntries
            .filter { it.isNotBlank() && it.length <= 64 }
            .distinct()
            .take(5)

        val newProfile = mapOf(
            "userId" to uid,
            "displayName" to safeName,
            "coins" to initialCoins.coerceAtLeast(0L),
            "wildCards" to initialWildCards.coerceAtLeast(0L),
            "undoTokens" to initialUndoTokens.coerceAtLeast(0L),
            "peekTokens" to initialPeekTokens.coerceAtLeast(0L),
            "highScore" to initialHighScore.coerceAtLeast(0L),
            "bossesDefeated" to initialBossesDefeated.coerceAtLeast(0L),
            "selectedAvatar" to safeAvatar,
            "equippedMoleSkin" to safeEquippedSkin,
            "unlockedMoleSkins" to safeSkins,
            "equippedCardDeck" to safeEquippedDeck,
            "unlockedCardDecks" to safeDecks,
            "completedDailyDates" to safeDates,
            "bestDailyStreak" to initialBestDailyStreak.coerceAtLeast(0L),
            "unlockedTrophyIds" to safeTrophies,
            "lifetimeMolesWhacked" to initialLifetimeMolesWhacked.coerceAtLeast(0L),
            "lifetimeScore" to initialLifetimeScore.coerceAtLeast(0L),
            "bestMaxStreak" to initialBestMaxStreak.coerceAtLeast(0L),
            "lifetimeBombsDetonated" to initialLifetimeBombsDetonated.coerceAtLeast(0L),
            "unlockedAchievementIds" to safeUnlockedAchievements,
            "claimedAchievementIds" to safeClaimedAchievements,
            "dailyMissionLogDate" to safeMissionLogDate,
            "dailyMissionLogEntries" to safeMissionLogEntries,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(newProfile).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }

        return UserProfile(
            id = uid,
            userId = uid,
            displayName = safeName,
            coins = initialCoins.coerceAtLeast(0L),
            wildCards = initialWildCards.coerceAtLeast(0L),
            undoTokens = initialUndoTokens.coerceAtLeast(0L),
            peekTokens = initialPeekTokens.coerceAtLeast(0L),
            highScore = initialHighScore.coerceAtLeast(0L),
            bossesDefeated = initialBossesDefeated.coerceAtLeast(0L),
            selectedAvatar = safeAvatar,
            equippedMoleSkin = safeEquippedSkin,
            unlockedMoleSkins = safeSkins,
            equippedCardDeck = safeEquippedDeck,
            unlockedCardDecks = safeDecks,
            completedDailyDates = safeDates,
            bestDailyStreak = initialBestDailyStreak.coerceAtLeast(0L),
            unlockedTrophyIds = safeTrophies,
            lifetimeMolesWhacked = initialLifetimeMolesWhacked.coerceAtLeast(0L),
            lifetimeScore = initialLifetimeScore.coerceAtLeast(0L),
            bestMaxStreak = initialBestMaxStreak.coerceAtLeast(0L),
            lifetimeBombsDetonated = initialLifetimeBombsDetonated.coerceAtLeast(0L),
            unlockedAchievementIds = safeUnlockedAchievements,
            claimedAchievementIds = safeClaimedAchievements,
            dailyMissionLogDate = safeMissionLogDate,
            dailyMissionLogEntries = safeMissionLogEntries
        )
    }

    /**
     * Syncs updated coins, inventory, cosmetics, avatar, trophies, and stats to cloud Firestore.
     * Optional nullable fields omit absent keys so partial callers never overwrite existing cosmetics.
     */
    suspend fun syncProfile(
        coins: Long,
        wildCards: Long,
        undoTokens: Long,
        peekTokens: Long,
        highScore: Long,
        bossesDefeated: Long,
        displayName: String? = null,
        selectedAvatar: String? = null,
        equippedMoleSkin: String? = null,
        unlockedMoleSkins: List<String>? = null,
        equippedCardDeck: String? = null,
        unlockedCardDecks: List<String>? = null,
        completedDailyDates: List<String>? = null,
        bestDailyStreak: Long? = null,
        unlockedTrophyIds: List<String>? = null,
        lifetimeMolesWhacked: Long? = null,
        lifetimeScore: Long? = null,
        bestMaxStreak: Long? = null,
        lifetimeBombsDetonated: Long? = null,
        unlockedAchievementIds: List<String>? = null,
        claimedAchievementIds: List<String>? = null,
        dailyMissionLogDate: String? = null,
        dailyMissionLogEntries: List<String>? = null
    ) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        val updates = mutableMapOf<String, Any>(
            "coins" to coins.coerceAtLeast(0L),
            "wildCards" to wildCards.coerceAtLeast(0L),
            "undoTokens" to undoTokens.coerceAtLeast(0L),
            "peekTokens" to peekTokens.coerceAtLeast(0L),
            "highScore" to highScore.coerceAtLeast(0L),
            "bossesDefeated" to bossesDefeated.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        displayName?.trim()?.takeIf { it.isNotEmpty() }?.let {
            updates["displayName"] = it.take(50)
        }
        selectedAvatar?.trim()?.takeIf { it.isNotEmpty() }?.let {
            updates["selectedAvatar"] = it.take(16)
        }
        equippedMoleSkin?.trim()?.takeIf { it.isNotEmpty() }?.let {
            updates["equippedMoleSkin"] = it.take(50)
        }
        unlockedMoleSkins?.let { list ->
            updates["unlockedMoleSkins"] = (list + "mole_skin_classic")
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .take(25)
        }
        equippedCardDeck?.trim()?.takeIf { it.isNotEmpty() }?.let {
            updates["equippedCardDeck"] = it.take(50)
        }
        unlockedCardDecks?.let { list ->
            updates["unlockedCardDecks"] = (list + "deck_woodland_natural")
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .take(25)
        }
        completedDailyDates?.let { dates ->
            updates["completedDailyDates"] = dates
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .sorted()
                .takeLast(1000)
        }
        bestDailyStreak?.let {
            updates["bestDailyStreak"] = it.coerceAtLeast(0L)
        }
        unlockedTrophyIds?.let { trophies ->
            updates["unlockedTrophyIds"] = trophies
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .take(50)
        }
        lifetimeMolesWhacked?.let {
            updates["lifetimeMolesWhacked"] = it.coerceAtLeast(0L)
        }
        lifetimeScore?.let {
            updates["lifetimeScore"] = it.coerceAtLeast(0L)
        }
        bestMaxStreak?.let {
            updates["bestMaxStreak"] = it.coerceAtLeast(0L)
        }
        lifetimeBombsDetonated?.let {
            updates["lifetimeBombsDetonated"] = it.coerceAtLeast(0L)
        }
        unlockedAchievementIds?.let { ids ->
            updates["unlockedAchievementIds"] = ids
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .take(50)
        }
        claimedAchievementIds?.let { ids ->
            updates["claimedAchievementIds"] = ids
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .take(50)
        }
        dailyMissionLogDate?.let { dateStr ->
            updates["dailyMissionLogDate"] = dateStr.trim().take(10)
        }
        dailyMissionLogEntries?.let { entries ->
            updates["dailyMissionLogEntries"] = entries
                .filter { it.isNotBlank() && it.length <= 64 }
                .distinct()
                .take(5)
        }

        try {
            docRef.update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                initializeUserProfileIfMissing(
                    displayName = displayName ?: auth.currentUser?.displayName ?: "Whack Master",
                    initialCoins = coins,
                    initialWildCards = wildCards,
                    initialUndoTokens = undoTokens,
                    initialPeekTokens = peekTokens,
                    initialHighScore = highScore,
                    initialBossesDefeated = bossesDefeated,
                    initialSelectedAvatar = selectedAvatar ?: "👑",
                    initialEquippedMoleSkin = equippedMoleSkin ?: "mole_skin_classic",
                    initialUnlockedMoleSkins = unlockedMoleSkins ?: listOf("mole_skin_classic"),
                    initialEquippedCardDeck = equippedCardDeck ?: "deck_woodland_natural",
                    initialUnlockedCardDecks = unlockedCardDecks ?: listOf("deck_woodland_natural"),
                    initialCompletedDailyDates = completedDailyDates ?: emptyList(),
                    initialBestDailyStreak = bestDailyStreak ?: 0L,
                    initialUnlockedTrophyIds = unlockedTrophyIds ?: emptyList(),
                    initialLifetimeMolesWhacked = lifetimeMolesWhacked ?: 0L,
                    initialLifetimeScore = lifetimeScore ?: 0L,
                    initialBestMaxStreak = bestMaxStreak ?: 0L,
                    initialLifetimeBombsDetonated = lifetimeBombsDetonated ?: 0L,
                    initialUnlockedAchievementIds = unlockedAchievementIds ?: emptyList(),
                    initialClaimedAchievementIds = claimedAchievementIds ?: emptyList(),
                    initialDailyMissionLogDate = dailyMissionLogDate ?: "",
                    initialDailyMissionLogEntries = dailyMissionLogEntries ?: emptyList()
                )
            } else {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
                throw e
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    /**
     * Posts a session high score to the global cloud leaderboard.
     */
    suspend fun postLeaderboardRecord(
        playerName: String,
        score: Long,
        difficulty: String,
        gameMode: String,
        maxStreak: Long,
        molesWhacked: Long,
        isVictory: Boolean
    ): String {
        val uid = requireUserId()
        val docRef = db.collection("leaderboard").document()
        val safePlayerName = playerName.trim().ifBlank { "Whack-A-Mole Master" }.take(50)
        val payload = mapOf(
            "userId" to uid,
            "playerName" to safePlayerName,
            "score" to score.coerceAtLeast(0L),
            "difficulty" to difficulty,
            "gameMode" to gameMode,
            "maxStreak" to maxStreak.coerceAtLeast(0L),
            "molesWhacked" to molesWhacked.coerceAtLeast(0L),
            "isVictory" to isVictory,
            "createdAt" to FieldValue.serverTimestamp()
        )

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    /**
     * Observes the top global leaderboard records in real time, optionally filtered by gameMode.
     */
    fun observeTopLeaderboard(gameMode: String? = null, limit: Long = 25L): Flow<List<CloudLeaderboardEntry>> = flow {
        val baseQuery = db.collection("leaderboard")
        val query = if (gameMode.isNullOrBlank()) {
            baseQuery.orderBy("score", Query.Direction.DESCENDING).limit(limit)
        } else {
            baseQuery.whereEqualTo("gameMode", gameMode)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(limit)
        }

        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.toObjects(CloudLeaderboardEntry::class.java) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "leaderboard")
                    }
                    throw error
                }
        )
    }

    fun normalizeChallengeCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val extracted = Regex("PEAK-[A-Za-z0-9]{4,12}", RegexOption.IGNORE_CASE)
            .find(trimmed)
            ?.value
            ?.uppercase()
            ?: return null
        return if (Regex("^PEAK-[A-Z0-9]{4,12}$").matches(extracted)) extracted else null
    }

    fun buildDeterministicChallengeCode(
        userId: String,
        dailyDate: String,
        layoutSeed: Long,
        difficulty: String
    ): String {
        val raw = "$userId|$dailyDate|$layoutSeed|$difficulty"
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
        val hex = digest.take(3).joinToString("") { "%02X".format(it) }
        return "PEAK-$hex"
    }

    /**
     * Publishes or updates the signed-in player's FriendChallenge for a deterministic Daily Challenge deal.
     */
    suspend fun publishFriendChallenge(
        creatorName: String,
        creatorAvatar: String,
        layoutSeed: Long,
        layoutName: String,
        dailyDate: String,
        difficulty: String,
        targetScore: Long
    ): FriendChallenge {
        val uid = requireUserId()
        val safeSeed = layoutSeed.coerceAtLeast(1L)
        val safeDate = if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dailyDate)) {
            dailyDate
        } else {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        }
        val safeDifficulty = when (difficulty.uppercase()) {
            "EASY", "MEDIUM", "HARD" -> difficulty.uppercase()
            else -> "MEDIUM"
        }
        val safeName = creatorName.trim().ifBlank { "Whack Challenger" }.take(50)
        val safeAvatar = creatorAvatar.trim().ifBlank { "👑" }.take(16)
        val safeLayoutName = layoutName.trim().ifBlank { "Daily Challenge" }.take(80)
        val safeTargetScore = targetScore.coerceAtLeast(0L)

        val code = buildDeterministicChallengeCode(uid, safeDate, safeSeed, safeDifficulty)
        val docRef = db.collection("friendChallenges").document(code)

        val existingSnap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }

        if (existingSnap.exists()) {
            val existing = existingSnap.toObject(
                FriendChallenge::class.java,
                com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val updatedTarget = maxOf(existing?.targetScore ?: 0L, safeTargetScore)
            val updates = mapOf(
                "creatorName" to safeName,
                "creatorAvatar" to safeAvatar,
                "targetScore" to updatedTarget,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.update(updates).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
                throw e
            }
            return (existing ?: FriendChallenge(
                id = code,
                challengeCode = code,
                creatorUserId = uid,
                layoutSeed = safeSeed,
                layoutName = safeLayoutName,
                dailyDate = safeDate,
                difficulty = safeDifficulty
            )).copy(
                creatorName = safeName,
                creatorAvatar = safeAvatar,
                targetScore = updatedTarget
            )
        } else {
            val payload = mapOf(
                "challengeCode" to code,
                "creatorUserId" to uid,
                "creatorName" to safeName,
                "creatorAvatar" to safeAvatar,
                "layoutSeed" to safeSeed,
                "layoutName" to safeLayoutName,
                "dailyDate" to safeDate,
                "difficulty" to safeDifficulty,
                "targetScore" to safeTargetScore,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                throw e
            }
            return FriendChallenge(
                id = code,
                challengeCode = code,
                creatorUserId = uid,
                creatorName = safeName,
                creatorAvatar = safeAvatar,
                layoutSeed = safeSeed,
                layoutName = safeLayoutName,
                dailyDate = safeDate,
                difficulty = safeDifficulty,
                targetScore = safeTargetScore
            )
        }
    }

    /**
     * Fetches a shared FriendChallenge by code or deep-link URI.
     */
    suspend fun fetchFriendChallenge(rawCodeOrLink: String): FriendChallenge? {
        requireUserId()
        val code = normalizeChallengeCode(rawCodeOrLink) ?: return null
        val docRef = db.collection("friendChallenges").document(code)
        val snap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }
        if (!snap.exists()) return null
        return snap.toObject(
            FriendChallenge::class.java,
            com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
    }

    /**
     * Records or improves the authenticated friend's attempt score on a FriendChallenge.
     */
    suspend fun submitChallengeAttempt(
        challengeCode: String,
        playerName: String,
        playerAvatar: String,
        score: Long,
        isVictory: Boolean,
        targetScore: Long,
        starsEarned: Int
    ): FriendChallengeAttempt {
        val uid = requireUserId()
        val code = normalizeChallengeCode(challengeCode)
            ?: throw IllegalArgumentException("Invalid challenge code: $challengeCode")
        val safeName = playerName.trim().ifBlank { "Friend Challenger" }.take(50)
        val safeAvatar = playerAvatar.trim().ifBlank { "👑" }.take(16)
        val safeScore = score.coerceAtLeast(0L)
        val safeStars = starsEarned.coerceIn(0, 3).toLong()
        val beatTarget = safeScore >= targetScore && (safeScore > 0L || targetScore == 0L)

        val attemptRef = db.collection("friendChallenges")
            .document(code)
            .collection("attempts")
            .document(uid)

        val existingSnap = try {
            attemptRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, attemptRef.path)
            throw e
        }

        if (existingSnap.exists()) {
            val existing = existingSnap.toObject(
                FriendChallengeAttempt::class.java,
                com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val bestScore = maxOf(existing?.score ?: 0L, safeScore)
            val bestVictory = (existing?.isVictory == true) || isVictory
            val bestBeat = (existing?.beatTarget == true) || beatTarget
            val bestStars = maxOf(existing?.starsEarned ?: 0L, safeStars).coerceIn(0L, 3L)

            val updates = mapOf(
                "playerName" to safeName,
                "playerAvatar" to safeAvatar,
                "score" to bestScore,
                "isVictory" to bestVictory,
                "beatTarget" to bestBeat,
                "starsEarned" to bestStars,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                attemptRef.update(updates).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, attemptRef.path)
                throw e
            }
            return FriendChallengeAttempt(
                id = uid,
                userId = uid,
                challengeCode = code,
                playerName = safeName,
                playerAvatar = safeAvatar,
                score = bestScore,
                isVictory = bestVictory,
                beatTarget = bestBeat,
                starsEarned = bestStars
            )
        } else {
            val payload = mapOf(
                "userId" to uid,
                "challengeCode" to code,
                "playerName" to safeName,
                "playerAvatar" to safeAvatar,
                "score" to safeScore,
                "isVictory" to isVictory,
                "beatTarget" to beatTarget,
                "starsEarned" to safeStars,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                attemptRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, attemptRef.path)
                throw e
            }
            return FriendChallengeAttempt(
                id = uid,
                userId = uid,
                challengeCode = code,
                playerName = safeName,
                playerAvatar = safeAvatar,
                score = safeScore,
                isVictory = isVictory,
                beatTarget = beatTarget,
                starsEarned = safeStars
            )
        }
    }

    /**
     * Observes all friend attempts for a specific challenge in real time, sorted highest score first.
     */
    fun observeChallengeAttempts(challengeCode: String, limit: Long = 25L): Flow<List<FriendChallengeAttempt>> = flow {
        requireUserId()
        val code = normalizeChallengeCode(challengeCode) ?: return@flow emit(emptyList())
        val attemptsRef = db.collection("friendChallenges")
            .document(code)
            .collection("attempts")
        emitAll(
            attemptsRef.orderBy("score", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snapshot -> snapshot.toObjects(FriendChallengeAttempt::class.java) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, attemptsRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Observes FriendChallenges created by the current signed-in player.
     */
    fun observeMyCreatedChallenges(limit: Long = 10L): Flow<List<FriendChallenge>> = flow {
        val uid = requireUserId()
        val query = db.collection("friendChallenges")
            .whereEqualTo("creatorUserId", uid)
            .limit(limit)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FriendChallenge::class.java)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "friendChallenges")
                    }
                    throw error
                }
        )
    }
}
