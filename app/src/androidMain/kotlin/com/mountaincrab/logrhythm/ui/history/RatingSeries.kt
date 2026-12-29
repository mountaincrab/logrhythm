package com.mountaincrab.logrhythm.ui.history

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class RatingEntry(val time: LocalDateTime, val rating: Int)
internal data class RatingDot(val x: Float, val entry: RatingEntry)
internal data class RatingSeries(
    val dots: List<RatingDot>,
    val average: Double?,
    val rolling: List<Float?>,
)

// x is a fraction of the plot width. Each calendar day occupies an equal-width column.
internal fun ratingSeries(
    entries: List<RatingEntry>,
    start: LocalDate,
    end: LocalDate,
    individual: Boolean,
    window: Int?,
): RatingSeries {
    val days = ChronoUnit.DAYS.between(start, end).toInt() + 1
    if (days <= 0) return RatingSeries(emptyList(), null, emptyList())
    val byDay = entries.groupBy { it.time.toLocalDate() }
    val dots = mutableListOf<RatingDot>()
    val rolling = mutableListOf<Float?>()
    val lookback = if (individual && window != null) window - 1 else 0
    var sum = 0
    var count = 0
    // Include earlier entries only in the trailing window, never in the range average.
    for (i in -lookback until days) {
        val day = start.plusDays(i.toLong())
        val logged = byDay[day].orEmpty()
        if (lookback > 0) {
            val expired = if (i > 0) byDay[day.minusDays(lookback + 1L)].orEmpty() else emptyList()
            sum += logged.sumOf { it.rating } - expired.sumOf { it.rating }
            count += logged.size - expired.size
            if (i >= 0) rolling.add(if (count > 0) sum.toFloat() / count else null)
        }
        if (i < 0) continue
        if (individual) {
            for (entry in logged) {
                val fraction = entry.time.toLocalTime().toSecondOfDay() / 86400f
                dots.add(RatingDot((i + fraction) / days, entry))
            }
        } else {
            logged.maxByOrNull { it.rating }?.let { dots.add(RatingDot((i + 0.5f) / days, it)) }
        }
    }
    return RatingSeries(dots, dots.takeIf { it.isNotEmpty() }?.map { it.entry.rating }?.average(), rolling)
}
