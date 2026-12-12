package com.example.data.db

import kotlinx.coroutines.flow.Flow

/**
 * Repository layer abstracting access to Room SQLite game result storage.
 */
class GameResultRepository(private val dao: GameResultDao) {

    val allResults: Flow<List<GameResultEntity>> = dao.getAllResults()
    val topScores: Flow<List<GameResultEntity>> = dao.getTopScores()
    val totalGamesCount: Flow<Int> = dao.getTotalGamesCount()
    val totalVictoriesCount: Flow<Int> = dao.getTotalVictoriesCount()
    val highestScore: Flow<Int?> = dao.getHighestScore()

    fun getResultsByMode(mode: String): Flow<List<GameResultEntity>> {
        return dao.getResultsByMode(mode)
    }

    suspend fun recordGameResult(
        gameMode: String,
        difficulty: String,
        score: Int,
        starsEarned: Int,
        timeRemainingSec: Int,
        maxStreak: Int,
        molesWhacked: Int,
        isVictory: Boolean,
        moleSkin: String
    ): Long {
        val entity = GameResultEntity(
            gameMode = gameMode,
            difficulty = difficulty,
            score = score,
            starsEarned = starsEarned,
            timeRemainingSec = timeRemainingSec,
            maxStreak = maxStreak,
            molesWhacked = molesWhacked,
            isVictory = isVictory,
            moleSkin = moleSkin
        )
        return dao.insertResult(entity)
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
