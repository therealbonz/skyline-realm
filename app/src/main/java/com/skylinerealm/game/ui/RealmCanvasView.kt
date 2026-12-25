package com.skylinerealm.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.skylinerealm.game.game.GameEngine
import com.skylinerealm.game.model.ActiveTarget
import com.skylinerealm.game.model.BuildingType
import com.skylinerealm.game.model.IslandTheme
import com.skylinerealm.game.model.TimeOfDay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class RealmCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var engine: GameEngine? = null
    var selectedBuildType: BuildingType? = null
        set(value) {
            field = value
            invalidate()
        }

    private var lastFrameNs: Long = 0L
    private var zoom = 1.0f
    private var panX = 0f
    private var panY = 0f
    private var autoFollow = true
    private var transitionAlpha = 0f

    private var cachedSkyTime: TimeOfDay? = null
    private var cachedSkyIsland: IslandTheme? = null
    private var cachedSkyHeight = -1
    private var skyShader: Shader? = null

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val shadowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        color = Color.argb(180, 15, 22, 32)
    }
    private val path = Path()

    private val clouds = List(6) { i ->
        Cloud(
            x = (i * 0.22f) % 1.2f - 0.1f,
            y = 0.08f + (i % 3) * 0.11f,
            scale = 0.75f + (i % 3) * 0.28f,
            speed = 0.008f + (i % 4) * 0.004f
        )
    }

    private val ambientDrops = List(28) { i ->
        val rng = Random(i + 13)
        AmbientDrop(rng.nextFloat(), rng.nextFloat(), 0.06f + rng.nextFloat() * 0.09f, rng.nextFloat() * 6.28f)
    }

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            zoom = (zoom * detector.scaleFactor).coerceIn(0.75f, 1.85f)
            return true
        }
    })

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            panX -= distanceX
            panY -= distanceY
            val maxPan = width * 0.65f * zoom
            panX = panX.coerceIn(-maxPan, maxPan)
            panY = panY.coerceIn(-maxPan, maxPan)
            autoFollow = false
            return true
        }

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val eng = engine ?: return false
            val (wx, wy) = screenToWorld(e.x, e.y)
            val handled = eng.onTileTapped(wx, wy, selectedBuildType)
            if (handled && selectedBuildType == null) {
                autoFollow = true
            }
            return handled
        }
    })

    fun triggerIslandTransition() {
        transitionAlpha = 1f
        panX = 0f
        panY = 0f
        autoFollow = true
    }

    fun recenterOnHero() {
        autoFollow = true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        val g = gestureDetector.onTouchEvent(event)
        return g || super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val eng = engine ?: return
        val nowNs = System.nanoTime()
        val dt = if (lastFrameNs == 0L) 0.016f else ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = nowNs

        eng.step(dt)
        if (transitionAlpha > 0f) {
            transitionAlpha = (transitionAlpha - dt * 1.9f).coerceAtLeast(0f)
        }

        val w = width.toFloat()
        val h = height.toFloat()
        val island = eng.currentIsland
        val grid = island.gridSize
        val timeOfDay = eng.state.timeOfDay

        // Sky gradient background matching Skyline Builder's airy feel
        ensureSkyShader(timeOfDay, island.theme, h.toInt())
        bgPaint.shader = skyShader
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        bgPaint.shader = null

        drawClouds(canvas, w, h, dt, timeOfDay, island.theme)

        // Compute isometric projection scale
        val baseTileW = (minOf(w, h * 0.85f) / (grid * 0.92f)) * zoom
        val tileHalfW = baseTileW * 0.5f
        val tileHalfH = baseTileW * 0.25f

        // Smooth camera follow toward hero
        val heroIsoX = (eng.state.heroX - eng.state.heroY) * tileHalfW
        val heroIsoY = (eng.state.heroX + eng.state.heroY) * tileHalfH
        val targetPanX = -heroIsoX * 0.55f
        val targetPanY = -(heroIsoY - grid * tileHalfH) * 0.55f
        if (autoFollow) {
            panX += (targetPanX - panX) * (dt * 4.5f).coerceAtMost(1f)
            panY += (targetPanY - panY) * (dt * 4.5f).coerceAtMost(1f)
        }

        val shakeX = if (eng.screenShake > 0f) sin(eng.animTimeSec * 65f) * 8f * eng.screenShake else 0f
        val shakeY = if (eng.screenShake > 0f) cos(eng.animTimeSec * 57f) * 6f * eng.screenShake else 0f

        val originX = w * 0.5f + panX + shakeX
        val originY = h * 0.44f - (grid * tileHalfH) + panY + shakeY

        fun isoToScreen(wx: Float, wy: Float): Pair<Float, Float> {
            val sx = originX + (wx - wy) * tileHalfW
            val sy = originY + (wx + wy) * tileHalfH
            return sx to sy
        }

        // Draw floating island cliff underside
        val topCorner = isoToScreen(0f, 0f)
        val rightCorner = isoToScreen(grid.toFloat(), 0f)
        val bottomCorner = isoToScreen(grid.toFloat(), grid.toFloat())
        val leftCorner = isoToScreen(0f, grid.toFloat())
        val cliffDepth = tileHalfW * 1.45f

        // Subtle floating drop shadow far below island
        tilePaint.color = Color.argb(if (timeOfDay == TimeOfDay.NIGHT) 40 else 28, 12, 26, 40)
        canvas.drawOval(
            leftCorner.first + tileHalfW * 0.8f,
            bottomCorner.second + cliffDepth + tileHalfH * 1.1f,
            rightCorner.first - tileHalfW * 0.8f,
            bottomCorner.second + cliffDepth + tileHalfH * 2.2f,
            tilePaint
        )

        // Left cliff face
        tilePaint.color = tintColor(island.theme.cliffLeft, timeOfDay)
        path.reset()
        path.moveTo(leftCorner.first, leftCorner.second)
        path.lineTo(bottomCorner.first, bottomCorner.second)
        path.lineTo(bottomCorner.first, bottomCorner.second + cliffDepth)
        path.lineTo(leftCorner.first, leftCorner.second + cliffDepth * 0.85f)
        path.close()
        canvas.drawPath(path, tilePaint)

        // Right cliff face
        tilePaint.color = tintColor(island.theme.cliffRight, timeOfDay)
        path.reset()
        path.moveTo(rightCorner.first, rightCorner.second)
        path.lineTo(bottomCorner.first, bottomCorner.second)
        path.lineTo(bottomCorner.first, bottomCorner.second + cliffDepth)
        path.lineTo(rightCorner.first, rightCorner.second + cliffDepth * 0.85f)
        path.close()
        canvas.drawPath(path, tilePaint)

        // Draw checkerboard turf tiles + cozy paths near Sky Dock & Hearth
        val dock = island.buildings.firstOrNull { it.type == BuildingType.SKY_DOCK }
        val fire = island.buildings.firstOrNull { it.type == BuildingType.CAMPFIRE }
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val (tx, ty) = isoToScreen(c + 0.5f, r + 0.5f)
                val isPath = (dock != null && fire != null &&
                    ((r == dock.row && c in dock.col..fire.col) || (c == fire.col && r in fire.row..dock.row)))
                val isLight = (r + c) % 2 == 0
                val rawColor = if (isPath) {
                    if (isLight) island.theme.pathLight else island.theme.pathDark
                } else {
                    if (isLight) island.theme.turfLight else island.theme.turfDark
                }
                tilePaint.color = tintColor(rawColor, timeOfDay)
                path.reset()
                path.moveTo(tx, ty - tileHalfH)
                path.lineTo(tx + tileHalfW, ty)
                path.lineTo(tx, ty + tileHalfH)
                path.lineTo(tx - tileHalfW, ty)
                path.close()
                canvas.drawPath(path, tilePaint)

                // Volcanic glowing lava cracks on Ember Spire
                if (island.theme.isVolcanic && (c * 7 + r * 13) % 11 == 0) {
                    strokePaint.color = Color.argb(165, 255, 118, 42)
                    strokePaint.strokeWidth = 2.5f
                    canvas.drawLine(tx - tileHalfW * 0.35f, ty, tx + tileHalfW * 0.25f, ty + tileHalfH * 0.2f, strokePaint)
                }

                // Build-mode placement grid overlay
                if (selectedBuildType != null) {
                    val canPlace = eng.canPlaceBuildingAt(c, r)
                    val clear = eng.isTileClearForBuild(c, r)
                    when {
                        clear -> {
                            strokePaint.color = Color.argb(145, 39, 168, 140)
                            tilePaint.color = Color.argb(34, 39, 168, 140)
                        }
                        canPlace -> {
                            strokePaint.color = Color.argb(165, 245, 166, 35)
                            tilePaint.color = Color.argb(34, 245, 166, 35)
                        }
                        else -> {
                            strokePaint.color = Color.argb(115, 217, 83, 79)
                            tilePaint.color = Color.argb(24, 217, 83, 79)
                        }
                    }
                    strokePaint.strokeWidth = 2.2f
                    canvas.drawPath(path, tilePaint)
                    canvas.drawPath(path, strokePaint)
                }
            }
        }

        // Subtle island top rim
        strokePaint.color = tintColor(island.theme.slabTop, timeOfDay)
        strokePaint.strokeWidth = 2f
        path.reset()
        path.moveTo(topCorner.first, topCorner.second)
        path.lineTo(rightCorner.first, rightCorner.second)
        path.lineTo(bottomCorner.first, bottomCorner.second)
        path.lineTo(leftCorner.first, leftCorner.second)
        path.close()
        canvas.drawPath(path, strokePaint)

        // Draw target indicator ring under MoveTo/Gather/Fight destination
        drawActiveTargetRing(canvas, eng, ::isoToScreen, tileHalfW, tileHalfH)

        // Depth-sort all world drawables by (x + y) so isometric overlap is crisp!
        val drawables = mutableListOf<DepthDrawable>()
        for (b in island.buildings) {
            drawables += DepthDrawable(b.col + b.row + 1.0f) {
                val (sx, sy) = isoToScreen(b.col + 0.5f, b.row + 0.5f)
                IsometricRenderer.drawBuilding(canvas, b.type, sx, sy, baseTileW * 0.55f, b.level, timeOfDay, eng.animTimeSec)
            }
        }
        for (n in island.nodes) {
            drawables += DepthDrawable(n.col + n.row + 1.0f) {
                val (sx, sy) = isoToScreen(n.col + 0.5f, n.row + 0.5f)
                IsometricRenderer.drawResourceNode(canvas, n, sx, sy, baseTileW * 0.54f, timeOfDay, eng.animTimeSec)
            }
        }
        for (m in island.monsters) {
            drawables += DepthDrawable(m.x + m.y) {
                val (sx, sy) = isoToScreen(m.x, m.y)
                IsometricRenderer.drawMonster(canvas, m, sx, sy, baseTileW * 0.55f, timeOfDay)
            }
        }
        drawables += DepthDrawable(eng.state.heroX + eng.state.heroY) {
            val (hx, hy) = isoToScreen(eng.state.heroX, eng.state.heroY)
            IsometricRenderer.drawHero(
                canvas, hx, hy, baseTileW * 0.58f,
                eng.state.heroFacingRight,
                eng.heroWalkPhase,
                eng.heroMoving,
                eng.heroSwingTimer,
                eng.heroSwingKind,
                eng.heroHitFlash,
                eng.state.equipmentLevels,
                eng.animTimeSec
            )
        }
        drawables += DepthDrawable(eng.petX + eng.petY) {
            val (px, py) = isoToScreen(eng.petX, eng.petY)
            IsometricRenderer.drawPet(
                canvas, eng.state.activePet, px, py, baseTileW * 0.54f,
                eng.petFacingRight,
                eng.petHopPhase,
                eng.petMoving,
                eng.petLungeTimer,
                eng.animTimeSec,
                eng.state.petLevel(eng.state.activePet)
            )
        }
        drawables.sortBy { it.depth }
        for (d in drawables) d.render()

        // Live ghost building preview at the recommended spot beside the hero
        val ghostType = selectedBuildType
        if (ghostType != null) {
            val bestSpot = eng.findBestBuildTile()
            if (bestSpot != null) {
                val (gx, gy) = isoToScreen(bestSpot.first + 0.5f, bestSpot.second + 0.5f)
                val pulse = 0.9f + sin(eng.animTimeSec * 6f) * 0.1f
                strokePaint.color = Color.argb(235, 245, 166, 35)
                strokePaint.strokeWidth = 4.5f
                canvas.drawOval(
                    gx - tileHalfW * 0.85f * pulse, gy - tileHalfH * 0.85f * pulse,
                    gx + tileHalfW * 0.85f * pulse, gy + tileHalfH * 0.85f * pulse,
                    strokePaint
                )
                canvas.saveLayerAlpha(
                    gx - baseTileW, gy - baseTileW * 1.8f,
                    gx + baseTileW, gy + baseTileW * 0.6f,
                    155
                )
                IsometricRenderer.drawBuilding(
                    canvas, ghostType, gx, gy, baseTileW * 0.55f, 1, timeOfDay, eng.animTimeSec
                )
                canvas.restore()
            }
        }

        // Projectiles (Watchtower arrows!)
        for (p in eng.projectiles) {
            val (px, py) = isoToScreen(p.x, p.y)
            tilePaint.color = p.color.toInt()
            canvas.drawCircle(px, py - baseTileW * 0.35f, (baseTileW * 0.08f).coerceAtLeast(4f), tilePaint)
            tilePaint.color = Color.WHITE
            canvas.drawCircle(px, py - baseTileW * 0.35f, (baseTileW * 0.04f).coerceAtLeast(2f), tilePaint)
        }

        // World burst particles
        for (pt in eng.particles) {
            val (px, py) = isoToScreen(pt.x, pt.y)
            val alpha = ((1f - pt.age / pt.maxAge) * 255).toInt().coerceIn(0, 255)
            val c = pt.color.toInt()
            tilePaint.color = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(px, py - pt.z * baseTileW * 0.55f, pt.size * baseTileW, tilePaint)
        }

        // Ambient biome petals / snow / volcanic embers
        val ambientColor = island.theme.ambientParticleColor
        if (ambientColor != null) {
            val ac = ambientColor.toInt()
            for (drop in ambientDrops) {
                drop.y = (drop.y + drop.speed * dt) % 1f
                val dx = ((drop.x + sin(eng.animTimeSec * 0.9f + drop.phase) * 0.025f) * w)
                val dy = drop.y * h
                tilePaint.color = Color.argb(if (island.theme.isVolcanic) 170 else 195, Color.red(ac), Color.green(ac), Color.blue(ac))
                canvas.drawCircle(dx, dy, if (island.theme.isVolcanic) 3.5f else 5f, tilePaint)
            }
        }

        // Floating damage & loot text popups
        for (ft in eng.floatingTexts) {
            val (fx, fy) = isoToScreen(ft.x, ft.y)
            val progress = (ft.age / ft.maxAge).coerceIn(0f, 1f)
            val alpha = ((1f - progress * progress) * 255).toInt().coerceIn(0, 255)
            val sz = (if (ft.isBig) 34f else 25f) * (0.9f + zoom * 0.1f)
            textPaint.textSize = sz
            shadowTextPaint.textSize = sz
            val c = ft.color.toInt()
            textPaint.color = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
            shadowTextPaint.color = Color.argb((alpha * 0.72f).toInt(), 14, 22, 32)
            val drawY = fy - ft.z * baseTileW * 0.55f
            canvas.drawText(ft.text, fx + 2f, drawY + 2f, shadowTextPaint)
            canvas.drawText(ft.text, fx, drawY, textPaint)
        }

        // Cloud swoosh island transition overlay
        if (transitionAlpha > 0f) {
            tilePaint.color = Color.argb((transitionAlpha * 235).toInt(), 240, 248, 255)
            canvas.drawRect(0f, 0f, w, h, tilePaint)
        }

        postInvalidateOnAnimation()
    }

    private fun screenToWorld(sx: Float, sy: Float): Pair<Float, Float> {
        val eng = engine ?: return 0f to 0f
        val w = width.toFloat()
        val h = height.toFloat()
        val grid = eng.currentIsland.gridSize
        val baseTileW = (minOf(w, h * 0.85f) / (grid * 0.92f)) * zoom
        val tileHalfW = baseTileW * 0.5f
        val tileHalfH = baseTileW * 0.25f
        val originX = w * 0.5f + panX
        val originY = h * 0.44f - (grid * tileHalfH) + panY
        val dx = sx - originX
        val dy = sy - originY
        val wx = (dy / tileHalfH + dx / tileHalfW) * 0.5f
        val wy = (dy / tileHalfH - dx / tileHalfW) * 0.5f
        return wx to wy
    }

    private fun drawActiveTargetRing(
        canvas: Canvas,
        eng: GameEngine,
        isoToScreen: (Float, Float) -> Pair<Float, Float>,
        tileHalfW: Float,
        tileHalfH: Float
    ) {
        val pulse = 0.82f + sin(eng.animTimeSec * 7f) * 0.14f
        val targetInfo: Triple<Float, Float, Int>? = when (val t = eng.activeTarget) {
            is ActiveTarget.MoveTo -> Triple(t.x, t.y, Color.argb(170, 255, 255, 255))
            is ActiveTarget.Gather -> eng.currentIsland.nodes.firstOrNull { it.id == t.nodeId && !it.isDepleted }
                ?.let { Triple(it.col + 0.5f, it.row + 0.5f, Color.argb(215, 245, 166, 35)) }
            is ActiveTarget.Fight -> eng.currentIsland.monsters.firstOrNull { it.id == t.monsterId && it.hp > 0 }
                ?.let { Triple(it.x, it.y, Color.argb(220, 224, 82, 82)) }
            is ActiveTarget.VisitBuilding -> eng.currentIsland.buildings.firstOrNull { it.id == t.buildingId }
                ?.let { Triple(it.col + 0.5f, it.row + 0.5f, Color.argb(200, 39, 168, 140)) }
            ActiveTarget.None -> null
        }
        if (targetInfo != null) {
            val (sx, sy) = isoToScreen(targetInfo.first, targetInfo.second)
            strokePaint.color = targetInfo.third
            strokePaint.strokeWidth = 4f
            canvas.drawOval(
                sx - tileHalfW * 0.55f * pulse, sy - tileHalfH * 0.55f * pulse,
                sx + tileHalfW * 0.55f * pulse, sy + tileHalfH * 0.55f * pulse,
                strokePaint
            )
        }
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float, dt: Float, time: TimeOfDay, theme: IslandTheme) {
        val color = when {
            theme.isVolcanic -> Color.argb(80, 96, 72, 82)
            time == TimeOfDay.NIGHT -> Color.argb(46, 130, 160, 210)
            time == TimeOfDay.SUNSET -> Color.argb(120, 255, 212, 186)
            else -> Color.argb(165, 255, 255, 255)
        }
        tilePaint.color = color
        for (c in clouds) {
            c.x += c.speed * dt
            if (c.x > 1.25f) c.x = -0.25f
            val cx = c.x * w
            val cy = c.y * h
            val r = 46f * c.scale
            canvas.drawCircle(cx, cy, r * 0.7f, tilePaint)
            canvas.drawCircle(cx - r * 0.55f, cy + r * 0.14f, r * 0.5f, tilePaint)
            canvas.drawCircle(cx + r * 0.55f, cy + r * 0.16f, r * 0.48f, tilePaint)
        }
    }

    private fun ensureSkyShader(time: TimeOfDay, theme: IslandTheme, h: Int) {
        if (cachedSkyTime == time && cachedSkyIsland == theme && cachedSkyHeight == h && skyShader != null) return
        cachedSkyTime = time
        cachedSkyIsland = theme
        cachedSkyHeight = h
        val colors = when {
            theme.isVolcanic && time == TimeOfDay.DAY -> intArrayOf(0xFF4F384A.toInt(), 0xFF9C5447.toInt(), 0xFFE38F68.toInt())
            theme.isVolcanic && time == TimeOfDay.NIGHT -> intArrayOf(0xFF19111A.toInt(), 0xFF331C26.toInt(), 0xFF662E2E.toInt())
            time == TimeOfDay.DAY -> intArrayOf(0xFF6FB9EC.toInt(), 0xFFBCE4FB.toInt(), 0xFFEFF8FF.toInt())
            time == TimeOfDay.SUNSET -> intArrayOf(0xFF5369A1.toInt(), 0xFFDC8E75.toInt(), 0xFFFAD7A0.toInt())
            else -> intArrayOf(0xFF101D33.toInt(), 0xFF1E3252.toInt(), 0xFF324D75.toInt())
        }
        skyShader = LinearGradient(0f, 0f, 0f, h.toFloat(), colors, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }

    private fun tintColor(argb: Long, time: TimeOfDay): Int {
        val c = argb.toInt()
        return when (time) {
            TimeOfDay.DAY -> c
            TimeOfDay.SUNSET -> Color.rgb(
                (Color.red(c) * 1.04f).coerceAtMost(255f).toInt(),
                (Color.green(c) * 0.87f).toInt(),
                (Color.blue(c) * 0.72f).toInt()
            )
            TimeOfDay.NIGHT -> Color.rgb(
                (Color.red(c) * 0.55f).toInt(),
                (Color.green(c) * 0.62f).toInt(),
                (Color.blue(c) * 0.85f).coerceAtMost(255f).toInt()
            )
        }
    }

    private data class DepthDrawable(val depth: Float, val render: () -> Unit)
    private data class Cloud(var x: Float, val y: Float, val scale: Float, val speed: Float)
    private data class AmbientDrop(val x: Float, var y: Float, val speed: Float, val phase: Float)
}
