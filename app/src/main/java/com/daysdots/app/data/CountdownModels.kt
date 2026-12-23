package com.daysdots.app.data

import android.graphics.Color as AndroidColor
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ItemKind(val label: String) {
    DOT_WIDGET("Tasks"),
    EVENT_COUNTER("Events")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class PassedDotMode(val label: String) {
    DIM("Dim passed"),
    REMOVE("Remove dot")
}

enum class GridDensityMode(val label: String) {
    EXACT("Exact 1-to-1"),
    COMPACT("Compact grid")
}

enum class DotShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Rounded"),
    DIAMOND("Diamond")
}

enum class DotOrder(val label: String) {
    REMAINING_FIRST("Remaining first"),
    CALENDAR_ORDER("Passed first")
}

enum class CounterFormat(val label: String) {
    DAYS_LEFT("Days Left"),
    ELAPSED_RATIO("Elapsed / Total"),
    PERCENT_LEFT("% Left")
}

enum class EventCounterStyle(val label: String, val shortLabel: String) {
    BIG_DAYS("Big Days", "Days"),
    YMD_BREAKDOWN("Months & Days", "Mo/D"),
    WEEKS_DAYS("Weeks & Days", "Wk/D"),
    DAYS_HOURS("Days & Hours", "D/Hr"),
    MINIMAL_PILL("Minimal Badge", "Badge")
}

enum class AccentColor(
    val label: String,
    val darkColorArgb: Int,
    val lightColorArgb: Int
) {
    WHITE("White", 0xFFF5F6F8.toInt(), 0xFF1F232A.toInt()),
    ORANGE("Orange", 0xFFFF8A3D.toInt(), 0xFFE86416.toInt()),
    CORAL("Coral", 0xFFFF6B6B.toInt(), 0xFFD93F3F.toInt()),
    AMBER("Amber", 0xFFFFC145.toInt(), 0xFFC77E00.toInt()),
    MINT("Mint", 0xFF4CE0B3.toInt(), 0xFF139B73.toInt()),
    EMERALD("Emerald", 0xFF34D399.toInt(), 0xFF0E8A5D.toInt()),
    CYAN("Cyan", 0xFF4CC9F0.toInt(), 0xFF0A84B5.toInt()),
    SKY("Sky", 0xFF60A5FA.toInt(), 0xFF2563EB.toInt()),
    LAVENDER("Lavender", 0xFFA78BFA.toInt(), 0xFF6D28D9.toInt()),
    ROSE("Rose", 0xFFF472B6.toInt(), 0xFFBE185D.toInt()),
    CUSTOM("Custom", 0xFFFF8A3D.toInt(), 0xFFE86416.toInt());

    fun colorFor(isDark: Boolean, customHex: Int? = null): Int {
        if (this == CUSTOM && customHex != null) return customHex or (0xFF shl 24)
        return if (isDark) darkColorArgb else lightColorArgb
    }
}

enum class WidgetBgPreset(
    val label: String,
    val darkBaseRgb: Int,
    val lightBaseRgb: Int
) {
    AUTO("M3 Auto", 0x1A1D24, 0xF3F5F8),
    OBSIDIAN("Charcoal", 0x101216, 0xECEEF2),
    OLED("Pure Black", 0x000000, 0xFFFFFF),
    SLATE("Slate", 0x15202E, 0xE6EEF8),
    ESPRESSO("Espresso", 0x221814, 0xF6EDE6),
    FOREST("Forest", 0x12221C, 0xE4F3EC),
    PLUM("Plum", 0x211528, 0xF2E9F7),
    SAND("Sand", 0x262118, 0xF7F1E4),
    CUSTOM("Custom", 0x1E222E, 0xEEF1F6);

    fun resolveColor(
        isDark: Boolean,
        opacity: Float,
        customRgb: Int? = null,
        systemSeedArgb: Int? = null
    ): Int {
        val alpha = (opacity.coerceIn(0.20f, 1.0f) * 255f).roundToInt()
        val rgb = when {
            this == CUSTOM && customRgb != null -> customRgb and 0x00FFFFFF
            this == AUTO && systemSeedArgb != null -> blendRgb(
                if (isDark) darkBaseRgb else lightBaseRgb,
                systemSeedArgb and 0x00FFFFFF,
                if (isDark) 0.16f else 0.12f
            )
            isDark -> darkBaseRgb
            else -> lightBaseRgb
        }
        return AndroidColor.argb(
            alpha,
            (rgb shr 16) and 0xFF,
            (rgb shr 8) and 0xFF,
            rgb and 0xFF
        )
    }

    private fun blendRgb(base: Int, tint: Int, ratio: Float): Int {
        val r = (((base shr 16) and 0xFF) * (1f - ratio) + ((tint shr 16) and 0xFF) * ratio).roundToInt()
        val g = (((base shr 8) and 0xFF) * (1f - ratio) + ((tint shr 8) and 0xFF) * ratio).roundToInt()
        val b = ((base and 0xFF) * (1f - ratio) + (tint and 0xFF) * ratio).roundToInt()
        return (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
    }
}

enum class PreviewWidgetSize(
    val label: String,
    val widthDp: Int,
    val heightDp: Int,
    val subtitle: String
) {
    SMALL_2X2("2×2", 156, 156, "Compact"),
    TALL_2X4("2×4", 156, 276, "Tall"),
    WIDE_4X2("4×2", 304, 148, "Wide"),
    LARGE_4X4("4×4", 296, 268, "Large"),
    PANO_6X2("6×2", 390, 136, "Tablet Wide"),
    SHOWCASE_6X4("6×4", 390, 232, "Tablet XL"),
    ULTRA_8X2("8×2", 468, 128, "Ultra-Wide"),
    BOARD_8X4("8×4", 468, 224, "Wide Board"),
    CINEMA_10X2("10×2", 548, 120, "Cinema Strip"),
    STUDIO_10X4("10×4", 548, 212, "Studio"),
    CANVAS_10X6("10×6", 548, 294, "Full Canvas"),
    MEGA_12X4("12×4", 620, 200, "Mega Tablet")
}

val EVENT_EMOJIS = listOf("", "✈️", "🎂", "🎯", "🏖️", "🎓", "🚀", "❤️", "🏠", "🎉", "🗓️", "⭐")

data class CountdownEvent(
    val id: String,
    val title: String,
    val startDateIso: String,
    val targetDateIso: String,
    val kind: ItemKind = ItemKind.DOT_WIDGET,
    // Shared dot settings
    val passedDotMode: PassedDotMode = PassedDotMode.DIM,
    val gridDensityMode: GridDensityMode = GridDensityMode.EXACT,
    val accentColor: AccentColor = AccentColor.ORANGE,
    val customDotColorArgb: Int? = null,
    val bgPreset: WidgetBgPreset = WidgetBgPreset.AUTO,
    val customBgColorRgb: Int? = null,
    val dotShape: DotShape = DotShape.CIRCLE,
    val dotOrder: DotOrder = DotOrder.REMAINING_FIRST,
    val counterFormat: CounterFormat = CounterFormat.DAYS_LEFT,
    val showTitle: Boolean = true,
    val showTargetDate: Boolean = true,
    val showProgress: Boolean = true,
    val highlightTodayDot: Boolean = true,
    // Event Counter (target-date-only) settings
    val eventSubtitle: String = "",
    val eventEmoji: String = "",
    val eventCounterStyle: EventCounterStyle = EventCounterStyle.BIG_DAYS,
    val eventShowDots: Boolean = true,
    val eventDotWindowDays: Int = 60,
    val eventImagePath: String? = null,
    val eventImageScrim: Float = 0.48f,
    val eventCountUpAfter: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val startDate: LocalDate
        get() = runCatching { LocalDate.parse(startDateIso) }.getOrDefault(LocalDate.now())

    val targetDate: LocalDate
        get() = runCatching { LocalDate.parse(targetDateIso) }.getOrDefault(LocalDate.now().plusDays(30))

    fun resolvedDotColor(isDark: Boolean): Int =
        accentColor.colorFor(isDark, customDotColorArgb)

    fun snapshot(
        today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
        nowTime: LocalDateTime = LocalDateTime.now(ZoneId.systemDefault())
    ): CountdownSnapshot {
        val target = targetDate
        val rawRemaining = ChronoUnit.DAYS.between(today, target).toInt()
        val isPast = rawRemaining < 0
        val remainingDays = rawRemaining.coerceAtLeast(0)

        // For Events: target-date-only mode uses a clean backward dot window
        val effectiveStart = if (kind == ItemKind.EVENT_COUNTER) {
            val window = eventDotWindowDays.coerceIn(7, 365).toLong()
            target.minusDays(window)
        } else {
            startDate
        }

        val totalDays = ChronoUnit.DAYS.between(effectiveStart, target).toInt().coerceAtLeast(1)
        val passedDays = (totalDays - remainingDays).coerceIn(0, totalDays)

        val useCompact = totalDays > 100 && gridDensityMode == GridDensityMode.COMPACT
        val totalDots = if (useCompact) 100 else totalDays
        val activeDots = if (totalDots == totalDays) {
            remainingDays.coerceIn(0, totalDots)
        } else {
            val ratio = remainingDays.toDouble() / totalDays.toDouble()
            val rounded = (ratio * totalDots).roundToInt()
            when {
                remainingDays <= 0 -> 0
                rounded == 0 -> 1
                else -> rounded.coerceIn(0, totalDots)
            }
        }
        val passedDots = (totalDots - activeDots).coerceIn(0, totalDots)

        val percentComplete = ((passedDays.toFloat() / totalDays.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
        val percentLeft = (100 - percentComplete).coerceIn(0, 100)

        val counterNumber: String
        val counterCaption: String

        if (kind == ItemKind.EVENT_COUNTER) {
            val absDays = abs(rawRemaining)
            when (eventCounterStyle) {
                EventCounterStyle.BIG_DAYS -> when {
                    rawRemaining > 1 -> {
                        counterNumber = rawRemaining.toString()
                        counterCaption = "DAYS TO GO"
                    }
                    rawRemaining == 1 -> {
                        counterNumber = "1"
                        counterCaption = "DAY TO GO"
                    }
                    rawRemaining == 0 -> {
                        counterNumber = "TODAY"
                        counterCaption = "IT'S HERE"
                    }
                    eventCountUpAfter -> {
                        counterNumber = absDays.toString()
                        counterCaption = if (absDays == 1) "DAY SINCE" else "DAYS SINCE"
                    }
                    else -> {
                        counterNumber = "0"
                        counterCaption = "COMPLETED"
                    }
                }
                EventCounterStyle.YMD_BREAKDOWN -> {
                    val from = if (rawRemaining >= 0) today else target
                    val to = if (rawRemaining >= 0) target else today
                    val period = java.time.Period.between(from, to)
                    val parts = buildList {
                        if (period.years > 0) add("${period.years}Y")
                        if (period.months > 0) add("${period.months}M")
                        if (period.days > 0 || isEmpty()) add("${period.days}D")
                    }
                    counterNumber = parts.joinToString(" ")
                    counterCaption = when {
                        rawRemaining == 0 -> "TODAY"
                        rawRemaining > 0 -> "REMAINING"
                        eventCountUpAfter -> "AGO"
                        else -> "COMPLETED"
                    }
                }
                EventCounterStyle.WEEKS_DAYS -> {
                    val weeks = absDays / 7
                    val days = absDays % 7
                    counterNumber = if (weeks > 0) "${weeks}W ${days}D" else "${days}D"
                    counterCaption = when {
                        rawRemaining == 0 -> "TODAY"
                        rawRemaining > 0 -> "LEFT"
                        eventCountUpAfter -> "SINCE"
                        else -> "COMPLETED"
                    }
                }
                EventCounterStyle.DAYS_HOURS -> {
                    if (rawRemaining > 0) {
                        val hoursLeft = (23 - nowTime.hour).coerceAtLeast(0)
                        counterNumber = "${rawRemaining}D ${hoursLeft}H"
                        counterCaption = "COUNTDOWN"
                    } else if (rawRemaining == 0) {
                        val hoursLeft = (23 - nowTime.hour).coerceAtLeast(0)
                        counterNumber = "${hoursLeft}H"
                        counterCaption = "TODAY"
                    } else if (eventCountUpAfter) {
                        counterNumber = "${absDays}D"
                        counterCaption = "SINCE"
                    } else {
                        counterNumber = "DONE"
                        counterCaption = "FINISHED"
                    }
                }
                EventCounterStyle.MINIMAL_PILL -> {
                    counterNumber = when {
                        rawRemaining == 0 -> "TODAY"
                        rawRemaining > 0 -> "IN ${rawRemaining}D"
                        eventCountUpAfter -> "${absDays}D AGO"
                        else -> "DONE"
                    }
                    counterCaption = if (rawRemaining == 0) "EVENT DAY" else target.formatCompact().uppercase()
                }
            }
        } else {
            when (counterFormat) {
                CounterFormat.DAYS_LEFT -> when {
                    rawRemaining > 1 -> {
                        counterNumber = rawRemaining.toString()
                        counterCaption = "DAYS LEFT"
                    }
                    rawRemaining == 1 -> {
                        counterNumber = "1"
                        counterCaption = "DAY LEFT"
                    }
                    rawRemaining == 0 -> {
                        counterNumber = "0"
                        counterCaption = "TODAY"
                    }
                    else -> {
                        counterNumber = (-rawRemaining).toString()
                        counterCaption = if (-rawRemaining == 1) "DAY AGO" else "DAYS AGO"
                    }
                }
                CounterFormat.ELAPSED_RATIO -> {
                    counterNumber = "$passedDays"
                    counterCaption = "OF $totalDays DAYS"
                }
                CounterFormat.PERCENT_LEFT -> {
                    counterNumber = "$percentLeft%"
                    counterCaption = "REMAINING"
                }
            }
        }

        return CountdownSnapshot(
            event = this,
            totalDays = totalDays,
            remainingDays = remainingDays,
            rawRemainingDays = rawRemaining,
            passedDays = passedDays,
            totalDots = totalDots,
            activeDots = activeDots,
            passedDots = passedDots,
            isCompactScaled = useCompact,
            isPast = isPast,
            counterNumber = counterNumber,
            counterCaption = counterCaption,
            percentComplete = percentComplete,
            percentLeft = percentLeft
        )
    }
}

data class CountdownSnapshot(
    val event: CountdownEvent,
    val totalDays: Int,
    val remainingDays: Int,
    val rawRemainingDays: Int,
    val passedDays: Int,
    val totalDots: Int,
    val activeDots: Int,
    val passedDots: Int,
    val isCompactScaled: Boolean,
    val isPast: Boolean,
    val counterNumber: String,
    val counterCaption: String,
    val percentComplete: Int,
    val percentLeft: Int
)

data class AppState(
    val events: List<CountdownEvent> = emptyList(),
    val widgetAssignments: Map<Int, String> = emptyMap(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useSystemColors: Boolean = true,
    val customAppAccentArgb: Int = 0xFFFF8A3D.toInt(),
    val navBarScale: Float = 1.0f,
    val widgetBgOpacity: Float = 0.88f,
    val widgetCornerRadiusDp: Int = 24,
    val widgetShowBorder: Boolean = true,
    val widgetDotGlow: Boolean = false,
    val batteryBannerDismissed: Boolean = false,
    val hapticsEnabled: Boolean = true
)

private val displayDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
private val compactDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

fun LocalDate.formatDisplay(): String = format(displayDateFormatter)
fun LocalDate.formatCompact(): String = format(compactDateFormatter)

val APP_ACCENT_SWATCHES = listOf(
    0xFFFF8A3D.toInt() to "Orange",
    0xFF4CC9F0.toInt() to "Cyan",
    0xFF4CE0B3.toInt() to "Mint",
    0xFFA78BFA.toInt() to "Iris",
    0xFFFF6B6B.toInt() to "Coral",
    0xFFF472B6.toInt() to "Rose",
    0xFFFFC145.toInt() to "Amber",
    0xFF60A5FA.toInt() to "Sky"
)

fun Int.toHexRgb(): String = String.format("#%06X", this and 0x00FFFFFF)
