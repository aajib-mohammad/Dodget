package com.daysdots.app.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.daysdots.app.data.CountdownSnapshot
import com.daysdots.app.data.DotOrder
import com.daysdots.app.data.DotShape
import com.daysdots.app.data.PassedDotMode
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class GridGeometry(
    val cols: Int,
    val rows: Int,
    val cellSize: Float,
    val dotRadius: Float,
    val startX: Float,
    val startY: Float
)

/**
 * Fast, lightweight Material 3 Expressive renderer for flat translucent widget
 * backdrops (or rounded center-cropped event photos) and crisp dot grids.
 */
object DotGridRenderer {

    private const val MAX_DOT_BITMAP_PIXELS = 62_000f
    private const val MAX_BG_BITMAP_PIXELS = 48_000f

    fun computeGrid(count: Int, width: Float, height: Float): GridGeometry {
        val safeCount = count.coerceAtLeast(1)
        val safeW = width.coerceAtLeast(1f)
        val safeH = height.coerceAtLeast(1f)

        var bestCols = 1
        var bestRows = safeCount
        var bestCell = 0f
        var bestFill = 0f

        for (cols in 1..safeCount) {
            val rows = ceil(safeCount.toFloat() / cols.toFloat()).toInt()
            val cellW = safeW / cols.toFloat()
            val cellH = safeH / rows.toFloat()
            val cell = min(cellW, cellH)
            val fill = safeCount.toFloat() / (cols * rows).toFloat()

            if (cell > bestCell + 0.01f || (abs(cell - bestCell) <= 0.01f && fill > bestFill)) {
                bestCell = cell
                bestCols = cols
                bestRows = rows
                bestFill = fill
            }
        }

        val radiusRatio = when {
            safeCount <= 40 -> 0.34f
            safeCount <= 100 -> 0.35f
            safeCount <= 260 -> 0.37f
            else -> 0.38f
        }
        val minRadius = if (safeCount > 220) 1.35f else 1.85f
        val dotRadius = (bestCell * radiusRatio).coerceAtLeast(minRadius)

        val gridW = bestCols * bestCell
        val gridH = bestRows * bestCell
        val startX = (safeW - gridW) / 2f
        val startY = (safeH - gridH) / 2f

        return GridGeometry(
            cols = bestCols,
            rows = bestRows,
            cellSize = bestCell,
            dotRadius = dotRadius,
            startX = startX,
            startY = startY
        )
    }

    /**
     * Renders a crisp flat rounded-rect M3 Expressive card background, optionally
     * filled with a center-cropped photo using BitmapShader (reliable across all
     * OxygenOS / ColorOS launchers).
     */
    fun renderCardBackground(
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float,
        fillColorArgb: Int,
        isDark: Boolean,
        showBorder: Boolean,
        photoBitmap: Bitmap? = null,
        photoScrim: Float = 0.48f,
        qualityScale: Float = 1.0f
    ): Bitmap {
        val rawW = widthPx.coerceAtLeast(60).toFloat()
        val rawH = heightPx.coerceAtLeast(60).toFloat()
        val maxPixels = (MAX_BG_BITMAP_PIXELS * qualityScale * qualityScale).coerceAtLeast(10_000f)
        val scale = if (rawW * rawH > maxPixels) {
            sqrt(maxPixels / (rawW * rawH))
        } else 1f

        val bmpW = (rawW * scale).toInt().coerceAtLeast(48)
        val bmpH = (rawH * scale).toInt().coerceAtLeast(48)
        val radius = (cornerRadiusPx * scale).coerceIn(6f, min(bmpW, bmpH) / 2f)
        val strokeW = (1.2f * scale).coerceAtLeast(1f)
        val inset = if (showBorder) strokeW / 2f else 0f

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(inset, inset, bmpW - inset, bmpH - inset)

        if (photoBitmap != null && !photoBitmap.isRecycled && photoBitmap.width > 0 && photoBitmap.height > 0) {
            val scaleCrop = max(
                bmpW.toFloat() / photoBitmap.width.toFloat(),
                bmpH.toFloat() / photoBitmap.height.toFloat()
            )
            val dx = (bmpW - photoBitmap.width * scaleCrop) * 0.5f
            val dy = (bmpH - photoBitmap.height * scaleCrop) * 0.5f

            val shaderMatrix = Matrix().apply {
                setScale(scaleCrop, scaleCrop)
                postTranslate(dx, dy)
            }
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                shader = BitmapShader(photoBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(shaderMatrix)
                }
            }
            canvas.drawRoundRect(rect, radius, radius, photoPaint)

            // Flat dark scrim for crisp readability over any photo
            val scrimAlpha = (photoScrim.coerceIn(0f, 0.85f) * 255f).toInt()
            if (scrimAlpha > 0) {
                val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.argb(scrimAlpha, 10, 12, 16)
                }
                canvas.drawRoundRect(rect, radius, radius, scrimPaint)
            }
        } else {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColorArgb
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)
        }

        if (showBorder) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
                color = if (photoBitmap != null || isDark) {
                    Color.argb(62, 255, 255, 255)
                } else {
                    Color.argb(26, 16, 20, 28)
                }
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }

        return bitmap
    }

    fun renderBitmap(
        snapshot: CountdownSnapshot,
        targetWidthPx: Int,
        targetHeightPx: Int,
        isDark: Boolean,
        enableGlow: Boolean = false,
        qualityScale: Float = 1.0f
    ): Bitmap {
        val rawW = targetWidthPx.coerceAtLeast(48).toFloat()
        val rawH = targetHeightPx.coerceAtLeast(36).toFloat()
        val maxPixels = (MAX_DOT_BITMAP_PIXELS * qualityScale * qualityScale).coerceAtLeast(12_000f)
        val rawPixels = rawW * rawH
        val scale = if (rawPixels > maxPixels) {
            sqrt(maxPixels / rawPixels)
        } else 1f

        val bmpW = (rawW * scale).toInt().coerceAtLeast(48)
        val bmpH = (rawH * scale).toInt().coerceAtLeast(36)

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val padding = (min(bmpW, bmpH) * 0.035f).coerceAtLeast(3f)
        val grid = computeGrid(
            count = snapshot.totalDots,
            width = bmpW - padding * 2f,
            height = bmpH - padding * 2f
        )

        val activeColor = snapshot.event.resolvedDotColor(isDark)
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = activeColor
        }

        val showGlow = enableGlow && isDark && grid.cellSize >= 10f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(
                44,
                Color.red(activeColor),
                Color.green(activeColor),
                Color.blue(activeColor)
            )
        }

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (grid.dotRadius * 0.28f).coerceAtLeast(1.2f)
            color = if (isDark) Color.argb(210, 255, 255, 255) else Color.argb(185, 20, 24, 34)
        }

        val dimmedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDark) Color.argb(46, 226, 232, 240) else Color.argb(50, 30, 35, 45)
        }

        val removePassed = snapshot.event.passedDotMode == PassedDotMode.REMOVE
        val totalDots = snapshot.totalDots
        val activeCount = snapshot.activeDots
        val passedCount = snapshot.passedDots
        val shape = snapshot.event.dotShape
        val calendarOrder = snapshot.event.dotOrder == DotOrder.CALENDAR_ORDER
        val highlightToday = snapshot.event.highlightTodayDot && activeCount > 0 && grid.cellSize >= 9f
        val todayIndex = if (calendarOrder) passedCount else (activeCount - 1)

        val rect = RectF()
        val path = Path()

        for (index in 0 until totalDots) {
            val isActive = if (calendarOrder) index >= passedCount else index < activeCount
            if (!isActive && removePassed) continue

            val col = index % grid.cols
            val row = index / grid.cols
            val cx = padding + grid.startX + (col + 0.5f) * grid.cellSize
            val cy = padding + grid.startY + (row + 0.5f) * grid.cellSize
            val r = if (isActive) grid.dotRadius else grid.dotRadius * 0.86f

            if (isActive) {
                if (showGlow) {
                    drawDot(canvas, shape, cx, cy, r * 1.38f, glowPaint, rect, path)
                }
                drawDot(canvas, shape, cx, cy, r, activePaint, rect, path)
                if (highlightToday && index == todayIndex) {
                    drawDot(canvas, shape, cx, cy, r * 1.30f, ringPaint, rect, path)
                }
            } else {
                drawDot(canvas, shape, cx, cy, r, dimmedPaint, rect, path)
            }
        }

        return bitmap
    }

    private fun drawDot(
        canvas: Canvas,
        shape: DotShape,
        cx: Float,
        cy: Float,
        radius: Float,
        paint: Paint,
        rect: RectF,
        path: Path
    ) {
        when (shape) {
            DotShape.CIRCLE -> canvas.drawCircle(cx, cy, radius, paint)
            DotShape.SQUIRCLE -> {
                rect.set(cx - radius, cy - radius, cx + radius, cy + radius)
                val corner = radius * 0.56f
                canvas.drawRoundRect(rect, corner, corner, paint)
            }
            DotShape.DIAMOND -> {
                path.reset()
                path.moveTo(cx, cy - radius * 1.12f)
                path.lineTo(cx + radius * 1.12f, cy)
                path.lineTo(cx, cy + radius * 1.12f)
                path.lineTo(cx - radius * 1.12f, cy)
                path.close()
                canvas.drawPath(path, paint)
            }
        }
    }
}
