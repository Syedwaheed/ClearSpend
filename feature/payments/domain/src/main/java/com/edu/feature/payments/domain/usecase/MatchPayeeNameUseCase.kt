package com.edu.feature.payments.domain.usecase

import com.edu.feature.payments.domain.model.PayeeCheckStatus

/**
 * Compares the name the user typed with the name a bank holds. Exact (ignoring
 * case, titles and spacing) is MATCH, a couple of typos is CLOSE_MATCH, and
 * anything else cannot be vouched for, so it is UNVERIFIED.
 */
class MatchPayeeNameUseCase {

    operator fun invoke(entered: String, registered: String): PayeeCheckStatus {
        val a = normalise(entered)
        val b = normalise(registered)
        if (a.isEmpty() || b.isEmpty()) return PayeeCheckStatus.UNVERIFIED
        return when {
            a == b -> PayeeCheckStatus.MATCH
            distance(a, b) <= MAX_TYPOS -> PayeeCheckStatus.CLOSE_MATCH
            else -> PayeeCheckStatus.UNVERIFIED
        }
    }

    private fun normalise(name: String): String = name.lowercase()
        .split(Regex("[^a-z]+"))
        .filter { it.isNotEmpty() && it !in TITLES }
        .joinToString(" ")

    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost)
            }
            previous = current
        }
        return previous[b.length]
    }

    private companion object {
        const val MAX_TYPOS = 2
        val TITLES = setOf("mr", "mrs", "ms", "miss", "mx", "dr", "prof")
    }
}
