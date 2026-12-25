package com.skylinerealm.game.ui

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.TimeOfDay

class BuildingIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var buildingType: BuildingType = BuildingType.COTTAGE
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val unit = minOf(w, h) * 0.52f
        val baseY = h * 0.78f
        IsometricRenderer.drawBuilding(canvas, buildingType, w * 0.5f, baseY, unit, 1, TimeOfDay.DAY, 0.4f)
    }
}
