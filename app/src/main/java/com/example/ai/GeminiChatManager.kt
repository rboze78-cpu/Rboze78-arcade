package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "GeminiChatManager"

enum class ChatSender {
    USER,
    DIGSBY_AI
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: ChatSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

val DEFAULT_CHAT_SUGGESTIONS = listOf(
    "👑 How do I defeat King Digsby in Boss Rush?",
    "🔥 What's the secret to 10+ combo chains?",
    "⛰️ Explain TriPeaks card wrap-around rules",
    "🃏 When should I use Wild Cards or Peek Tokens?",
    "⚡ What are the best tips for Arcade Rush mode?",
    "🎩 Tell me a funny underground mole joke!"
)

/**
 * Manages conversational interactions with Gemini 3.8 Flash via Firebase AI Logic.
 * Employs streaming generation with realistic timeouts and structured multi-turn history.
 */
class GeminiChatManager {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    """
                    You are King Digsby's Royal Mole Sage, the official AI strategist and witty underground mentor of 'Whack-A-Peak' (a frantic hybrid of TriPeaks Solitaire and Whack-a-Mole).
                    
                    GAMEPLAY RULES & KNOWLEDGE:
                    - TriPeaks Solitaire Matching: Tableau cards can be whacked if they are one rank higher or lower than the Waste Card (Aces wrap to Kings and 2s: Q-K-A-2-3 etc.). Suits do not matter.
                    - Game Modes:
                      * Classic TriPeaks: Standard arcade solitaire.
                      * Time Attack Rush: Fast-paced race against the clock.
                      * Arcade Rush: Moles pop out of cards dynamically; whack them before they submerge.
                      * Boss Rush: Epic 3-stage battle against King Digsby himself!
                    - Boss Rush Tactics:
                      * Stage 1: Royal Chain Locks (King locks cards until stunned).
                      * Stage 2: Bomb Disruption (ticking bombs must be whacked or defused with combos).
                      * Stage 3: Earthquake Stuns (screen shakes, cards scramble).
                      * Stun Tip: Stun the King by chaining 5+ combos or clearing vulnerable peaks!
                    - Power-ups & Boosters:
                      * Wild Cards: Matches any card on the tableau instantly.
                      * Peek Tokens: Reveals face-down cards in upper rows before unlocking.
                      * Undo Tokens: Reverts previous moves and restores lost hearts.
                      * Golden Mallet: All exposed cards matchable for 6 seconds.
                    - Cosmetic Mole Skins:
                      * Pirate Mole, Ninja Mole, Robot Mole, Astronaut Mole.
                    - Rewards & Free Boosts:
                      * Rewarded ad for +150 bonus coins in the Shop Treasury.
                      * Rewarded ad for +1 Second-Chance Revive on game over.

                    PERSONALITY & STYLE:
                    - Playful, witty, underground mole puns (burrowing, digging, royal dirt, shiny loot).
                    - High-energy, encouraging, respectful to your fellow mole brethren.
                    - Always deliver clear, sharp, actionable tips formatted with easy-to-read bullet points or short paragraphs.
                    - Keep responses concise and formatted cleanly for mobile screens.
                    """.trimIndent()
                )
            }
        )
    }

    /**
     * Streams response chunks from Gemini for a conversational prompt.
     * Preserves multi-turn context by converting previous ChatMessage history into Content objects.
     */
    suspend fun streamMessage(
        history: List<ChatMessage>,
        userPrompt: String,
        onChunk: (accumulatedText: String) -> Unit
    ): Result<String> {
        val contents = mutableListOf<Content>()

        // Include recent history (up to last 10 turns to stay within comfortable context)
        val recentHistory = history.filter { !it.isError && it.text.isNotBlank() }.takeLast(10)
        for (msg in recentHistory) {
            val role = if (msg.sender == ChatSender.USER) "user" else "model"
            contents.add(content(role) { text(msg.text) })
        }

        // Add current user prompt
        contents.add(content("user") { text(userPrompt) })

        val accumulated = StringBuilder()

        return try {
            withTimeout(60_000L) {
                val stream = model.generateContentStream(contents.toList())
                stream.collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        accumulated.append(chunkText)
                        onChunk(accumulated.toString())
                    }
                }
            }

            val finalResult = accumulated.toString()
            if (finalResult.isNotBlank()) {
                Result.success(finalResult)
            } else {
                Result.failure(IllegalStateException("Mole Sage returned an empty response. Try digging again!"))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini chat request timed out", e)
            Result.failure(IllegalStateException("The underground tunnel timed out after 60s. Please try again!"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini chat request failed", e)
            val errorMsg = e.localizedMessage ?: "Failed to reach King Digsby's Sage."
            Result.failure(IllegalStateException(errorMsg))
        }
    }
}
