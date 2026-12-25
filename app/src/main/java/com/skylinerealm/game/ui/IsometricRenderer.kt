package com.skylinerealm.game.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.EquipmentSlot
import com.skylinerealm.game.model.MonsterEntity
import com.skylinerealm.game.model.MonsterType
import com.skylinerealm.game.model.NodeType
import com.skylinerealm.game.model.PetType
import com.skylinerealm.game.model.ResourceNode
import com.skylinerealm.game.model.SwingKind
import com.skylinerealm.game.model.TimeOfDay
import kotlin.math.cos
import kotlin.math.sin

object IsometricRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val tmpRect = RectF()

    fun drawBuilding(
        canvas: Canvas,
        type: BuildingType,
        cx: Float,
        baseY: Float,
        unit: Float,
        level: Int,
        timeOfDay: TimeOfDay,
        t: Float
    ) {
        val isNight = timeOfDay == TimeOfDay.NIGHT
        val isSunset = timeOfDay == TimeOfDay.SUNSET
        val extra = ((level - 1) / 3).coerceIn(0, 3)

        // Contact shadow
        fillPaint.color = if (isNight) Color.argb(95, 5, 10, 22) else Color.argb(55, 22, 38, 28)
        canvas.drawOval(
            cx - unit * 0.72f, baseY - unit * 0.24f,
            cx + unit * 0.76f, baseY + unit * 0.28f,
            fillPaint
        )

        when (type) {
            BuildingType.SKY_DOCK -> drawSkyDock(canvas, cx, baseY, unit, isNight, isSunset, t)
            BuildingType.CAMPFIRE -> drawCampfire(canvas, cx, baseY, unit, isNight, isSunset, t)
            BuildingType.COTTAGE -> drawCottage(canvas, cx, baseY, unit, extra, level, isNight, isSunset, t)
            BuildingType.LUMBER_MILL -> drawLumberMill(canvas, cx, baseY, unit, extra, isNight, isSunset, t)
            BuildingType.QUARRY -> drawQuarry(canvas, cx, baseY, unit, extra, isNight, isSunset, t)
            BuildingType.BLACKSMITH -> drawBlacksmith(canvas, cx, baseY, unit, extra, isNight, isSunset, t)
            BuildingType.WATCHTOWER -> drawWatchtower(canvas, cx, baseY, unit, extra, isNight, isSunset, t)
            BuildingType.HERBALIST -> drawHerbalist(canvas, cx, baseY, unit, extra, isNight, isSunset, t)
            BuildingType.CRYSTAL_SHRINE -> drawCrystalShrine(canvas, cx, baseY, unit, level, isNight, isSunset, t)
        }

        if (level >= 2) {
            val sparkleY = baseY - getVisualHeight(type, extra) * unit - unit * 0.08f
            drawLevelSparkle(canvas, cx, sparkleY, unit * 0.11f, t, level >= 5)
        }
    }

    fun getVisualHeight(type: BuildingType, extra: Int = 0): Float = when (type) {
        BuildingType.SKY_DOCK -> 1.55f
        BuildingType.CAMPFIRE -> 0.55f
        BuildingType.COTTAGE -> 0.92f + extra * 0.12f
        BuildingType.LUMBER_MILL -> 1.08f + extra * 0.1f
        BuildingType.QUARRY -> 1.0f + extra * 0.1f
        BuildingType.BLACKSMITH -> 1.15f + extra * 0.12f
        BuildingType.WATCHTOWER -> 1.85f + extra * 0.22f
        BuildingType.HERBALIST -> 1.0f + extra * 0.12f
        BuildingType.CRYSTAL_SHRINE -> 1.65f
    }

    private fun drawSkyDock(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        // Wooden dock platform
        drawIsoBox(
            canvas, cx, baseY, u * 0.68f, u * 0.34f, u * 0.16f,
            top = tint(0xFFB58657, isNight, isSunset),
            left = tint(0xFF8C623D, isNight, isSunset),
            right = tint(0xFF6B492C, isNight, isSunset)
        )
        // Mooring posts
        drawIsoBox(canvas, cx - u * 0.45f, baseY - u * 0.06f, u * 0.08f, u * 0.04f, u * 0.38f,
            tint(0xFF9C724A, isNight, isSunset), tint(0xFF7D5736, isNight, isSunset), tint(0xFF5D3F26, isNight, isSunset))
        drawIsoBox(canvas, cx + u * 0.45f, baseY - u * 0.06f, u * 0.08f, u * 0.04f, u * 0.38f,
            tint(0xFF9C724A, isNight, isSunset), tint(0xFF7D5736, isNight, isSunset), tint(0xFF5D3F26, isNight, isSunset))

        // Glowing portal arch / lantern sign
        val glowAlpha = if (isNight) 130 else 65
        fillPaint.color = Color.argb(glowAlpha, 57, 204, 224)
        canvas.drawCircle(cx, baseY - u * 0.62f, u * 0.42f, fillPaint)

        // Floating miniature airship beside the dock
        val bob = sin(t * 2.2f) * u * 0.07f
        val sx = cx + u * 0.04f
        val sy = baseY - u * 0.92f + bob

        // Tether rope
        strokePaint.color = tint(0xFFD9C7A7, isNight, isSunset)
        strokePaint.strokeWidth = (u * 0.03f).coerceAtLeast(1.5f)
        canvas.drawLine(cx - u * 0.42f, baseY - u * 0.38f, sx - u * 0.22f, sy + u * 0.24f, strokePaint)

        // Gondola
        drawIsoBox(
            canvas, sx, sy + u * 0.34f, u * 0.26f, u * 0.13f, u * 0.14f,
            top = tint(0xFF8C5A34, isNight, isSunset),
            left = tint(0xFF704626, isNight, isSunset),
            right = tint(0xFF54331A, isNight, isSunset)
        )
        // Balloon envelope
        fillPaint.color = tint(0xFF27A88C, isNight, isSunset)
        tmpRect.set(sx - u * 0.46f, sy - u * 0.28f, sx + u * 0.46f, sy + u * 0.18f)
        canvas.drawOval(tmpRect, fillPaint)
        fillPaint.color = tint(0xFFF5A623, isNight, isSunset)
        tmpRect.set(sx - u * 0.2f, sy - u * 0.28f, sx + u * 0.2f, sy + u * 0.18f)
        canvas.drawOval(tmpRect, fillPaint)
        // Balloon highlight
        fillPaint.color = Color.argb(95, 255, 255, 255)
        canvas.drawOval(sx - u * 0.28f, sy - u * 0.21f, sx + u * 0.1f, sy - u * 0.06f, fillPaint)
    }

    private fun drawCampfire(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        // Warm glow aura
        val pulse = 0.92f + sin(t * 7f) * 0.08f
        fillPaint.color = Color.argb(if (isNight) 135 else 65, 255, 168, 56)
        canvas.drawOval(
            cx - u * 0.85f * pulse, baseY - u * 0.44f * pulse,
            cx + u * 0.85f * pulse, baseY + u * 0.44f * pulse,
            fillPaint
        )
        // Stone ring
        for (i in 0 until 7) {
            val a = i * (Math.PI * 2.0 / 7.0)
            val rx = cx + cos(a).toFloat() * u * 0.28f
            val ry = baseY + sin(a).toFloat() * u * 0.13f
            fillPaint.color = tint(if (i % 2 == 0) 0xFF9EA8B3 else 0xFF7D8794, isNight, isSunset)
            canvas.drawCircle(rx, ry, u * 0.085f, fillPaint)
        }
        // Crossed logs
        strokePaint.color = tint(0xFF6B4226, isNight, isSunset)
        strokePaint.strokeWidth = u * 0.09f
        canvas.drawLine(cx - u * 0.2f, baseY + u * 0.05f, cx + u * 0.2f, baseY - u * 0.08f, strokePaint)
        canvas.drawLine(cx - u * 0.18f, baseY - u * 0.08f, cx + u * 0.2f, baseY + u * 0.05f, strokePaint)
        // Flickering flames
        val fh = u * (0.34f + sin(t * 11f) * 0.06f)
        fillPaint.color = Color.parseColor("#FF7A2F")
        path.reset()
        path.moveTo(cx - u * 0.16f, baseY)
        path.quadTo(cx - u * 0.1f, baseY - fh * 0.9f, cx, baseY - fh)
        path.quadTo(cx + u * 0.12f, baseY - fh * 0.8f, cx + u * 0.16f, baseY)
        path.close()
        canvas.drawPath(path, fillPaint)

        fillPaint.color = Color.parseColor("#FFE066")
        path.reset()
        path.moveTo(cx - u * 0.09f, baseY - u * 0.02f)
        path.quadTo(cx, baseY - fh * 0.72f, cx + u * 0.09f, baseY - u * 0.02f)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawCottage(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        extra: Int, level: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        val h = u * (0.44f + extra * 0.12f)
        val w = u * 0.56f
        val d = u * 0.28f
        drawIsoDiamond(canvas, cx, baseY, w * 1.18f, d * 1.18f, tint(0xFFBACBA1, isNight, isSunset))
        drawIsoBox(
            canvas, cx, baseY, w, d, h,
            top = tint(0xFFF6EFE2, isNight, isSunset),
            left = tint(0xFFF3E6D1, isNight, isSunset),
            right = tint(0xFFDCCAB0, isNight, isSunset)
        )
        drawPitchedRoof(
            canvas, cx, baseY - h, w * 1.08f, d * 1.08f, u * 0.34f,
            tint(if (level >= 4) 0xFFC85432 else 0xFFD96B43, isNight, isSunset),
            tint(if (level >= 4) 0xFF9F3E24 else 0xFFB85233, isNight, isSunset)
        )
        // Chimney smoke
        drawIsoBox(
            canvas, cx - w * 0.32f, baseY - h - u * 0.16f, u * 0.11f, u * 0.055f, u * 0.22f,
            tint(0xFF7B6356, isNight, isSunset), tint(0xFF634D42, isNight, isSunset), tint(0xFF4B3A32, isNight, isSunset)
        )
        drawSmoke(canvas, cx - w * 0.32f, baseY - h - u * 0.42f, u, t)
        // Door + warm windows
        val winColor = if (isNight) 0xFFFFDA6B else if (isSunset) 0xFFFFCC80 else 0xFF6FA8DC
        fillPaint.color = winColor.toInt()
        canvas.drawRect(cx + w * 0.24f, baseY - h * 0.6f, cx + w * 0.48f, baseY - h * 0.35f, fillPaint)
        fillPaint.color = tint(0xFF6B4423, isNight, isSunset)
        canvas.drawRect(cx - w * 0.36f, baseY - h * 0.42f, cx - w * 0.14f, baseY + u * 0.08f, fillPaint)
    }

    private fun drawLumberMill(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        extra: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        val h = u * (0.48f + extra * 0.1f)
        val w = u * 0.58f
        val d = u * 0.29f
        drawIsoBox(
            canvas, cx, baseY, w, d, h,
            top = tint(0xFFBD8E5A, isNight, isSunset),
            left = tint(0xFF9C6D3F, isNight, isSunset),
            right = tint(0xFF78512D, isNight, isSunset)
        )
        drawPitchedRoof(
            canvas, cx, baseY - h, w * 1.1f, d * 1.1f, u * 0.32f,
            tint(0xFF4E8C5C, isNight, isSunset),
            tint(0xFF396B44, isNight, isSunset)
        )
        // Log stack
        for (i in 0..2) {
            fillPaint.color = tint(0xFF6B4226, isNight, isSunset)
            canvas.drawCircle(cx - u * 0.38f + i * u * 0.13f, baseY + u * 0.14f, u * 0.07f, fillPaint)
            fillPaint.color = tint(0xFFD9B282, isNight, isSunset)
            canvas.drawCircle(cx - u * 0.38f + i * u * 0.13f, baseY + u * 0.14f, u * 0.036f, fillPaint)
        }
        // Spinning saw wheel
        val sx = cx + w * 0.56f
        val sy = baseY - h * 0.45f
        canvas.save()
        canvas.translate(sx, sy)
        canvas.rotate(t * 95f)
        fillPaint.color = tint(0xFFD8DEE6, isNight, isSunset)
        canvas.drawCircle(0f, 0f, u * 0.2f, fillPaint)
        strokePaint.color = tint(0xFF6B7785, isNight, isSunset)
        strokePaint.strokeWidth = (u * 0.035f).coerceAtLeast(1.2f)
        canvas.drawLine(-u * 0.16f, 0f, u * 0.16f, 0f, strokePaint)
        canvas.drawLine(0f, -u * 0.16f, 0f, u * 0.16f, strokePaint)
        canvas.restore()
    }

    private fun drawQuarry(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        extra: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        val h = u * (0.42f + extra * 0.1f)
        drawIsoDiamond(canvas, cx, baseY, u * 0.68f, u * 0.34f, tint(0xFF6F7B88, isNight, isSunset))
        // Stone blocks
        drawIsoBox(
            canvas, cx - u * 0.12f, baseY - u * 0.02f, u * 0.42f, u * 0.22f, h,
            top = tint(0xFFB5BEC8, isNight, isSunset),
            left = tint(0xFF939DA8, isNight, isSunset),
            right = tint(0xFF707985, isNight, isSunset)
        )
        // Little crane beam
        strokePaint.color = tint(0xFF9C7247, isNight, isSunset)
        strokePaint.strokeWidth = u * 0.07f
        canvas.drawLine(cx + u * 0.28f, baseY, cx + u * 0.28f, baseY - u * 0.85f, strokePaint)
        val sway = sin(t * 2.1f) * u * 0.08f
        canvas.drawLine(cx + u * 0.28f, baseY - u * 0.82f, cx - u * 0.2f + sway, baseY - u * 0.72f, strokePaint)
        strokePaint.color = tint(0xFFE2E8F0, isNight, isSunset)
        strokePaint.strokeWidth = (u * 0.025f).coerceAtLeast(1f)
        canvas.drawLine(cx - u * 0.15f + sway, baseY - u * 0.72f, cx - u * 0.15f + sway, baseY - u * 0.45f, strokePaint)
        fillPaint.color = tint(0xFF74A9D8, isNight, isSunset)
        canvas.drawRect(
            cx - u * 0.24f + sway, baseY - u * 0.45f,
            cx - u * 0.06f + sway, baseY - u * 0.3f,
            fillPaint
        )
    }

    private fun drawBlacksmith(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        extra: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        val h = u * (0.5f + extra * 0.12f)
        val w = u * 0.6f
        val d = u * 0.3f
        drawIsoBox(
            canvas, cx, baseY, w, d, h,
            top = tint(0xFF7B8591, isNight, isSunset),
            left = tint(0xFF636C78, isNight, isSunset),
            right = tint(0xFF49505C, isNight, isSunset)
        )
        drawPitchedRoof(
            canvas, cx, baseY - h, w * 1.08f, d * 1.08f, u * 0.3f,
            tint(0xFF3E4B5C, isNight, isSunset),
            tint(0xFF283240, isNight, isSunset)
        )
        // Tall furnace chimney
        drawIsoBox(
            canvas, cx + u * 0.28f, baseY - h - u * 0.14f, u * 0.16f, u * 0.08f, u * 0.36f,
            tint(0xFF4A5059, isNight, isSunset), tint(0xFF3B414A, isNight, isSunset), tint(0xFF2B3038, isNight, isSunset)
        )
        // Glowing forge hearth
        val fPulse = 0.85f + sin(t * 9f) * 0.15f
        fillPaint.color = Color.argb((220 * fPulse).toInt(), 255, 130, 45)
        canvas.drawRoundRect(
            cx - u * 0.38f, baseY - h * 0.45f,
            cx - u * 0.08f, baseY + u * 0.05f,
            u * 0.06f, u * 0.06f,
            fillPaint
        )
        // Little dark anvil outside
        fillPaint.color = Color.parseColor("#2E3440")
        canvas.drawRect(cx + u * 0.12f, baseY + u * 0.02f, cx + u * 0.34f, baseY + u * 0.14f, fillPaint)
    }

    private fun drawWatchtower(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        extra: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        val h = u * (1.02f + extra * 0.2f)
        // Stone tower shaft
        drawIsoBox(
            canvas, cx, baseY, u * 0.38f, u * 0.19f, h,
            top = tint(0xFFD9CFC0, isNight, isSunset),
            left = tint(0xFFC4B9A9, isNight, isSunset),
            right = tint(0xFF9C9182, isNight, isSunset)
        )
        // Battlement parapet
        drawIsoBox(
            canvas, cx, baseY - h, u * 0.5f, u * 0.25f, u * 0.22f,
            top = tint(0xFFB5A694, isNight, isSunset),
            left = tint(0xFF9E8F7E, isNight, isSunset),
            right = tint(0xFF7B6F61, isNight, isSunset)
        )
        // Teal cone roof
        val roofBase = baseY - h - u * 0.22f
        val roofTop = roofBase - u * 0.45f
        fillPaint.color = tint(0xFF27A88C, isNight, isSunset)
        path.reset()
        path.moveTo(cx, roofTop)
        path.lineTo(cx - u * 0.48f, roofBase)
        path.lineTo(cx, roofBase + u * 0.18f)
        path.close()
        canvas.drawPath(path, fillPaint)
        fillPaint.color = tint(0xFF1A7B66, isNight, isSunset)
        path.reset()
        path.moveTo(cx, roofTop)
        path.lineTo(cx + u * 0.48f, roofBase)
        path.lineTo(cx, roofBase + u * 0.18f)
        path.close()
        canvas.drawPath(path, fillPaint)
        // Pennant flag
        val wave = sin(t * 5f) * u * 0.05f
        fillPaint.color = Color.parseColor("#F5A623")
        path.reset()
        path.moveTo(cx, roofTop - u * 0.16f)
        path.lineTo(cx + u * 0.28f, roofTop - u * 0.1f + wave)
        path.lineTo(cx, roofTop - u * 0.02f)
        path.close()
        canvas.drawPath(path, fillPaint)
        // Glowing beacon slit
        fillPaint.color = if (isNight) 0xFFFFD666.toInt() else 0xFF39C0D4.toInt()
        canvas.drawRect(cx - u * 0.05f, baseY - h * 0.65f, cx + u * 0.05f, baseY - h * 0.42f, fillPaint)
    }

    private fun drawHerbalist(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        extra: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        val h = u * (0.44f + extra * 0.1f)
        drawIsoDiamond(canvas, cx, baseY, u * 0.68f, u * 0.34f, tint(0xFF88C478, isNight, isSunset))
        drawIsoBox(
            canvas, cx, baseY, u * 0.52f, u * 0.26f, h,
            top = tint(0xFFEAF5EB, isNight, isSunset),
            left = tint(0xFFD5EBD8, isNight, isSunset),
            right = tint(0xFFB3CFB7, isNight, isSunset)
        )
        drawPitchedRoof(
            canvas, cx, baseY - h, u * 0.58f, u * 0.29f, u * 0.34f,
            tint(0xFF3EB593, isNight, isSunset),
            tint(0xFF28856B, isNight, isSunset)
        )
        // Blooming flower beds
        val sway = sin(t * 2.5f) * u * 0.02f
        val petalColors = intArrayOf(0xFFE84F6B.toInt(), 0xFFFFC1D6.toInt(), 0xFFFFE57F.toInt())
        for (i in 0..2) {
            fillPaint.color = petalColors[i]
            canvas.drawCircle(cx - u * 0.3f + i * u * 0.24f + sway, baseY + u * 0.14f, u * 0.065f, fillPaint)
        }
    }

    private fun drawCrystalShrine(
        canvas: Canvas, cx: Float, baseY: Float, u: Float,
        level: Int, isNight: Boolean, isSunset: Boolean, t: Float
    ) {
        // Radiant ground halo
        val pulse = 0.9f + sin(t * 3.5f) * 0.1f
        fillPaint.color = Color.argb(if (isNight) 130 else 65, 57, 210, 232)
        canvas.drawOval(
            cx - u * 0.72f * pulse, baseY - u * 0.34f * pulse,
            cx + u * 0.72f * pulse, baseY + u * 0.34f * pulse,
            fillPaint
        )
        // Marble dais
        drawIsoBox(
            canvas, cx, baseY, u * 0.52f, u * 0.26f, u * 0.22f,
            top = tint(0xFFF0F4FA, isNight, isSunset),
            left = tint(0xFFD5DFEB, isNight, isSunset),
            right = tint(0xFFAEBBD0, isNight, isSunset)
        )
        // Levitating crystal
        val bob = sin(t * 3.1f) * u * 0.09f
        val cy = baseY - u * 0.88f + bob
        val cw = u * (0.24f + (level.coerceAtMost(6) - 1) * 0.02f)
        val ch = u * 0.52f

        fillPaint.color = Color.parseColor("#55E6FA")
        path.reset()
        path.moveTo(cx, cy - ch * 0.65f)
        path.lineTo(cx - cw, cy)
        path.lineTo(cx, cy + ch * 0.5f)
        path.close()
        canvas.drawPath(path, fillPaint)

        fillPaint.color = Color.parseColor("#1D97B8")
        path.reset()
        path.moveTo(cx, cy - ch * 0.65f)
        path.lineTo(cx + cw, cy)
        path.lineTo(cx, cy + ch * 0.5f)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    fun drawResourceNode(
        canvas: Canvas,
        node: ResourceNode,
        cx: Float,
        baseY: Float,
        u: Float,
        timeOfDay: TimeOfDay,
        t: Float
    ) {
        val isNight = timeOfDay == TimeOfDay.NIGHT
        val isSunset = timeOfDay == TimeOfDay.SUNSET

        if (node.isDepleted) {
            // Subtle stump / rubble while regrowing
            if (node.type.isTree) {
                fillPaint.color = tint(node.type.trunkColor, isNight, isSunset)
                canvas.drawOval(cx - u * 0.16f, baseY - u * 0.08f, cx + u * 0.16f, baseY + u * 0.08f, fillPaint)
                fillPaint.color = tint(0xFFD9B282, isNight, isSunset)
                canvas.drawOval(cx - u * 0.11f, baseY - u * 0.09f, cx + u * 0.11f, baseY + u * 0.02f, fillPaint)
            } else if (node.type.isRock) {
                fillPaint.color = tint(node.type.trunkColor, isNight, isSunset)
                canvas.drawCircle(cx - u * 0.1f, baseY + u * 0.02f, u * 0.06f, fillPaint)
                canvas.drawCircle(cx + u * 0.08f, baseY, u * 0.05f, fillPaint)
            }
            return
        }

        val shake = if (node.shakeTimer > 0f) sin(t * 48f) * u * 0.09f * (node.shakeTimer / 0.26f) else 0f
        val x = cx + shake

        // Soft shadow
        fillPaint.color = Color.argb(if (isNight) 80 else 48, 20, 34, 24)
        canvas.drawOval(cx - u * 0.44f, baseY - u * 0.16f, cx + u * 0.44f, baseY + u * 0.18f, fillPaint)

        when (node.type) {
            NodeType.OAK_TREE, NodeType.SAKURA_TREE, NodeType.ANCIENT_TREE -> {
                val scale = if (node.type == NodeType.ANCIENT_TREE) 1.18f else 1.0f
                drawIsoBox(
                    canvas, x, baseY, u * 0.12f * scale, u * 0.06f * scale, u * 0.46f * scale,
                    tint(node.type.trunkColor, isNight, isSunset),
                    tint(node.type.trunkColor, isNight, isSunset),
                    darken(tint(node.type.trunkColor, isNight, isSunset), 0.8f)
                )
                val sway = sin(t * 1.9f + node.id) * u * 0.025f
                val fColor = flashColor(tint(node.type.foliageColor, isNight, isSunset), node.hitFlash)
                val hColor = flashColor(tint(node.type.foliageHighlight, isNight, isSunset), node.hitFlash)
                fillPaint.color = fColor
                canvas.drawCircle(x - u * 0.2f * scale + sway, baseY - u * 0.56f * scale, u * 0.28f * scale, fillPaint)
                canvas.drawCircle(x + u * 0.2f * scale + sway, baseY - u * 0.58f * scale, u * 0.26f * scale, fillPaint)
                canvas.drawCircle(x + sway, baseY - u * 0.78f * scale, u * 0.34f * scale, fillPaint)
                fillPaint.color = hColor
                canvas.drawCircle(x - u * 0.09f * scale + sway, baseY - u * 0.86f * scale, u * 0.18f * scale, fillPaint)
            }
            NodeType.PALM_TREE -> {
                val sway = sin(t * 2.2f + node.id) * u * 0.04f
                strokePaint.color = tint(node.type.trunkColor, isNight, isSunset)
                strokePaint.strokeWidth = u * 0.14f
                path.reset()
                path.moveTo(x, baseY)
                path.quadTo(x + u * 0.18f, baseY - u * 0.46f, x + u * 0.04f + sway, baseY - u * 0.86f)
                canvas.drawPath(path, strokePaint)
                val topX = x + u * 0.04f + sway
                val topY = baseY - u * 0.86f
                fillPaint.color = flashColor(tint(node.type.foliageColor, isNight, isSunset), node.hitFlash)
                for (i in 0..4) {
                    val ang = i * 1.25f - 0.5f
                    val lx = topX + cos(ang) * u * 0.36f
                    val ly = topY + sin(ang) * u * 0.18f + u * 0.08f
                    canvas.drawOval(
                        minOf(topX, lx) - u * 0.08f, minOf(topY, ly) - u * 0.06f,
                        maxOf(topX, lx) + u * 0.08f, maxOf(topY, ly) + u * 0.08f,
                        fillPaint
                    )
                }
            }
            NodeType.PINE_TREE -> {
                drawIsoBox(
                    canvas, x, baseY, u * 0.1f, u * 0.05f, u * 0.28f,
                    tint(node.type.trunkColor, isNight, isSunset),
                    tint(node.type.trunkColor, isNight, isSunset),
                    darken(tint(node.type.trunkColor, isNight, isSunset), 0.78f)
                )
                val main = flashColor(tint(node.type.foliageColor, isNight, isSunset), node.hitFlash)
                val hi = flashColor(tint(node.type.foliageHighlight, isNight, isSunset), node.hitFlash)
                for (tier in 0..2) {
                    val ty = baseY - u * (0.28f + tier * 0.26f)
                    val tw = u * (0.44f - tier * 0.09f)
                    val th = u * 0.42f
                    fillPaint.color = if (tier == 2) hi else main
                    path.reset()
                    path.moveTo(x, ty - th)
                    path.lineTo(x - tw, ty)
                    path.lineTo(x + tw, ty)
                    path.close()
                    canvas.drawPath(path, fillPaint)
                }
                // Snow cap tip
                fillPaint.color = Color.parseColor("#EEF6FF")
                path.reset()
                path.moveTo(x, baseY - u * 1.22f)
                path.lineTo(x - u * 0.11f, baseY - u * 1.0f)
                path.lineTo(x + u * 0.11f, baseY - u * 1.0f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
            NodeType.STONE_ROCK, NodeType.IRON_VEIN -> {
                val baseC = flashColor(tint(node.type.trunkColor, isNight, isSunset), node.hitFlash)
                val midC = flashColor(tint(node.type.foliageColor, isNight, isSunset), node.hitFlash)
                val hiC = flashColor(tint(node.type.foliageHighlight, isNight, isSunset), node.hitFlash)
                fillPaint.color = baseC
                path.reset()
                path.moveTo(x - u * 0.42f, baseY + u * 0.02f)
                path.lineTo(x - u * 0.3f, baseY - u * 0.36f)
                path.lineTo(x + u * 0.08f, baseY - u * 0.46f)
                path.lineTo(x + u * 0.4f, baseY - u * 0.16f)
                path.lineTo(x + u * 0.36f, baseY + u * 0.1f)
                path.lineTo(x - u * 0.12f, baseY + u * 0.14f)
                path.close()
                canvas.drawPath(path, fillPaint)

                fillPaint.color = midC
                path.reset()
                path.moveTo(x - u * 0.3f, baseY - u * 0.36f)
                path.lineTo(x + u * 0.08f, baseY - u * 0.46f)
                path.lineTo(x + u * 0.16f, baseY - u * 0.06f)
                path.lineTo(x - u * 0.24f, baseY - u * 0.02f)
                path.close()
                canvas.drawPath(path, fillPaint)

                if (node.type == NodeType.IRON_VEIN) {
                    fillPaint.color = hiC
                    canvas.drawCircle(x - u * 0.08f, baseY - u * 0.2f, u * 0.07f, fillPaint)
                    canvas.drawCircle(x + u * 0.14f, baseY - u * 0.1f, u * 0.055f, fillPaint)
                    canvas.drawCircle(x + u * 0.04f, baseY - u * 0.31f, u * 0.05f, fillPaint)
                }
            }
            NodeType.CRYSTAL_NODE, NodeType.OBSIDIAN_NODE -> {
                val c1 = flashColor(tint(node.type.foliageColor, isNight, isSunset), node.hitFlash)
                val c2 = flashColor(tint(node.type.foliageHighlight, isNight, isSunset), node.hitFlash)
                // Glow
                fillPaint.color = if (node.type == NodeType.OBSIDIAN_NODE) {
                    Color.argb(80, 255, 122, 61)
                } else {
                    Color.argb(80, 80, 230, 255)
                }
                canvas.drawCircle(x, baseY - u * 0.35f, u * 0.48f, fillPaint)
                // Main spire
                drawCrystalSpire(canvas, x, baseY + u * 0.05f, u * 0.22f, u * 0.82f, c1, c2)
                drawCrystalSpire(canvas, x - u * 0.22f, baseY + u * 0.08f, u * 0.14f, u * 0.52f, c1, c2)
                drawCrystalSpire(canvas, x + u * 0.22f, baseY + u * 0.06f, u * 0.13f, u * 0.46f, c1, c2)
            }
            NodeType.BERRY_BUSH -> {
                fillPaint.color = flashColor(tint(node.type.foliageColor, isNight, isSunset), node.hitFlash)
                canvas.drawCircle(x - u * 0.16f, baseY - u * 0.12f, u * 0.22f, fillPaint)
                canvas.drawCircle(x + u * 0.16f, baseY - u * 0.12f, u * 0.2f, fillPaint)
                canvas.drawCircle(x, baseY - u * 0.24f, u * 0.24f, fillPaint)
                fillPaint.color = node.type.foliageHighlight.toInt()
                canvas.drawCircle(x - u * 0.12f, baseY - u * 0.24f, u * 0.06f, fillPaint)
                canvas.drawCircle(x + u * 0.1f, baseY - u * 0.18f, u * 0.06f, fillPaint)
                canvas.drawCircle(x - u * 0.02f, baseY - u * 0.09f, u * 0.055f, fillPaint)
            }
        }

        // HP bar if damaged
        if (node.hp < node.type.maxHp) {
            drawMiniBar(
                canvas, cx, baseY - u * 1.15f, u * 0.68f, u * 0.1f,
                node.hp.toFloat() / node.type.maxHp,
                0xFFF5A623.toInt()
            )
        }
    }

    fun drawMonster(
        canvas: Canvas,
        m: MonsterEntity,
        cx: Float,
        baseY: Float,
        u: Float,
        timeOfDay: TimeOfDay
    ) {
        val isNight = timeOfDay == TimeOfDay.NIGHT
        val sc = m.type.visualScale
        val hop = kotlin.math.abs(sin(m.hopPhase)) * u * (if (m.type.isBoss) 0.07f else 0.14f)
        val y = baseY - hop

        // Shadow
        fillPaint.color = Color.argb(if (isNight) 95 else 60, 15, 22, 28)
        val sw = u * 0.36f * sc * (1f - hop / (u * 0.9f))
        canvas.drawOval(cx - sw, baseY - u * 0.12f, cx + sw, baseY + u * 0.14f, fillPaint)

        // Boss ring
        if (m.type.isBoss) {
            strokePaint.color = Color.argb(170, 255, 130, 50)
            strokePaint.strokeWidth = (u * 0.06f).coerceAtLeast(2f)
            canvas.drawOval(cx - u * 0.56f, baseY - u * 0.24f, cx + u * 0.56f, baseY + u * 0.24f, strokePaint)
        }

        val body = flashColor(m.type.bodyColor.toInt(), m.hitFlash)
        val accent = flashColor(m.type.accentColor.toInt(), m.hitFlash)
        val eyeDir = if (m.facingRight) u * 0.05f else -u * 0.05f

        when (m.type) {
            MonsterType.SLIME, MonsterType.SPRITE, MonsterType.WISP -> {
                fillPaint.color = body
                canvas.drawOval(
                    cx - u * 0.32f * sc, y - u * 0.46f * sc,
                    cx + u * 0.32f * sc, y + u * 0.05f,
                    fillPaint
                )
                fillPaint.color = accent
                canvas.drawOval(
                    cx - u * 0.16f * sc, y - u * 0.38f * sc,
                    cx + u * 0.08f * sc, y - u * 0.22f * sc,
                    fillPaint
                )
                drawEyes(canvas, cx + eyeDir, y - u * 0.22f * sc, u * 0.08f * sc)
            }
            MonsterType.CRAB -> {
                fillPaint.color = body
                canvas.drawOval(
                    cx - u * 0.36f * sc, y - u * 0.38f * sc,
                    cx + u * 0.36f * sc, y - u * 0.02f,
                    fillPaint
                )
                fillPaint.color = accent
                canvas.drawCircle(cx - u * 0.38f * sc, y - u * 0.2f * sc, u * 0.11f * sc, fillPaint)
                canvas.drawCircle(cx + u * 0.38f * sc, y - u * 0.2f * sc, u * 0.11f * sc, fillPaint)
                drawEyes(canvas, cx + eyeDir, y - u * 0.25f * sc, u * 0.07f * sc)
            }
            MonsterType.GOLEM, MonsterType.YETI -> {
                // Big bulky torso
                drawIsoBox(
                    canvas, cx, y, u * 0.38f * sc, u * 0.19f * sc, u * 0.56f * sc,
                    accent, body, darken(body, 0.78f)
                )
                // Head
                fillPaint.color = body
                canvas.drawCircle(cx, y - u * 0.62f * sc, u * 0.2f * sc, fillPaint)
                // Glowing eyes
                fillPaint.color = if (m.type == MonsterType.GOLEM) 0xFFFFAE33.toInt() else 0xFF1B2A3D.toInt()
                canvas.drawCircle(cx - u * 0.07f + eyeDir, y - u * 0.62f * sc, u * 0.045f * sc, fillPaint)
                canvas.drawCircle(cx + u * 0.07f + eyeDir, y - u * 0.62f * sc, u * 0.045f * sc, fillPaint)
            }
            else -> {
                // Goblin, Raider, Oni, Imp humanoid silhouettes
                fillPaint.color = body
                canvas.drawRoundRect(
                    cx - u * 0.24f * sc, y - u * 0.44f * sc,
                    cx + u * 0.24f * sc, y + u * 0.02f,
                    u * 0.12f, u * 0.12f,
                    fillPaint
                )
                canvas.drawCircle(cx, y - u * 0.56f * sc, u * 0.2f * sc, fillPaint)
                // Horns / hat accent
                fillPaint.color = accent
                path.reset()
                path.moveTo(cx - u * 0.16f * sc, y - u * 0.68f * sc)
                path.lineTo(cx - u * 0.24f * sc, y - u * 0.9f * sc)
                path.lineTo(cx - u * 0.04f * sc, y - u * 0.72f * sc)
                path.close()
                canvas.drawPath(path, fillPaint)
                path.reset()
                path.moveTo(cx + u * 0.16f * sc, y - u * 0.68f * sc)
                path.lineTo(cx + u * 0.24f * sc, y - u * 0.9f * sc)
                path.lineTo(cx + u * 0.04f * sc, y - u * 0.72f * sc)
                path.close()
                canvas.drawPath(path, fillPaint)
                drawEyes(canvas, cx + eyeDir, y - u * 0.56f * sc, u * 0.07f * sc)
            }
        }

        // HP bar
        if (m.hp < m.type.maxHp || m.aggroed || m.type.isBoss) {
            drawMiniBar(
                canvas, cx, y - u * (0.98f * sc), u * (0.72f * sc), u * 0.11f,
                m.hp.toFloat() / m.type.maxHp,
                if (m.type.isBoss) 0xFFFF8C2B.toInt() else 0xFFE05252.toInt()
            )
        }
    }

    fun drawHero(
        canvas: Canvas,
        cx: Float,
        baseY: Float,
        u: Float,
        facingRight: Boolean,
        walkPhase: Float,
        moving: Boolean,
        swingTimer: Float,
        swingKind: SwingKind,
        hitFlash: Float,
        equipmentLevels: Map<EquipmentSlot, Int>,
        t: Float
    ) {
        val bob = if (moving) kotlin.math.abs(sin(walkPhase)) * u * 0.11f else sin(t * 2.8f) * u * 0.025f
        val y = baseY - bob
        val dir = if (facingRight) 1f else -1f

        // Ground shadow + subtle hero selection ring
        fillPaint.color = Color.argb(65, 16, 30, 36)
        canvas.drawOval(cx - u * 0.34f, baseY - u * 0.12f, cx + u * 0.34f, baseY + u * 0.14f, fillPaint)
        strokePaint.color = Color.argb(115, 255, 255, 255)
        strokePaint.strokeWidth = (u * 0.04f).coerceAtLeast(1.5f)
        canvas.drawOval(cx - u * 0.38f, baseY - u * 0.15f, cx + u * 0.38f, baseY + u * 0.16f, strokePaint)

        // Fluttering amber cape behind hero
        val capeFlutter = sin(t * 7f + (if (moving) walkPhase else 0f)) * u * 0.07f
        fillPaint.color = flashColor(0xFFF5A623.toInt(), hitFlash)
        path.reset()
        path.moveTo(cx - dir * u * 0.1f, y - u * 0.56f)
        path.lineTo(cx - dir * u * 0.36f, y - u * 0.16f + capeFlutter)
        path.lineTo(cx - dir * u * 0.14f, y - u * 0.08f)
        path.close()
        canvas.drawPath(path, fillPaint)

        // Armor color from forged tier
        val armorTier = equipmentLevels[EquipmentSlot.ARMOR] ?: 0
        val tunicColor = when (armorTier) {
            0 -> 0xFF27A88C.toInt()
            1 -> 0xFF5D768E.toInt()
            2 -> 0xFF3E6FA8.toInt()
            3 -> 0xFF23B8CC.toInt()
            else -> 0xFFD95A36.toInt()
        }

        // Boots
        val legSwing = if (moving) sin(walkPhase) * u * 0.08f else 0f
        fillPaint.color = 0xFF4A3525.toInt()
        canvas.drawCircle(cx - u * 0.1f + legSwing, y - u * 0.04f, u * 0.085f, fillPaint)
        canvas.drawCircle(cx + u * 0.1f - legSwing, y - u * 0.04f, u * 0.085f, fillPaint)

        // Body tunic
        fillPaint.color = flashColor(tunicColor, hitFlash)
        canvas.drawRoundRect(
            cx - u * 0.22f, y - u * 0.56f,
            cx + u * 0.22f, y - u * 0.08f,
            u * 0.12f, u * 0.12f,
            fillPaint
        )

        // Head
        fillPaint.color = flashColor(0xFFFFDFC4.toInt(), hitFlash)
        canvas.drawCircle(cx, y - u * 0.72f, u * 0.2f, fillPaint)

        // Adventurer hair / hood
        fillPaint.color = 0xFF3B2C22.toInt()
        canvas.drawArc(
            cx - u * 0.21f, y - u * 0.94f,
            cx + u * 0.21f, y - u * 0.52f,
            180f, 180f, true, fillPaint
        )
        // Bandana / visor accent
        fillPaint.color = 0xFFF5A623.toInt()
        canvas.drawRect(cx - u * 0.2f, y - u * 0.78f, cx + u * 0.2f, y - u * 0.71f, fillPaint)

        // Eyes
        fillPaint.color = 0xFF1C2633.toInt()
        canvas.drawCircle(cx + dir * u * 0.07f, y - u * 0.67f, u * 0.036f, fillPaint)

        // Tool/weapon in hand + swing arc!
        val slotForColor = when (swingKind) {
            SwingKind.AXE -> EquipmentSlot.AXE
            SwingKind.PICKAXE -> EquipmentSlot.PICKAXE
            else -> EquipmentSlot.SWORD
        }
        val toolColor = when (equipmentLevels[slotForColor] ?: 0) {
            0 -> 0xFFB58657.toInt()
            1 -> 0xFFB0BAC6.toInt()
            2 -> 0xFF8EB8E5.toInt()
            3 -> 0xFF5CF2FF.toInt()
            else -> 0xFFFF9838.toInt()
        }

        val handX = cx + dir * u * 0.24f
        val handY = y - u * 0.38f
        val swingProgress = if (swingTimer > 0f) 1f - (swingTimer / 0.28f) else -1f
        val angleDeg = if (swingProgress >= 0f) {
            dir * (-65f + swingProgress * 155f)
        } else {
            dir * (-18f)
        }

        canvas.save()
        canvas.translate(handX, handY)
        canvas.rotate(angleDeg)
        strokePaint.color = 0xFF6B4226.toInt()
        strokePaint.strokeWidth = (u * 0.065f).coerceAtLeast(2f)
        canvas.drawLine(0f, 0f, 0f, -u * 0.42f, strokePaint)

        fillPaint.color = toolColor
        when (swingKind) {
            SwingKind.AXE -> {
                canvas.drawRect(-u * 0.04f, -u * 0.46f, dir * u * 0.22f, -u * 0.28f, fillPaint)
            }
            SwingKind.PICKAXE -> {
                strokePaint.color = toolColor
                strokePaint.strokeWidth = (u * 0.075f).coerceAtLeast(2.2f)
                canvas.drawLine(-u * 0.22f, -u * 0.38f, u * 0.22f, -u * 0.38f, strokePaint)
            }
            else -> {
                path.reset()
                path.moveTo(-u * 0.05f, -u * 0.14f)
                path.lineTo(0f, -u * 0.56f)
                path.lineTo(u * 0.05f, -u * 0.14f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
        }
        canvas.restore()

        // Slash swoosh arc
        if (swingProgress in 0f..0.8f) {
            strokePaint.color = Color.argb(((1f - swingProgress) * 210).toInt(), 255, 255, 255)
            strokePaint.strokeWidth = (u * 0.09f).coerceAtLeast(2.5f)
            tmpRect.set(cx - u * 0.65f, y - u * 0.9f, cx + u * 0.65f, y + u * 0.1f)
            canvas.drawArc(tmpRect, if (facingRight) -65f else 135f, 110f, false, strokePaint)
        }
    }

    fun drawPet(
        canvas: Canvas,
        pet: PetType,
        cx: Float,
        baseY: Float,
        u: Float,
        facingRight: Boolean,
        hopPhase: Float,
        moving: Boolean,
        lungeTimer: Float,
        t: Float,
        petLevel: Int = 1
    ) {
        val dir = if (facingRight) 1f else -1f
        val bodyC = pet.bodyColor.toInt()
        val accentC = pet.accentColor.toInt()
        val lungeBoost = if (lungeTimer > 0f) sin((lungeTimer / 0.24f) * Math.PI.toFloat()) * u * 0.16f else 0f

        // Ground shadow & subtle upgrade aura ring for leveled pets
        fillPaint.color = Color.argb(58, 16, 28, 34)
        canvas.drawOval(cx - u * 0.24f, baseY - u * 0.09f, cx + u * 0.24f, baseY + u * 0.1f, fillPaint)
        if (petLevel >= 3) {
            strokePaint.color = if (petLevel >= 5) Color.argb(175, 255, 209, 92) else Color.argb(135, 124, 240, 255)
            strokePaint.strokeWidth = (u * 0.04f).coerceAtLeast(1.5f)
            canvas.drawOval(cx - u * 0.3f, baseY - u * 0.12f, cx + u * 0.3f, baseY + u * 0.13f, strokePaint)
        }

        if (pet == PetType.CRYSTAL_OWL) {
            // Hovering owl with flapping wings & sparkle halo
            val hover = u * 0.34f + sin(hopPhase) * u * 0.1f + lungeBoost
            val y = baseY - hover
            fillPaint.color = Color.argb(72, 92, 242, 255)
            canvas.drawCircle(cx, y - u * 0.1f, u * 0.36f, fillPaint)

            val flap = sin(t * 14f) * u * 0.14f
            // Wings
            fillPaint.color = darken(bodyC, 0.85f)
            path.reset()
            path.moveTo(cx - u * 0.14f, y - u * 0.08f)
            path.lineTo(cx - u * 0.44f, y - u * 0.18f + flap)
            path.lineTo(cx - u * 0.22f, y + u * 0.06f)
            path.close()
            canvas.drawPath(path, fillPaint)
            path.reset()
            path.moveTo(cx + u * 0.14f, y - u * 0.08f)
            path.lineTo(cx + u * 0.44f, y - u * 0.18f + flap)
            path.lineTo(cx + u * 0.22f, y + u * 0.06f)
            path.close()
            canvas.drawPath(path, fillPaint)

            // Body & chest tuft
            fillPaint.color = bodyC
            canvas.drawOval(cx - u * 0.2f, y - u * 0.3f, cx + u * 0.2f, y + u * 0.12f, fillPaint)
            fillPaint.color = accentC
            canvas.drawOval(cx - u * 0.12f, y - u * 0.14f, cx + u * 0.12f, y + u * 0.09f, fillPaint)
            // Ear tufts
            fillPaint.color = bodyC
            path.reset()
            path.moveTo(cx - u * 0.14f, y - u * 0.24f)
            path.lineTo(cx - u * 0.2f, y - u * 0.42f)
            path.lineTo(cx - u * 0.04f, y - u * 0.28f)
            path.close()
            canvas.drawPath(path, fillPaint)
            path.reset()
            path.moveTo(cx + u * 0.14f, y - u * 0.24f)
            path.lineTo(cx + u * 0.2f, y - u * 0.42f)
            path.lineTo(cx + u * 0.04f, y - u * 0.28f)
            path.close()
            canvas.drawPath(path, fillPaint)
            // Eyes & tiny golden beak
            fillPaint.color = 0xFF1C2633.toInt()
            canvas.drawCircle(cx - u * 0.07f + dir * u * 0.02f, y - u * 0.16f, u * 0.04f, fillPaint)
            canvas.drawCircle(cx + u * 0.07f + dir * u * 0.02f, y - u * 0.16f, u * 0.04f, fillPaint)
            fillPaint.color = 0xFFF5A623.toInt()
            canvas.drawCircle(cx + dir * u * 0.02f, y - u * 0.1f, u * 0.032f, fillPaint)
            return
        }

        // Quadruped companion: Sky Pup or Ember Fox
        val hop = (if (moving) kotlin.math.abs(sin(hopPhase)) * u * 0.12f else sin(t * 3.5f) * u * 0.025f) + lungeBoost
        val y = baseY - hop

        // Wagging tail behind
        val wag = sin(t * (if (moving) 16f else 8f)) * u * 0.09f
        strokePaint.color = bodyC
        strokePaint.strokeWidth = (u * 0.09f).coerceAtLeast(2.5f)
        canvas.drawLine(
            cx - dir * u * 0.18f, y - u * 0.16f,
            cx - dir * u * 0.36f, y - u * 0.28f + wag,
            strokePaint
        )
        fillPaint.color = accentC
        canvas.drawCircle(cx - dir * u * 0.36f, y - u * 0.28f + wag, u * 0.065f, fillPaint)

        // Tiny paws
        val pawSwing = if (moving) sin(hopPhase) * u * 0.05f else 0f
        fillPaint.color = darken(bodyC, 0.78f)
        canvas.drawCircle(cx - u * 0.12f + pawSwing, y - u * 0.03f, u * 0.055f, fillPaint)
        canvas.drawCircle(cx + u * 0.12f - pawSwing, y - u * 0.03f, u * 0.055f, fillPaint)

        // Torso
        fillPaint.color = bodyC
        canvas.drawOval(cx - u * 0.22f, y - u * 0.28f, cx + u * 0.22f, y - u * 0.02f, fillPaint)
        // Collar / chest fluff
        fillPaint.color = if (pet == PetType.SKY_PUP) 0xFF27A88C.toInt() else accentC
        canvas.drawOval(cx + dir * u * 0.03f - u * 0.1f, y - u * 0.25f, cx + dir * u * 0.03f + u * 0.1f, y - u * 0.11f, fillPaint)

        // Head
        val hx = cx + dir * u * 0.15f
        val hy = y - u * 0.32f
        fillPaint.color = bodyC
        canvas.drawCircle(hx, hy, u * 0.16f, fillPaint)

        // Ears (floppy for Sky Pup, pointed for Ember Fox)
        if (pet == PetType.SKY_PUP) {
            fillPaint.color = darken(bodyC, 0.75f)
            canvas.drawOval(hx - dir * u * 0.16f, hy - u * 0.08f, hx - dir * u * 0.02f, hy + u * 0.14f, fillPaint)
        } else {
            fillPaint.color = bodyC
            path.reset()
            path.moveTo(hx - u * 0.1f, hy - u * 0.08f)
            path.lineTo(hx - u * 0.15f, hy - u * 0.3f)
            path.lineTo(hx - u * 0.01f, hy - u * 0.14f)
            path.close()
            canvas.drawPath(path, fillPaint)
            path.reset()
            path.moveTo(hx + u * 0.1f, hy - u * 0.08f)
            path.lineTo(hx + u * 0.15f, hy - u * 0.3f)
            path.lineTo(hx + u * 0.01f, hy - u * 0.14f)
            path.close()
            canvas.drawPath(path, fillPaint)
        }

        // Cute snout, eye & nose
        fillPaint.color = accentC
        canvas.drawCircle(hx + dir * u * 0.1f, hy + u * 0.03f, u * 0.075f, fillPaint)
        fillPaint.color = 0xFF1C2633.toInt()
        canvas.drawCircle(hx + dir * u * 0.04f, hy - u * 0.04f, u * 0.03f, fillPaint)
        canvas.drawCircle(hx + dir * u * 0.15f, hy + u * 0.01f, u * 0.026f, fillPaint)
    }

    // --- Geometry Helpers ---

    private fun drawIsoDiamond(canvas: Canvas, cx: Float, cy: Float, w: Float, d: Float, color: Int) {
        fillPaint.color = color
        path.reset()
        path.moveTo(cx, cy - d)
        path.lineTo(cx + w, cy)
        path.lineTo(cx, cy + d)
        path.lineTo(cx - w, cy)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawIsoBox(
        canvas: Canvas, cx: Float, baseY: Float, w: Float, d: Float, h: Float,
        top: Int, left: Int, right: Int
    ) {
        // Left face
        fillPaint.color = left
        path.reset()
        path.moveTo(cx - w, baseY)
        path.lineTo(cx, baseY + d)
        path.lineTo(cx, baseY + d - h)
        path.lineTo(cx - w, baseY - h)
        path.close()
        canvas.drawPath(path, fillPaint)
        // Right face
        fillPaint.color = right
        path.reset()
        path.moveTo(cx + w, baseY)
        path.lineTo(cx, baseY + d)
        path.lineTo(cx, baseY + d - h)
        path.lineTo(cx + w, baseY - h)
        path.close()
        canvas.drawPath(path, fillPaint)
        // Top face
        drawIsoDiamond(canvas, cx, baseY - h, w, d, top)
    }

    private fun drawPitchedRoof(
        canvas: Canvas, cx: Float, baseY: Float, w: Float, d: Float, h: Float,
        leftColor: Int, rightColor: Int
    ) {
        fillPaint.color = leftColor
        path.reset()
        path.moveTo(cx, baseY - h)
        path.lineTo(cx - w, baseY)
        path.lineTo(cx, baseY + d)
        path.close()
        canvas.drawPath(path, fillPaint)

        fillPaint.color = rightColor
        path.reset()
        path.moveTo(cx, baseY - h)
        path.lineTo(cx + w, baseY)
        path.lineTo(cx, baseY + d)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawCrystalSpire(
        canvas: Canvas, cx: Float, baseY: Float, w: Float, h: Float, leftC: Int, rightC: Int
    ) {
        fillPaint.color = leftC
        path.reset()
        path.moveTo(cx, baseY - h)
        path.lineTo(cx - w, baseY)
        path.lineTo(cx, baseY + w * 0.45f)
        path.close()
        canvas.drawPath(path, fillPaint)

        fillPaint.color = rightC
        path.reset()
        path.moveTo(cx, baseY - h)
        path.lineTo(cx + w, baseY)
        path.lineTo(cx, baseY + w * 0.45f)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawSmoke(canvas: Canvas, x: Float, y: Float, u: Float, t: Float) {
        for (i in 0..2) {
            val phase = (t * 0.7f + i * 0.33f) % 1f
            val alpha = ((1f - phase) * 140).toInt()
            fillPaint.color = Color.argb(alpha, 238, 240, 244)
            canvas.drawCircle(
                x + sin(t * 2f + i) * u * 0.08f,
                y - phase * u * 0.55f,
                u * (0.06f + phase * 0.09f),
                fillPaint
            )
        }
    }

    private fun drawEyes(canvas: Canvas, cx: Float, cy: Float, spacing: Float) {
        fillPaint.color = 0xFF1C2633.toInt()
        canvas.drawCircle(cx - spacing, cy, spacing * 0.55f, fillPaint)
        canvas.drawCircle(cx + spacing, cy, spacing * 0.55f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx - spacing - spacing * 0.15f, cy - spacing * 0.15f, spacing * 0.2f, fillPaint)
        canvas.drawCircle(cx + spacing - spacing * 0.15f, cy - spacing * 0.15f, spacing * 0.2f, fillPaint)
    }

    private fun drawMiniBar(
        canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float, frac: Float, fillColor: Int
    ) {
        val clamped = frac.coerceIn(0f, 1f)
        fillPaint.color = Color.argb(175, 18, 26, 36)
        canvas.drawRoundRect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, h / 2f, h / 2f, fillPaint)
        if (clamped > 0f) {
            fillPaint.color = fillColor
            canvas.drawRoundRect(
                cx - w / 2f + 1f, cy - h / 2f + 1f,
                cx - w / 2f + 1f + (w - 2f) * clamped, cy + h / 2f - 1f,
                h / 2f, h / 2f, fillPaint
            )
        }
    }

    private fun drawLevelSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float, t: Float, big: Boolean) {
        val pulse = 0.85f + sin(t * 5f) * 0.2f
        val size = r * pulse * (if (big) 1.25f else 0.9f)
        fillPaint.color = if (big) 0xFFFFD15C.toInt() else 0xFFFFFFFF.toInt()
        path.reset()
        path.moveTo(cx, cy - size)
        path.lineTo(cx + size * 0.32f, cy - size * 0.32f)
        path.lineTo(cx + size, cy)
        path.lineTo(cx + size * 0.32f, cy + size * 0.32f)
        path.lineTo(cx, cy + size)
        path.lineTo(cx - size * 0.32f, cy + size * 0.32f)
        path.lineTo(cx - size, cy)
        path.lineTo(cx - size * 0.32f, cy - size * 0.32f)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun tint(argb: Long, isNight: Boolean, isSunset: Boolean): Int {
        val c = argb.toInt()
        if (!isNight && !isSunset) return c
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)
        return if (isNight) {
            Color.rgb((r * 0.56f).toInt(), (g * 0.62f).toInt(), (b * 0.84f).coerceAtMost(255f).toInt())
        } else {
            Color.rgb((r * 1.05f).coerceAtMost(255f).toInt(), (g * 0.86f).toInt(), (b * 0.72f).toInt())
        }
    }

    private fun flashColor(color: Int, flash: Float): Int {
        if (flash <= 0.01f) return color
        val f = flash.coerceIn(0f, 1f)
        val r = (Color.red(color) + (255 - Color.red(color)) * f * 0.8f).toInt()
        val g = (Color.green(color) + (255 - Color.green(color)) * f * 0.8f).toInt()
        val b = (Color.blue(color) + (255 - Color.blue(color)) * f * 0.8f).toInt()
        return Color.rgb(r, g, b)
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt(),
        (Color.green(color) * factor).toInt(),
        (Color.blue(color) * factor).toInt()
    )
}
