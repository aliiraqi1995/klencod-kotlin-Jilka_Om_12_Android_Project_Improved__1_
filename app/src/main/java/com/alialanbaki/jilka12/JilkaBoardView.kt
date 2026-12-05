package com.alialanbaki.jilka12

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

class JilkaBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onNodeTapped: ((Int) -> Unit)? = null

    private var snapshot: GameSnapshot? = null
    private var showMillFlash = false
    private var showCaptureFlash = false
    private val uiHandler = Handler(Looper.getMainLooper())

    private val boardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FCF8F0")
        style = Paint.Style.FILL
    }

    private val boardFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3E2723")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }

    private val gridLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4E342E")
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }

    private val millLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2E7D32")
        style = Paint.Style.STROKE
        strokeWidth = 11f
        strokeCap = Paint.Cap.ROUND
    }

    private val lastMovedRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D4A017")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private val selectedRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF8F00")
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }

    private val captureFlashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C62828")
        style = Paint.Style.STROKE
        strokeWidth = 9f
    }

    private val emptyNodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3E2723")
        style = Paint.Style.FILL
    }

    private val emptyNodeHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EAE0D0")
        style = Paint.Style.FILL
    }

    private val p1StonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C62828")
        style = Paint.Style.FILL
    }

    private val p2StonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1565C0")
        style = Paint.Style.FILL
    }

    private val stoneBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2B1B17")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    fun renderState(newSnapshot: GameSnapshot, triggerMill: Boolean = false, triggerCapture: Boolean = false) {
        snapshot = newSnapshot
        if (triggerMill) {
            showMillFlash = true
            uiHandler.removeCallbacks(clearMillRunnable)
            uiHandler.postDelayed(clearMillRunnable, 1300L)
        }
        if (triggerCapture) {
            showCaptureFlash = true
            uiHandler.removeCallbacks(clearCaptureRunnable)
            uiHandler.postDelayed(clearCaptureRunnable, 750L)
        }
        invalidate()
    }

    private val clearMillRunnable = Runnable {
        showMillFlash = false
        invalidate()
    }

    private val clearCaptureRunnable = Runnable {
        showCaptureFlash = false
        invalidate()
    }

    private fun boardSquareRect(): FloatArray {
        val pad = width * 0.025f
        val size = (minOf(width, height) - pad * 2f).coerceAtLeast(100f)
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        return floatArrayOf(left, top, left + size, top + size, size)
    }

    private fun nodePixel(index: Int, rect: FloatArray): Pair<Float, Float> {
        val (nx, ny) = JilkaBoardTopology.coords[index]
        val px = rect[0] + nx * rect[4]
        val py = rect[1] + ny * rect[4]
        return px to py
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rect = boardSquareRect()
        val size = rect[4]

        gridLinePaint.strokeWidth = (size * 0.0085f).coerceAtLeast(3.5f)
        millLinePaint.strokeWidth = (size * 0.017f).coerceAtLeast(7f)
        stoneBorderPaint.strokeWidth = (size * 0.0065f).coerceAtLeast(2.5f)
        lastMovedRingPaint.strokeWidth = (size * 0.009f).coerceAtLeast(4f)
        selectedRingPaint.strokeWidth = (size * 0.011f).coerceAtLeast(5f)

        canvas.drawRoundRect(rect[0], rect[1], rect[2], rect[3], size * 0.05f, size * 0.05f, boardBgPaint)
        canvas.drawRoundRect(rect[0], rect[1], rect[2], rect[3], size * 0.05f, size * 0.05f, boardFramePaint)

        for (line in JilkaBoardTopology.lines) {
            for (i in 0 until line.size - 1) {
                val (x1, y1) = nodePixel(line[i], rect)
                val (x2, y2) = nodePixel(line[i + 1], rect)
                canvas.drawLine(x1, y1, x2, y2, gridLinePaint)
            }
        }

        val snap = snapshot

        if (showMillFlash && snap?.lastMillLine != null) {
            val mill = snap.lastMillLine
            for (i in 0 until mill.size - 1) {
                val (x1, y1) = nodePixel(mill[i], rect)
                val (x2, y2) = nodePixel(mill[i + 1], rect)
                canvas.drawLine(x1, y1, x2, y2, millLinePaint)
            }
        }

        val stoneRadius = (size * 0.036f).coerceAtLeast(13f)
        val emptyRadius = (size * 0.013f).coerceAtLeast(5f)

        for (i in 0 until JilkaBoardTopology.NODE_COUNT) {
            val (cx, cy) = nodePixel(i, rect)
            val owner = snap?.board?.get(i) ?: 0

            if (owner == 0) {
                canvas.drawCircle(cx, cy, emptyRadius * 1.7f, emptyNodeHaloPaint)
                canvas.drawCircle(cx, cy, emptyRadius, emptyNodePaint)
            } else {
                val fillPaint = if (owner == 1) p1StonePaint else p2StonePaint
                canvas.drawCircle(cx, cy, stoneRadius, fillPaint)
                canvas.drawCircle(cx, cy, stoneRadius, stoneBorderPaint)
            }

            if (snap?.lastMovedNode == i) {
                canvas.drawCircle(cx, cy, stoneRadius * 1.24f, lastMovedRingPaint)
            }

            if (snap?.selectedNode == i) {
                canvas.drawCircle(cx, cy, stoneRadius * 1.34f, selectedRingPaint)
            }

            if (showCaptureFlash && snap?.lastCapturedNode == i) {
                canvas.drawCircle(cx, cy, stoneRadius * 1.42f, captureFlashPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val rect = boardSquareRect()
            val touchRadius = (rect[4] * 0.068f).coerceAtLeast(28f)
            var bestIdx = -1
            var bestDist = touchRadius

            for (i in 0 until JilkaBoardTopology.NODE_COUNT) {
                val (nx, ny) = nodePixel(i, rect)
                val d = hypot(event.x - nx, event.y - ny)
                if (d <= bestDist) {
                    bestDist = d
                    bestIdx = i
                }
            }

            if (bestIdx != -1) {
                onNodeTapped?.invoke(bestIdx)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
