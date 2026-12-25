package com.skylinerealm.game.model

enum class TimeOfDay(val label: String) {
    DAY("Day"),
    SUNSET("Sunset"),
    NIGHT("Night");

    fun next(): TimeOfDay = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromName(name: String?): TimeOfDay =
            entries.firstOrNull { it.name == name } ?: DAY
    }
}

enum class IslandTheme(
    val displayName: String,
    val subtitle: String,
    val recommendedLevel: Int,
    val unlockCost: ResourceCost,
    val turfLight: Long,
    val turfDark: Long,
    val slabTop: Long,
    val cliffLeft: Long,
    val cliffRight: Long,
    val pathLight: Long,
    val pathDark: Long,
    val ambientParticleColor: Long?,
    val monsterTypes: List<MonsterType>,
    val treeTypes: List<NodeType>,
    val rockTypes: List<NodeType>,
    val gridSize: Int = 9,
    val isVolcanic: Boolean = false
) {
    MEADOW(
        displayName = "Meadow Isle",
        subtitle = "Lush grass, oak groves & mossy slimes",
        recommendedLevel = 1,
        unlockCost = ResourceCost(),
        turfLight = 0xFF8CC973,
        turfDark = 0xFF7FBE67,
        slabTop = 0xFF73B461,
        cliffLeft = 0xFF9C724D,
        cliffRight = 0xFF7B573A,
        pathLight = 0xFFD9D0BC,
        pathDark = 0xFFCAC0A9,
        ambientParticleColor = null,
        monsterTypes = listOf(MonsterType.SLIME, MonsterType.SLIME, MonsterType.GOBLIN),
        treeTypes = listOf(NodeType.OAK_TREE, NodeType.OAK_TREE, NodeType.BERRY_BUSH),
        rockTypes = listOf(NodeType.STONE_ROCK, NodeType.STONE_ROCK, NodeType.IRON_VEIN)
    ),
    COASTAL(
        displayName = "Coastal Cay",
        subtitle = "Sunlit dunes, iron veins & shell crabs",
        recommendedLevel = 2,
        unlockCost = ResourceCost(gold = 45, wood = 40, stone = 25),
        turfLight = 0xFFF2DC99,
        turfDark = 0xFFE6CE85,
        slabTop = 0xFFDFC475,
        cliffLeft = 0xFFC9A66B,
        cliffRight = 0xFFA6854F,
        pathLight = 0xFFEBE4D6,
        pathDark = 0xFFDDD4C2,
        ambientParticleColor = 0xFFFFFFFF,
        monsterTypes = listOf(MonsterType.CRAB, MonsterType.CRAB, MonsterType.RAIDER),
        treeTypes = listOf(NodeType.PALM_TREE, NodeType.PALM_TREE, NodeType.BERRY_BUSH),
        rockTypes = listOf(NodeType.STONE_ROCK, NodeType.IRON_VEIN, NodeType.IRON_VEIN)
    ),
    CHERRY(
        displayName = "Sakura Haven",
        subtitle = "Drifting petals, spirits & oni scouts",
        recommendedLevel = 4,
        unlockCost = ResourceCost(gold = 140, wood = 95, stone = 70, iron = 18),
        turfLight = 0xFF9BC790,
        turfDark = 0xFF8EBA83,
        slabTop = 0xFF80AC76,
        cliffLeft = 0xFFA67B7B,
        cliffRight = 0xFF825D5D,
        pathLight = 0xFFF0E4E8,
        pathDark = 0xFFE3D2D8,
        ambientParticleColor = 0xFFFFB8D2,
        monsterTypes = listOf(MonsterType.SPRITE, MonsterType.SPRITE, MonsterType.ONI),
        treeTypes = listOf(NodeType.SAKURA_TREE, NodeType.SAKURA_TREE, NodeType.ANCIENT_TREE),
        rockTypes = listOf(NodeType.IRON_VEIN, NodeType.CRYSTAL_NODE, NodeType.STONE_ROCK)
    ),
    FROST(
        displayName = "Frost Peak",
        subtitle = "Glacial cliffs, crystals & yeti brutes",
        recommendedLevel = 6,
        unlockCost = ResourceCost(gold = 340, wood = 155, stone = 120, iron = 42, crystal = 12),
        turfLight = 0xFFF0F6FC,
        turfDark = 0xFFE0ECF7,
        slabTop = 0xFFD4E3F0,
        cliffLeft = 0xFF7B9AB8,
        cliffRight = 0xFF5A7996,
        pathLight = 0xFFD9DFE6,
        pathDark = 0xFFC7CFD9,
        ambientParticleColor = 0xFFFFFFFF,
        monsterTypes = listOf(MonsterType.WISP, MonsterType.WISP, MonsterType.YETI),
        treeTypes = listOf(NodeType.PINE_TREE, NodeType.PINE_TREE, NodeType.ANCIENT_TREE),
        rockTypes = listOf(NodeType.IRON_VEIN, NodeType.CRYSTAL_NODE, NodeType.CRYSTAL_NODE)
    ),
    EMBER(
        displayName = "Ember Spire",
        subtitle = "Basalt peak, obsidian & magma golems",
        recommendedLevel = 8,
        unlockCost = ResourceCost(gold = 750, wood = 220, stone = 180, iron = 75, crystal = 35),
        turfLight = 0xFF5E535C,
        turfDark = 0xFF51464F,
        slabTop = 0xFF453B43,
        cliffLeft = 0xFF40343B,
        cliffRight = 0xFF2B2227,
        pathLight = 0xFF7B6965,
        pathDark = 0xFF665652,
        ambientParticleColor = 0xFFFF9640,
        monsterTypes = listOf(MonsterType.IMP, MonsterType.IMP, MonsterType.GOLEM),
        treeTypes = listOf(NodeType.ANCIENT_TREE, NodeType.PINE_TREE, NodeType.BERRY_BUSH),
        rockTypes = listOf(NodeType.CRYSTAL_NODE, NodeType.OBSIDIAN_NODE, NodeType.OBSIDIAN_NODE),
        isVolcanic = true
    );

    companion object {
        fun fromName(name: String?): IslandTheme =
            entries.firstOrNull { it.name == name } ?: MEADOW
    }
}
