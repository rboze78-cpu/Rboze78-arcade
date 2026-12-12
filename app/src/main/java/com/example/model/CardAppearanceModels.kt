package com.example.model

enum class CardDeckTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val costCoins: Int,
    val iconEmoji: String,
    val badge: String,
    val spadeSymbol: String,
    val clubSymbol: String,
    val heartSymbol: String,
    val diamondSymbol: String
) {
    WOODLAND_NATURAL(
        id = "deck_woodland_natural",
        title = "Woodland Wilds",
        subtitle = "Forest Flora & Burrows",
        description = "Charming woodland suits: Acorns, Pinecones, Rosebuds, and Amber Crystals.",
        costCoins = 0, // Default equipped theme
        iconEmoji = "🌲",
        badge = "DEFAULT 🌾",
        spadeSymbol = "🌰",    // Acorn
        clubSymbol = "🌲",     // Evergreen Pinecone
        heartSymbol = "🌹",    // Rosebud
        diamondSymbol = "🔶"   // Amber Crystal
    ),
    ARCADE_NEON(
        id = "deck_arcade_neon",
        title = "Arcade Neon 80s",
        subtitle = "Cyber Grid & Vaporwave Glow",
        description = "Vibrant retro neon arcade deck: Cyan Spades, Magenta Hearts, Lime Clubs, Electric Diamonds.",
        costCoins = 350,
        iconEmoji = "🕹️",
        badge = "RETRO ⚡",
        spadeSymbol = "♠",
        clubSymbol = "♣",
        heartSymbol = "♥",
        diamondSymbol = "♦"
    ),
    GOLDEN_ROYALTY(
        id = "deck_golden_royalty",
        title = "Mole King's Gold",
        subtitle = "Regal Crowns & Guild Crests",
        description = "Royal gilded suits: Imperial Crowns, Scepters, Gold Goblets, and Royal Rubies.",
        costCoins = 600,
        iconEmoji = "👑",
        badge = "ROYAL 👑",
        spadeSymbol = "⚔️",
        clubSymbol = "🛡️",
        heartSymbol = "👑",
        diamondSymbol = "💎"
    ),
    BURROW_CRYSTAL(
        id = "deck_burrow_crystal",
        title = "Underground Amethyst",
        subtitle = "Deep Gem Caverns",
        description = "Luminescent geodes mined straight from King Digsby's deepest gemstone cavern.",
        costCoins = 450,
        iconEmoji = "🔮",
        badge = "RARE ✨",
        spadeSymbol = "⛏️",
        clubSymbol = "🍄",
        heartSymbol = "💜",
        diamondSymbol = "💠"
    )
}
