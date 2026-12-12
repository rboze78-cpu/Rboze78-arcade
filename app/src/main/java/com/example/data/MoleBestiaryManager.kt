package com.example.data

import android.content.Context
import com.example.model.BossStage
import com.example.model.GameCard
import com.example.model.MoleBestiaryCatalog
import com.example.model.MoleBestiaryEntry
import com.example.model.MoleSkin
import com.example.model.SpecialCardType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tracks all unique mole species encountered during gameplay along with their
 * first discovery timestamp and total encounter count.
 */
class MoleBestiaryManager(
    context: Context,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val prefs = context.getSharedPreferences("whack_a_peak_bestiary_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TS_PREFIX = "bestiary_discovered_ts_"
        private const val KEY_COUNT_PREFIX = "bestiary_encounter_count_"

        fun formatDiscoveryDate(timestampMs: Long): String {
            val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
            return sdf.format(Date(timestampMs))
        }
    }

    fun recordEncounter(moleId: String): Boolean {
        if (MoleBestiaryCatalog.ALL_ENTRIES.none { it.id == moleId }) return false
        val tsKey = KEY_TS_PREFIX + moleId
        val countKey = KEY_COUNT_PREFIX + moleId
        val existingTs = prefs.getLong(tsKey, 0L)
        val existingCount = prefs.getInt(countKey, 0)
        val isNewDiscovery = existingTs <= 0L

        val editor = prefs.edit()
            .putInt(countKey, existingCount + 1)
        if (isNewDiscovery) {
            editor.putLong(tsKey, timeProvider())
        }
        editor.apply()
        return isNewDiscovery
    }

    fun recordCardTypeEncounter(specialType: SpecialCardType): Boolean {
        return recordEncounter(MoleBestiaryCatalog.idForSpecialCardType(specialType))
    }

    fun recordBossEncounter(stage: BossStage): Boolean {
        return recordEncounter(MoleBestiaryCatalog.idForBossStage(stage))
    }

    fun recordSkinEncounter(skin: MoleSkin): Boolean {
        val skinId = MoleBestiaryCatalog.idForMoleSkin(skin) ?: return false
        return recordEncounter(skinId)
    }

    /**
     * Records any visible face-up mole cards currently exposed on the tableau.
     */
    fun recordVisibleTableauEncounters(tableau: List<GameCard>): Int {
        var newDiscoveries = 0
        val seenTypes = mutableSetOf<SpecialCardType>()
        tableau.forEach { card ->
            if (!card.isRemoved && card.isFaceUp && seenTypes.add(card.specialType)) {
                if (recordCardTypeEncounter(card.specialType)) {
                    newDiscoveries++
                }
            }
        }
        return newDiscoveries
    }

    fun getEntries(): List<MoleBestiaryEntry> {
        return MoleBestiaryCatalog.ALL_ENTRIES.map { def ->
            val ts = prefs.getLong(KEY_TS_PREFIX + def.id, 0L)
            val count = prefs.getInt(KEY_COUNT_PREFIX + def.id, 0)
            val discovered = ts > 0L
            MoleBestiaryEntry(
                id = def.id,
                name = def.name,
                emoji = def.emoji,
                category = def.category,
                rarity = def.rarity,
                description = def.description,
                habitatHint = def.habitatHint,
                isDiscovered = discovered,
                discoveredTimestampMs = if (discovered) ts else null,
                discoveryDateLabel = if (discovered) formatDiscoveryDate(ts) else null,
                encounterCount = count
            )
        }
    }

    fun getDiscoveredCount(): Int {
        return MoleBestiaryCatalog.ALL_ENTRIES.count { def ->
            prefs.getLong(KEY_TS_PREFIX + def.id, 0L) > 0L
        }
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }
}
