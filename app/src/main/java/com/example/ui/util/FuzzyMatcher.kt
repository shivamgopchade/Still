package com.example.ui.util

import com.example.data.model.InstalledApp
import kotlin.math.abs

/**
 * Lightweight, zero-allocation-heavy fuzzy matcher for launcher app search.
 * Supports exact/prefix match, substring match, word-boundary acronyms ("gm" -> "Google Maps"),
 * ordered character subsequences ("whtsp" -> "WhatsApp"), and 1-edit typo tolerance.
 */
object FuzzyMatcher {

    fun filterAndRank(apps: List<InstalledApp>, rawQuery: String): List<InstalledApp> {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) return apps

        return apps.mapNotNull { app ->
            val bestScore = maxOf(
                score(app.displayLabel.lowercase(), query),
                score(app.systemLabel.lowercase(), query) - 2,
            )
            if (bestScore > 0) app to bestScore else null
        }
            .sortedWith(
                compareByDescending<Pair<InstalledApp, Int>> { it.second }
                    .thenBy { it.first.displayLabel.lowercase() }
            )
            .map { it.first }
    }

    fun score(target: String, query: String): Int {
        if (query.isEmpty()) return 1
        if (target.isEmpty()) return 0

        // 1. Exact match
        if (target == query) return 1000

        // 2. Prefix match
        if (target.startsWith(query)) return 850 - (target.length - query.length).coerceAtMost(80)

        // 3. Word-prefix or contiguous substring
        val subIndex = target.indexOf(query)
        if (subIndex >= 0) {
            val atWordBoundary = target[subIndex - 1] == ' ' || target[subIndex - 1] == '-' || target[subIndex - 1] == '_'
            return if (atWordBoundary) {
                720 - subIndex * 2
            } else {
                600 - subIndex * 2 - (target.length - query.length).coerceAtMost(60)
            }
        }

        // 4. Ordered subsequence match with word-boundary and adjacency bonuses
        val subseqScore = subsequenceScore(target, query)
        if (subseqScore > 0) return subseqScore

        // 5. Minor typo tolerance (single-edit distance against each word or full short label)
        if (query.length >= 3) {
            val words = target.split(' ', '-', '_')
            for (word in words) {
                if (word.isEmpty()) continue
                val candidate = if (word.length > query.length + 1) word.take(query.length + 1) else word
                if (abs(candidate.length - query.length) <= 1) {
                    val dist = editDistance(candidate, query, maxAllowed = 1)
                    if (dist <= 1) {
                        return 260 - (candidate.length - query.length).coerceAtLeast(0) * 10
                    }
                }
            }
            if (abs(target.length - query.length) <= 1 && target.length <= 16) {
                val dist = editDistance(target, query, maxAllowed = 1)
                if (dist <= 1) return 240
            }
        }

        return 0
    }

    private fun subsequenceScore(target: String, query: String): Int {
        var qIdx = 0
        var lastMatch = -1
        var score = 0
        var consecutive = 0

        for (tIdx in target.indices) {
            if (qIdx >= query.length) break
            if (target[tIdx] == query[qIdx]) {
                val isWordStart = tIdx == 0 ||
                    target[tIdx - 1] == ' ' ||
                    target[tIdx - 1] == '-' ||
                    target[tIdx - 1] == '_'
                score += 20
                if (isWordStart) score += 32
                if (lastMatch == tIdx - 1) {
                    consecutive++
                    score += 18 + consecutive * 4
                } else {
                    consecutive = 0
                    if (lastMatch >= 0) {
                        score -= (tIdx - lastMatch - 1).coerceAtMost(12)
                    }
                }
                lastMatch = tIdx
                qIdx++
            }
        }

        if (qIdx < query.length) return 0
        // Slight penalty for very long labels compared to tight matches
        return (score + 180 - (target.length - query.length).coerceAtMost(80)).coerceAtLeast(100)
    }

    private fun editDistance(a: String, b: String, maxAllowed: Int): Int {
        if (abs(a.length - b.length) > maxAllowed) return maxAllowed + 1
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost,
                )
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxAllowed) return maxAllowed + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
