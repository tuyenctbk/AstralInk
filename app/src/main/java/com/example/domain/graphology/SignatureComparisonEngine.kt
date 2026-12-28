package com.example.domain.graphology

import com.example.data.model.SignatureReading

data class SignatureComparison(
    val latest: SignatureReading,
    val baseline: SignatureReading,
    val scoreDelta: Int,
    val strokeDelta: Int,
    val slantChanged: Boolean,
    val archetypeChanged: Boolean
)

object SignatureComparisonEngine {

    fun compare(
        latest: SignatureReading,
        baseline: SignatureReading
    ): SignatureComparison = SignatureComparison(
        latest = latest,
        baseline = baseline,
        scoreDelta = latest.fengShuiScore - baseline.fengShuiScore,
        strokeDelta = latest.strokeCount - baseline.strokeCount,
        slantChanged = !latest.slantLabel.equals(baseline.slantLabel, ignoreCase = true),
        archetypeChanged = !latest.leadershipStyle.equals(baseline.leadershipStyle, ignoreCase = true)
    )

    fun compareLatestWithIndex(
        history: List<SignatureReading>,
        baselineIndex: Int = 1
    ): SignatureComparison? {
        if (history.size < 2) return null
        val safeIdx = baselineIndex.coerceIn(1, history.lastIndex)
        return compare(latest = history.first(), baseline = history[safeIdx])
    }

    fun formatSignedDelta(delta: Int): String = when {
        delta > 0 -> "+$delta"
        else -> "$delta"
    }
}
