package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for querying and persisting game results in SQLite via Room.
 */
@Dao
interface GameResultDao {

    @Query("SELECT * FROM game_results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<GameResultEntity>>

    @Query("SELECT * FROM game_results ORDER BY score DESC LIMIT :limit")
    fun getTopScores(limit: Int = 25): Flow<List<GameResultEntity>>

    @Query("SELECT * FROM game_results WHERE gameMode = :mode ORDER BY score DESC")
    fun getResultsByMode(mode: String): Flow<List<GameResultEntity>>

    @Query("SELECT COUNT(*) FROM game_results")
    fun getTotalGamesCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM game_results WHERE isVictory = 1")
    fun getTotalVictoriesCount(): Flow<Int>

    @Query("SELECT MAX(score) FROM game_results")
    fun getHighestScore(): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: GameResultEntity): Long

    @Query("DELETE FROM game_results")
    suspend fun clearAll()
}
