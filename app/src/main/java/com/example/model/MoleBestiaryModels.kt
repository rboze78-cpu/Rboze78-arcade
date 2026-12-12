package com.example.model

enum class MoleCategory(val label: String, val accentColorHex: Long) {
    TABLEAU("Tableau", 0xFF81C784),
    SPECIAL("Special", 0xFFFFD700),
    BOSS("Boss", 0xFFFF7043),
    PERSONA("Persona", 0xFF4FC3F7)
}

enum class MoleRarity(val label: String, val badgeColorHex: Long) {
    COMMON("Common", 0xFFB0BEC5),
    RARE("Rare", 0xFF4FC3F7),
    EPIC("Epic", 0xFFCE93D8),
    LEGENDARY("Legendary", 0xFFFFD700)
}

data class MoleBestiaryDefinition(
    val id: String,
    val name: String,
    val emoji: String,
    val category: MoleCategory,
    val rarity: MoleRarity,
    val description: String,
    val habitatHint: String
)

data class MoleBestiaryEntry(
    val id: String,
    val name: String,
    val emoji: String,
    val category: MoleCategory,
    val rarity: MoleRarity,
    val description: String,
    val habitatHint: String,
    val isDiscovered: Boolean,
    val discoveredTimestampMs: Long?,
    val discoveryDateLabel: String?,
    val encounterCount: Int
)

object MoleBestiaryCatalog {

    const val ID_MEADOW_MOLE = "meadow_mole"
    const val ID_JOKER_MOLE = "joker_mole"
    const val ID_BOMB_MOLE = "bomb_mole"
    const val ID_GOLDEN_MOLE = "golden_mole"
    const val ID_CAPTAIN_CLAWS = "captain_claws"
    const val ID_BOMBARDIER_BARNABY = "bombardier_barnaby"
    const val ID_KING_DIGSBY = "king_digsby"
    const val ID_PIRATE_MOLE = "pirate_mole"
    const val ID_ROBOT_MOLE = "robot_mole"
    const val ID_NINJA_MOLE = "ninja_mole"
    const val ID_ASTRONAUT_MOLE = "astronaut_mole"

    val ALL_ENTRIES: List<MoleBestiaryDefinition> = listOf(
        MoleBestiaryDefinition(
            id = ID_MEADOW_MOLE,
            name = "Meadow Burrow Mole",
            emoji = "🐾",
            category = MoleCategory.TABLEAU,
            rarity = MoleRarity.COMMON,
            description = "Classic burrow dweller popping up from standard Tri-Peaks cards. Nimble, cheerful, and always ready for a mallet tap.",
            habitatHint = "Appears on standard exposed cards across every mode."
        ),
        MoleBestiaryDefinition(
            id = ID_JOKER_MOLE,
            name = "Joker Wild Mole",
            emoji = "🃏",
            category = MoleCategory.SPECIAL,
            rarity = MoleRarity.RARE,
            description = "Mischievous card-sharping mole wearing a jester cap. Matches any exposed rank and turns the waste pile wild.",
            habitatHint = "Emerges on Wild Joker cards in Classic & Burrow Blast."
        ),
        MoleBestiaryDefinition(
            id = ID_BOMB_MOLE,
            name = "Dynamite Sapper Mole",
            emoji = "💣",
            category = MoleCategory.SPECIAL,
            rarity = MoleRarity.RARE,
            description = "Blast-happy tunnel demolitionist carrying lit dynamite. Whacking it detonates neighboring burrow cards.",
            habitatHint = "Spotted on explosive Bomb cards across the peaks."
        ),
        MoleBestiaryDefinition(
            id = ID_GOLDEN_MOLE,
            name = "Golden Treasure Mole",
            emoji = "🌟",
            category = MoleCategory.SPECIAL,
            rarity = MoleRarity.EPIC,
            description = "Dazzling solid-gold mole brimming with bullion. Awards +500 bonus points and fully charges your Golden Mallet.",
            habitatHint = "Rarely peeks from gleaming Golden Mole cards."
        ),
        MoleBestiaryDefinition(
            id = ID_CAPTAIN_CLAWS,
            name = "Captain Claws",
            emoji = "🛡️",
            category = MoleCategory.BOSS,
            rarity = MoleRarity.EPIC,
            description = "Burrow Guard Captain with 2,500 HP. Armored defender leading the vanguard—break through with sharp combo whacks.",
            habitatHint = "Stage 1 Boss in Boss Rush mode."
        ),
        MoleBestiaryDefinition(
            id = ID_BOMBARDIER_BARNABY,
            name = "Bombardier Barnaby",
            emoji = "🧨",
            category = MoleCategory.BOSS,
            rarity = MoleRarity.EPIC,
            description = "Royal Sapper Mole with 3,800 HP. Plants volatile traps across the peaks—detonate bombs for heavy counter-damage.",
            habitatHint = "Stage 2 Boss in Boss Rush mode."
        ),
        MoleBestiaryDefinition(
            id = ID_KING_DIGSBY,
            name = "King Digsby III",
            emoji = "👑",
            category = MoleCategory.BOSS,
            rarity = MoleRarity.LEGENDARY,
            description = "Ruler of the Tri-Peaks with 5,000 HP. Wields the Royal Scepter to Earth-Shuffle cards and chain entire pillars.",
            habitatHint = "Final Sovereign Boss in Boss Rush mode."
        ),
        MoleBestiaryDefinition(
            id = ID_PIRATE_MOLE,
            name = "Pirate Scallywag",
            emoji = "🏴‍☠️",
            category = MoleCategory.PERSONA,
            rarity = MoleRarity.RARE,
            description = "High seas buccaneer mole sporting a gold-trimmed bicorne hat, skull insignia, eye patch, and hoop earring.",
            habitatHint = "Unlock & play with the Pirate persona from the Shop."
        ),
        MoleBestiaryDefinition(
            id = ID_ROBOT_MOLE,
            name = "Cyber Mecha Mole",
            emoji = "🤖",
            category = MoleCategory.PERSONA,
            rarity = MoleRarity.EPIC,
            description = "Titanium automaton forged in chrome steel with a glowing cyan LED visor, antenna, and heavy rivet plating.",
            habitatHint = "Unlock & play with the Cyber Mecha persona from the Shop."
        ),
        MoleBestiaryDefinition(
            id = ID_NINJA_MOLE,
            name = "Shadow Shinobi",
            emoji = "🥷",
            category = MoleCategory.PERSONA,
            rarity = MoleRarity.RARE,
            description = "Silent peak assassin cloaked in a midnight shinobi cowl, metal headband, and piercing golden eyes.",
            habitatHint = "Unlock & play with the Shadow Shinobi persona from the Shop."
        ),
        MoleBestiaryDefinition(
            id = ID_ASTRONAUT_MOLE,
            name = "Cosmic Explorer",
            emoji = "🚀",
            category = MoleCategory.PERSONA,
            rarity = MoleRarity.LEGENDARY,
            description = "Deep-space burrower outfitted with a pressurized space helmet, reflective golden visor, and orbital beacon.",
            habitatHint = "Unlock & play with the Cosmic Explorer persona from the Shop."
        )
    )

    fun idForSpecialCardType(specialType: SpecialCardType): String = when (specialType) {
        SpecialCardType.NONE -> ID_MEADOW_MOLE
        SpecialCardType.JOKER -> ID_JOKER_MOLE
        SpecialCardType.BOMB -> ID_BOMB_MOLE
        SpecialCardType.GOLDEN_MOLE -> ID_GOLDEN_MOLE
    }

    fun idForBossStage(stage: BossStage): String = when (stage) {
        BossStage.CAPTAIN_CLAWS -> ID_CAPTAIN_CLAWS
        BossStage.BOMBARDIER_BARNABY -> ID_BOMBARDIER_BARNABY
        BossStage.KING_DIGSBY -> ID_KING_DIGSBY
    }

    fun idForMoleSkin(skin: MoleSkin): String? = when (skin) {
        MoleSkin.CLASSIC -> null
        MoleSkin.PIRATE -> ID_PIRATE_MOLE
        MoleSkin.ROBOT -> ID_ROBOT_MOLE
        MoleSkin.NINJA -> ID_NINJA_MOLE
        MoleSkin.ASTRONAUT -> ID_ASTRONAUT_MOLE
    }
}
