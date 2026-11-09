package com.example.data

import com.example.model.BossAttackState
import com.example.model.BossStage
import com.example.model.BossState

enum class BossTickEffect {
    NONE,
    STUN_EXPIRED,
    ATTACK_TRIGGERED
}

class BossRushManager {
    var state: BossState = BossState()
        private set

    fun startBossRush(stage: BossStage = BossStage.CAPTAIN_CLAWS): BossState {
        state = BossState(
            stage = stage,
            currentHp = stage.maxHp,
            maxHp = stage.maxHp,
            attackTimerSec = stage.chargeDurationSec,
            attackState = BossAttackState.CHARGING,
            isRageActive = false,
            stunRemainingSec = 0,
            isDefeated = false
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
            isDefeated = isDefeated
        )
        return Pair(state, isDefeated)
    }

    /**
     * Stuns the boss (e.g. from a successful combo whack or bomb explosion).
     */
    fun stunBoss(durationSec: Int = 4): BossState {
        state = state.copy(
            attackState = BossAttackState.STUNNED,
            stunRemainingSec = durationSec
        )
        return state
    }

    /**
     * Advances attack and stun timers by 1 second.
     */
    fun tickSecond(): Pair<BossState, BossTickEffect> {
        if (state.isDefeated) return Pair(state, BossTickEffect.NONE)

        if (state.attackState == BossAttackState.STUNNED) {
            val remainingStun = state.stunRemainingSec - 1
            if (remainingStun <= 0) {
                state = state.copy(
                    attackState = BossAttackState.CHARGING,
                    attackTimerSec = state.stage.chargeDurationSec,
                    stunRemainingSec = 0
                )
                return Pair(state, BossTickEffect.STUN_EXPIRED)
            } else {
                state = state.copy(stunRemainingSec = remainingStun)
                return Pair(state, BossTickEffect.NONE)
            }
        }

        // Charging state
        val newTimer = state.attackTimerSec - 1
        if (newTimer <= 0) {
            // Attack triggers! Reset timer for next charge
            state = state.copy(
                attackTimerSec = state.stage.chargeDurationSec
            )
            return Pair(state, BossTickEffect.ATTACK_TRIGGERED)
        } else {
            state = state.copy(attackTimerSec = newTimer)
            return Pair(state, BossTickEffect.NONE)
        }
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
            state = state.copy(isDefeated = true)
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
