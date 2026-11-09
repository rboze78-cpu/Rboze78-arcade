# Implementation Plan: Boss Rush Mode with Mole King Mechanics

## 1. Product Overview & Experience Vision
**Boss Rush Mode** introduces a multi-stage boss encounter system to Whack-A-Peak, immersing players in a classic woodland arcade challenge where players face **King Digsby III (The Mole King)** and his royal burrow guard. Rather than simply clearing static cards, players battle through 3 distinct boss stages where each card whacked deals real-time damage to the boss's health bar, combos inflict critical strikes, and players must counter boss attack telegraphs before the timer runs out.

```
┌────────────────────────────────────────────────────────┐
│               👑 KING DIGSBY III (BOSS)                │
│  [======================= 3,250 / 5,000 HP ==========] │
│  ⚡ RAGE MODE: Active (50% HP)   ⏱️ Earth-Stomp in: 8s   │
└────────────────────────────────────────────────────────┘
                           │
                           ▼
┌────────────────────────────────────────────────────────┐
│            TRI-PEAK ROYAL BURROW TABLEAU               │
│        [Peak 1]          [Peak 2]          [Peak 3]    │
│      (Armored Mole)    (Mole King)     (Bombardier)   │
│                                                        │
│   [♠8]  [♥9]  [♦10]  [♣J]  [♠Q]  [♥K]  [♦A]  [♣2]   │
└────────────────────────────────────────────────────────┘
                           │
                           ▼
┌────────────────────────────────────────────────────────┐
│    PLAYER HUD: ❤️❤️❤️ (3/3)   🔥 4x COMBO   🪙 450      │
│    [Stock Pile] [Target Card] [★ Wild] [↩️ Undo] [👁️ Peek]│
└────────────────────────────────────────────────────────┘
```

---

## 2. Boss Encounter Architecture & Stages

### Stage 1: Captain Claws (The Burrow Guard)
- **Boss HP**: 2,500 HP.
- **Mechanic - Armored Helmets**: Upper-row mole guards wear reinforced iron helmets requiring two consecutive matching whacks or a bomb explosion to break before removing.
- **Boss Special**: Deflects single-whack mis-hits with increased life penalty unless stunned by a 3x combo.

### Stage 2: Bombardier Barnaby (The Royal Sapper)
- **Boss HP**: 3,800 HP.
- **Mechanic - Ticking Burrow Bombs**: Periodically plants ticking bomb cards in the tableau with a 10-second countdown; whacking them deals massive 800 damage to Barnaby, but letting them explode burns a player heart!
- **Boss Special**: Smoke screen puffs that momentarily obscure 2 random exposed cards.

### Stage 3: King Digsby III (The Mole King)
- **Boss HP**: 5,000 HP (2-Phase Encounter).
- **Phase 1 (100% - 50% HP) - Royal Decree**:
  - The King holds a Golden Scepter that locks the 3 peak cards behind a royal barrier until the lower rows are completely excavated.
  - Every 12 seconds, King Digsby charges an "Earth-Stomp" attack; whacking any active exposed card interrupts and stuns the king for 4 seconds.
- **Phase 2 (< 50% HP) - Enraged Burrow Rush**:
  - Faster mole pop/duck intervals, double damage on player combo hits, and golden crown spark particles.
  - Spawns Golden Mole minions that restore player hearts or fill the Golden Mallet meter when whacked.

---

## 3. Visual & Audio Direction: Lush Meadow & Woodland Arcade
- **Color Palette & Accents**:
  - Royal Gold (`#FFD700`), Emerald Meadow Green (`#2E7D32`), Velvet Royal Crimson (`#B71C1C`), and Burrow Dirt (`#3E2723`).
  - Wood-carved boss frames with ornamental crown crests and royal laurel leaves.
- **Boss Animations & Particles**:
  - Boss damage floating indicators (`-350 HP! 💥`, `CRITICAL HIT! 👑`).
  - Royal crown spark bursts (`ParticleType.JOKER_MAGIC` and `CARD_SPARK`) when boss takes heavy combo damage.
  - Screen shake and subterranean rumble haptics on boss phase changes.
- **Soundtrack Transitions**:
  - High-intensity boss battle soundtrack tempo transitioning seamlessly via `MusicManager`.

---

## 4. Technical Architecture & State Flow

```
                      ┌──────────────────────┐
                      │    GameViewModel     │
                      └──────────┬───────────┘
                                 │
                 ┌───────────────┴───────────────┐
                 ▼                               ▼
       ┌──────────────────┐            ┌──────────────────┐
       │ BossRushManager  │            │  GameUiState     │
       │ - Current Boss   │            │ - bossHealth     │
       │ - Boss Max HP    │            │ - bossMaxHealth  │
       │ - Boss Phase     │            │ - bossTelegraph  │
       │ - Attack Timer   │            │ - bossRageActive │
       └──────────────────┘            └──────────────────┘
                 │                               │
                 ▼                               ▼
       ┌──────────────────┐            ┌──────────────────┐
       │ BossHeaderView   │            │ TableauBoardView │
       │ (HP Bar + Avatar)│            │ (Armored Cards)  │
       └──────────────────┘            └──────────────────┘
```

### Proposed Data Models (`BossRushModels.kt`)
- `BossStage`: Enum (`CAPTAIN_CLAWS`, `BOMBARDIER_BARNABY`, `KING_DIGSBY`).
- `BossData`: Name, title, max HP, current HP, attack duration, avatar emoji, special ability description.
- `BossAttackState`: IDLE, CHARGING, STUNNED, ATTACKING.

### UI Components
1. **`BossHeaderView.kt`**: Prominent boss portrait, animated health bar with damage sliver animations, phase badge, and charging attack alert timer.
2. **`BossRushVictoryDialog.kt`**: Celebratory victory screen showing total boss damage dealt, speed stars earned, crown trophy medal, and bonus coin chest.
3. **`ModeSelectDialog.kt` integration**: Adding "Boss Rush 👑" as an unlockable or active game mode alongside Classic, Blitz, and Arcade Rush.

---

## 5. Verification & Testing Strategy
- **Unit Testing (`ExampleRobolectricTest.kt`)**:
  - Validate Boss health deduction formulas (`pointsEarned * comboMultiplier`).
  - Verify Boss attack charging timer and interruption/stun conditions.
  - Verify Boss phase transition at 50% HP.
  - Verify win condition when Boss HP reaches 0 and transition to victory overlay.
- **Compilation Check**: Run `compile_applet` and execute `gradle :app:testDebugUnitTest`.
