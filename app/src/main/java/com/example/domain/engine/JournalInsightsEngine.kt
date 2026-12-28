package com.example.domain.engine

import com.example.data.model.OracleReading

data class SymbolFrequency(
    val keyword: String,
    val count: Int,
    val isArchetype: Boolean
)

/**
 * Pure-Kotlin Journal & Dream insight engine (offline, deterministic).
 * Extracts dream mood tags and recurring symbols across saved Oracle/Dream entries.
 */
object JournalInsightsEngine {

    val DREAM_MOOD_KEYS = listOf("Vivid", "Peaceful", "Anxious", "Mystical", "Recurring")

    private val ARCHETYPE_KEYWORDS = setOf(
        "water", "ocean", "sea", "river", "rain", "flood", "lake",
        "flying", "flight", "fall", "falling", "sky", "cloud",
        "fire", "flame", "smoke", "storm", "lightning", "wind",
        "snake", "serpent", "cat", "dog", "bird", "wolf", "horse", "dragon", "fish",
        "house", "home", "room", "door", "window", "stairs", "bridge", "road", "path",
        "mirror", "shadow", "light", "moon", "sun", "star", "forest", "tree", "mountain",
        "key", "clock", "ring", "train", "car", "boat", "school", "chase", "voice", "child"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "that", "this", "with", "from", "have", "had", "was", "were",
        "been", "into", "about", "there", "their", "they", "them", "then", "than", "when",
        "where", "what", "which", "while", "will", "would", "could", "should", "very", "just",
        "like", "over", "under", "again", "some", "more", "most", "other", "also", "only",
        "dream", "dreamed", "dreamt", "mood", "felt", "feel", "feeling", "saw", "seen",
        "local", "reflex", "reading", "card", "tarot", "iching", "question", "after", "before"
    )

    fun extractDreamMood(entry: OracleReading): String? {
        if (!entry.mode.equals("DREAM", ignoreCase = true)) return null
        val summary = entry.drawnSummary
        return DREAM_MOOD_KEYS.firstOrNull { mood ->
            summary.contains("$mood Mood", ignoreCase = true) ||
                summary.contains("· $mood", ignoreCase = true)
        }
    }

    fun filterEntries(
        entries: List<OracleReading>,
        modeFilter: String,
        dreamMoodFilter: String?,
        searchQuery: String
    ): List<OracleReading> {
        val trimmed = searchQuery.trim()
        return entries.filter { entry ->
            val matchesMode = when (modeFilter) {
                "ALL" -> true
                "FAVORITES" -> entry.favorite
                else -> entry.mode.equals(modeFilter, ignoreCase = true)
            }
            val matchesMood = if (dreamMoodFilter.isNullOrBlank() || dreamMoodFilter == "ALL") {
                true
            } else {
                extractDreamMood(entry).equals(dreamMoodFilter, ignoreCase = true)
            }
            val matchesKeyword = trimmed.isEmpty() ||
                entry.question.contains(trimmed, ignoreCase = true) ||
                entry.drawnSummary.contains(trimmed, ignoreCase = true) ||
                entry.interpretation.contains(trimmed, ignoreCase = true) ||
                entry.mode.contains(trimmed, ignoreCase = true)
            matchesMode && matchesMood && matchesKeyword
        }.sortedByDescending { it.favorite }
    }

    fun findRecurringSymbols(
        entries: List<OracleReading>,
        maxSymbols: Int = 8
    ): List<SymbolFrequency> {
        if (entries.isEmpty()) return emptyList()
        val entryCounts = mutableMapOf<String, Int>()
        val tokenRegex = Regex("[\\p{L}]{3,}")
        for (entry in entries) {
            val sourceText = if (entry.mode.equals("DREAM", ignoreCase = true)) {
                entry.question
            } else {
                "${entry.question} ${entry.drawnSummary}"
            }
            val uniqueTokens = tokenRegex.findAll(sourceText.lowercase())
                .map { it.value }
                .filter { it !in STOP_WORDS && it.length >= 3 }
                .toSet()
            for (token in uniqueTokens) {
                entryCounts[token] = (entryCounts[token] ?: 0) + 1
            }
        }
        return entryCounts.entries
            .filter { (word, count) ->
                (word in ARCHETYPE_KEYWORDS && count >= 1) || count >= 2
            }
            .map { (word, count) ->
                SymbolFrequency(
                    keyword = word.replaceFirstChar { it.uppercase() },
                    count = count,
                    isArchetype = word in ARCHETYPE_KEYWORDS
                )
            }
            .sortedWith(
                compareByDescending<SymbolFrequency> { it.count }
                    .thenByDescending { it.isArchetype }
                    .thenBy { it.keyword }
            )
            .take(maxSymbols)
    }

    fun moodCounts(entries: List<OracleReading>): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        for (entry in entries) {
            val mood = extractDreamMood(entry) ?: continue
            counts[mood] = (counts[mood] ?: 0) + 1
        }
        return counts
    }
}
