package com.skylinerealm.game

import com.skylinerealm.game.game.GameEngine
import com.skylinerealm.game.game.HeroStats
import com.skylinerealm.game.game.IslandGenerator
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.EquipmentSlot
import com.skylinerealm.game.model.IslandTheme
import com.skylinerealm.game.model.MonsterType
import com.skylinerealm.game.model.NodeType
import com.skylinerealm.game.model.PetType
import com.skylinerealm.game.model.ResourceCost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private fun newEngine(): GameEngine {
        val state = IslandGenerator.createNewGameState(Random(42))
        return GameEngine(state, Random(7))
    }

    @Test
    fun initialWorldHasFiveIslandsAndStarterStructures() {
        val engine = newEngine()
        assertEquals(5, engine.state.islands.size)
        assertTrue(engine.state.islands[IslandTheme.MEADOW]!!.unlocked)
        assertFalse(engine.state.islands[IslandTheme.COASTAL]!!.unlocked)

        val meadow = engine.currentIsland
        assertTrue(meadow.buildings.any { it.type == BuildingType.SKY_DOCK })
        assertTrue(meadow.buildings.any { it.type == BuildingType.CAMPFIRE })
        assertTrue(meadow.buildings.any { it.type == BuildingType.COTTAGE })
        assertTrue(meadow.nodes.any { it.type.isTree })
        assertTrue(meadow.nodes.any { it.type.isRock })
        assertTrue(meadow.monsters.isNotEmpty())
    }

    @Test
    fun choppingTreeAndMiningRockGrantsResources() {
        val engine = newEngine()
        val tree = engine.currentIsland.nodes.first { it.type == NodeType.OAK_TREE }
        val startWood = engine.state.inventory.wood
        engine.state.heroX = tree.col + 0.5f
        engine.state.heroY = tree.row + 0.5f

        engine.onTileTapped(tree.col + 0.5f, tree.row + 0.5f, null)
        repeat(120) { engine.step(0.05f) }

        assertTrue(tree.isDepleted)
        assertTrue(engine.state.inventory.wood > startWood)
        assertEquals(1, engine.state.totalTreesCut)

        val rock = engine.currentIsland.nodes.first { it.type == NodeType.STONE_ROCK }
        val startStone = engine.state.inventory.stone
        engine.state.heroX = rock.col + 0.5f
        engine.state.heroY = rock.row + 0.5f
        engine.onTileTapped(rock.col + 0.5f, rock.row + 0.5f, null)
        repeat(140) { engine.step(0.05f) }

        assertTrue(rock.isDepleted)
        assertTrue(engine.state.inventory.stone > startStone)
        assertEquals(1, engine.state.totalRocksMined)
    }

    @Test
    fun fightingMonsterAwardsGoldXpAndKillCount() {
        val engine = newEngine()
        val monster = engine.currentIsland.monsters.first()
        monster.hp = 20
        val startGold = engine.state.inventory.gold
        engine.state.heroX = monster.x - 0.5f
        engine.state.heroY = monster.y

        engine.onTileTapped(monster.x, monster.y, null)
        repeat(60) { engine.step(0.05f) }

        assertTrue(engine.state.totalKills >= 1)
        assertTrue(engine.state.inventory.gold > startGold)
        assertTrue(engine.state.heroXp > 0 || engine.state.heroLevel > 1)
    }

    @Test
    fun buildUpgradeAndDemolishBuildingsUpdateHeroStats() {
        val engine = newEngine()
        engine.state.inventory.gold = 500
        engine.state.inventory.wood = 500
        engine.state.inventory.stone = 500
        engine.state.inventory.iron = 100

        // Find clear tile
        var targetCol = -1
        var targetRow = -1
        for (r in 0 until engine.currentIsland.gridSize) {
            for (c in 0 until engine.currentIsland.gridSize) {
                if (engine.isTileClearForBuild(c, r)) {
                    targetCol = c
                    targetRow = r
                    break
                }
            }
            if (targetCol != -1) break
        }
        assertTrue(targetCol >= 0)

        val atkBefore = HeroStats.compute(engine.state).attack
        assertTrue(engine.placeBuilding(BuildingType.BLACKSMITH, targetCol, targetRow))
        val built = engine.currentIsland.buildings.firstOrNull { it.col == targetCol && it.row == targetRow }
        assertNotNull(built)
        assertTrue(HeroStats.compute(engine.state).attack > atkBefore)

        assertTrue(engine.upgradeBuilding(built!!.id))
        assertEquals(2, built.level)

        val goldBeforeDemolish = engine.state.inventory.gold
        assertTrue(engine.demolishBuilding(built.id))
        assertTrue(engine.state.inventory.gold > goldBeforeDemolish)

        // Sky dock cannot be demolished
        val dock = engine.currentIsland.buildings.first { it.type == BuildingType.SKY_DOCK }
        assertFalse(engine.demolishBuilding(dock.id))
    }

    @Test
    fun unlockAndTravelBetweenIslandsPreservesWorldState() {
        val engine = newEngine()
        engine.state.inventory.gold = 200
        engine.state.inventory.wood = 200
        engine.state.inventory.stone = 200

        val meadowBuildingCount = engine.currentIsland.buildings.size
        assertTrue(engine.unlockOrTravelToIsland(IslandTheme.COASTAL))
        assertEquals(IslandTheme.COASTAL, engine.state.currentIsland)
        assertTrue(engine.currentIsland.unlocked)

        assertTrue(engine.unlockOrTravelToIsland(IslandTheme.MEADOW))
        assertEquals(IslandTheme.MEADOW, engine.state.currentIsland)
        assertEquals(meadowBuildingCount, engine.currentIsland.buildings.size)
    }

    @Test
    fun watchtowerFiresAtNearbyMonsters() {
        val engine = newEngine()
        engine.state.inventory.gold = 300
        engine.state.inventory.wood = 300
        engine.state.inventory.stone = 300
        engine.state.inventory.iron = 50

        val monster = engine.currentIsland.monsters.first()
        val towerSpot = (0 until engine.currentIsland.gridSize).flatMap { r ->
            (0 until engine.currentIsland.gridSize).map { c -> c to r }
        }.first { (c, r) ->
            engine.isTileClearForBuild(c, r) &&
                kotlin.math.hypot(c + 0.5f - monster.x, r + 0.5f - monster.y) in 1.2f..3.6f
        }
        val initialHp = monster.hp
        assertTrue(engine.placeBuilding(BuildingType.WATCHTOWER, towerSpot.first, towerSpot.second))
        repeat(80) { engine.step(0.05f) }

        assertTrue(monster.hp < initialHp || engine.state.totalKills >= 1)
    }

    @Test
    fun forgeUpgradeAndPotionHealWork() {
        val engine = newEngine()
        engine.state.inventory.gold = 500
        engine.state.inventory.wood = 500
        engine.state.inventory.stone = 500
        engine.state.inventory.iron = 100

        val beforeAtk = HeroStats.compute(engine.state).attack
        assertTrue(engine.upgradeEquipment(EquipmentSlot.SWORD))
        assertEquals(1, engine.state.equipmentLevels[EquipmentSlot.SWORD])
        assertTrue(HeroStats.compute(engine.state).attack > beforeAtk)

        engine.state.heroHp = 10
        val beforePotions = engine.state.inventory.potions
        assertTrue(engine.usePotion())
        assertEquals(beforePotions - 1, engine.state.inventory.potions)
        assertTrue(engine.state.heroHp > 10)
    }

    @Test
    fun companionPetFollowsAssistsAndUnlocks() {
        val engine = newEngine()
        assertEquals(PetType.SKY_PUP, engine.state.activePet)
        assertTrue(PetType.SKY_PUP in engine.state.unlockedPets)

        val baseXpMult = HeroStats.compute(engine.state).xpBonusMultiplier

        // Sky Pup automatically assists against nearby monster
        val monster = engine.currentIsland.monsters.first()
        val startHp = monster.hp
        engine.state.heroX = monster.x - 0.8f
        engine.state.heroY = monster.y
        engine.petX = monster.x - 0.6f
        engine.petY = monster.y
        repeat(60) { engine.step(0.05f) }
        assertTrue(monster.hp < startHp || engine.state.totalKills >= 1)

        // Unlock Crystal Owl and verify ranged pet + higher XP bonus
        engine.state.inventory.gold = 400
        engine.state.inventory.iron = 40
        engine.state.inventory.crystal = 40
        assertTrue(engine.selectOrUnlockPet(PetType.CRYSTAL_OWL))
        assertEquals(PetType.CRYSTAL_OWL, engine.state.activePet)
        assertTrue(HeroStats.compute(engine.state).xpBonusMultiplier > baseXpMult)

        // Travel keeps pet right next to the hero
        engine.state.inventory.wood = 200
        engine.state.inventory.stone = 200
        assertTrue(engine.unlockOrTravelToIsland(IslandTheme.COASTAL))
        assertTrue(kotlin.math.hypot(engine.petX - engine.state.heroX, engine.petY - engine.state.heroY) < 1.5f)
    }

    @Test
    fun manualArrowMovementFollowsIsometricDirections() {
        val engine = newEngine()
        engine.state.heroX = 4.5f
        engine.state.heroY = 4.5f

        // Right arrow on screen increases world X and decreases world Y
        engine.setManualMove(1f, 0f)
        repeat(10) { engine.step(0.05f) }
        assertTrue(engine.state.heroX > 4.5f)
        assertTrue(engine.state.heroY < 4.5f)
        assertTrue(engine.state.heroFacingRight)

        // Up arrow on screen decreases both world X and world Y
        val prevX = engine.state.heroX
        val prevY = engine.state.heroY
        engine.setManualMove(0f, -1f)
        repeat(10) { engine.step(0.05f) }
        assertTrue(engine.state.heroX < prevX)
        assertTrue(engine.state.heroY < prevY)

        // Releasing arrows stops hero
        engine.setManualMove(0f, 0f)
        val stopX = engine.state.heroX
        val stopY = engine.state.heroY
        repeat(10) { engine.step(0.05f) }
        assertEquals(stopX, engine.state.heroX, 0.001f)
        assertEquals(stopY, engine.state.heroY, 0.001f)
    }

    @Test
    fun autoClearAndQuickPlaceBuildingWork() {
        val engine = newEngine()
        engine.state.inventory.gold = 500
        engine.state.inventory.wood = 500
        engine.state.inventory.stone = 500
        engine.state.inventory.iron = 100

        // Placing directly on a tree auto-clears it and awards its wood
        val tree = engine.currentIsland.nodes.first { it.type == NodeType.OAK_TREE }
        val woodBefore = engine.state.inventory.wood
        val expectedWoodSpend = BuildingType.COTTAGE.baseCost.wood
        assertTrue(engine.placeBuilding(BuildingType.COTTAGE, tree.col, tree.row))
        assertTrue(engine.currentIsland.nodes.none { it.col == tree.col && it.row == tree.row })
        assertEquals(woodBefore - expectedWoodSpend + tree.type.primaryAmount, engine.state.inventory.wood)

        // Cannot overwrite an already-placed building
        assertFalse(engine.placeBuilding(BuildingType.CAMPFIRE, tree.col, tree.row))

        // Quick Place picks an open spot near the hero and succeeds
        val builtBefore = engine.currentIsland.buildings.size
        assertTrue(engine.placeBuildingAtBestSpot(BuildingType.CAMPFIRE))
        assertEquals(builtBefore + 1, engine.currentIsland.buildings.size)
    }

    @Test
    fun petLevelingIncreasesStatsAndAutoGathersNodes() {
        val engine = newEngine()
        engine.state.inventory.gold = 500
        engine.state.inventory.wood = 500

        val lvl1Dmg = PetType.SKY_PUP.damageAtLevel(engine.state.heroLevel, 1)
        val lvl1Gather = PetType.SKY_PUP.gatherPowerAtLevel(1)
        val lvl1XpMult = HeroStats.compute(engine.state).xpBonusMultiplier

        assertTrue(engine.upgradePet(PetType.SKY_PUP))
        assertEquals(2, engine.state.petLevel(PetType.SKY_PUP))
        assertTrue(PetType.SKY_PUP.damageAtLevel(engine.state.heroLevel, 2) > lvl1Dmg)
        assertTrue(PetType.SKY_PUP.gatherPowerAtLevel(2) > lvl1Gather)
        assertTrue(HeroStats.compute(engine.state).xpBonusMultiplier > lvl1XpMult)

        // Cannot upgrade locked pet
        assertFalse(engine.upgradePet(PetType.EMBER_FOX))

        // Pet auto-gathers a nearby tree when no monsters are in leash range
        engine.currentIsland.monsters.clear()
        val tree = engine.currentIsland.nodes.first { it.type == NodeType.OAK_TREE }
        val startHp = tree.hp
        val startWood = engine.state.inventory.wood
        engine.state.heroX = tree.col + 0.5f - 0.8f
        engine.state.heroY = tree.row + 0.5f
        engine.petX = tree.col + 0.5f - 0.4f
        engine.petY = tree.row + 0.5f
        repeat(120) { engine.step(0.05f) }
        assertTrue(tree.hp < startHp || tree.isDepleted)
        if (tree.isDepleted) {
            assertTrue(engine.state.inventory.wood > startWood)
        }
    }
}
