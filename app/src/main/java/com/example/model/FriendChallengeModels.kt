package com.example.model

import android.net.Uri
import com.example.model.firebase.FriendChallenge

enum class FriendChallengeTab {
    CREATE_SHARE,
    JOIN_DUEL
}

object ChallengeDeepLinkHelper {
    const val CUSTOM_SCHEME = "whackapeak"
    const val CUSTOM_HOST = "challenge"
    const val WEB_SCHEME = "https"
    const val WEB_HOST = "whackapeak.app"

    private val CODE_REGEX = Regex("PEAK-[A-Za-z0-9]{4,12}", RegexOption.IGNORE_CASE)

    fun buildDeepLink(challengeCode: String): String {
        val normalized = extractChallengeCode(challengeCode) ?: challengeCode.trim().uppercase()
        return "$CUSTOM_SCHEME://$CUSTOM_HOST/$normalized"
    }

    fun buildShareUrl(challengeCode: String): String {
        val normalized = extractChallengeCode(challengeCode) ?: challengeCode.trim().uppercase()
        return "$WEB_SCHEME://$WEB_HOST/$CUSTOM_HOST?code=$normalized"
    }

    fun extractChallengeCode(rawInput: String?): String? {
        if (rawInput.isNullOrBlank()) return null
        val trimmed = rawInput.trim()

        // Try structured URI query parameter or path segments first when possible
        if (trimmed.contains("://")) {
            val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
            val queryCode = parsed?.getQueryParameter("code")
            if (!queryCode.isNullOrBlank()) {
                val match = CODE_REGEX.find(queryCode)?.value?.uppercase()
                if (match != null) return match
            }
            val pathMatch = parsed?.path?.let { CODE_REGEX.find(it)?.value?.uppercase() }
            if (pathMatch != null) return pathMatch
        }

        return CODE_REGEX.find(trimmed)?.value?.uppercase()
    }

    fun buildShareMessage(challenge: FriendChallenge): String {
        val deepLink = buildDeepLink(challenge.challengeCode)
        val shareUrl = buildShareUrl(challenge.challengeCode)
        return buildString {
            append("${challenge.creatorAvatar} ${challenge.creatorName} challenged you in Whack-A-Peak!\n")
            append("📅 Layout: ${challenge.layoutName} (${challenge.difficulty})\n")
            append("🎯 Target Score to Beat: ${challenge.targetScore} pts\n")
            append("🔑 Challenge Code: ${challenge.challengeCode}\n")
            append("🔗 Play Same Board: $shareUrl\n")
            append("📱 App Deep-Link: $deepLink")
        }
    }
}
