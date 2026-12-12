package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room SQL Database entity representing a completed game session in Whack-A-Peak.
 * Persists match outcomes, scores, stars earned, streaks, and equipped cosmetic skins.
 */
@Entity(tableName = "game_results")
data class GameResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val gameMode: String,
    val difficulty: String,
    val score: Int,
    val starsEarned: Int,
    val timeRemainingSec: Int,
    val maxStreak: Int,
    val molesWhacked: Int,
    val isVictory: Boolean,
    val moleSkin: String
)
