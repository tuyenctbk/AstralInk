package com.example.domain.engine

import kotlin.math.abs

data class DailyTarotDraw(
    val dateIso: String,
    val card: TarotCard,
    val reversed: Boolean
)

/**
 * Pure-Kotlin deterministic Daily Tarot Card generator (0 API cost).
 * Produces one consistent Major Arcana reflection card per calendar day for a given birth profile.
 */
object DailyTarotEngine {

    fun drawForDate(
        dateIso: String,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int
    ): DailyTarotDraw {
        val deck = OracleCatalog.majorArcana
        val seedStr = "$dateIso|$birthYear-$birthMonth-$birthDay"
        var hash = 17L
        for (ch in seedStr) {
            hash = hash * 31L + ch.code.toLong()
        }
        val positiveHash = abs(hash)
        val cardIdx = (positiveHash % deck.size.toLong()).toInt()
        val reversed = ((positiveHash / deck.size.toLong()) % 5L) == 0L // ~20% reversed
        return DailyTarotDraw(
            dateIso = dateIso,
            card = deck[cardIdx],
            reversed = reversed
        )
    }
}
