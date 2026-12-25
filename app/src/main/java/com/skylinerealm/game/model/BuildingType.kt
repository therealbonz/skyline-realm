package com.skylinerealm.game.model

enum class BuildingType(
    val displayName: String,
    val shortRole: String,
    val baseCost: ResourceCost,
    val costGrowth: Double,
    val maxLevel: Int = 10,
    val buildable: Boolean = true,
    val passiveResource: ResourceType? = null,
    val passiveIntervalSec: Float = 8f,
    val passiveAmountPerLevel: Int = 1
) {
    SKY_DOCK(
        displayName = "Sky Dock",
        shortRole = "Island Travel · Gold",
        baseCost = ResourceCost(gold = 40, wood = 25, stone = 15),
        costGrowth = 1.65,
        buildable = false,
        passiveResource = ResourceType.GOLD,
        passiveIntervalSec = 10f,
        passiveAmountPerLevel = 6
    ),
    CAMPFIRE(
        displayName = "Hearth",
        shortRole = "Heals nearby HP",
        baseCost = ResourceCost(wood = 8, stone = 5),
        costGrowth = 1.55,
        passiveResource = null
    ),
    COTTAGE(
        displayName = "Cottage",
        shortRole = "+20 Max HP · Gold",
        baseCost = ResourceCost(gold = 15, wood = 14, stone = 6),
        costGrowth = 1.55,
        passiveResource = ResourceType.GOLD,
        passiveIntervalSec = 7f,
        passiveAmountPerLevel = 4
    ),
    LUMBER_MILL(
        displayName = "Lumber Mill",
        shortRole = "+Wood/s · Axe +15%",
        baseCost = ResourceCost(gold = 25, wood = 20, stone = 12),
        costGrowth = 1.6,
        passiveResource = ResourceType.WOOD,
        passiveIntervalSec = 7f,
        passiveAmountPerLevel = 2
    ),
    QUARRY(
        displayName = "Quarry",
        shortRole = "+Stone/s · Pick +15%",
        baseCost = ResourceCost(gold = 35, wood = 22, stone = 18),
        costGrowth = 1.6,
        passiveResource = ResourceType.STONE,
        passiveIntervalSec = 8f,
        passiveAmountPerLevel = 2
    ),
    BLACKSMITH(
        displayName = "Blacksmith",
        shortRole = "+ATK/DEF · Forge",
        baseCost = ResourceCost(gold = 60, wood = 28, stone = 26, iron = 6),
        costGrowth = 1.65,
        passiveResource = ResourceType.IRON,
        passiveIntervalSec = 14f,
        passiveAmountPerLevel = 1
    ),
    WATCHTOWER(
        displayName = "Watchtower",
        shortRole = "Auto-shoots foes",
        baseCost = ResourceCost(gold = 55, wood = 30, stone = 24, iron = 5),
        costGrowth = 1.62,
        passiveResource = null
    ),
    HERBALIST(
        displayName = "Herbalist",
        shortRole = "Crafts Potions",
        baseCost = ResourceCost(gold = 70, wood = 32, stone = 20, iron = 4),
        costGrowth = 1.65,
        passiveResource = ResourceType.POTION,
        passiveIntervalSec = 26f,
        passiveAmountPerLevel = 1
    ),
    CRYSTAL_SHRINE(
        displayName = "Shrine",
        shortRole = "+Crystal · +XP/Crit",
        baseCost = ResourceCost(gold = 120, wood = 36, stone = 36, iron = 12, crystal = 4),
        costGrowth = 1.72,
        passiveResource = ResourceType.CRYSTAL,
        passiveIntervalSec = 16f,
        passiveAmountPerLevel = 1
    );

    fun costForNextLevel(currentLevel: Int): ResourceCost {
        val factor = Math.pow(costGrowth, currentLevel.toDouble())
        return baseCost.scaled(factor)
    }

    companion object {
        val buildableEntries: List<BuildingType>
            get() = entries.filter { it.buildable }

        fun fromName(name: String?): BuildingType =
            entries.firstOrNull { it.name == name } ?: COTTAGE
    }
}
