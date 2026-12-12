package com.example.data.firebase

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class WhackAPeakRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun unauthenticatedUser_cannotAccessUserProfile() = runBlocking {
        auth.signOut()
        val repo = WhackAPeakRepository(firestore, auth)

        try {
            repo.initializeUserProfileIfMissing("Guest")
            fail("Expected IllegalStateException for unauthenticated user")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("User must be signed in") == true)
        }
    }

    @Test
    fun authenticatedUser_canCreateSyncAndObserveCoinsSkinsAndTrophies() = runBlocking {
        val email = "alice_${System.currentTimeMillis()}@example.com"
        val uid = signInTestUser(email)
        val repo = WhackAPeakRepository(firestore, auth)

        val profile = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.initializeUserProfileIfMissing(
                displayName = "Alice",
                initialCoins = 600L,
                initialSelectedAvatar = "🦊",
                initialUnlockedTrophyIds = listOf("coin_vault")
            )
        }
        assertEquals(uid, profile.userId)
        assertEquals("Alice", profile.displayName)
        assertEquals(600L, profile.coins)
        assertEquals("🦊", profile.selectedAvatar)
        assertEquals(listOf("mole_skin_classic"), profile.unlockedMoleSkins)
        assertEquals(listOf("coin_vault"), profile.unlockedTrophyIds)

        // Spend 350 coins to buy & equip Pirate skin, Arcade Neon deck, and record daily + boss trophy
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.syncProfile(
                coins = 250L,
                wildCards = 2L,
                undoTokens = 3L,
                peekTokens = 2L,
                highScore = 4500L,
                bossesDefeated = 1L,
                selectedAvatar = "🦉",
                equippedMoleSkin = "mole_skin_pirate",
                unlockedMoleSkins = listOf("mole_skin_classic", "mole_skin_pirate"),
                equippedCardDeck = "deck_arcade_neon",
                unlockedCardDecks = listOf("deck_woodland_natural", "deck_arcade_neon"),
                completedDailyDates = listOf("2026-11-14", "2026-11-15"),
                bestDailyStreak = 2L,
                unlockedTrophyIds = listOf("coin_vault", "boss_slayer")
            )
        }

        // Verify direct fetch and real-time snapshot listener emit updated cross-device fields
        val observed = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeUserProfile().first { it != null && it.coins == 250L }
        }
        assertNotNull(observed)
        assertEquals(250L, observed!!.coins)
        assertEquals(4500L, observed.highScore)
        assertEquals(1L, observed.bossesDefeated)
        assertEquals("🦉", observed.selectedAvatar)
        assertEquals("mole_skin_pirate", observed.equippedMoleSkin)
        assertTrue(observed.unlockedMoleSkins.containsAll(listOf("mole_skin_classic", "mole_skin_pirate")))
        assertEquals("deck_arcade_neon", observed.equippedCardDeck)
        assertTrue(observed.unlockedCardDecks.containsAll(listOf("deck_woodland_natural", "deck_arcade_neon")))
        assertEquals(listOf("2026-11-14", "2026-11-15"), observed.completedDailyDates)
        assertEquals(2L, observed.bestDailyStreak)
        assertTrue(observed.unlockedTrophyIds.containsAll(listOf("coin_vault", "boss_slayer")))
    }

    @Test
    fun authenticatedUser_cannotReadOtherUsersProfile() = runBlocking {
        val aliceUid = signInTestUser("alice_iso_${System.currentTimeMillis()}@example.com")
        val aliceRepo = WhackAPeakRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.initializeUserProfileIfMissing("Alice")
        }

        signInTestUser("bob_iso_${System.currentTimeMillis()}@example.com")
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid).get().await()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's profile")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }

    @Test
    fun authenticatedUser_canPostAndReadLeaderboardRecord() = runBlocking {
        val uid = signInTestUser("champion_bob@example.com")
        val repo = WhackAPeakRepository(firestore, auth)

        val recordId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.postLeaderboardRecord(
                playerName = "Bob King",
                score = 8500L,
                difficulty = "HARD",
                gameMode = "BOSS_RUSH",
                maxStreak = 8L,
                molesWhacked = 28L,
                isVictory = true
            )
        }

        assertNotNull(recordId)
        assertTrue(recordId.isNotBlank())

        val recordDoc = withTimeout(DEFAULT_TIMEOUT_MS) {
            firestore.collection("leaderboard").document(recordId).get().await()
        }
        assertNotNull(recordDoc)
        assertEquals(uid, recordDoc.getString("userId"))
        assertEquals(8500L, recordDoc.getLong("score"))
        assertEquals("BOSS_RUSH", recordDoc.getString("gameMode"))
    }

    @Test
    fun authenticatedUser_canPostBurrowBlastLeaderboardRecord() = runBlocking {
        val uid = signInTestUser("burrow_master@example.com")
        val repo = WhackAPeakRepository(firestore, auth)

        val recordId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.postLeaderboardRecord(
                playerName = "  Dynamite Mole  ",
                score = 6200L,
                difficulty = "MEDIUM",
                gameMode = "BURROW_BLAST",
                maxStreak = 11L,
                molesWhacked = 35L,
                isVictory = true
            )
        }

        assertNotNull(recordId)
        assertTrue(recordId.isNotBlank())

        val recordDoc = withTimeout(DEFAULT_TIMEOUT_MS) {
            firestore.collection("leaderboard").document(recordId).get().await()
        }
        assertNotNull(recordDoc)
        assertEquals(uid, recordDoc.getString("userId"))
        assertEquals("Dynamite Mole", recordDoc.getString("playerName"))
        assertEquals(6200L, recordDoc.getLong("score"))
        assertEquals("BURROW_BLAST", recordDoc.getString("gameMode"))
    }

    @Test
    fun authenticatedUser_canPublishFetchByDeepLinkAndSubmitAttempts() = runBlocking {
        val aliceUid = signInTestUser("alice_duel_${System.currentTimeMillis()}@example.com")
        val aliceRepo = WhackAPeakRepository(firestore, auth)

        val published = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.publishFriendChallenge(
                creatorName = "Alice Peaks",
                creatorAvatar = "🦊",
                layoutSeed = 20261115L,
                layoutName = "Sunken Citadel (Triple Crown)",
                dailyDate = "2026-11-15",
                difficulty = "MEDIUM",
                targetScore = 3200L
            )
        }
        assertEquals(aliceUid, published.creatorUserId)
        assertTrue(published.challengeCode.startsWith("PEAK-"))
        assertEquals(3200L, published.targetScore)

        // Creator can raise target score on subsequent share
        val updated = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.publishFriendChallenge(
                creatorName = "Alice Peaks",
                creatorAvatar = "🦊",
                layoutSeed = 20261115L,
                layoutName = "Sunken Citadel (Triple Crown)",
                dailyDate = "2026-11-15",
                difficulty = "MEDIUM",
                targetScore = 3900L
            )
        }
        assertEquals(published.challengeCode, updated.challengeCode)
        assertEquals(3900L, updated.targetScore)

        // Friend Bob opens the deep-link URI, fetches challenge, and beats the target score
        val bobUid = signInTestUser("bob_duel_${System.currentTimeMillis()}@example.com")
        val bobRepo = WhackAPeakRepository(firestore, auth)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.fetchFriendChallenge("whackapeak://challenge?code=${published.challengeCode}")
        }
        assertNotNull(fetched)
        assertEquals(20261115L, fetched!!.layoutSeed)
        assertEquals(3900L, fetched.targetScore)

        val firstAttempt = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.submitChallengeAttempt(
                challengeCode = published.challengeCode,
                playerName = "Bob Challenger",
                playerAvatar = "🦉",
                score = 3400L,
                isVictory = true,
                targetScore = fetched.targetScore,
                starsEarned = 2
            )
        }
        assertEquals(bobUid, firstAttempt.userId)
        assertEquals(false, firstAttempt.beatTarget)

        val winningAttempt = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.submitChallengeAttempt(
                challengeCode = published.challengeCode,
                playerName = "Bob Challenger",
                playerAvatar = "🦉",
                score = 4500L,
                isVictory = true,
                targetScore = fetched.targetScore,
                starsEarned = 3
            )
        }
        assertEquals(4500L, winningAttempt.score)
        assertEquals(true, winningAttempt.beatTarget)

        val attempts = withTimeout(FLOW_TIMEOUT_MS) {
            bobRepo.observeChallengeAttempts(published.challengeCode).first { it.isNotEmpty() }
        }
        assertEquals(1, attempts.size)
        assertEquals(4500L, attempts.first().score)
    }

    @Test
    fun nonCreator_cannotTamperWithFriendChallengeOrOtherUsersAttempt() = runBlocking {
        val aliceUid = signInTestUser("alice_lock_${System.currentTimeMillis()}@example.com")
        val aliceRepo = WhackAPeakRepository(firestore, auth)
        val challenge = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.publishFriendChallenge(
                creatorName = "Alice",
                creatorAvatar = "👑",
                layoutSeed = 20261115L,
                layoutName = "Sunken Citadel",
                dailyDate = "2026-11-15",
                difficulty = "HARD",
                targetScore = 5000L
            )
        }

        signInTestUser("bob_lock_${System.currentTimeMillis()}@example.com")
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("friendChallenges")
                    .document(challenge.challengeCode)
                    .update("targetScore", 10L)
                    .await()
            }
            fail("Expected PERMISSION_DENIED when non-creator alters targetScore")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }

        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("friendChallenges")
                    .document(challenge.challengeCode)
                    .collection("attempts")
                    .document(aliceUid)
                    .set(
                        mapOf(
                            "userId" to auth.currentUser!!.uid,
                            "challengeCode" to challenge.challengeCode,
                            "playerName" to "Spoof",
                            "score" to 9999L,
                            "isVictory" to true,
                            "beatTarget" to true,
                            "starsEarned" to 3L,
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            fail("Expected PERMISSION_DENIED when writing to another user's attempt document")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
