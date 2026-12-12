package com.example.data

import com.example.model.BossAttackState
import com.example.model.BossStage
import com.example.model.BossState
import com.example.model.MoleKingAttackType
import com.example.model.MoleKingSpritePhase
import com.example.model.MoleKingTelegraph

enum class BossTickEffect {
    NONE,
    STUN_EXPIRED,
    ATTACK_TRIGGERED,
    TELEGRAPH_STARTED,
    TELEGRAPH_COUNTDOWN
}

class BossRushManager {
    var state: BossState = BossState()
        private set

    // Toggle attacks for King Digsby so player experiences both Earth-Shuffle and Column Locks
    private var nextKingAttack: MoleKingAttackType = MoleKingAttackType.SHUFFLE_NEARBY

    fun startBossRush(stage: BossStage = BossStage.CAPTAIN_CLAWS): BossState {
        state = BossState(
            stage = stage,
            currentHp = stage.maxHp,
            maxHp = stage.maxHp,
            attackTimerSec = stage.chargeDurationSec,
            attackState = BossAttackState.CHARGING,
            isRageActive = false,
            stunRemainingSec = 0,
            isDefeated = false,
            activeTelegraph = MoleKingTelegraph(),
            spritePhase = MoleKingSpritePhase.IDLE,
            lockedCardsCount = 0
        )
        return state
    }

    /**
     * Applies damage from card whacks to the active boss.
     * Checks for 50% HP rage activation and boss defeat.
     */
    fun damageBoss(damage: Int): Pair<BossState, Boolean> {
        val newHp = (state.currentHp - damage).coerceAtLeast(0)
        val isDefeated = newHp <= 0
        val isRage = newHp <= (state.maxHp / 2) && !isDefeated

        state = state.copy(
            currentHp = newHp,
            isRageActive = isRage,
            isDefeated = isDefeated,
            activeTelegraph = if (isDefeated) MoleKingTelegraph() else state.activeTelegraph,
            spritePhase = if (isDefeated) MoleKingSpritePhase.STUNNED else state.spritePhase
        )
        return Pair(state, isDefeated)
    }

    /**
     * Stuns the boss (e.g. from a successful combo whack or bomb explosion).
     * Cancels active King telegraph windups to reward strategic play!
     */
    fun stunBoss(durationSec: Int = 4): BossState {
        state = state.copy(
            attackState = BossAttackState.STUNNED,
            stunRemainingSec = durationSec,
            activeTelegraph = MoleKingTelegraph(),
            spritePhase = MoleKingSpritePhase.STUNNED
        )
        return state
    }

    /**
     * Advances attack and stun timers by 1 second.
     * Manages Mole King sprite phases (Idle -> Telegraph Windup -> Attack Slam -> Stunned)
     * and triggers warning telegraphs before King special attacks execute.
     */
    fun tickSecond(): Pair<BossState, BossTickEffect> {
        if (state.isDefeated) return Pair(state, BossTickEffect.NONE)

        // 1. Stunned handling
        if (state.attackState == BossAttackState.STUNNED) {
            val remainingStun = state.stunRemainingSec - 1
            if (remainingStun <= 0) {
                state = state.copy(
                    attackState = BossAttackState.CHARGING,
                    attackTimerSec = state.stage.chargeDurationSec,
                    stunRemainingSec = 0,
                    spritePhase = MoleKingSpritePhase.IDLE
                )
                return Pair(state, BossTickEffect.STUN_EXPIRED)
            } else {
                state = state.copy(
                    stunRemainingSec = remainingStun,
                    spritePhase = MoleKingSpritePhase.STUNNED
                )
                return Pair(state, BossTickEffect.NONE)
            }
        }

        // 2. King Digsby special telegraph and sprite cycle
        if (state.isKing) {
            val currentTimer = state.attackTimerSec

            // If timer reaches 3 seconds or below, telegraph windup begins
            if (currentTimer <= 3) {
                if (!state.activeTelegraph.isActive) {
                    // Start telegraph windup
                    val attackType = nextKingAttack
                    // Rotate next attack
                    nextKingAttack = if (attackType == MoleKingAttackType.SHUFFLE_NEARBY) {
                        MoleKingAttackType.LOCK_COLUMN
                    } else {
                        MoleKingAttackType.SHUFFLE_NEARBY
                    }

                    val title = if (attackType == MoleKingAttackType.SHUFFLE_NEARBY) {
                        "⚠️ DANGER: ROYAL EARTH-SHUFFLE!"
                    } else {
                        "🔒 DANGER: ROYAL COLUMN LOCK!"
                    }
                    val desc = if (attackType == MoleKingAttackType.SHUFFLE_NEARBY) {
                        "King Digsby is preparing to rumble and swap nearby cards!"
                    } else {
                        "King Digsby is raising his scepter to lock down a column!"
                    }

                    val telegraph = MoleKingTelegraph(
                        attackType = attackType,
                        remainingSeconds = 3,
                        warningTitle = title,
                        warningDescription = desc
                    )

                    state = state.copy(
                        attackTimerSec = currentTimer - 1,
                        activeTelegraph = telegraph,
                        spritePhase = MoleKingSpritePhase.TELEGRAPH_WINDUP
                    )
                    return Pair(state, BossTickEffect.TELEGRAPH_STARTED)
                } else {
                    // Telegraph is already active
                    val remaining = state.activeTelegraph.remainingSeconds - 1
                    if (currentTimer - 1 <= 0 || remaining <= 0) {
                        // Time's up! Attack executes
                        state = state.copy(
                            attackTimerSec = state.stage.chargeDurationSec,
                            activeTelegraph = MoleKingTelegraph(),
                            spritePhase = MoleKingSpritePhase.ATTACK_SLAM
                        )
                        return Pair(state, BossTickEffect.ATTACK_TRIGGERED)
                    } else {
                        // Countdown continuing
                        state = state.copy(
                            attackTimerSec = currentTimer - 1,
                            activeTelegraph = state.activeTelegraph.copy(remainingSeconds = remaining),
                            spritePhase = MoleKingSpritePhase.TELEGRAPH_WINDUP
                        )
                        return Pair(state, BossTickEffect.TELEGRAPH_COUNTDOWN)
                    }
                }
            } else {
                // Charging calmly (> 3s)
                val newTimer = currentTimer - 1
                state = state.copy(
                    attackTimerSec = newTimer,
                    spritePhase = MoleKingSpritePhase.IDLE
                )
                return Pair(state, BossTickEffect.NONE)
            }
        }

        // 3. Standard bosses (Captain Claws & Bombardier Barnaby)
        val newTimer = state.attackTimerSec - 1
        if (newTimer <= 0) {
            state = state.copy(
                attackTimerSec = state.stage.chargeDurationSec,
                spritePhase = MoleKingSpritePhase.ATTACK_SLAM
            )
            return Pair(state, BossTickEffect.ATTACK_TRIGGERED)
        } else {
            state = state.copy(
                attackTimerSec = newTimer,
                spritePhase = MoleKingSpritePhase.IDLE
            )
            return Pair(state, BossTickEffect.NONE)
        }
    }

    /**
     * Updates telegraph target cards and column information.
     */
    fun updateTelegraphTargets(targetIndices: List<Int>, column: Int): BossState {
        if (state.activeTelegraph.isActive) {
            state = state.copy(
                activeTelegraph = state.activeTelegraph.copy(
                    targetCardIndices = targetIndices,
                    targetColumn = column
                )
            )
        }
        return state
    }

    /**
     * Resets sprite phase back to IDLE (e.g. after attack slam animation completes).
     */
    fun resetSpritePhase(): BossState {
        if (state.attackState != BossAttackState.STUNNED) {
            state = state.copy(spritePhase = MoleKingSpritePhase.IDLE)
        }
        return state
    }

    /**
     * Updates locked cards count.
     */
    fun setLockedCardsCount(count: Int): BossState {
        state = state.copy(lockedCardsCount = count)
        return state
    }

    /**
     * Advances to the next boss stage if one exists.
     * Returns Pair(updatedBossState, hasMoreBosses).
     */
    fun advanceStage(): Pair<BossState, Boolean> {
        val next = state.stage.nextStage
        return if (next != null) {
            val newState = startBossRush(next)
            Pair(newState, true)
        } else {
            state = state.copy(isDefeated = true, spritePhase = MoleKingSpritePhase.STUNNED)
            Pair(state, false)
        }
    }

    fun advanceToNextStage(): BossStage? {
        val next = state.stage.nextStage
        if (next != null) {
            startBossRush(next)
        }
        return next
    }
}
