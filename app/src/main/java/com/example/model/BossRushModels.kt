package com.example.model

enum class BossStage(
    val stageNumber: Int,
    val bossName: String,
    val title: String,
    val maxHp: Int,
    val avatarEmoji: String,
    val abilityDescription: String,
    val chargeDurationSec: Int
) {
    CAPTAIN_CLAWS(
        stageNumber = 1,
        bossName = "Captain Claws",
        title = "Burrow Guard Captain",
        maxHp = 2500,
        avatarEmoji = "🐾",
        abilityDescription = "Armored defense: requires sharp combo whacks!",
        chargeDurationSec = 14
    ),
    BOMBARDIER_BARNABY(
        stageNumber = 2,
        bossName = "Bombardier Barnaby",
        title = "Royal Sapper Mole",
        maxHp = 3800,
        avatarEmoji = "💣",
        abilityDescription = "Explosive traps: detonate bombs to inflict heavy damage!",
        chargeDurationSec = 12
    ),
    KING_DIGSBY(
        stageNumber = 3,
        bossName = "King Digsby III",
        title = "Ruler of the Tri-Peaks",
        maxHp = 5000,
        avatarEmoji = "👑",
        abilityDescription = "Royal Scepter: Earth-Shuffle & Pillar Locks with danger telegraphs!",
        chargeDurationSec = 10
    );

    val nextStage: BossStage?
        get() = when (this) {
            CAPTAIN_CLAWS -> BOMBARDIER_BARNABY
            BOMBARDIER_BARNABY -> KING_DIGSBY
            KING_DIGSBY -> null
        }
}

enum class BossAttackState {
    IDLE,
    CHARGING,
    STUNNED
}

enum class MoleKingAttackType(val displayName: String, val badge: String) {
    NONE("None", ""),
    SHUFFLE_NEARBY("Royal Earth-Shuffle", "🌪️ SHUFFLE"),
    LOCK_COLUMN("Royal Scepter Pillar Lock", "🔒 LOCK PILLAR")
}

enum class MoleKingSpritePhase {
    IDLE,
    TELEGRAPH_WINDUP,
    ATTACK_SLAM,
    STUNNED
}

data class MoleKingTelegraph(
    val attackType: MoleKingAttackType = MoleKingAttackType.NONE,
    val targetCardIndices: List<Int> = emptyList(),
    val targetColumn: Int = -1,
    val remainingSeconds: Int = 0,
    val warningTitle: String = "",
    val warningDescription: String = ""
) {
    val isActive: Boolean get() = remainingSeconds > 0 && attackType != MoleKingAttackType.NONE
}

data class BossState(
    val stage: BossStage = BossStage.CAPTAIN_CLAWS,
    val currentHp: Int = BossStage.CAPTAIN_CLAWS.maxHp,
    val maxHp: Int = BossStage.CAPTAIN_CLAWS.maxHp,
    val attackTimerSec: Int = BossStage.CAPTAIN_CLAWS.chargeDurationSec,
    val attackState: BossAttackState = BossAttackState.CHARGING,
    val isRageActive: Boolean = false,
    val stunRemainingSec: Int = 0,
    val isDefeated: Boolean = false,
    val activeTelegraph: MoleKingTelegraph = MoleKingTelegraph(),
    val spritePhase: MoleKingSpritePhase = MoleKingSpritePhase.IDLE,
    val lockedCardsCount: Int = 0
) {
    val hpPercent: Float
        get() = if (maxHp > 0) (currentHp.toFloat() / maxHp).coerceIn(0f, 1f) else 0f

    val isKing: Boolean
        get() = stage == BossStage.KING_DIGSBY

    val isFrenzyActive: Boolean
        get() = isRageActive || (hpPercent <= 0.5f && currentHp > 0)
}
