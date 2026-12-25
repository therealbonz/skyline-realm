package com.skylinerealm.game.game

import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.GameState
import com.skylinerealm.game.model.IslandState
import com.skylinerealm.game.model.IslandTheme
import com.skylinerealm.game.model.MonsterEntity
import com.skylinerealm.game.model.ResourceNode
import com.skylinerealm.game.model.TileBuilding
import kotlin.math.abs
import kotlin.random.Random

object IslandGenerator {

    fun createNewGameState(random: Random = Random(42)): GameState {
        val state = GameState(currentIsland = IslandTheme.MEADOW)
        for (theme in IslandTheme.entries) {
            state.islands[theme] = generateIsland(state, theme, random)
        }
        val stats = HeroStats.compute(state)
        state.heroHp = stats.maxHp
        // Place hero right beside the Meadow hearthstone
        state.heroX = 3.5f
        state.heroY = 5.5f
        return state
    }

    fun generateIsland(state: GameState, theme: IslandTheme, random: Random): IslandState {
        val island = IslandState(
            theme = theme,
            gridSize = theme.gridSize,
            unlocked = theme == IslandTheme.MEADOW
        )
        val occupied = mutableSetOf<Pair<Int, Int>>()

        // Sky Dock always placed near the front-left pier for easy access
        val dockCol = 1
        val dockRow = theme.gridSize - 2
        island.buildings += TileBuilding(
            id = state.allocateId(),
            type = BuildingType.SKY_DOCK,
            col = dockCol,
            row = dockRow,
            level = 1
        )
        occupied += dockCol to dockRow

        // Hearthstone campfire nearby so every island has a cozy safe anchor
        val fireCol = 3
        val fireRow = theme.gridSize - 3
        island.buildings += TileBuilding(
            id = state.allocateId(),
            type = BuildingType.CAMPFIRE,
            col = fireCol,
            row = fireRow,
            level = 1
        )
        occupied += fireCol to fireRow

        // Reserve clear arrival tile for the hero
        occupied += 2 to (theme.gridSize - 3)
        occupied += 3 to (theme.gridSize - 2)
        occupied += 2 to (theme.gridSize - 2)
        occupied += 3 to (theme.gridSize - 4)

        // Starter meadow comes with one cozy Cottage to immediately show the RPG+City loop
        if (theme == IslandTheme.MEADOW) {
            val cotCol = 4
            val cotRow = theme.gridSize - 2
            island.buildings += TileBuilding(
                id = state.allocateId(),
                type = BuildingType.COTTAGE,
                col = cotCol,
                row = cotRow,
                level = 1
            )
            occupied += cotCol to cotRow
        }

        // Scatter resource nodes (trees, rocks/ores, berry bushes)
        val candidateTiles = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until theme.gridSize) {
            for (c in 0 until theme.gridSize) {
                if ((c to r) !in occupied) {
                    candidateTiles += c to r
                }
            }
        }
        candidateTiles.shuffle(random)

        val treeCount = 11
        val rockCount = 9
        var idx = 0

        repeat(treeCount) {
            if (idx >= candidateTiles.size) return@repeat
            val (c, r) = candidateTiles[idx++]
            // Keep center pad slightly more open for building
            if (c in 4..5 && r in 4..5 && random.nextFloat() < 0.7f) return@repeat
            val nodeType = theme.treeTypes[random.nextInt(theme.treeTypes.size)]
            island.nodes += ResourceNode(
                id = state.allocateId(),
                type = nodeType,
                col = c,
                row = r,
                hp = nodeType.maxHp
            )
            occupied += c to r
        }

        repeat(rockCount) {
            if (idx >= candidateTiles.size) return@repeat
            val (c, r) = candidateTiles[idx++]
            if (c in 4..5 && r in 4..5 && random.nextFloat() < 0.65f) return@repeat
            val nodeType = theme.rockTypes[random.nextInt(theme.rockTypes.size)]
            island.nodes += ResourceNode(
                id = state.allocateId(),
                type = nodeType,
                col = c,
                row = r,
                hp = nodeType.maxHp
            )
            occupied += c to r
        }

        // Spawn roaming monsters away from the safe Sky Dock corner
        val monsterSpots = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until theme.gridSize) {
            for (c in 0 until theme.gridSize) {
                val distFromDock = abs(c - fireCol) + abs(r - fireRow)
                if ((c to r) !in occupied && distFromDock >= 4) {
                    monsterSpots += c to r
                }
            }
        }
        monsterSpots.shuffle(random)

        val monsterCount = if (theme == IslandTheme.EMBER) 5 else 4
        for (i in 0 until minOf(monsterCount, monsterSpots.size)) {
            val (c, r) = monsterSpots[i]
            val mType = if (i == 0 && theme.monsterTypes.any { it.isBoss }) {
                theme.monsterTypes.first { it.isBoss }
            } else {
                theme.monsterTypes[random.nextInt(theme.monsterTypes.size)]
            }
            island.monsters += MonsterEntity(
                id = state.allocateId(),
                type = mType,
                x = c + 0.5f,
                y = r + 0.5f,
                homeX = c + 0.5f,
                homeY = r + 0.5f,
                hp = mType.maxHp,
                wanderX = c + 0.5f,
                wanderY = r + 0.5f,
                hopPhase = random.nextFloat() * 6.28f
            )
        }

        return island
    }

    fun desiredMonsterCount(theme: IslandTheme): Int =
        if (theme == IslandTheme.EMBER) 5 else 4
}
