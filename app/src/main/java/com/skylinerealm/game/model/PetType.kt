package com.skylinerealm.game.model

enum class PetType(
    val displayName: String,
    val roleLabel: String,
    val unlockCost: ResourceCost,
    val baseDamage: Int,
    val damagePerHeroLevel: Int,
    val attackIntervalSec: Float,
    val attackRange: Float,
    val xpBonusPercent: Int,
    val bodyColor: Long,
    val accentColor: Long,
    val isRanged: Boolean = false
) {
    SKY_PUP(
        displayName = "Sky Pup",
        roleLabel = "Loyal melee pup · nips foes",
        unlockCost = ResourceCost(),
        baseDamage = 5,
        damagePerHeroLevel = 2,
        attackIntervalSec = 1.45f,
        attackRange = 1.6f,
        xpBonusPercent = 5,
        bodyColor = 0xFFD99A5B,
        accentColor = 0xFFFFE6C2
    ),
    EMBER_FOX(
        displayName = "Ember Fox",
        roleLabel = "Swift fox · heavy strikes",
        unlockCost = ResourceCost(gold = 90, wood = 25, iron = 8),
        baseDamage = 9,
        damagePerHeroLevel = 3,
        attackIntervalSec = 1.2f,
        attackRange = 1.9f,
        xpBonusPercent = 10,
        bodyColor = 0xFFE66B33,
        accentColor = 0xFFFFD166
    ),
    CRYSTAL_OWL(
        displayName = "Crystal Owl",
        roleLabel = "Ranged bolts · +20% XP",
        unlockCost = ResourceCost(gold = 180, iron = 15, crystal = 10),
        baseDamage = 12,
        damagePerHeroLevel = 4,
        attackIntervalSec = 1.15f,
        attackRange = 3.8f,
        xpBonusPercent = 20,
        bodyColor = 0xFF27A88C,
        accentColor = 0xFF7CF0FF,
        isRanged = true
    );

    fun damageAtLevel(heroLevel: Int): Int =
        baseDamage + (heroLevel.coerceAtLeast(1) - 1) * damagePerHeroLevel

    companion object {
        fun fromName(name: String?): PetType =
            entries.firstOrNull { it.name == name } ?: SKY_PUP
    }
}
