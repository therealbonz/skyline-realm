package com.skylinerealm.game.model

enum class ToolKind {
    AXE,
    PICKAXE,
    HAND
}

enum class NodeType(
    val displayName: String,
    val toolKind: ToolKind,
    val maxHp: Int,
    val primaryResource: ResourceType,
    val primaryAmount: Int,
    val bonusResource: ResourceType?,
    val bonusAmount: Int,
    val xpReward: Int,
    val respawnSec: Float,
    val foliageColor: Long,
    val foliageHighlight: Long,
    val trunkColor: Long
) {
    OAK_TREE(
        displayName = "Oak Tree",
        toolKind = ToolKind.AXE,
        maxHp = 28,
        primaryResource = ResourceType.WOOD,
        primaryAmount = 5,
        bonusResource = ResourceType.GOLD,
        bonusAmount = 2,
        xpReward = 8,
        respawnSec = 26f,
        foliageColor = 0xFF4F9A57,
        foliageHighlight = 0xFF68BA68,
        trunkColor = 0xFF7B5233
    ),
    PALM_TREE(
        displayName = "Palm Tree",
        toolKind = ToolKind.AXE,
        maxHp = 34,
        primaryResource = ResourceType.WOOD,
        primaryAmount = 7,
        bonusResource = ResourceType.GOLD,
        bonusAmount = 4,
        xpReward = 11,
        respawnSec = 28f,
        foliageColor = 0xFF3E9C7B,
        foliageHighlight = 0xFF55BD96,
        trunkColor = 0xFF9C7247
    ),
    SAKURA_TREE(
        displayName = "Sakura Tree",
        toolKind = ToolKind.AXE,
        maxHp = 44,
        primaryResource = ResourceType.WOOD,
        primaryAmount = 10,
        bonusResource = ResourceType.CRYSTAL,
        bonusAmount = 1,
        xpReward = 16,
        respawnSec = 30f,
        foliageColor = 0xFFF49AB8,
        foliageHighlight = 0xFFFFC5DA,
        trunkColor = 0xFF694842
    ),
    PINE_TREE(
        displayName = "Frost Pine",
        toolKind = ToolKind.AXE,
        maxHp = 54,
        primaryResource = ResourceType.WOOD,
        primaryAmount = 13,
        bonusResource = ResourceType.GOLD,
        bonusAmount = 8,
        xpReward = 22,
        respawnSec = 32f,
        foliageColor = 0xFF38766A,
        foliageHighlight = 0xFF589C8E,
        trunkColor = 0xFF5A402E
    ),
    ANCIENT_TREE(
        displayName = "Ancient Tree",
        toolKind = ToolKind.AXE,
        maxHp = 68,
        primaryResource = ResourceType.WOOD,
        primaryAmount = 18,
        bonusResource = ResourceType.CRYSTAL,
        bonusAmount = 2,
        xpReward = 28,
        respawnSec = 36f,
        foliageColor = 0xFF478F78,
        foliageHighlight = 0xFF70C9A4,
        trunkColor = 0xFF5E493A
    ),
    STONE_ROCK(
        displayName = "Stone Boulder",
        toolKind = ToolKind.PICKAXE,
        maxHp = 32,
        primaryResource = ResourceType.STONE,
        primaryAmount = 5,
        bonusResource = ResourceType.GOLD,
        bonusAmount = 2,
        xpReward = 9,
        respawnSec = 28f,
        foliageColor = 0xFF8C97A4,
        foliageHighlight = 0xFFB0BAC6,
        trunkColor = 0xFF636D7A
    ),
    IRON_VEIN(
        displayName = "Iron Vein",
        toolKind = ToolKind.PICKAXE,
        maxHp = 48,
        primaryResource = ResourceType.IRON,
        primaryAmount = 3,
        bonusResource = ResourceType.STONE,
        bonusAmount = 5,
        xpReward = 17,
        respawnSec = 34f,
        foliageColor = 0xFF687E96,
        foliageHighlight = 0xFF9EBAD9,
        trunkColor = 0xFF4A5A6E
    ),
    CRYSTAL_NODE(
        displayName = "Crystal Cluster",
        toolKind = ToolKind.PICKAXE,
        maxHp = 64,
        primaryResource = ResourceType.CRYSTAL,
        primaryAmount = 3,
        bonusResource = ResourceType.GOLD,
        bonusAmount = 12,
        xpReward = 28,
        respawnSec = 40f,
        foliageColor = 0xFF2CB8CC,
        foliageHighlight = 0xFF7CF0FF,
        trunkColor = 0xFF1F7D8F
    ),
    OBSIDIAN_NODE(
        displayName = "Obsidian Spire",
        toolKind = ToolKind.PICKAXE,
        maxHp = 84,
        primaryResource = ResourceType.CRYSTAL,
        primaryAmount = 5,
        bonusResource = ResourceType.IRON,
        bonusAmount = 5,
        xpReward = 40,
        respawnSec = 45f,
        foliageColor = 0xFF3E3552,
        foliageHighlight = 0xFFFF7A3D,
        trunkColor = 0xFF241D33
    ),
    BERRY_BUSH(
        displayName = "Berry Bush",
        toolKind = ToolKind.HAND,
        maxHp = 18,
        primaryResource = ResourceType.POTION,
        primaryAmount = 1,
        bonusResource = ResourceType.GOLD,
        bonusAmount = 3,
        xpReward = 7,
        respawnSec = 36f,
        foliageColor = 0xFF499E57,
        foliageHighlight = 0xFFE84F6B,
        trunkColor = 0xFF367342
    );

    val isTree: Boolean get() = toolKind == ToolKind.AXE
    val isRock: Boolean get() = toolKind == ToolKind.PICKAXE

    companion object {
        fun fromName(name: String?): NodeType =
            entries.firstOrNull { it.name == name } ?: OAK_TREE
    }
}
