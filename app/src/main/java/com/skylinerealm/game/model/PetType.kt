package com.skylinerealm.game.model

enum class PetType(
    val displayName: String,
    val roleLabel: String,
    val unlockCost: ResourceCost,
    val upgradeBaseCost: ResourceCost,
    val baseDamage: Int,
    val damagePerHeroLevel: Int,
    val damagePerPetLevel: Int,
    val baseGatherPower: Int,
    val gatherPerPetLevel: Int,
    val attackIntervalSec: Float,
    val attackRange: Float,
    val xpBonusPercent: Int,
    val bodyColor: Long,
    val accentColor: Long,
    val isRanged: Boolean = false,
    val maxLevel: Int = 10
) {
    SKY_PUP(
        displayName = "Sky Pup",
        roleLabel = "Loyal melee pup · auto-gathers",
        unlockCost = ResourceCost(),
        upgradeBaseCost = ResourceCost(gold = 18, wood = 10),
        baseDamage = 5,
        damagePerHeroLevel = 2,
        damagePerPetLevel = 3,
        baseGatherPower = 6,
        gatherPerPetLevel = 3,
        attackIntervalSec = 1.45f,
        attackRange = 1.6f,
        xpBonusPercent = 5,
        bodyColor = 0xFFD99A5B,
        accentColor = 0xFFFFE6C2
    ),
    EMBER_FOX(
        displayName = "Ember Fox",
        roleLabel = "Swift fox · heavy strikes & gather",
        unlockCost = ResourceCost(gold = 90, wood = 25, iron = 8),
        upgradeBaseCost = ResourceCost(gold = 35, wood = 14, iron = 3),
        baseDamage = 9,
        damagePerHeroLevel = 3,
        damagePerPetLevel = 4,
        baseGatherPower = 9,
        gatherPerPetLevel = 4,
        attackIntervalSec = 1.2f,
        attackRange = 1.9f,
        xpBonusPercent = 10,
        bodyColor = 0xFFE66B33,
        accentColor = 0xFFFFD166
    ),
    CRYSTAL_OWL(
        displayName = "Crystal Owl",
        roleLabel = "Ranged bolts · fast auto-gather",
        unlockCost = ResourceCost(gold = 180, iron = 15, crystal = 10),
        upgradeBaseCost = ResourceCost(gold = 55, iron = 6, crystal = 3),
        baseDamage = 12,
        damagePerHeroLevel = 4,
        damagePerPetLevel = 5,
        baseGatherPower = 12,
        gatherPerPetLevel = 5,
        attackIntervalSec = 1.15f,
        attackRange = 3.8f,
        xpBonusPercent = 20,
        bodyColor = 0xFF27A88C,
        accentColor = 0xFF7CF0FF,
        isRanged = true
    );

    fun damageAtLevel(heroLevel: Int, petLevel: Int = 1): Int =
        baseDamage +
            (heroLevel.coerceAtLeast(1) - 1) * damagePerHeroLevel +
            (petLevel.coerceIn(1, maxLevel) - 1) * damagePerPetLevel

    fun gatherPowerAtLevel(petLevel: Int = 1): Int =
        baseGatherPower + (petLevel.coerceIn(1, maxLevel) - 1) * gatherPerPetLevel

    fun xpBonusAtLevel(petLevel: Int = 1): Int =
        xpBonusPercent + (petLevel.coerceIn(1, maxLevel) - 1) * 2

    fun upgradeCost(currentLevel: Int): ResourceCost {
        val factor = Math.pow(1.52, (currentLevel.coerceAtLeast(1) - 1).toDouble())
        return upgradeBaseCost.scaled(factor)
    }

    companion object {
        fun fromName(name: String?): PetType =
            entries.firstOrNull { it.name == name } ?: SKY_PUP
    }
}
