package com.skylinerealm.game.model

enum class EquipmentSlot(val displayName: String, val statLabel: String) {
    SWORD("Sword", "ATK"),
    AXE("Axe", "Chop Power"),
    PICKAXE("Pickaxe", "Mine Power"),
    ARMOR("Armor", "DEF & HP")
}

data class EquipmentTier(
    val level: Int,
    val materialName: String,
    val powerBonus: Int,
    val secondaryHpBonus: Int,
    val cost: ResourceCost
)

object EquipmentCatalog {
    private val materialNames = listOf("Wood", "Stone", "Iron", "Crystal", "Ember")

    fun maxTier(): Int = materialNames.lastIndex

    fun tierInfo(slot: EquipmentSlot, level: Int): EquipmentTier {
        val clamped = level.coerceIn(0, maxTier())
        val name = materialNames[clamped]
        return when (slot) {
            EquipmentSlot.SWORD -> EquipmentTier(
                level = clamped,
                materialName = "$name Blade",
                powerBonus = listOf(0, 7, 16, 28, 44)[clamped],
                secondaryHpBonus = 0,
                cost = when (clamped) {
                    1 -> ResourceCost(gold = 25, wood = 14, stone = 12)
                    2 -> ResourceCost(gold = 75, wood = 24, stone = 20, iron = 12)
                    3 -> ResourceCost(gold = 200, iron = 25, crystal = 12)
                    4 -> ResourceCost(gold = 480, iron = 45, crystal = 32)
                    else -> ResourceCost()
                }
            )
            EquipmentSlot.AXE -> EquipmentTier(
                level = clamped,
                materialName = "$name Axe",
                powerBonus = listOf(0, 6, 13, 23, 36)[clamped],
                secondaryHpBonus = 0,
                cost = when (clamped) {
                    1 -> ResourceCost(gold = 20, wood = 16, stone = 10)
                    2 -> ResourceCost(gold = 60, wood = 28, iron = 10)
                    3 -> ResourceCost(gold = 170, wood = 40, iron = 18, crystal = 10)
                    4 -> ResourceCost(gold = 420, wood = 60, iron = 36, crystal = 28)
                    else -> ResourceCost()
                }
            )
            EquipmentSlot.PICKAXE -> EquipmentTier(
                level = clamped,
                materialName = "$name Pick",
                powerBonus = listOf(0, 6, 14, 24, 38)[clamped],
                secondaryHpBonus = 0,
                cost = when (clamped) {
                    1 -> ResourceCost(gold = 20, wood = 12, stone = 14)
                    2 -> ResourceCost(gold = 65, stone = 26, iron = 12)
                    3 -> ResourceCost(gold = 180, stone = 40, iron = 20, crystal = 10)
                    4 -> ResourceCost(gold = 440, stone = 60, iron = 40, crystal = 28)
                    else -> ResourceCost()
                }
            )
            EquipmentSlot.ARMOR -> EquipmentTier(
                level = clamped,
                materialName = "$name Mail",
                powerBonus = listOf(0, 3, 7, 13, 21)[clamped],
                secondaryHpBonus = listOf(0, 30, 75, 140, 240)[clamped],
                cost = when (clamped) {
                    1 -> ResourceCost(gold = 30, wood = 12, stone = 16)
                    2 -> ResourceCost(gold = 90, stone = 24, iron = 16)
                    3 -> ResourceCost(gold = 240, iron = 30, crystal = 16)
                    4 -> ResourceCost(gold = 560, iron = 50, crystal = 38)
                    else -> ResourceCost()
                }
            )
        }
    }

    fun nextUpgrade(slot: EquipmentSlot, currentLevel: Int): EquipmentTier? {
        if (currentLevel >= maxTier()) return null
        return tierInfo(slot, currentLevel + 1)
    }
}
