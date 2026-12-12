package com.example.model

/**
 * Cosmetic skins for the popping moles across the Tri-Peaks tableau.
 * Players can unlock these in the Shop using coins earned from card combos,
 * daily challenges, and missions.
 */
enum class MoleSkin(
    val id: String,
    val title: String,
    val subtitle: String,
    val costCoins: Int,
    val description: String,
    val iconEmoji: String
) {
    CLASSIC(
        id = "mole_skin_classic",
        title = "Meadow Scout",
        subtitle = "Classic Burrow Explorer",
        costCoins = 0,
        description = "The classic, beloved meadow mole. Simple, cute, and ready to pop from the grass burrows!",
        iconEmoji = "🐾"
    ),
    PIRATE(
        id = "mole_skin_pirate",
        title = "Pirate Scallywag",
        subtitle = "High Seas Buccaneer",
        costCoins = 350,
        description = "Ahoy! Dons a captain's bicorne hat with gold trim, skull insignia, eye patch, and golden hoop earring.",
        iconEmoji = "🏴‍☠️"
    ),
    ROBOT(
        id = "mole_skin_robot",
        title = "Cyber Mecha Mole",
        subtitle = "Titanium Automaton",
        costCoins = 500,
        description = "Forged in chrome steel with a glowing cyan LED visor, mechanical antenna, and rivet plating.",
        iconEmoji = "🤖"
    ),
    NINJA(
        id = "mole_skin_ninja",
        title = "Shadow Shinobi",
        subtitle = "Silent Peak Assassin",
        costCoins = 420,
        description = "Stealth master cloaked in a midnight black shinobi cowl, metal forehead protector, and glowing golden eyes.",
        iconEmoji = "🥷"
    ),
    ASTRONAUT(
        id = "mole_skin_astronaut",
        title = "Cosmic Explorer",
        subtitle = "Orbiting Deep Space Mole",
        costCoins = 600,
        description = "Equipped with a pressurized space helmet, reflective golden visor, and orbital communication beacon.",
        iconEmoji = "🚀"
    );

    companion object {
        fun fromId(id: String): MoleSkin {
            return values().firstOrNull { it.id == id } ?: CLASSIC
        }
    }
}
