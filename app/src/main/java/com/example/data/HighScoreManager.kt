package com.example.data

import android.content.Context
import com.example.model.Difficulty
import com.example.model.GameSessionRecord
import org.json.JSONArray
import org.json.JSONObject

class HighScoreManager(context: Context) {
    private val prefs = context.getSharedPreferences("whack_a_peak_high_scores_db", Context.MODE_PRIVATE)
    private val KEY_RECORDS = "key_score_records"

    fun getRecords(): List<GameSessionRecord> {
        val jsonStr = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
        val list = mutableListOf<GameSessionRecord>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val diffName = obj.optString("difficulty", Difficulty.MEDIUM.name)
                val diff = try {
                    Difficulty.valueOf(diffName)
                } catch (_: Exception) {
                    Difficulty.MEDIUM
                }

                list.add(
                    GameSessionRecord(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        score = obj.optInt("score", 0),
                        difficulty = diff,
                        maxStreak = obj.optInt("maxStreak", 0),
                        molesWhacked = obj.optInt("molesWhacked", 0),
                        isVictory = obj.optBoolean("isVictory", false),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return list.sortedByDescending { it.score }
    }

    fun recordSession(record: GameSessionRecord) {
        val current = getRecords().toMutableList()
        current.add(record)
        val sorted = current.sortedByDescending { it.score }.take(50) // Keep top 50 sessions
        saveRecords(sorted)
    }

    fun clearRecords() {
        prefs.edit().remove(KEY_RECORDS).apply()
    }

    private fun saveRecords(records: List<GameSessionRecord>) {
        val jsonArray = JSONArray()
        for (r in records) {
            val obj = JSONObject().apply {
                put("id", r.id)
                put("score", r.score)
                put("difficulty", r.difficulty.name)
                put("maxStreak", r.maxStreak)
                put("molesWhacked", r.molesWhacked)
                put("isVictory", r.isVictory)
                put("timestamp", r.timestamp)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_RECORDS, jsonArray.toString()).apply()
    }
}
