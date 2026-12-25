package com.skylinerealm.game.game

import com.skylinerealm.game.model.ActiveTarget
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.EquipmentCatalog
import com.skylinerealm.game.model.EquipmentSlot
import com.skylinerealm.game.model.FloatingText
import com.skylinerealm.game.model.GameState
import com.skylinerealm.game.model.IslandState
import com.skylinerealm.game.model.IslandTheme
import com.skylinerealm.game.model.MonsterEntity
import com.skylinerealm.game.model.PetType
import com.skylinerealm.game.model.Projectile
import com.skylinerealm.game.model.ResourceCost
import com.skylinerealm.game.model.ResourceNode
import com.skylinerealm.game.model.ResourceType
import com.skylinerealm.game.model.SwingKind
import com.skylinerealm.game.model.TileBuilding
import com.skylinerealm.game.model.ToolKind
import com.skylinerealm.game.model.WorldParticle
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    val state: GameState,
    private val random: Random = Random.Default
) {
    interface Listener {
        fun onToast(message: String) {}
        fun onOpenBuilding(building: TileBuilding) {}
        fun onOpenIslandMap() {}
        fun onOpenForge() {}
        fun onStateChanged() {}
        fun onHitHaptic(heavy: Boolean) {}
        fun onIslandChanged(theme: IslandTheme) {}
        fun onLevelUp(newLevel: Int) {}
        fun onBuildingPlaced(building: TileBuilding) {}
    }

    var listener: Listener? = null

    var activeTarget: ActiveTarget = ActiveTarget.None
    var manualMoveScreenX: Float = 0f
    var manualMoveScreenY: Float = 0f
    var heroAttackCooldown: Float = 0f
    var heroGatherCooldown: Float = 0f
    var heroSwingTimer: Float = 0f
    var heroSwingKind: SwingKind = SwingKind.SWORD
    var heroHitFlash: Float = 0f
    var heroWalkPhase: Float = 0f
    var heroMoving: Boolean = false
    var screenShake: Float = 0f
    var animTimeSec: Float = 0f
    var hearthHealTimer: Float = 0f

    // Companion pet live world state
    var petX: Float = state.heroX - 0.72f
    var petY: Float = state.heroY + 0.35f
    var petFacingRight: Boolean = true
    var petHopPhase: Float = 0f
    var petMoving: Boolean = false
    var petAttackCooldown: Float = 0.6f
    var petLungeTimer: Float = 0f

    val projectiles = mutableListOf<Projectile>()
    val floatingTexts = mutableListOf<FloatingText>()
    val particles = mutableListOf<WorldParticle>()

    private var lastNotifyAccum = 0f
    private var uiDirty = false

    val currentIsland: IslandState
        get() = state.currentIslandState()

    val heroStats: ComputedHeroStats
        get() = HeroStats.compute(state)

    fun applyOfflineProgress(nowMs: Long = System.currentTimeMillis()) {
        if (state.lastSavedMs <= 0L) return
        val elapsedSec = ((nowMs - state.lastSavedMs) / 1000L).coerceIn(0L, 60L * 60L * 4L)
        if (elapsedSec < 20L) return

        var gainedGold = 0
        var gainedWood = 0
        var gainedStone = 0
        var gainedIron = 0
        var gainedCrystal = 0

        for (island in state.islands.values) {
            if (!island.unlocked) continue
            for (b in island.buildings) {
                val res = b.type.passiveResource ?: continue
                if (res == ResourceType.POTION) continue
                val cycles = (elapsedSec / b.type.passiveIntervalSec.toLong()).toInt()
                val amount = (cycles * b.type.passiveAmountPerLevel * b.level).coerceAtMost(400)
                if (amount <= 0) continue
                when (res) {
                    ResourceType.GOLD -> gainedGold += amount
                    ResourceType.WOOD -> gainedWood += amount
                    ResourceType.STONE -> gainedStone += amount
                    ResourceType.IRON -> gainedIron += amount
                    ResourceType.CRYSTAL -> gainedCrystal += amount
                    else -> {}
                }
            }
        }

        val summary = mutableListOf<String>()
        if (gainedGold > 0) {
            state.inventory.add(ResourceType.GOLD, gainedGold)
            state.totalGoldEarned += gainedGold
            summary += "+${gainedGold}g"
        }
        if (gainedWood > 0) {
            state.inventory.add(ResourceType.WOOD, gainedWood)
            summary += "+${gainedWood}w"
        }
        if (gainedStone > 0) {
            state.inventory.add(ResourceType.STONE, gainedStone)
            summary += "+${gainedStone}s"
        }
        if (gainedIron > 0) {
            state.inventory.add(ResourceType.IRON, gainedIron)
            summary += "+${gainedIron}fe"
        }
        if (gainedCrystal > 0) {
            state.inventory.add(ResourceType.CRYSTAL, gainedCrystal)
            summary += "+${gainedCrystal}cr"
        }
        if (summary.isNotEmpty()) {
            listener?.onToast("Away haul: ${summary.joinToString(" ")}")
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        animTimeSec += dt

        val island = currentIsland
        val stats = heroStats
        if (state.heroHp > stats.maxHp) state.heroHp = stats.maxHp

        heroAttackCooldown = (heroAttackCooldown - dt).coerceAtLeast(0f)
        heroGatherCooldown = (heroGatherCooldown - dt).coerceAtLeast(0f)
        heroSwingTimer = (heroSwingTimer - dt).coerceAtLeast(0f)
        heroHitFlash = (heroHitFlash - dt * 3.5f).coerceAtLeast(0f)
        screenShake = (screenShake - dt * 6f).coerceAtLeast(0f)

        updateHeroAction(dt, island, stats)
        updatePet(dt, island, stats)
        updateHearthHealing(dt, island, stats)
        updateMonsters(dt, island, stats)
        updateNodes(dt, island)
        updateBuildings(dt, island)
        updateProjectiles(dt, island, stats)
        updateEffects(dt)

        lastNotifyAccum += dt
        if (uiDirty && lastNotifyAccum >= 0.12f) {
            uiDirty = false
            lastNotifyAccum = 0f
            listener?.onStateChanged()
        }
    }

    fun setManualMove(screenDx: Float, screenDy: Float) {
        manualMoveScreenX = screenDx.coerceIn(-1f, 1f)
        manualMoveScreenY = screenDy.coerceIn(-1f, 1f)
        if (manualMoveScreenX != 0f || manualMoveScreenY != 0f) {
            activeTarget = ActiveTarget.None
        }
    }

    private fun updateHeroAction(dt: Float, island: IslandState, stats: ComputedHeroStats) {
        heroMoving = false
        if (manualMoveScreenX != 0f || manualMoveScreenY != 0f) {
            // Convert screen-space arrow direction to isometric world-space direction
            val dWx = manualMoveScreenX + manualMoveScreenY
            val dWy = manualMoveScreenY - manualMoveScreenX
            val len = hypot(dWx, dWy).coerceAtLeast(0.001f)
            val step = stats.moveSpeed * dt
            state.heroX = (state.heroX + (dWx / len) * step).coerceIn(0.45f, island.gridSize - 0.45f)
            state.heroY = (state.heroY + (dWy / len) * step).coerceIn(0.45f, island.gridSize - 0.45f)
            if (manualMoveScreenX != 0f) {
                state.heroFacingRight = manualMoveScreenX > 0f
            }
            heroWalkPhase += dt * 11f
            heroMoving = true
            return
        }
        when (val target = activeTarget) {
            is ActiveTarget.None -> Unit
            is ActiveTarget.MoveTo -> {
                if (moveHeroToward(target.x, target.y, stats.moveSpeed, dt, island)) {
                    activeTarget = ActiveTarget.None
                }
            }
            is ActiveTarget.Gather -> {
                val node = island.nodes.firstOrNull { it.id == target.nodeId && !it.isDepleted }
                if (node == null) {
                    activeTarget = ActiveTarget.None
                    return
                }
                val nx = node.col + 0.5f
                val ny = node.row + 0.5f
                val dist = hypot(nx - state.heroX, ny - state.heroY)
                if (dist > 1.18f) {
                    moveHeroToward(nx, ny, stats.moveSpeed, dt, island)
                } else {
                    state.heroFacingRight = nx >= state.heroX
                    if (heroGatherCooldown <= 0f) {
                        performGatherHit(node, stats)
                    }
                }
            }
            is ActiveTarget.Fight -> {
                val monster = island.monsters.firstOrNull { it.id == target.monsterId && it.hp > 0 }
                if (monster == null) {
                    activeTarget = ActiveTarget.None
                    return
                }
                val dist = hypot(monster.x - state.heroX, monster.y - state.heroY)
                if (dist > 1.25f) {
                    moveHeroToward(monster.x, monster.y, stats.moveSpeed, dt, island)
                } else {
                    state.heroFacingRight = monster.x >= state.heroX
                    if (heroAttackCooldown <= 0f) {
                        performHeroAttack(monster, stats)
                    }
                }
            }
            is ActiveTarget.VisitBuilding -> {
                val b = island.buildings.firstOrNull { it.id == target.buildingId }
                if (b == null) {
                    activeTarget = ActiveTarget.None
                    return
                }
                val bx = b.col + 0.5f
                val by = b.row + 0.5f
                val dist = hypot(bx - state.heroX, by - state.heroY)
                if (dist > 1.35f) {
                    moveHeroToward(bx, by, stats.moveSpeed, dt, island)
                } else {
                    activeTarget = ActiveTarget.None
                    when (b.type) {
                        BuildingType.SKY_DOCK -> listener?.onOpenIslandMap()
                        BuildingType.BLACKSMITH -> listener?.onOpenForge()
                        else -> listener?.onOpenBuilding(b)
                    }
                }
            }
        }
    }

    private fun updatePet(dt: Float, island: IslandState, stats: ComputedHeroStats) {
        val pet = state.activePet
        val petLvl = state.petLevel(pet)
        petAttackCooldown = (petAttackCooldown - dt).coerceAtLeast(0f)
        petLungeTimer = (petLungeTimer - dt).coerceAtLeast(0f)
        petMoving = false

        // Prioritize the monster the hero is fighting, otherwise nearest monster within comfort leash
        val focusMonster = when (val t = activeTarget) {
            is ActiveTarget.Fight -> island.monsters.firstOrNull { it.id == t.monsterId && it.hp > 0 }
            else -> null
        } ?: island.monsters
            .filter { it.hp > 0 && hypot(it.x - state.heroX, it.y - state.heroY) <= 3.6f }
            .minByOrNull { hypot(it.x - petX, it.y - petY) }

        // When no monster is nearby, help auto-gather trees, rocks, or berry bushes!
        val focusNode = if (focusMonster == null) {
            when (val t = activeTarget) {
                is ActiveTarget.Gather -> island.nodes.firstOrNull { it.id == t.nodeId && !it.isDepleted }
                else -> null
            } ?: island.nodes
                .filter { !it.isDepleted && hypot(it.col + 0.5f - state.heroX, it.row + 0.5f - state.heroY) <= 3.8f }
                .minByOrNull { hypot(it.col + 0.5f - petX, it.row + 0.5f - petY) }
        } else {
            null
        }

        val targetPosX: Float
        val targetPosY: Float
        val moveSpeed: Float
        val stopDist: Float

        when {
            focusMonster != null && !pet.isRanged && hypot(focusMonster.x - state.heroX, focusMonster.y - state.heroY) <= 4.2f -> {
                targetPosX = focusMonster.x
                targetPosY = focusMonster.y
                moveSpeed = stats.moveSpeed * 1.15f
                stopDist = 0.72f
            }
            focusNode != null && (!pet.isRanged || hypot(focusNode.col + 0.5f - petX, focusNode.row + 0.5f - petY) > 2.3f) -> {
                targetPosX = focusNode.col + 0.5f
                targetPosY = focusNode.row + 0.5f
                moveSpeed = stats.moveSpeed * 1.05f
                stopDist = if (pet.isRanged) 2.2f else 0.78f
            }
            else -> {
                val offsetSide = if (state.heroFacingRight) -0.72f else 0.72f
                targetPosX = (state.heroX + offsetSide).coerceIn(0.45f, island.gridSize - 0.45f)
                targetPosY = (state.heroY + 0.36f).coerceIn(0.45f, island.gridSize - 0.45f)
                moveSpeed = stats.moveSpeed * 1.08f
                stopDist = 0.25f
            }
        }

        val dx = targetPosX - petX
        val dy = targetPosY - petY
        val dist = hypot(dx, dy)

        if (dist > stopDist) {
            val step = min(dist - stopDist * 0.5f, moveSpeed * dt).coerceAtLeast(0f)
            petX = (petX + (dx / dist) * step).coerceIn(0.4f, island.gridSize - 0.4f)
            petY = (petY + (dy / dist) * step).coerceIn(0.4f, island.gridSize - 0.4f)
            petFacingRight = (dx - dy) >= 0f
            petHopPhase += dt * 12f
            petMoving = true
        } else if (pet.isRanged) {
            petHopPhase += dt * 5f
        } else {
            petHopPhase += dt * 3f
        }

        if (focusMonster != null && petAttackCooldown <= 0f) {
            val distToMonster = hypot(focusMonster.x - petX, focusMonster.y - petY)
            if (distToMonster <= pet.attackRange) {
                petAttackCooldown = pet.attackIntervalSec
                petLungeTimer = 0.24f
                petFacingRight = focusMonster.x >= petX
                val dmg = pet.damageAtLevel(state.heroLevel, petLvl)
                if (pet.isRanged) {
                    projectiles += Projectile(
                        id = state.allocateId(),
                        x = petX,
                        y = petY,
                        targetMonsterId = focusMonster.id,
                        damage = dmg,
                        speed = 8.2f,
                        color = pet.accentColor
                    )
                } else {
                    damageMonster(focusMonster, dmg, isCrit = false, sourceX = petX, sourceY = petY, stats = stats)
                    spawnBurst(focusMonster.x, focusMonster.y, 0.35f, pet.accentColor, 4)
                }
            }
        } else if (focusNode != null && petAttackCooldown <= 0f) {
            val nx = focusNode.col + 0.5f
            val ny = focusNode.row + 0.5f
            val gatherReach = if (pet.isRanged) 2.5f else 1.25f
            if (hypot(nx - petX, ny - petY) <= gatherReach) {
                petAttackCooldown = (pet.attackIntervalSec * 0.95f).coerceAtLeast(0.75f)
                petLungeTimer = 0.24f
                petFacingRight = nx >= petX
                val power = pet.gatherPowerAtLevel(petLvl)
                harvestNodeHit(focusNode, power, stats, fromPet = true)
            }
        }
    }

    private fun moveHeroToward(
        tx: Float,
        ty: Float,
        speed: Float,
        dt: Float,
        island: IslandState
    ): Boolean {
        val clampedX = tx.coerceIn(0.45f, island.gridSize - 0.45f)
        val clampedY = ty.coerceIn(0.45f, island.gridSize - 0.45f)
        val dx = clampedX - state.heroX
        val dy = clampedY - state.heroY
        val dist = hypot(dx, dy)
        if (dist <= 0.1f) {
            state.heroX = clampedX
            state.heroY = clampedY
            return true
        }
        val stepDist = min(dist, speed * dt)
        state.heroX += (dx / dist) * stepDist
        state.heroY += (dy / dist) * stepDist
        state.heroFacingRight = (dx - dy) >= 0f
        heroWalkPhase += dt * 11f
        heroMoving = true
        return dist - stepDist <= 0.1f
    }

    private fun performGatherHit(node: ResourceNode, stats: ComputedHeroStats) {
        val kind = node.type.toolKind
        heroSwingKind = when (kind) {
            ToolKind.AXE -> SwingKind.AXE
            ToolKind.PICKAXE -> SwingKind.PICKAXE
            ToolKind.HAND -> SwingKind.HAND
        }
        heroSwingTimer = 0.28f
        heroGatherCooldown = 0.58f

        val power = when (kind) {
            ToolKind.AXE -> stats.chopPower
            ToolKind.PICKAXE -> stats.minePower
            ToolKind.HAND -> stats.chopPower
        }
        harvestNodeHit(node, power, stats, fromPet = false)
    }

    private fun harvestNodeHit(
        node: ResourceNode,
        power: Int,
        stats: ComputedHeroStats,
        fromPet: Boolean
    ) {
        val kind = node.type.toolKind
        node.hp = (node.hp - power).coerceAtLeast(0)
        node.hitFlash = 1f
        node.shakeTimer = 0.26f

        val nx = node.col + 0.5f
        val ny = node.row + 0.5f
        val particleColor = when (kind) {
            ToolKind.AXE -> node.type.foliageColor
            ToolKind.PICKAXE -> node.type.foliageHighlight
            ToolKind.HAND -> 0xFFE84F6B
        }
        spawnBurst(nx, ny, 0.45f, particleColor, if (fromPet) 5 else 7)
        if (!fromPet) listener?.onHitHaptic(false)

        if (node.isDepleted) {
            node.respawnTimer = node.type.respawnSec
            val baseAmount = (node.type.primaryAmount * stats.yieldBonusMultiplier).toInt().coerceAtLeast(1)
            state.inventory.add(node.type.primaryResource, baseAmount)
            if (node.type.primaryResource == ResourceType.GOLD) {
                state.totalGoldEarned += baseAmount
            }
            spawnText(
                "+$baseAmount ${node.type.primaryResource.shortLabel}",
                nx, ny, 0.95f,
                node.type.primaryResource.colorHex,
                isBig = !fromPet
            )

            val bonus = node.type.bonusResource
            if (bonus != null && node.type.bonusAmount > 0 && random.nextFloat() < 0.7f) {
                state.inventory.add(bonus, node.type.bonusAmount)
                if (bonus == ResourceType.GOLD) state.totalGoldEarned += node.type.bonusAmount
                spawnText(
                    "+${node.type.bonusAmount} ${bonus.shortLabel}",
                    nx + 0.15f, ny - 0.15f, 1.25f,
                    bonus.colorHex,
                    isBig = false
                )
            }

            if (node.type == com.skylinerealm.game.model.NodeType.BERRY_BUSH) {
                val healAmt = (stats.maxHp * 0.25f).toInt().coerceAtLeast(12)
                state.heroHp = (state.heroHp + healAmt).coerceAtMost(stats.maxHp)
                spawnText("+$healAmt HP", state.heroX, state.heroY, 1.1f, 0xFF4AD97C, isBig = false)
            }

            if (node.type.isTree) state.totalTreesCut++
            if (node.type.isRock) state.totalRocksMined++
            grantXp(node.type.xpReward, stats)
            spawnBurst(nx, ny, 0.55f, particleColor, 14)
            if (!fromPet) {
                screenShake = 0.22f
                listener?.onHitHaptic(true)
            }
            val t = activeTarget
            if (t is ActiveTarget.Gather && t.nodeId == node.id) {
                activeTarget = ActiveTarget.None
            }
            uiDirty = true
        } else {
            val dmgColor = if (fromPet) state.activePet.accentColor else 0xFFFFFFFF
            spawnText("-$power", nx, ny, 0.8f, dmgColor, isBig = false)
        }
    }

    private fun performHeroAttack(monster: MonsterEntity, stats: ComputedHeroStats) {
        heroSwingKind = SwingKind.SWORD
        heroSwingTimer = 0.28f
        heroAttackCooldown = 0.62f

        val isCrit = random.nextFloat() < stats.critChance
        val dmg = HeroStats.calculateDamage(stats.attack, monster.type.defense, isCrit)
        damageMonster(monster, dmg, isCrit, state.heroX, state.heroY, stats)
        listener?.onHitHaptic(isCrit)
    }

    private fun damageMonster(
        monster: MonsterEntity,
        damage: Int,
        isCrit: Boolean,
        sourceX: Float,
        sourceY: Float,
        stats: ComputedHeroStats
    ) {
        monster.hp = (monster.hp - damage).coerceAtLeast(0)
        monster.hitFlash = 1f
        monster.aggroed = true
        val dx = monster.x - sourceX
        val dy = monster.y - sourceY
        val dist = hypot(dx, dy).coerceAtLeast(0.01f)
        monster.knockX = (dx / dist) * (if (monster.type.isBoss) 0.14f else 0.34f)
        monster.knockY = (dy / dist) * (if (monster.type.isBoss) 0.14f else 0.34f)

        spawnText(
            if (isCrit) "$damage!" else "$damage",
            monster.x, monster.y, 1.0f,
            if (isCrit) 0xFFFFD15C else 0xFFFFFFFF,
            isBig = isCrit
        )
        spawnBurst(monster.x, monster.y, 0.4f, monster.type.accentColor, if (isCrit) 12 else 6)
        if (isCrit) screenShake = 0.32f

        if (monster.hp <= 0) {
            onMonsterDefeated(monster, stats)
        }
    }

    private fun onMonsterDefeated(monster: MonsterEntity, stats: ComputedHeroStats) {
        val island = currentIsland
        island.monsters.remove(monster)
        island.monstersDefeatedHere++
        state.totalKills++

        val gold = monster.type.goldReward
        state.inventory.add(ResourceType.GOLD, gold)
        state.totalGoldEarned += gold
        spawnText("+${gold}g", monster.x, monster.y, 1.05f, 0xFFF5A623, isBig = true)

        val drop = monster.type.dropResource
        if (drop != null && monster.type.dropAmount > 0 && random.nextFloat() < 0.78f) {
            state.inventory.add(drop, monster.type.dropAmount)
            spawnText(
                "+${monster.type.dropAmount} ${drop.shortLabel}",
                monster.x + 0.18f, monster.y - 0.1f, 1.32f,
                drop.colorHex
            )
        }

        // Occasional bonus health potion from tougher monsters
        if (random.nextFloat() < (if (monster.type.isBoss) 0.65f else 0.12f)) {
            state.inventory.add(ResourceType.POTION, 1)
            spawnText("+1 Potion", monster.x, monster.y + 0.18f, 1.45f, 0xFFE84F6B)
        }

        grantXp(monster.type.xpReward, stats)
        spawnBurst(monster.x, monster.y, 0.5f, monster.type.bodyColor, 18)
        screenShake = if (monster.type.isBoss) 0.55f else 0.3f
        listener?.onHitHaptic(true)
        if (activeTarget is ActiveTarget.Fight && (activeTarget as ActiveTarget.Fight).monsterId == monster.id) {
            activeTarget = ActiveTarget.None
        }
        uiDirty = true
    }

    private fun grantXp(baseAmount: Int, stats: ComputedHeroStats) {
        val gained = (baseAmount * stats.xpBonusMultiplier).toInt().coerceAtLeast(1)
        state.heroXp += gained
        var req = HeroStats.xpForNextLevel(state.heroLevel)
        while (state.heroXp >= req) {
            state.heroXp -= req
            state.heroLevel++
            val updated = heroStats
            state.heroHp = updated.maxHp
            req = updated.xpToNextLevel
            spawnText("LEVEL ${state.heroLevel}!", state.heroX, state.heroY, 1.6f, 0xFFFFD15C, isBig = true)
            spawnBurst(state.heroX, state.heroY, 0.6f, 0xFFFFD15C, 22)
            listener?.onLevelUp(state.heroLevel)
            listener?.onToast("Level Up! Now Lv ${state.heroLevel}")
        }
        uiDirty = true
    }

    private fun updateHearthHealing(dt: Float, island: IslandState, stats: ComputedHeroStats) {
        if (state.heroHp >= stats.maxHp) return
        val nearHearth = island.buildings.any {
            it.type == BuildingType.CAMPFIRE &&
                hypot(it.col + 0.5f - state.heroX, it.row + 0.5f - state.heroY) <= 2.3f
        }
        hearthHealTimer += dt
        val interval = if (nearHearth) 0.9f else 3.2f
        if (hearthHealTimer >= interval) {
            hearthHealTimer = 0f
            val amt = if (nearHearth) (stats.maxHp * 0.09f).toInt().coerceAtLeast(4) else 2
            state.heroHp = (state.heroHp + amt).coerceAtMost(stats.maxHp)
            if (nearHearth) {
                spawnText("+$amt", state.heroX, state.heroY, 1.05f, 0xFF52E088)
            }
            uiDirty = true
        }
    }

    private fun updateMonsters(dt: Float, island: IslandState, stats: ComputedHeroStats) {
        val desired = IslandGenerator.desiredMonsterCount(island.theme)
        if (island.monsters.size < desired) {
            island.monsterRespawnTimer -= dt
            if (island.monsterRespawnTimer <= 0f) {
                island.monsterRespawnTimer = if (island.theme.isVolcanic) 8.5f else 6.5f
                spawnRandomMonster(island)
            }
        }

        for (m in island.monsters) {
            m.hitFlash = (m.hitFlash - dt * 4f).coerceAtLeast(0f)
            m.attackCooldown = (m.attackCooldown - dt).coerceAtLeast(0f)
            m.hopPhase += dt * (if (m.aggroed) 8.5f else 3.8f)

            // Apply knockback decay
            if (abs(m.knockX) > 0.01f || abs(m.knockY) > 0.01f) {
                m.x = (m.x + m.knockX * dt * 8f).coerceIn(0.45f, island.gridSize - 0.45f)
                m.y = (m.y + m.knockY * dt * 8f).coerceIn(0.45f, island.gridSize - 0.45f)
                m.knockX *= (1f - (dt * 10f).coerceAtMost(0.95f))
                m.knockY *= (1f - (dt * 10f).coerceAtMost(0.95f))
            }

            val distToHero = hypot(state.heroX - m.x, state.heroY - m.y)
            val heroAtCampfire = island.buildings.any {
                it.type == BuildingType.CAMPFIRE &&
                    hypot(it.col + 0.5f - state.heroX, it.row + 0.5f - state.heroY) <= 1.85f
            }

            if (distToHero < 2.85f && !heroAtCampfire) {
                m.aggroed = true
            } else if (distToHero > 4.6f || heroAtCampfire) {
                m.aggroed = false
            }

            if (m.aggroed) {
                if (distToHero > 1.05f) {
                    val dx = state.heroX - m.x
                    val dy = state.heroY - m.y
                    val step = m.type.moveSpeed * dt
                    m.x = (m.x + (dx / distToHero) * step).coerceIn(0.45f, island.gridSize - 0.45f)
                    m.y = (m.y + (dy / distToHero) * step).coerceIn(0.45f, island.gridSize - 0.45f)
                    m.facingRight = (dx - dy) >= 0f
                } else if (m.attackCooldown <= 0f) {
                    m.attackCooldown = m.type.attackInterval
                    val dmg = (m.type.attack - stats.defense * 0.65f).toInt().coerceAtLeast(1)
                    state.heroHp = (state.heroHp - dmg).coerceAtLeast(0)
                    heroHitFlash = 1f
                    screenShake = 0.25f
                    spawnText("-$dmg", state.heroX, state.heroY, 1.1f, 0xFFFF6B6B, isBig = false)
                    spawnBurst(state.heroX, state.heroY, 0.45f, 0xFFFF6B6B, 5)
                    uiDirty = true

                    if (state.heroHp <= 0) {
                        handleHeroDefeat(island, stats)
                    }
                }
            } else {
                m.wanderTimer -= dt
                if (m.wanderTimer <= 0f) {
                    m.wanderTimer = 2.2f + random.nextFloat() * 2.8f
                    val angle = random.nextFloat() * 6.283f
                    val radius = 0.4f + random.nextFloat() * 1.4f
                    m.wanderX = (m.homeX + cos(angle) * radius).coerceIn(0.55f, island.gridSize - 0.55f)
                    m.wanderY = (m.homeY + sin(angle) * radius).coerceIn(0.55f, island.gridSize - 0.55f)
                }
                val dx = m.wanderX - m.x
                val dy = m.wanderY - m.y
                val d = hypot(dx, dy)
                if (d > 0.1f) {
                    val step = min(d, m.type.moveSpeed * 0.35f * dt)
                    m.x += (dx / d) * step
                    m.y += (dy / d) * step
                    m.facingRight = (dx - dy) >= 0f
                }
            }
        }
    }

    private fun handleHeroDefeat(island: IslandState, stats: ComputedHeroStats) {
        val campfire = island.buildings.firstOrNull { it.type == BuildingType.CAMPFIRE }
        state.heroX = (campfire?.col ?: 3) + 0.5f
        state.heroY = ((campfire?.row ?: 5) + 1.0f).coerceAtMost(island.gridSize - 0.6f)
        state.heroHp = stats.maxHp
        val goldLoss = (state.inventory.gold * 0.1f).toInt().coerceAtMost(25)
        state.inventory.gold = (state.inventory.gold - goldLoss).coerceAtLeast(0)
        activeTarget = ActiveTarget.None
        for (m in island.monsters) m.aggroed = false
        listener?.onToast(
            if (goldLoss > 0) "Knocked out! Revived at Hearth (-${goldLoss}g)"
            else "Knocked out! Revived safely at Hearth"
        )
        uiDirty = true
    }

    private fun spawnRandomMonster(island: IslandState) {
        val fire = island.buildings.firstOrNull { it.type == BuildingType.CAMPFIRE }
        val fx = (fire?.col ?: 3).toFloat()
        val fy = (fire?.row ?: 5).toFloat()

        repeat(16) {
            val c = random.nextInt(island.gridSize)
            val r = random.nextInt(island.gridSize)
            if (abs(c - fx) + abs(r - fy) < 3.5f) return@repeat
            val occupied = island.buildings.any { it.col == c && it.row == r } ||
                island.nodes.any { !it.isDepleted && it.col == c && it.row == r }
            if (occupied) return@repeat

            val pool = island.theme.monsterTypes
            val hasBoss = island.monsters.any { it.type.isBoss }
            val chosen = pool[random.nextInt(pool.size)].let {
                if (it.isBoss && hasBoss) pool.first() else it
            }
            island.monsters += MonsterEntity(
                id = state.allocateId(),
                type = chosen,
                x = c + 0.5f,
                y = r + 0.5f,
                homeX = c + 0.5f,
                homeY = r + 0.5f,
                hp = chosen.maxHp,
                wanderX = c + 0.5f,
                wanderY = r + 0.5f,
                hopPhase = random.nextFloat() * 6.28f
            )
            spawnBurst(c + 0.5f, r + 0.5f, 0.35f, chosen.accentColor, 8)
            return
        }
    }

    private fun updateNodes(dt: Float, island: IslandState) {
        for (node in island.nodes) {
            if (node.hitFlash > 0f) node.hitFlash = (node.hitFlash - dt * 5f).coerceAtLeast(0f)
            if (node.shakeTimer > 0f) node.shakeTimer = (node.shakeTimer - dt).coerceAtLeast(0f)
            if (node.isDepleted) {
                node.respawnTimer -= dt
                if (node.respawnTimer <= 0f) {
                    node.hp = node.type.maxHp
                    spawnBurst(node.col + 0.5f, node.row + 0.5f, 0.35f, node.type.foliageHighlight, 6)
                }
            }
        }
    }

    private fun updateBuildings(dt: Float, island: IslandState) {
        for (isle in state.islands.values) {
            if (!isle.unlocked) continue
            for (b in isle.buildings) {
                val res = b.type.passiveResource
                if (res != null) {
                    b.passiveTimer += dt
                    if (b.passiveTimer >= b.type.passiveIntervalSec) {
                        b.passiveTimer -= b.type.passiveIntervalSec
                        val amt = b.type.passiveAmountPerLevel * b.level
                        if (res == ResourceType.POTION && state.inventory.potions >= 15) {
                            continue
                        }
                        state.inventory.add(res, amt)
                        if (res == ResourceType.GOLD) state.totalGoldEarned += amt
                        if (isle.theme == island.theme) {
                            spawnText(
                                "+$amt ${res.shortLabel}",
                                b.col + 0.5f, b.row + 0.5f, 1.35f,
                                res.colorHex
                            )
                        }
                        uiDirty = true
                    }
                }
            }
        }

        // Active watchtower arrow defense on current island
        for (b in island.buildings) {
            if (b.type != BuildingType.WATCHTOWER) continue
            b.attackCooldown = (b.attackCooldown - dt).coerceAtLeast(0f)
            if (b.attackCooldown > 0f) continue
            val bx = b.col + 0.5f
            val by = b.row + 0.5f
            val target = island.monsters
                .filter { it.hp > 0 }
                .minByOrNull { hypot(it.x - bx, it.y - by) }
                ?: continue
            if (hypot(target.x - bx, target.y - by) <= 4.3f + b.level * 0.25f) {
                b.attackCooldown = (1.65f - b.level * 0.08f).coerceAtLeast(0.75f)
                val dmg = 10 + b.level * 6
                projectiles += Projectile(
                    id = state.allocateId(),
                    x = bx,
                    y = by,
                    targetMonsterId = target.id,
                    damage = dmg,
                    color = 0xFFFFD15C
                )
            }
        }
    }

    private fun updateProjectiles(dt: Float, island: IslandState, stats: ComputedHeroStats) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            val m = island.monsters.firstOrNull { it.id == p.targetMonsterId && it.hp > 0 }
            if (m == null) {
                it.remove()
                continue
            }
            val dx = m.x - p.x
            val dy = m.y - p.y
            val dist = hypot(dx, dy)
            val step = p.speed * dt
            if (dist <= step + 0.15f) {
                damageMonster(m, p.damage, isCrit = false, sourceX = p.x, sourceY = p.y, stats = stats)
                it.remove()
            } else {
                p.x += (dx / dist) * step
                p.y += (dy / dist) * step
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val tIt = floatingTexts.iterator()
        while (tIt.hasNext()) {
            val ft = tIt.next()
            ft.age += dt
            ft.z += dt * 0.9f
            if (ft.age >= ft.maxAge) tIt.remove()
        }

        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val pt = pIt.next()
            pt.age += dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.z += pt.vz * dt
            pt.vz -= dt * 4.5f
            if (pt.z < 0f) {
                pt.z = 0f
                pt.vz *= -0.35f
            }
            if (pt.age >= pt.maxAge) pIt.remove()
        }
    }

    // --- Player Interactions ---

    fun onTileTapped(worldX: Float, worldY: Float, selectedBuildType: BuildingType?): Boolean {
        val island = currentIsland
        val col = worldX.toInt()
        val row = worldY.toInt()
        if (col !in 0 until island.gridSize || row !in 0 until island.gridSize) return false

        // 1. Build mode placement takes priority
        if (selectedBuildType != null) {
            return placeBuilding(selectedBuildType, col, row)
        }

        // 2. Tap a monster within generous hit radius
        val tappedMonster = island.monsters
            .filter { it.hp > 0 }
            .minByOrNull { hypot(it.x - worldX, it.y - worldY) }
            ?.takeIf { hypot(it.x - worldX, it.y - worldY) <= 0.85f }
        if (tappedMonster != null) {
            activeTarget = ActiveTarget.Fight(tappedMonster.id)
            return true
        }

        // 3. Tap an intact tree/rock/bush
        val tappedNode = island.nodes.firstOrNull { !it.isDepleted && it.col == col && it.row == row }
        if (tappedNode != null) {
            activeTarget = ActiveTarget.Gather(tappedNode.id)
            return true
        }

        // 4. Tap a building
        val tappedBuilding = island.buildings.firstOrNull { it.col == col && it.row == row }
        if (tappedBuilding != null) {
            // If standing close, open right away; otherwise walk over
            val dist = hypot(tappedBuilding.col + 0.5f - state.heroX, tappedBuilding.row + 0.5f - state.heroY)
            if (dist <= 1.8f) {
                when (tappedBuilding.type) {
                    BuildingType.SKY_DOCK -> listener?.onOpenIslandMap()
                    BuildingType.BLACKSMITH -> listener?.onOpenForge()
                    else -> listener?.onOpenBuilding(tappedBuilding)
                }
            } else {
                activeTarget = ActiveTarget.VisitBuilding(tappedBuilding.id)
            }
            return true
        }

        // 5. Walk to empty tile
        activeTarget = ActiveTarget.MoveTo(worldX, worldY)
        return true
    }

    fun isTileClearForBuild(col: Int, row: Int): Boolean {
        val island = currentIsland
        if (col !in 0 until island.gridSize || row !in 0 until island.gridSize) return false
        if (island.buildings.any { it.col == col && it.row == row }) return false
        if (island.nodes.any { !it.isDepleted && it.col == col && it.row == row }) return false
        return true
    }

    fun canPlaceBuildingAt(col: Int, row: Int): Boolean {
        val island = currentIsland
        if (col !in 0 until island.gridSize || row !in 0 until island.gridSize) return false
        return island.buildings.none { it.col == col && it.row == row }
    }

    fun findBestBuildTile(): Pair<Int, Int>? {
        val island = currentIsland
        val hx = state.heroX
        val hy = state.heroY

        var bestClear: Pair<Int, Int>? = null
        var bestClearDist = Float.MAX_VALUE
        var bestAny: Pair<Int, Int>? = null
        var bestAnyDist = Float.MAX_VALUE

        for (r in 0 until island.gridSize) {
            for (c in 0 until island.gridSize) {
                if (!canPlaceBuildingAt(c, r)) continue
                val d = hypot(c + 0.5f - hx, r + 0.5f - hy)
                // Prefer standing slightly beside the hero instead of directly underneath
                val score = if (d < 0.7f) d + 1.15f else d
                if (score < bestAnyDist) {
                    bestAnyDist = score
                    bestAny = c to r
                }
                if (isTileClearForBuild(c, r) && score < bestClearDist) {
                    bestClearDist = score
                    bestClear = c to r
                }
            }
        }
        return bestClear ?: bestAny
    }

    fun placeBuildingAtBestSpot(type: BuildingType): Boolean {
        val spot = findBestBuildTile() ?: run {
            listener?.onToast("No open tiles left on this island!")
            return false
        }
        return placeBuilding(type, spot.first, spot.second)
    }

    fun placeBuilding(type: BuildingType, col: Int, row: Int): Boolean {
        if (!type.buildable) return false
        val island = currentIsland
        val existing = island.buildings.firstOrNull { it.col == col && it.row == row }
        if (existing != null) {
            listener?.onToast("${existing.type.displayName} is already on that tile")
            return false
        }
        if (col !in 0 until island.gridSize || row !in 0 until island.gridSize) return false
        if (!state.inventory.spend(type.baseCost)) {
            listener?.onToast("Need: ${type.baseCost.toSummary()}")
            return false
        }

        // Auto-clear and harvest any tree, rock, or bush on the chosen tile
        val blockingNodes = island.nodes.filter { it.col == col && it.row == row }
        for (node in blockingNodes) {
            if (!node.isDepleted) {
                val res = node.type.primaryResource
                val amt = node.type.primaryAmount
                state.inventory.add(res, amt)
                if (res == ResourceType.GOLD) state.totalGoldEarned += amt
                if (node.type.isTree) state.totalTreesCut++
                if (node.type.isRock) state.totalRocksMined++
                spawnText("+$amt ${res.shortLabel}", col + 0.5f, row + 0.5f, 1.0f, res.colorHex)
                spawnBurst(col + 0.5f, row + 0.5f, 0.4f, node.type.foliageColor, 8)
            }
        }
        island.nodes.removeAll { it.col == col && it.row == row }

        val building = TileBuilding(
            id = state.allocateId(),
            type = type,
            col = col,
            row = row,
            level = 1
        )
        island.buildings += building
        state.totalBuildingsBuilt++
        spawnBurst(col + 0.5f, row + 0.5f, 0.35f, 0xFFFFE59E, 14)
        spawnText(type.displayName, col + 0.5f, row + 0.5f, 1.35f, 0xFFFFE59E, isBig = true)
        listener?.onHitHaptic(true)
        listener?.onBuildingPlaced(building)
        listener?.onStateChanged()
        return true
    }

    fun upgradeBuilding(buildingId: Int): Boolean {
        val b = currentIsland.buildings.firstOrNull { it.id == buildingId } ?: return false
        if (b.level >= b.type.maxLevel) {
            listener?.onToast("${b.type.displayName} is max level!")
            return false
        }
        val cost = b.type.costForNextLevel(b.level)
        if (!state.inventory.spend(cost)) {
            listener?.onToast("Need: ${cost.toSummary()}")
            return false
        }
        b.level++
        spawnBurst(b.col + 0.5f, b.row + 0.5f, 0.6f, 0xFFFFD15C, 16)
        spawnText("Lv ${b.level}!", b.col + 0.5f, b.row + 0.5f, 1.45f, 0xFFFFD15C, isBig = true)
        listener?.onHitHaptic(true)
        listener?.onStateChanged()
        return true
    }

    fun demolishBuilding(buildingId: Int): Boolean {
        val island = currentIsland
        val b = island.buildings.firstOrNull { it.id == buildingId } ?: return false
        if (b.type == BuildingType.SKY_DOCK) {
            listener?.onToast("Sky Dock cannot be demolished")
            return false
        }
        island.buildings.remove(b)
        val refund = b.type.baseCost.scaled(0.5)
        state.inventory.add(ResourceType.GOLD, refund.gold)
        state.inventory.add(ResourceType.WOOD, refund.wood)
        state.inventory.add(ResourceType.STONE, refund.stone)
        state.inventory.add(ResourceType.IRON, refund.iron)
        state.inventory.add(ResourceType.CRYSTAL, refund.crystal)
        spawnBurst(b.col + 0.5f, b.row + 0.5f, 0.4f, 0xFFD9C7A7, 12)
        listener?.onToast("Demolished (+50% refund)")
        listener?.onStateChanged()
        return true
    }

    fun upgradeEquipment(slot: EquipmentSlot): Boolean {
        val current = state.equipmentLevels[slot] ?: 0
        val next = EquipmentCatalog.nextUpgrade(slot, current) ?: return false
        if (!state.inventory.spend(next.cost)) {
            listener?.onToast("Need: ${next.cost.toSummary()}")
            return false
        }
        state.equipmentLevels[slot] = next.level
        if (slot == EquipmentSlot.ARMOR) {
            val stats = heroStats
            state.heroHp = (state.heroHp + next.secondaryHpBonus).coerceAtMost(stats.maxHp)
        }
        spawnBurst(state.heroX, state.heroY, 0.65f, 0xFF39C0D4, 16)
        spawnText(next.materialName, state.heroX, state.heroY, 1.45f, 0xFF7CF0FF, isBig = true)
        listener?.onHitHaptic(true)
        listener?.onStateChanged()
        return true
    }

    fun usePotion(): Boolean {
        if (state.inventory.potions <= 0) {
            listener?.onToast("No potions left! Forage Berry Bushes or build Herbalist")
            return false
        }
        val stats = heroStats
        if (state.heroHp >= stats.maxHp) {
            listener?.onToast("HP is already full")
            return false
        }
        state.inventory.potions--
        val heal = (stats.maxHp * 0.55f).toInt().coerceAtLeast(28)
        state.heroHp = (state.heroHp + heal).coerceAtMost(stats.maxHp)
        spawnBurst(state.heroX, state.heroY, 0.55f, 0xFFFF6E87, 12)
        spawnText("+$heal HP", state.heroX, state.heroY, 1.3f, 0xFF52E088, isBig = true)
        listener?.onHitHaptic(false)
        listener?.onStateChanged()
        return true
    }

    fun unlockOrTravelToIsland(theme: IslandTheme): Boolean {
        val targetIsland = state.islands.getOrPut(theme) { IslandGenerator.generateIsland(state, theme, random) }
        if (!targetIsland.unlocked) {
            if (!state.inventory.spend(theme.unlockCost)) {
                listener?.onToast("Need: ${theme.unlockCost.toSummary()}")
                return false
            }
            targetIsland.unlocked = true
            listener?.onToast("Unlocked ${theme.displayName}!")
        }
        state.currentIsland = theme
        val dock = targetIsland.buildings.firstOrNull { it.type == BuildingType.SKY_DOCK }
        state.heroX = (dock?.col ?: 1) + 1.2f
        state.heroY = (dock?.row ?: targetIsland.gridSize - 2) - 0.3f
        petX = (state.heroX - 0.72f).coerceIn(0.45f, targetIsland.gridSize - 0.45f)
        petY = (state.heroY + 0.35f).coerceIn(0.45f, targetIsland.gridSize - 0.45f)
        activeTarget = ActiveTarget.None
        manualMoveScreenX = 0f
        manualMoveScreenY = 0f
        projectiles.clear()
        floatingTexts.clear()
        particles.clear()
        listener?.onIslandChanged(theme)
        listener?.onStateChanged()
        return true
    }

    fun selectOrUnlockPet(pet: PetType): Boolean {
        if (pet !in state.unlockedPets) {
            if (!state.inventory.spend(pet.unlockCost)) {
                listener?.onToast("Need: ${pet.unlockCost.toSummary()}")
                return false
            }
            state.unlockedPets += pet
            listener?.onToast("${pet.displayName} joined your party!")
        }
        state.activePet = pet
        spawnBurst(petX, petY, 0.5f, pet.accentColor, 14)
        spawnText(pet.displayName, petX, petY, 1.2f, pet.accentColor, isBig = true)
        listener?.onHitHaptic(false)
        listener?.onStateChanged()
        return true
    }

    fun upgradePet(pet: PetType): Boolean {
        if (pet !in state.unlockedPets) {
            listener?.onToast("Unlock ${pet.displayName} first")
            return false
        }
        val current = state.petLevel(pet)
        if (current >= pet.maxLevel) {
            listener?.onToast("${pet.displayName} is already Max Lv ${pet.maxLevel}!")
            return false
        }
        val cost = pet.upgradeCost(current)
        if (!state.inventory.spend(cost)) {
            listener?.onToast("Need: ${cost.toSummary()}")
            return false
        }
        val nextLvl = current + 1
        state.petLevels[pet] = nextLvl
        spawnBurst(petX, petY, 0.6f, 0xFFFFD15C, 16)
        spawnText("${pet.displayName} Lv $nextLvl!", petX, petY, 1.35f, 0xFFFFD15C, isBig = true)
        listener?.onHitHaptic(true)
        listener?.onToast("Fed ${pet.displayName} → Lv $nextLvl!")
        listener?.onStateChanged()
        return true
    }

    fun cycleTimeOfDay() {
        state.timeOfDay = state.timeOfDay.next()
        listener?.onStateChanged()
    }

    private fun spawnText(text: String, x: Float, y: Float, z: Float, color: Long, isBig: Boolean = false) {
        floatingTexts += FloatingText(
            text = text,
            x = x + (random.nextFloat() - 0.5f) * 0.25f,
            y = y + (random.nextFloat() - 0.5f) * 0.25f,
            z = z,
            color = color,
            isBig = isBig
        )
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, color: Long, count: Int) {
        if (particles.size > 160) return
        repeat(count) {
            val angle = random.nextFloat() * 6.283f
            val speed = 0.8f + random.nextFloat() * 2.2f
            particles += WorldParticle(
                x = x,
                y = y,
                z = z,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                vz = 1.6f + random.nextFloat() * 2.2f,
                maxAge = 0.35f + random.nextFloat() * 0.32f,
                size = 0.06f + random.nextFloat() * 0.07f,
                color = color
            )
        }
    }
}
