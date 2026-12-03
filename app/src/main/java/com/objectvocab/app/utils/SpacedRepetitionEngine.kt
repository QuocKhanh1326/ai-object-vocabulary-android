package com.objectvocab.app.utils

import com.objectvocab.app.data.model.SrsCard
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SrsUpdateResult(
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewAt: Long
)

object SpacedRepetitionEngine {

    const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private const val MIN_EASE_FACTOR = 1.3
    private const val MAX_EASE_FACTOR = 3.0
    private const val DEFAULT_EASE_FACTOR = 2.5

    fun calculateNextReview(
        current: SrsCard?,
        difficulty: String,
        nowMillis: Long = System.currentTimeMillis()
    ): SrsUpdateResult {
        val prevReps = current?.repetitions ?: 0
        val prevInterval = current?.intervalDays ?: 0
        val prevEase = (current?.easeFactor ?: DEFAULT_EASE_FACTOR)
            .coerceIn(MIN_EASE_FACTOR, MAX_EASE_FACTOR)

        val newReps: Int
        val newInterval: Int
        val newEase: Double

        when (difficulty) {
            "easy" -> {
                newInterval = when (prevReps) {
                    0 -> 4
                    1 -> 7
                    else -> max(prevInterval + 2, (prevInterval * prevEase * 1.3).roundToInt())
                }
                newReps = prevReps + 1
                newEase = min(MAX_EASE_FACTOR, prevEase + 0.15)
            }
            "normal" -> {
                newInterval = when (prevReps) {
                    0 -> 1
                    1 -> 3
                    else -> max(prevInterval + 1, (prevInterval * prevEase).roundToInt())
                }
                newReps = prevReps + 1
                newEase = prevEase
            }
            else -> {
                newInterval = 1
                newReps = 0
                newEase = max(MIN_EASE_FACTOR, prevEase - 0.2)
            }
        }

        val cappedInterval = newInterval.coerceIn(1, 365)
        return SrsUpdateResult(
            repetitions = newReps,
            intervalDays = cappedInterval,
            easeFactor = newEase,
            nextReviewAt = nowMillis + cappedInterval * MILLIS_PER_DAY
        )
    }

    fun previewIntervalLabel(current: SrsCard?, difficulty: String): String {
        if (difficulty == "hard") return "Lặp lại"
        val days = calculateNextReview(current, difficulty).intervalDays
        return formatDays(days)
    }

    fun formatDays(days: Int): String = when {
        days <= 1 -> "1 ngày"
        days < 14 -> "$days ngày"
        days < 60 -> "${days / 7} tuần"
        else -> "${days / 30} tháng"
    }
}
