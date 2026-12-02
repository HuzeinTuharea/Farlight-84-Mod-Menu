package com.farlight.rootesp.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import com.farlight.rootesp.model.BoxMode
import com.farlight.rootesp.model.EspEntity
import com.farlight.rootesp.model.EspFrame
import com.farlight.rootesp.model.EspSettings
import com.farlight.rootesp.model.LineMode
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class EspCanvasView(
    context: Context,
    private val settings: EspSettings
) : View(context) {

    @Volatile
    private var currentFrame: EspFrame = EspFrame()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.6f
    }

    private val skeletonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        strokeCap = Paint.Cap.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(4f, 0f, 1.5f, Color.BLACK)
    }

    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFE600")
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(4f, 0f, 1.5f, Color.BLACK)
    }

    private val hudBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(175, 16, 18, 26)
        style = Paint.Style.FILL
    }

    private val hudBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 198, 40, 40)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val arrowPath = Path()
    private val rectTmp = RectF()

    private val skeletonEdges = arrayOf(
        0 to 1,
        1 to 2,
        2 to 3,
        1 to 4,
        4 to 5,
        5 to 6,
        1 to 7,
        7 to 8,
        8 to 9,
        3 to 10,
        10 to 11,
        3 to 12,
        12 to 13
    )

    fun updateFrame(frame: EspFrame) {
        currentFrame = frame
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frame = currentFrame
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (settings.espCount) {
            drawTopCounterHud(canvas, w, frame)
        }

        linePaint.strokeWidth = settings.lineThickness

        for (ent in frame.entities) {
            if (ent.type == 3) {
                drawVehicle(canvas, ent)
            } else {
                drawCharacter(canvas, w, h, ent)
            }
        }
    }

    private fun drawTopCounterHud(canvas: Canvas, w: Float, frame: EspFrame) {
        val statusTag = when (frame.statusCode) {
            0 -> "WAIT GAME"
            1 -> "SET OFFSETS"
            3 -> "DEMO"
            else -> "LIVE"
        }
        val label = "Players: ${frame.playerCount}   Bots: ${frame.botCount}   [$statusTag]"
        textPaint.textSize = 28f
        textPaint.textAlign = Paint.Align.CENTER
        val textW = textPaint.measureText(label)
        val padX = 28f
        val boxW = textW + padX * 2f
        val top = 18f
        val bottom = 68f
        rectTmp.set(w * 0.5f - boxW * 0.5f, top, w * 0.5f + boxW * 0.5f, bottom)

        canvas.drawRoundRect(rectTmp, 14f, 14f, hudBgPaint)
        canvas.drawRoundRect(rectTmp, 14f, 14f, hudBorderPaint)

        textPaint.color = if (frame.statusCode == 2 || frame.statusCode == 3) Color.WHITE else Color.parseColor("#FFAB91")
        canvas.drawText(label, w * 0.5f, top + 35f, textPaint)
    }

    private fun drawCharacter(canvas: Canvas, w: Float, h: Float, ent: EspEntity) {
        val baseColor = when {
            ent.isKnocked -> settings.knockedColor
            ent.type == 2 -> settings.botColor
            else -> settings.playerColor
        }

        val onScreen = ent.visible &&
            ent.headX >= -100f && ent.headX <= w + 100f &&
            ent.footY >= -100f && ent.footY <= h + 100f

        if (!onScreen) {
            if (settings.esp360Alert) {
                draw360Alert(canvas, w, h, ent.angleRad, baseColor, ent.distance)
            }
            return
        }

        val boxH = max(24f, ent.footY - ent.headY)
        val boxW = boxH * 0.48f
        val cx = (ent.headX + ent.footX) * 0.5f
        val left = cx - boxW * 0.5f
        val right = cx + boxW * 0.5f
        val top = ent.headY
        val bottom = ent.footY

        if (settings.lineMode != LineMode.OFF) {
            linePaint.color = baseColor
            val startY = when (settings.lineMode) {
                LineMode.TOP -> 74f
                LineMode.CENTER -> h * 0.5f
                LineMode.BOTTOM -> h - 20f
                LineMode.OFF -> 0f
            }
            canvas.drawLine(w * 0.5f, startY, cx, top, linePaint)
        }

        if (settings.boxMode != BoxMode.OFF) {
            boxPaint.color = baseColor
            if (settings.boxMode == BoxMode.BOX_2D) {
                canvas.drawRect(left, top, right, bottom, boxPaint)
            } else {
                drawCornerBox(canvas, left, top, right, bottom)
            }
        }

        if (settings.espSkeleton && ent.hasSkeleton) {
            skeletonPaint.color = baseColor
            for ((a, b) in skeletonEdges) {
                val p1 = ent.bones[a]
                val p2 = ent.bones[b]
                if (p1.valid && p2.valid) {
                    canvas.drawLine(p1.x, p1.y, p2.x, p2.y, skeletonPaint)
                }
            }
        }

        var labelY = top - 10f
        if (settings.espHealth && ent.maxHealth > 0f) {
            val barW = max(boxW, 74f)
            val barH = 8f
            val bx = cx - barW * 0.5f
            val by = top - 14f
            val ratio = (ent.health / ent.maxHealth).coerceIn(0f, 1f)

            fillPaint.color = Color.argb(190, 20, 20, 24)
            canvas.drawRect(bx, by, bx + barW, by + barH, fillPaint)

            fillPaint.color = when {
                ratio > 0.6f -> Color.parseColor("#00E676")
                ratio > 0.3f -> Color.parseColor("#FFEA00")
                else -> Color.parseColor("#FF1744")
            }
            canvas.drawRect(bx, by, bx + barW * ratio, by + barH, fillPaint)
            labelY = by - 8f
        }

        if (settings.espName || settings.espTeam) {
            val tag = buildString {
                if (settings.espTeam && ent.teamId >= 0) {
                    append("[").append(ent.teamId).append("] ")
                }
                if (settings.espName) {
                    append(ent.name.ifBlank { if (ent.type == 2) "Bot" else "Player" })
                }
            }
            if (tag.isNotEmpty()) {
                textPaint.textSize = 23f
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.color = Color.WHITE
                canvas.drawText(tag, cx, labelY, textPaint)
            }
        }

        if (settings.espDistance) {
            subTextPaint.textSize = 23f
            subTextPaint.textAlign = Paint.Align.CENTER
            subTextPaint.color = if (ent.type == 2) settings.botColor else Color.parseColor("#FFD600")
            canvas.drawText("${ent.distance.toInt()}M", cx, bottom + 26f, subTextPaint)
        }
    }

    private fun drawVehicle(canvas: Canvas, ent: EspEntity) {
        if (!ent.visible) return
        if (!settings.vehicleName && !settings.vehicleDistance) return

        val label = buildString {
            if (settings.vehicleName) append(ent.name.ifBlank { "Vehicle" })
            if (settings.vehicleDistance) {
                if (isNotEmpty()) append(" ")
                append("[${ent.distance.toInt()}M]")
            }
        }
        textPaint.textSize = 22f
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = settings.vehicleColor
        canvas.drawText(label, ent.headX, ent.headY, textPaint)
    }

    private fun drawCornerBox(canvas: Canvas, l: Float, t: Float, r: Float, b: Float) {
        val cw = (r - l) * 0.28f
        val ch = (b - t) * 0.24f
        canvas.drawLine(l, t, l + cw, t, boxPaint)
        canvas.drawLine(l, t, l, t + ch, boxPaint)
        canvas.drawLine(r, t, r - cw, t, boxPaint)
        canvas.drawLine(r, t, r, t + ch, boxPaint)
        canvas.drawLine(l, b, l + cw, b, boxPaint)
        canvas.drawLine(l, b, l, b - ch, boxPaint)
        canvas.drawLine(r, b, r - cw, b, boxPaint)
        canvas.drawLine(r, b, r, b - ch, boxPaint)
    }

    private fun draw360Alert(canvas: Canvas, w: Float, h: Float, angleRad: Float, color: Int, dist: Float) {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = min(w, h) * 0.34f
        val ax = cx + sin(angleRad) * radius
        val ay = cy - cos(angleRad) * radius

        val tipLen = 22f
        val wingAngle = 0.45f
        val bx1 = ax - sin(angleRad - wingAngle) * tipLen
        val by1 = ay + cos(angleRad - wingAngle) * tipLen
        val bx2 = ax - sin(angleRad + wingAngle) * tipLen
        val by2 = ay + cos(angleRad + wingAngle) * tipLen

        arrowPath.reset()
        arrowPath.moveTo(ax, ay)
        arrowPath.lineTo(bx1, by1)
        arrowPath.lineTo(bx2, by2)
        arrowPath.close()

        fillPaint.color = color
        canvas.drawPath(arrowPath, fillPaint)

        subTextPaint.textSize = 19f
        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.color = Color.WHITE
        canvas.drawText("${dist.toInt()}M", ax, ay + 24f, subTextPaint)
    }
}
