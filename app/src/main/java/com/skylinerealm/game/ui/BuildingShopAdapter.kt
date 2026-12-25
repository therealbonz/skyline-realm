package com.skylinerealm.game.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.skylinerealm.game.R
import com.skylinerealm.game.databinding.ItemBuildingCardBinding
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.Inventory

class BuildingShopAdapter(
    private val items: List<BuildingType>,
    private val onSelect: (BuildingType) -> Unit
) : RecyclerView.Adapter<BuildingShopAdapter.VH>() {

    var selectedType: BuildingType? = null
    var inventory: Inventory = Inventory()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemBuildingCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val type = items[position]
        val isSelected = selectedType == type
        val affordable = inventory.canAfford(type.baseCost)

        holder.binding.iconView.buildingType = type
        holder.binding.tvName.text = type.displayName
        holder.binding.tvCost.text = type.baseCost.toSummary()
        holder.binding.tvRole.text = type.shortRole

        val bgRes = when {
            isSelected -> R.drawable.bg_shop_card_selected
            !affordable -> R.drawable.bg_shop_card_locked
            else -> R.drawable.bg_shop_card
        }
        holder.binding.cardRoot.setBackgroundResource(bgRes)
        holder.binding.cardRoot.alpha = if (affordable || isSelected) 1f else 0.72f
        holder.binding.cardRoot.setOnClickListener { onSelect(type) }
    }

    override fun getItemCount(): Int = items.size

    class VH(val binding: ItemBuildingCardBinding) : RecyclerView.ViewHolder(binding.root)
}
