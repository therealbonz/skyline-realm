package com.skylinerealm.game.model

enum class ResourceType(val label: String, val shortLabel: String, val colorHex: Long) {
    GOLD("Gold", "G", 0xFFF5A623),
    WOOD("Wood", "W", 0xFF8D5A34),
    STONE("Stone", "S", 0xFF7D8A99),
    IRON("Iron", "Fe", 0xFF567494),
    CRYSTAL("Crystal", "Cr", 0xFF39C0D4),
    POTION("Potion", "HP", 0xFFE05A6D)
}

data class ResourceCost(
    val gold: Int = 0,
    val wood: Int = 0,
    val stone: Int = 0,
    val iron: Int = 0,
    val crystal: Int = 0
) {
    fun scaled(multiplier: Double): ResourceCost = ResourceCost(
        gold = (gold * multiplier).toInt(),
        wood = (wood * multiplier).toInt(),
        stone = (stone * multiplier).toInt(),
        iron = (iron * multiplier).toInt(),
        crystal = (crystal * multiplier).toInt()
    )

    fun toSummary(): String {
        val parts = mutableListOf<String>()
        if (gold > 0) parts += "${gold}g"
        if (wood > 0) parts += "${wood}w"
        if (stone > 0) parts += "${stone}s"
        if (iron > 0) parts += "${iron}fe"
        if (crystal > 0) parts += "${crystal}cr"
        return if (parts.isEmpty()) "Free" else parts.joinToString(" · ")
    }

    fun isFree(): Boolean = gold == 0 && wood == 0 && stone == 0 && iron == 0 && crystal == 0
}

class Inventory(
    var gold: Int = 35,
    var wood: Int = 18,
    var stone: Int = 10,
    var iron: Int = 0,
    var crystal: Int = 0,
    var potions: Int = 2
) {
    fun get(type: ResourceType): Int = when (type) {
        ResourceType.GOLD -> gold
        ResourceType.WOOD -> wood
        ResourceType.STONE -> stone
        ResourceType.IRON -> iron
        ResourceType.CRYSTAL -> crystal
        ResourceType.POTION -> potions
    }

    fun add(type: ResourceType, amount: Int) {
        if (amount <= 0) return
        when (type) {
            ResourceType.GOLD -> gold += amount
            ResourceType.WOOD -> wood += amount
            ResourceType.STONE -> stone += amount
            ResourceType.IRON -> iron += amount
            ResourceType.CRYSTAL -> crystal += amount
            ResourceType.POTION -> potions += amount
        }
    }

    fun canAfford(cost: ResourceCost): Boolean =
        gold >= cost.gold &&
            wood >= cost.wood &&
            stone >= cost.stone &&
            iron >= cost.iron &&
            crystal >= cost.crystal

    fun spend(cost: ResourceCost): Boolean {
        if (!canAfford(cost)) return false
        gold -= cost.gold
        wood -= cost.wood
        stone -= cost.stone
        iron -= cost.iron
        crystal -= cost.crystal
        return true
    }

    fun copy(): Inventory = Inventory(gold, wood, stone, iron, crystal, potions)
}
