package com.daysdots.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.data.AppState
import com.daysdots.app.data.CountdownSnapshot
import com.daysdots.app.data.DotOrder
import com.daysdots.app.data.DotShape
import com.daysdots.app.data.EventImageStore
import com.daysdots.app.data.ItemKind
import com.daysdots.app.data.PassedDotMode
import com.daysdots.app.data.PreviewWidgetSize
import com.daysdots.app.data.formatCompact
import com.daysdots.app.data.formatDisplay
import com.daysdots.app.ui.theme.LocalGlassPalette
import com.daysdots.app.widget.DotGridRenderer
import kotlin.math.min

/**
 * Fast Material 3 Expressive preview matching the home screen widget across all
 * 12 phone/tablet/ultra-wide sizes, Event counter styles, and custom Event photos.
 */
@Composable
fun DotGridPreviewCard(
    snapshot: CountdownSnapshot,
    size: PreviewWidgetSize,
    appState: AppState,
    modifier: Modifier = Modifier,
    overrideOpacity: Float? = null,
    overrideCornerDp: Int? = null
) {
    val palette = LocalGlassPalette.current
    val event = snapshot.event
    val isEvent = event.kind == ItemKind.EVENT_COUNTER

    val opacity = overrideOpacity ?: appState.widgetBgOpacity
    val cornerDp = overrideCornerDp ?: appState.widgetCornerRadiusDp

    val systemSeedArgb = if (appState.useSystemColors) palette.accentArgb else null
    val cardColorArgb = event.bgPreset.resolveColor(
        isDark = palette.isDark,
        opacity = opacity,
        customRgb = event.customBgColorRgb,
        systemSeedArgb = systemSeedArgb
    )

    val photoBitmap = remember(event.eventImagePath) {
        EventImageStore.loadBitmap(event.eventImagePath)?.asImageBitmap()
    }
    val hasPhoto = photoBitmap != null

    val lum = (0.299 * android.graphics.Color.red(cardColorArgb) +
        0.587 * android.graphics.Color.green(cardColorArgb) +
        0.114 * android.graphics.Color.blue(cardColorArgb)) / 255.0
    val effectiveDarkCard = hasPhoto || if (opacity < 0.48f) palette.isDark else lum < 0.56

    val primaryText = if (effectiveDarkCard) Color(0xFFF7F8FA) else Color(0xFF141820)
    val secondaryText = if (effectiveDarkCard) Color(0xCCF7F8FA) else Color(0xA6141820)
    val subtleText = if (effectiveDarkCard) Color(0x94F7F8FA) else Color(0x78141820)

    val shape = RoundedCornerShape(cornerDp.dp)
    val isWide = size.widthDp >= 280 && size.widthDp.toFloat() / size.heightDp.toFloat() >= 1.42f
    val isUltraWide = size.widthDp >= 460 && isWide
    val isLarge = size.widthDp >= 280 && size.heightDp >= 220 && !isWide
    val isTall = size.widthDp < 220 && size.heightDp >= 220
    val showDots = if (isEvent) event.eventShowDots else true

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availW = maxWidth
        val scale = if (size.widthDp.dp > availW) availW / size.widthDp.dp else 1f
        val drawW = size.widthDp.dp * scale
        val drawH = size.heightDp.dp * scale

        val borderMod = if (appState.widgetShowBorder) {
            Modifier.border(
                width = 1.dp,
                color = if (effectiveDarkCard) Color(0x2EFFFFFF) else Color(0x20141820),
                shape = shape
            )
        } else Modifier

        val titlePrefix = if (isEvent && event.eventEmoji.isNotBlank()) "${event.eventEmoji} " else ""
        val metaParts = mutableListOf<String>()
        if (isEvent && event.eventSubtitle.isNotBlank() && !isTall) {
            metaParts += event.eventSubtitle
        }
        if (event.showTargetDate) {
            metaParts += if (isWide || isLarge) event.targetDate.formatDisplay() else event.targetDate.formatCompact()
        }
        if (event.showProgress && showDots) {
            metaParts += "${snapshot.percentComplete}%"
        }
        val metaText = metaParts.joinToString(" · ")

        val textLenScale = when {
            snapshot.counterNumber.length >= 7 -> 0.66f
            snapshot.counterNumber.length >= 5 -> 0.78f
            else -> 1.0f
        }

        Box(
            modifier = Modifier
                .width(drawW)
                .height(drawH)
                .clip(shape)
                .background(Color(cardColorArgb))
                .then(borderMod)
        ) {
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0A0C10).copy(alpha = event.eventImageScrim))
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((14f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(if (!showDots) 1f else if (isUltraWide) 0.70f else 0.90f)
                            .padding(end = if (showDots) (10f * scale).dp else 0.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (event.showTitle) {
                            Text(
                                text = "$titlePrefix${event.title.uppercase()}",
                                color = secondaryText,
                                fontSize = (11f * scale.coerceAtLeast(0.76f)).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height((2f * scale).dp))
                        }
                        Text(
                            text = snapshot.counterNumber,
                            color = primaryText,
                            fontSize = ((if (isUltraWide) 40f else 34f) * scale * textLenScale).sp,
                            lineHeight = ((if (isUltraWide) 42f else 36f) * scale * textLenScale).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.2).sp,
                            maxLines = 1
                        )
                        Text(
                            text = snapshot.counterCaption,
                            color = subtleText,
                            fontSize = (9.5f * scale.coerceAtLeast(0.76f)).sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                        if (metaText.isNotEmpty()) {
                            Spacer(modifier = Modifier.height((4f * scale).dp))
                            Text(
                                text = metaText,
                                color = subtleText,
                                fontSize = (9.5f * scale.coerceAtLeast(0.75f)).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (showDots) {
                        DotGridCanvas(
                            snapshot = snapshot,
                            effectiveDark = effectiveDarkCard,
                            enableGlow = appState.widgetDotGlow,
                            modifier = Modifier
                                .weight(if (isUltraWide) 1.55f else 1.25f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(((if (isLarge) 16f else 13f) * scale).dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (event.showTitle) {
                            Text(
                                text = "$titlePrefix${event.title.uppercase()}",
                                color = secondaryText,
                                fontSize = ((if (isLarge) 12f else 10.5f) * scale.coerceAtLeast(0.8f)).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if ((isLarge || isTall) && metaText.isNotEmpty()) {
                            Text(
                                text = if (isTall && event.showProgress && showDots) "${snapshot.percentComplete}%" else metaText,
                                color = subtleText,
                                fontSize = (9.5f * scale.coerceAtLeast(0.78f)).sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = snapshot.counterNumber,
                            color = primaryText,
                            fontSize = ((if (isLarge) 40f else if (isTall) 32f else 28f) * scale * textLenScale).sp,
                            lineHeight = ((if (isLarge) 42f else if (isTall) 34f else 30f) * scale * textLenScale).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.1).sp,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width((5f * scale).dp))
                        Text(
                            text = snapshot.counterCaption,
                            color = subtleText,
                            fontSize = ((if (isLarge) 10.5f else 9f) * scale.coerceAtLeast(0.78f)).sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = ((if (isLarge) 6f else 4f) * scale).dp)
                        )
                    }

                    if (showDots) {
                        Spacer(modifier = Modifier.height(((if (isLarge) 10f else 8f) * scale).dp))
                        DotGridCanvas(
                            snapshot = snapshot,
                            effectiveDark = effectiveDarkCard,
                            enableGlow = appState.widgetDotGlow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else if (metaText.isNotEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = metaText,
                            color = subtleText,
                            fontSize = (10f * scale.coerceAtLeast(0.8f)).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DotGridCanvas(
    snapshot: CountdownSnapshot,
    modifier: Modifier = Modifier,
    effectiveDark: Boolean? = null,
    enableGlow: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val isDark = effectiveDark ?: palette.isDark
    val activeColor = Color(snapshot.event.resolvedDotColor(isDark))
    val dimmedColor = if (isDark) Color(0x2EE2E8F0) else Color(0x321E232D)
    val glowColor = activeColor.copy(alpha = 0.20f)
    val ringColor = if (isDark) Color(0xD2FFFFFF) else Color(0xBA141822)

    val removePassed = snapshot.event.passedDotMode == PassedDotMode.REMOVE
    val dotShape = snapshot.event.dotShape
    val calendarOrder = snapshot.event.dotOrder == DotOrder.CALENDAR_ORDER
    val highlightToday = snapshot.event.highlightTodayDot && snapshot.activeDots > 0
    val todayIndex = if (calendarOrder) snapshot.passedDots else (snapshot.activeDots - 1)
    val reusablePath = remember { Path() }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = (min(size.width, size.height) * 0.035f).coerceAtLeast(2f)
            val grid = DotGridRenderer.computeGrid(
                count = snapshot.totalDots,
                width = size.width - pad * 2f,
                height = size.height - pad * 2f
            )
            val showGlow = enableGlow && isDark && grid.cellSize >= 9f
            val showRing = highlightToday && grid.cellSize >= 9f
            val ringStroke = Stroke(width = (grid.dotRadius * 0.26f).coerceAtLeast(1f))

            for (index in 0 until snapshot.totalDots) {
                val isActive = if (calendarOrder) index >= snapshot.passedDots else index < snapshot.activeDots
                if (!isActive && removePassed) continue

                val col = index % grid.cols
                val row = index / grid.cols
                val center = Offset(
                    x = pad + grid.startX + (col + 0.5f) * grid.cellSize,
                    y = pad + grid.startY + (row + 0.5f) * grid.cellSize
                )
                val r = if (isActive) grid.dotRadius else grid.dotRadius * 0.86f

                if (isActive) {
                    if (showGlow) drawDotShape(dotShape, center, r * 1.38f, glowColor, null, reusablePath)
                    drawDotShape(dotShape, center, r, activeColor, null, reusablePath)
                    if (showRing && index == todayIndex) {
                        drawDotShape(dotShape, center, r * 1.30f, ringColor, ringStroke, reusablePath)
                    }
                } else {
                    drawDotShape(dotShape, center, r, dimmedColor, null, reusablePath)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDotShape(
    shape: DotShape,
    center: Offset,
    radius: Float,
    color: Color,
    stroke: Stroke?,
    path: Path
) {
    when (shape) {
        DotShape.CIRCLE -> {
            if (stroke != null) {
                drawCircle(color = color, radius = radius, center = center, style = stroke)
            } else {
                drawCircle(color = color, radius = radius, center = center)
            }
        }
        DotShape.SQUIRCLE -> {
            val topLeft = Offset(center.x - radius, center.y - radius)
            val rectSize = Size(radius * 2f, radius * 2f)
            val cr = CornerRadius(radius * 0.56f, radius * 0.56f)
            if (stroke != null) {
                drawRoundRect(color = color, topLeft = topLeft, size = rectSize, cornerRadius = cr, style = stroke)
            } else {
                drawRoundRect(color = color, topLeft = topLeft, size = rectSize, cornerRadius = cr)
            }
        }
        DotShape.DIAMOND -> {
            val d = radius * 1.12f
            path.reset()
            path.moveTo(center.x, center.y - d)
            path.lineTo(center.x + d, center.y)
            path.lineTo(center.x, center.y + d)
            path.lineTo(center.x - d, center.y)
            path.close()
            if (stroke != null) {
                drawPath(path = path, color = color, style = stroke)
            } else {
                drawPath(path = path, color = color)
            }
        }
    }
}
