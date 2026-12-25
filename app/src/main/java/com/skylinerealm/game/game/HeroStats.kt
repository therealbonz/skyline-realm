package com.skylinerealm.game.game

import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.EquipmentCatalog
import com.skylinerealm.game.model.EquipmentSlot
import com.skylinerealm.game.model.GameState
import kotlin.math.min

data class ComputedHeroStats(
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val chopPower: Int,
    val minePower: Int,
    val critChance: Float,
    val xpBonusMultiplier: Float,
    val yieldBonusMultiplier: Float,
    val moveSpeed: Float,
    val xpToNextLevel: Int
)

object HeroStats {

    fun xpForNextLevel(level: Int): Int = (45 + level * level * 18 + level * 22)

    fun compute(state: GameState): ComputedHeroStats {
        var cottageLevels = 0
        var lumberLevels = 0
        var quarryLevels = 0
        var blacksmithLevels = 0
        var shrineLevels = 0

        for (island in state.islands.values) {
            if (!island.unlocked) continue
            for (b in island.buildings) {
                when (b.type) {
                    BuildingType.COTTAGE -> cottageLevels += b.level
                    BuildingType.LUMBER_MILL -> lumberLevels += b.level
                    BuildingType.QUARRY -> quarryLevels += b.level
                    BuildingType.BLACKSMITH -> blacksmithLevels += b.level
                    BuildingType.CRYSTAL_SHRINE -> shrineLevels += b.level
                    else -> {}
                }
            }
        }

        val swordTier = EquipmentCatalog.tierInfo(
            EquipmentSlot.SWORD, state.equipmentLevels[EquipmentSlot.SWORD] ?: 0
        )
        val axeTier = EquipmentCatalog.tierInfo(
            EquipmentSlot.AXE, state.equipmentLevels[EquipmentSlot.AXE] ?: 0
        )
        val pickTier = EquipmentCatalog.tierInfo(
            EquipmentSlot.PICKAXE, state.equipmentLevels[EquipmentSlot.PICKAXE] ?: 0
        )
        val armorTier = EquipmentCatalog.tierInfo(
            EquipmentSlot.ARMOR, state.equipmentLevels[EquipmentSlot.ARMOR] ?: 0
        )

        val lvl = state.heroLevel.coerceAtLeast(1)
        val maxHp = 85 + (lvl - 1) * 18 + armorTier.secondaryHpBonus + cottageLevels * 20
        val attack = 12 + (lvl - 1) * 4 + swordTier.powerBonus + blacksmithLevels * 3
        val defense = 2 + (lvl - 1) * 1 + armorTier.powerBonus + blacksmithLevels * 2
        val chopPower = 11 + (lvl - 1) * 2 + axeTier.powerBonus + (lumberLevels * 2)
        val minePower = 11 + (lvl - 1) * 2 + pickTier.powerBonus + (quarryLevels * 2)
        val critChance = min(0.45f, 0.08f + shrineLevels * 0.025f + (lvl - 1) * 0.006f)
        val xpBonus = 1f + shrineLevels * 0.12f + (state.activePet.xpBonusAtLevel(state.petLevel(state.activePet)) / 100f)
        val yieldBonus = 1f + (lumberLevels + quarryLevels) * 0.06f
        val moveSpeed = 3.25f + min(0.9f, (lvl - 1) * 0.06f)

        return ComputedHeroStats(
            maxHp = maxHp,
            attack = attack,
            defense = defense,
            chopPower = chopPower,
            minePower = minePower,
            critChance = critChance,
            xpBonusMultiplier = xpBonus,
            yieldBonusMultiplier = yieldBonus,
            moveSpeed = moveSpeed,
            xpToNextLevel = xpForNextLevel(lvl)
        )
    }

    fun calculateDamage(rawAttack: Int, targetDefense: Int, isCrit: Boolean): Int {
        val base = (rawAttack - targetDefense * 0.6f).toInt().coerceAtLeast(2)
        return if (isCrit) (base * 1.75f).toInt().coerceAtLeast(base + 1) else base
    }
}
