package com.skylinerealm.game.storage

import android.content.Context
import com.skylinerealm.game.game.IslandGenerator
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.EquipmentSlot
import com.skylinerealm.game.model.GameState
import com.skylinerealm.game.model.Inventory
import com.skylinerealm.game.model.IslandState
import com.skylinerealm.game.model.IslandTheme
import com.skylinerealm.game.model.MonsterEntity
import com.skylinerealm.game.model.MonsterType
import com.skylinerealm.game.model.NodeType
import com.skylinerealm.game.model.PetType
import com.skylinerealm.game.model.ResourceNode
import com.skylinerealm.game.model.TileBuilding
import com.skylinerealm.game.model.TimeOfDay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64

class RealmStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(state: GameState, nowMs: Long = System.currentTimeMillis()) {
        state.lastSavedMs = nowMs
        prefs.edit().putString(KEY_STATE, serialize(state)).apply()
    }

    fun load(): GameState {
        val raw = prefs.getString(KEY_STATE, null) ?: return IslandGenerator.createNewGameState()
        return try {
            deserialize(raw)
        } catch (_: Exception) {
            IslandGenerator.createNewGameState()
        }
    }

    fun clear() {
        prefs.edit().remove(KEY_STATE).apply()
    }

    fun hasSeenInstructions(): Boolean = prefs.getBoolean(KEY_SEEN_HELP, false)

    fun markInstructionsSeen() {
        prefs.edit().putBoolean(KEY_SEEN_HELP, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "skyline_realm_save"
        private const val KEY_STATE = "realm_state_v1"
        private const val KEY_SEEN_HELP = "has_seen_instructions_v1"
        const val SAVE_CODE_PREFIX = "SKYR1:"

        fun exportSaveCode(state: GameState): String {
            val json = serialize(state)
            val encoded = Base64.getEncoder().encodeToString(json.toByteArray(Charsets.UTF_8))
            return "$SAVE_CODE_PREFIX$encoded"
        }

        fun importSaveCode(code: String): GameState? {
            val trimmed = code.trim()
            val payload = if (trimmed.startsWith(SAVE_CODE_PREFIX)) {
                trimmed.removePrefix(SAVE_CODE_PREFIX)
            } else {
                trimmed
            }
            if (payload.isEmpty()) return null
            return try {
                val json = if (payload.startsWith("{")) {
                    payload
                } else {
                    String(Base64.getDecoder().decode(payload), Charsets.UTF_8)
                }
                val parsed = deserialize(json)
                if (parsed.islands.isEmpty()) null else parsed
            } catch (_: Exception) {
                null
            }
        }

        fun serialize(state: GameState): String {
            val root = JSONObject()
            root.put("currentIsland", state.currentIsland.name)
            root.put("heroLevel", state.heroLevel)
            root.put("heroXp", state.heroXp)
            root.put("heroHp", state.heroHp)
            root.put("heroX", state.heroX.toDouble())
            root.put("heroY", state.heroY.toDouble())
            root.put("heroFacingRight", state.heroFacingRight)
            root.put("timeOfDay", state.timeOfDay.name)
            root.put("activePet", state.activePet.name)
            val petsArr = JSONArray()
            for (pet in state.unlockedPets) petsArr.put(pet.name)
            root.put("unlockedPets", petsArr)
            val petLevelsObj = JSONObject()
            for (pet in PetType.entries) petLevelsObj.put(pet.name, state.petLevel(pet))
            root.put("petLevels", petLevelsObj)
            root.put("totalKills", state.totalKills)
            root.put("totalTreesCut", state.totalTreesCut)
            root.put("totalRocksMined", state.totalRocksMined)
            root.put("totalBuildingsBuilt", state.totalBuildingsBuilt)
            root.put("totalGoldEarned", state.totalGoldEarned)
            root.put("nextEntityId", state.nextEntityId)
            root.put("lastSavedMs", state.lastSavedMs)

            val inv = JSONObject()
            inv.put("gold", state.inventory.gold)
            inv.put("wood", state.inventory.wood)
            inv.put("stone", state.inventory.stone)
            inv.put("iron", state.inventory.iron)
            inv.put("crystal", state.inventory.crystal)
            inv.put("potions", state.inventory.potions)
            root.put("inventory", inv)

            val equip = JSONObject()
            for (slot in EquipmentSlot.entries) {
                equip.put(slot.name, state.equipmentLevels[slot] ?: 0)
            }
            root.put("equipment", equip)

            val islandsObj = JSONObject()
            for ((theme, island) in state.islands) {
                val iObj = JSONObject()
                iObj.put("gridSize", island.gridSize)
                iObj.put("unlocked", island.unlocked)
                iObj.put("monstersDefeatedHere", island.monstersDefeatedHere)

                val bArr = JSONArray()
                for (b in island.buildings) {
                    val bo = JSONObject()
                    bo.put("id", b.id)
                    bo.put("type", b.type.name)
                    bo.put("col", b.col)
                    bo.put("row", b.row)
                    bo.put("level", b.level)
                    bArr.put(bo)
                }
                iObj.put("buildings", bArr)

                val nArr = JSONArray()
                for (n in island.nodes) {
                    val no = JSONObject()
                    no.put("id", n.id)
                    no.put("type", n.type.name)
                    no.put("col", n.col)
                    no.put("row", n.row)
                    no.put("hp", n.hp)
                    no.put("respawnTimer", n.respawnTimer.toDouble())
                    nArr.put(no)
                }
                iObj.put("nodes", nArr)

                val mArr = JSONArray()
                for (m in island.monsters) {
                    val mo = JSONObject()
                    mo.put("id", m.id)
                    mo.put("type", m.type.name)
                    mo.put("x", m.x.toDouble())
                    mo.put("y", m.y.toDouble())
                    mo.put("homeX", m.homeX.toDouble())
                    mo.put("homeY", m.homeY.toDouble())
                    mo.put("hp", m.hp)
                    mArr.put(mo)
                }
                iObj.put("monsters", mArr)

                islandsObj.put(theme.name, iObj)
            }
            root.put("islands", islandsObj)
            return root.toString()
        }

        fun deserialize(raw: String): GameState {
            val root = JSONObject(raw)
            val invObj = root.optJSONObject("inventory") ?: JSONObject()
            val inv = Inventory(
                gold = invObj.optInt("gold", 35),
                wood = invObj.optInt("wood", 18),
                stone = invObj.optInt("stone", 10),
                iron = invObj.optInt("iron", 0),
                crystal = invObj.optInt("crystal", 0),
                potions = invObj.optInt("potions", 2)
            )
            val equipObj = root.optJSONObject("equipment") ?: JSONObject()
            val equip = mutableMapOf<EquipmentSlot, Int>()
            for (slot in EquipmentSlot.entries) {
                equip[slot] = equipObj.optInt(slot.name, 0)
            }

            val activePet = PetType.fromName(root.optString("activePet"))
            val unlockedPets = mutableSetOf(PetType.SKY_PUP)
            val petsArr = root.optJSONArray("unlockedPets")
            if (petsArr != null) {
                for (i in 0 until petsArr.length()) {
                    unlockedPets += PetType.fromName(petsArr.getString(i))
                }
            }
            unlockedPets += activePet

            val petLevelsObj = root.optJSONObject("petLevels")
            val petLevels = mutableMapOf<PetType, Int>()
            for (pet in PetType.entries) {
                petLevels[pet] = (petLevelsObj?.optInt(pet.name, 1) ?: 1).coerceIn(1, pet.maxLevel)
            }

            val state = GameState(
                currentIsland = IslandTheme.fromName(root.optString("currentIsland")),
                inventory = inv,
                heroLevel = root.optInt("heroLevel", 1),
                heroXp = root.optInt("heroXp", 0),
                heroHp = root.optInt("heroHp", 100),
                heroX = root.optDouble("heroX", 3.5).toFloat(),
                heroY = root.optDouble("heroY", 5.5).toFloat(),
                heroFacingRight = root.optBoolean("heroFacingRight", true),
                equipmentLevels = equip,
                timeOfDay = TimeOfDay.fromName(root.optString("timeOfDay")),
                activePet = activePet,
                unlockedPets = unlockedPets,
                petLevels = petLevels,
                totalKills = root.optInt("totalKills", 0),
                totalTreesCut = root.optInt("totalTreesCut", 0),
                totalRocksMined = root.optInt("totalRocksMined", 0),
                totalBuildingsBuilt = root.optInt("totalBuildingsBuilt", 0),
                totalGoldEarned = root.optInt("totalGoldEarned", 0),
                nextEntityId = root.optInt("nextEntityId", 100),
                lastSavedMs = root.optLong("lastSavedMs", 0L)
            )

            val islandsObj = root.optJSONObject("islands")
            if (islandsObj != null) {
                for (theme in IslandTheme.entries) {
                    val iObj = islandsObj.optJSONObject(theme.name) ?: continue
                    val island = IslandState(
                        theme = theme,
                        gridSize = iObj.optInt("gridSize", theme.gridSize),
                        unlocked = iObj.optBoolean("unlocked", theme == IslandTheme.MEADOW),
                        monstersDefeatedHere = iObj.optInt("monstersDefeatedHere", 0)
                    )
                    val bArr = iObj.optJSONArray("buildings") ?: JSONArray()
                    for (i in 0 until bArr.length()) {
                        val bo = bArr.getJSONObject(i)
                        island.buildings += TileBuilding(
                            id = bo.getInt("id"),
                            type = BuildingType.fromName(bo.getString("type")),
                            col = bo.getInt("col"),
                            row = bo.getInt("row"),
                            level = bo.optInt("level", 1)
                        )
                    }
                    val nArr = iObj.optJSONArray("nodes") ?: JSONArray()
                    for (i in 0 until nArr.length()) {
                        val no = nArr.getJSONObject(i)
                        val type = NodeType.fromName(no.getString("type"))
                        island.nodes += ResourceNode(
                            id = no.getInt("id"),
                            type = type,
                            col = no.getInt("col"),
                            row = no.getInt("row"),
                            hp = no.optInt("hp", type.maxHp),
                            respawnTimer = no.optDouble("respawnTimer", 0.0).toFloat()
                        )
                    }
                    val mArr = iObj.optJSONArray("monsters") ?: JSONArray()
                    for (i in 0 until mArr.length()) {
                        val mo = mArr.getJSONObject(i)
                        val type = MonsterType.fromName(mo.getString("type"))
                        val x = mo.optDouble("x", 4.5).toFloat()
                        val y = mo.optDouble("y", 4.5).toFloat()
                        island.monsters += MonsterEntity(
                            id = mo.getInt("id"),
                            type = type,
                            x = x,
                            y = y,
                            homeX = mo.optDouble("homeX", x.toDouble()).toFloat(),
                            homeY = mo.optDouble("homeY", y.toDouble()).toFloat(),
                            hp = mo.optInt("hp", type.maxHp),
                            wanderX = x,
                            wanderY = y
                        )
                    }
                    state.islands[theme] = island
                }
            }

            // Ensure every island exists even after future updates
            val rng = kotlin.random.Random(99)
            for (theme in IslandTheme.entries) {
                if (theme !in state.islands) {
                    state.islands[theme] = IslandGenerator.generateIsland(state, theme, rng)
                }
            }
            return state
        }
    }
}
