package com.skylinerealm.game.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.skylinerealm.game.R
import com.skylinerealm.game.databinding.ActivityMainBinding
import com.skylinerealm.game.databinding.ItemForgeRowBinding
import com.skylinerealm.game.databinding.ItemIslandRowBinding
import com.skylinerealm.game.databinding.SheetBuildingInspectorBinding
import com.skylinerealm.game.databinding.SheetHeroForgeBinding
import com.skylinerealm.game.databinding.SheetHowToPlayBinding
import com.skylinerealm.game.databinding.SheetIslandsBinding
import com.skylinerealm.game.game.GameEngine
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.EquipmentCatalog
import com.skylinerealm.game.model.EquipmentSlot
import com.skylinerealm.game.model.IslandTheme
import com.skylinerealm.game.model.PetType
import com.skylinerealm.game.model.TileBuilding
import com.skylinerealm.game.storage.RealmStorage

class MainActivity : AppCompatActivity(), GameEngine.Listener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var storage: RealmStorage
    private lateinit var engine: GameEngine
    private lateinit var shopAdapter: BuildingShopAdapter
    private var selectedBuildType: BuildingType? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        storage = RealmStorage(this)
        val savedState = storage.load()
        engine = GameEngine(savedState).also {
            it.listener = this
            it.applyOfflineProgress()
        }

        binding.realmCanvas.engine = engine

        shopAdapter = BuildingShopAdapter(BuildingType.buildableEntries) { type ->
            toggleBuildSelection(type)
        }
        binding.rvBuildings.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvBuildings.adapter = shopAdapter

        binding.btnIslands.setOnClickListener { showIslandsSheet() }
        binding.btnTimeToggle.setOnClickListener { engine.cycleTimeOfDay() }
        binding.btnHelp.setOnClickListener { showInstructionsSheet() }
        binding.btnPotion.setOnClickListener { engine.usePotion() }
        binding.btnForge.setOnClickListener { showHeroForgeSheet() }
        binding.heroPill.setOnClickListener { showHeroForgeSheet() }
        binding.btnCenter.setOnClickListener { binding.realmCanvas.recenterOnHero() }
        binding.btnCancelBuild.setOnClickListener { setBuildMode(null) }
        binding.btnQuickPlace.setOnClickListener {
            selectedBuildType?.let { engine.placeBuildingAtBestSpot(it) }
        }

        setupDirectionArrows()
        refreshHud()

        if (!storage.hasSeenInstructions()) {
            binding.root.post {
                if (!isFinishing && !isDestroyed) {
                    showInstructionsSheet()
                    storage.markInstructionsSeen()
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDirectionArrows() {
        fun bindArrow(view: View, dx: Float, dy: Float) {
            view.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        binding.realmCanvas.recenterOnHero()
                        engine.setManualMove(dx, dy)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        if (engine.manualMoveScreenX == dx && engine.manualMoveScreenY == dy) {
                            engine.setManualMove(0f, 0f)
                        }
                        true
                    }
                    else -> false
                }
            }
        }
        bindArrow(binding.btnMoveUp, 0f, -1f)
        bindArrow(binding.btnMoveDown, 0f, 1f)
        bindArrow(binding.btnMoveLeft, -1f, 0f)
        bindArrow(binding.btnMoveRight, 1f, 0f)
    }

    override fun onPause() {
        super.onPause()
        engine.setManualMove(0f, 0f)
        storage.save(engine.state)
    }

    private fun toggleBuildSelection(type: BuildingType) {
        if (selectedBuildType == type) {
            setBuildMode(null)
        } else {
            setBuildMode(type)
        }
    }

    private fun setBuildMode(type: BuildingType?) {
        selectedBuildType = type
        binding.realmCanvas.selectedBuildType = type
        shopAdapter.selectedType = type
        shopAdapter.notifyDataSetChanged()
        if (type == null) {
            binding.buildModeBanner.visibility = View.GONE
        } else {
            binding.buildModeBanner.visibility = View.VISIBLE
            updateBuildBanner(type)
        }
    }

    private fun updateBuildBanner(type: BuildingType) {
        val affordable = engine.state.inventory.canAfford(type.baseCost)
        binding.btnQuickPlace.isEnabled = affordable
        binding.btnQuickPlace.alpha = if (affordable) 1f else 0.5f
        binding.tvBuildModePrompt.text = if (affordable) {
            "${type.displayName} — tap a tile or Place"
        } else {
            "${type.displayName} · Need ${type.baseCost.toSummary()}"
        }
    }

    private fun refreshHud() {
        val state = engine.state
        val stats = engine.heroStats
        val inv = state.inventory

        binding.tvHeroLevel.text = "LV ${state.heroLevel}"
        binding.tvHeroHp.text = "${state.heroHp} / ${stats.maxHp} HP"
        binding.pbHeroHp.max = stats.maxHp.coerceAtLeast(1)
        binding.pbHeroHp.progress = state.heroHp.coerceIn(0, stats.maxHp)
        binding.pbHeroXp.max = stats.xpToNextLevel.coerceAtLeast(1)
        binding.pbHeroXp.progress = state.heroXp.coerceIn(0, stats.xpToNextLevel)

        binding.btnIslands.text = state.currentIsland.displayName.substringBefore(" ")
        binding.btnTimeToggle.text = state.timeOfDay.label

        binding.tvGold.text = "G ${inv.gold}"
        binding.tvWood.text = "W ${inv.wood}"
        binding.tvStone.text = "S ${inv.stone}"
        binding.tvIron.text = "Fe ${inv.iron}"
        binding.tvCrystal.text = "Cr ${inv.crystal}"
        binding.btnPotion.text = "Potion (${inv.potions})"

        selectedBuildType?.let { updateBuildBanner(it) }

        val isle = engine.currentIsland
        val activeNodes = isle.nodes.count { !it.isDepleted }
        binding.tvIslandCounts.text =
            "${isle.buildings.size} built · $activeNodes nodes · ${isle.monsters.size} foes"

        shopAdapter.inventory = inv
        shopAdapter.notifyDataSetChanged()
    }

    private fun showIslandsSheet() {
        val dialog = BottomSheetDialog(this, R.style.ThemeOverlay_SkylineRealm_BottomSheet)
        val sheet = SheetIslandsBinding.inflate(LayoutInflater.from(this))
        dialog.setContentView(sheet.root)

        fun populate() {
            sheet.islandsContainer.removeAllViews()
            for (theme in IslandTheme.entries) {
                val isle = engine.state.islands[theme]
                val unlocked = isle?.unlocked == true
                val isCurrent = engine.state.currentIsland == theme
                val row = ItemIslandRowBinding.inflate(
                    LayoutInflater.from(this), sheet.islandsContainer, false
                )
                row.swatch.setBackgroundColor(theme.turfLight.toInt())
                row.tvIslandTitle.text = theme.displayName
                row.tvIslandSubtitle.text = theme.subtitle
                row.tvIslandMeta.text = if (unlocked) {
                    val bCount = isle?.buildings?.size ?: 0
                    "Rec. Lv ${theme.recommendedLevel} · $bCount buildings"
                } else {
                    "Unlock: ${theme.unlockCost.toSummary()}"
                }

                when {
                    isCurrent -> {
                        row.btnTravel.text = "Here"
                        row.btnTravel.isEnabled = false
                    }
                    unlocked -> {
                        row.btnTravel.text = "Travel"
                        row.btnTravel.isEnabled = true
                    }
                    else -> {
                        row.btnTravel.text = "Unlock"
                        row.btnTravel.isEnabled = engine.state.inventory.canAfford(theme.unlockCost)
                    }
                }
                row.btnTravel.setOnClickListener {
                    if (engine.unlockOrTravelToIsland(theme)) {
                        dialog.dismiss()
                    } else {
                        populate()
                    }
                }
                sheet.islandsContainer.addView(row.root)
            }
        }
        populate()
        dialog.show()
    }

    private fun showHeroForgeSheet() {
        val dialog = BottomSheetDialog(this, R.style.ThemeOverlay_SkylineRealm_BottomSheet)
        val sheet = SheetHeroForgeBinding.inflate(LayoutInflater.from(this))
        dialog.setContentView(sheet.root)

        fun populate() {
            val stats = engine.heroStats
            val state = engine.state
            sheet.tvHeroTitle.text = "Hero Lv ${state.heroLevel} · ${state.activePet.displayName}"
            sheet.tvStatsSummary.text =
                "HP ${stats.maxHp} · ATK ${stats.attack} · DEF ${stats.defense} · Chop ${stats.chopPower} · Mine ${stats.minePower}"
            sheet.tvLifetimeSummary.text =
                "Slain ${state.totalKills} · Trees ${state.totalTreesCut} · Rocks ${state.totalRocksMined} · Built ${state.totalBuildingsBuilt}"

            sheet.petContainer.removeAllViews()
            for (pet in PetType.entries) {
                val unlocked = pet in state.unlockedPets
                val active = state.activePet == pet
                val row = ItemForgeRowBinding.inflate(
                    LayoutInflater.from(this), sheet.petContainer, false
                )
                row.tvSlotName.text = pet.displayName
                row.tvSlotBonus.text =
                    "${pet.roleLabel} · ${pet.damageAtLevel(state.heroLevel)} dmg · +${pet.xpBonusPercent}% XP"
                row.tvSlotCost.text = when {
                    active -> "Active companion"
                    unlocked -> "Ready to equip"
                    else -> "Unlock: ${pet.unlockCost.toSummary()}"
                }
                when {
                    active -> {
                        row.btnUpgradeSlot.text = "Active"
                        row.btnUpgradeSlot.isEnabled = false
                    }
                    unlocked -> {
                        row.btnUpgradeSlot.text = "Equip"
                        row.btnUpgradeSlot.isEnabled = true
                    }
                    else -> {
                        row.btnUpgradeSlot.text = "Unlock"
                        row.btnUpgradeSlot.isEnabled = state.inventory.canAfford(pet.unlockCost)
                    }
                }
                row.btnUpgradeSlot.setOnClickListener {
                    if (engine.selectOrUnlockPet(pet)) {
                        populate()
                    }
                }
                sheet.petContainer.addView(row.root)
            }

            sheet.forgeContainer.removeAllViews()
            for (slot in EquipmentSlot.entries) {
                val curLevel = state.equipmentLevels[slot] ?: 0
                val curTier = EquipmentCatalog.tierInfo(slot, curLevel)
                val nextTier = EquipmentCatalog.nextUpgrade(slot, curLevel)
                val row = ItemForgeRowBinding.inflate(
                    LayoutInflater.from(this), sheet.forgeContainer, false
                )
                row.tvSlotName.text = "${slot.displayName}: ${curTier.materialName}"
                if (nextTier == null) {
                    row.tvSlotBonus.text = "Max forged tier reached!"
                    row.tvSlotCost.text = "Complete"
                    row.btnUpgradeSlot.text = "Max"
                    row.btnUpgradeSlot.isEnabled = false
                } else {
                    val hpExtra = if (nextTier.secondaryHpBonus > 0) " +${nextTier.secondaryHpBonus} HP" else ""
                    row.tvSlotBonus.text =
                        "Next: ${nextTier.materialName} (+${nextTier.powerBonus} ${slot.statLabel}$hpExtra)"
                    row.tvSlotCost.text = nextTier.cost.toSummary()
                    row.btnUpgradeSlot.text = "Forge"
                    row.btnUpgradeSlot.isEnabled = state.inventory.canAfford(nextTier.cost)
                    row.btnUpgradeSlot.setOnClickListener {
                        if (engine.upgradeEquipment(slot)) {
                            populate()
                        }
                    }
                }
                sheet.forgeContainer.addView(row.root)
            }
        }
        populate()
        dialog.show()
    }

    private fun showInstructionsSheet() {
        val dialog = BottomSheetDialog(this, R.style.ThemeOverlay_SkylineRealm_BottomSheet)
        val sheet = SheetHowToPlayBinding.inflate(LayoutInflater.from(this))
        dialog.setContentView(sheet.root)
        sheet.btnCloseHelp.setOnClickListener {
            storage.markInstructionsSeen()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun showBuildingInspector(building: TileBuilding) {
        val dialog = BottomSheetDialog(this, R.style.ThemeOverlay_SkylineRealm_BottomSheet)
        val sheet = SheetBuildingInspectorBinding.inflate(LayoutInflater.from(this))
        dialog.setContentView(sheet.root)

        fun populate() {
            sheet.tvBuildingTitle.text = "${building.type.displayName} · Lv ${building.level}"
            val passive = building.type.passiveResource?.let { res ->
                val amt = building.type.passiveAmountPerLevel * building.level
                " • Produces +$amt ${res.shortLabel}/${building.type.passiveIntervalSec.toInt()}s"
            } ?: ""
            sheet.tvBuildingDesc.text = "${building.type.shortRole}$passive"

            if (building.level >= building.type.maxLevel) {
                sheet.tvUpgradeCost.text = "Maximum level reached"
                sheet.btnUpgradeBuilding.isEnabled = false
                sheet.btnUpgradeBuilding.text = "Max"
            } else {
                val cost = building.type.costForNextLevel(building.level)
                sheet.tvUpgradeCost.text = "Upgrade: ${cost.toSummary()}"
                sheet.btnUpgradeBuilding.isEnabled = engine.state.inventory.canAfford(cost)
                sheet.btnUpgradeBuilding.text = "Upgrade to Lv ${building.level + 1}"
            }

            sheet.btnUpgradeBuilding.setOnClickListener {
                if (engine.upgradeBuilding(building.id)) {
                    populate()
                }
            }

            sheet.btnDemolishBuilding.visibility =
                if (building.type == BuildingType.SKY_DOCK) View.GONE else View.VISIBLE
            sheet.btnDemolishBuilding.setOnClickListener {
                if (engine.demolishBuilding(building.id)) {
                    dialog.dismiss()
                }
            }
        }
        populate()
        dialog.show()
    }

    // --- GameEngine.Listener ---

    override fun onToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onOpenBuilding(building: TileBuilding) {
        showBuildingInspector(building)
    }

    override fun onOpenIslandMap() {
        showIslandsSheet()
    }

    override fun onOpenForge() {
        showHeroForgeSheet()
    }

    override fun onStateChanged() {
        refreshHud()
    }

    override fun onHitHaptic(heavy: Boolean) {
        binding.realmCanvas.performHapticFeedback(
            if (heavy) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
        )
    }

    override fun onIslandChanged(theme: IslandTheme) {
        setBuildMode(null)
        binding.realmCanvas.triggerIslandTransition()
        refreshHud()
        storage.save(engine.state)
    }

    override fun onLevelUp(newLevel: Int) {
        binding.realmCanvas.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        storage.save(engine.state)
    }

    override fun onBuildingPlaced(building: TileBuilding) {
        val selected = selectedBuildType
        if (selected != null && !engine.state.inventory.canAfford(selected.baseCost)) {
            setBuildMode(null)
        }
        storage.save(engine.state)
    }
}
