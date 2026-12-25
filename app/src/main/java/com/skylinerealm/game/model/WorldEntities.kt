package com.skylinerealm.game.model

data class TileBuilding(
    val id: Int,
    val type: BuildingType,
    var col: Int,
    var row: Int,
    var level: Int = 1,
    var passiveTimer: Float = 0f,
    var attackCooldown: Float = 0f
)

data class ResourceNode(
    val id: Int,
    val type: NodeType,
    val col: Int,
    val row: Int,
    var hp: Int = type.maxHp,
    var respawnTimer: Float = 0f,
    var hitFlash: Float = 0f,
    var shakeTimer: Float = 0f
) {
    val isDepleted: Boolean get() = hp <= 0
}

data class MonsterEntity(
    val id: Int,
    val type: MonsterType,
    var x: Float,
    var y: Float,
    val homeX: Float,
    val homeY: Float,
    var hp: Int = type.maxHp,
    var attackCooldown: Float = 0.8f,
    var hitFlash: Float = 0f,
    var knockX: Float = 0f,
    var knockY: Float = 0f,
    var aggroed: Boolean = false,
    var hopPhase: Float = 0f,
    var wanderTimer: Float = 1.5f,
    var wanderX: Float = homeX,
    var wanderY: Float = homeY,
    var facingRight: Boolean = true
)

sealed class ActiveTarget {
    data object None : ActiveTarget()
    data class MoveTo(val x: Float, val y: Float) : ActiveTarget()
    data class Gather(val nodeId: Int) : ActiveTarget()
    data class Fight(val monsterId: Int) : ActiveTarget()
    data class VisitBuilding(val buildingId: Int) : ActiveTarget()
}

data class Projectile(
    val id: Int,
    var x: Float,
    var y: Float,
    val targetMonsterId: Int,
    val damage: Int,
    val speed: Float = 7.5f,
    val color: Long = 0xFFFFD15C
)

data class FloatingText(
    val text: String,
    var x: Float,
    var y: Float,
    var z: Float = 0.9f,
    var age: Float = 0f,
    val maxAge: Float = 0.95f,
    val color: Long = 0xFFFFFFFF,
    val isBig: Boolean = false
)

data class WorldParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.55f,
    val size: Float = 0.1f,
    val color: Long = 0xFFFFFFFF
)

enum class SwingKind {
    SWORD,
    AXE,
    PICKAXE,
    HAND
}

data class IslandState(
    val theme: IslandTheme,
    val gridSize: Int = theme.gridSize,
    var unlocked: Boolean = theme == IslandTheme.MEADOW,
    val buildings: MutableList<TileBuilding> = mutableListOf(),
    val nodes: MutableList<ResourceNode> = mutableListOf(),
    val monsters: MutableList<MonsterEntity> = mutableListOf(),
    var monsterRespawnTimer: Float = 4f,
    var monstersDefeatedHere: Int = 0
)

class GameState(
    var currentIsland: IslandTheme = IslandTheme.MEADOW,
    val islands: MutableMap<IslandTheme, IslandState> = mutableMapOf(),
    val inventory: Inventory = Inventory(),
    var heroLevel: Int = 1,
    var heroXp: Int = 0,
    var heroHp: Int = 100,
    var heroX: Float = 4.5f,
    var heroY: Float = 4.5f,
    var heroFacingRight: Boolean = true,
    val equipmentLevels: MutableMap<EquipmentSlot, Int> = EquipmentSlot.entries.associateWith { 0 }.toMutableMap(),
    var timeOfDay: TimeOfDay = TimeOfDay.DAY,
    var activePet: PetType = PetType.SKY_PUP,
    val unlockedPets: MutableSet<PetType> = mutableSetOf(PetType.SKY_PUP),
    val petLevels: MutableMap<PetType, Int> = PetType.entries.associateWith { 1 }.toMutableMap(),
    var totalKills: Int = 0,
    var totalTreesCut: Int = 0,
    var totalRocksMined: Int = 0,
    var totalBuildingsBuilt: Int = 0,
    var totalGoldEarned: Int = 0,
    var nextEntityId: Int = 1,
    var lastSavedMs: Long = 0L
) {
    fun currentIslandState(): IslandState =
        islands.getOrPut(currentIsland) { IslandState(currentIsland) }

    fun petLevel(pet: PetType): Int = (petLevels[pet] ?: 1).coerceIn(1, pet.maxLevel)

    fun allocateId(): Int = nextEntityId++
}
