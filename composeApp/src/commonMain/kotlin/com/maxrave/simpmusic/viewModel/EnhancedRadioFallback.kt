package com.maxrave.simpmusic.viewModel

import kotlinx.serialization.Serializable

/** Only fixed categories and counts are recorded persistently, never track metadata. */
internal data class EnhancedFallbackEvent(
    val source: String,
    val reason: String,
    val eligibleCount: Int,
    val poolSize: Int,
    val selectedRank: Int,
) {
    fun asText(): String =
        "Fallback: ${source}-only; reason: $reason; candidates: $poolSize of $eligibleCount eligible; chosen rank: $selectedRank"
}

private fun unavailableReasons(side: String): List<String> = listOf(
    "Radio $side failed or no response",
    "Radio $side empty",
    "No eligible $side candidates",
)

private fun <T> unavailableReason(
    side: String,
    received: Int,
    eligible: Int,
    first: EnhancedRadioPage<T>,
    second: EnhancedRadioPage<T>?,
): String? = when {
    received == 0 && (first.status != "OK" || second?.let { it.status != "OK" } == true) -> "Radio $side failed or no response"
    received == 0 -> "Radio $side empty"
    eligible == 0 -> "No eligible $side candidates"
    else -> null
}

internal fun <T> enhancedFallbackEvent(
    decision: EnhancedShufflePlanner.RadioSelection<T>,
    timing: EnhancedPairTiming<T>,
): EnhancedFallbackEvent? {
    if (decision.recommendation == null || decision.fallbackPoolSize == 0) return null
    return when (decision.source) {
        "A" -> EnhancedFallbackEvent(
            "A",
            unavailableReason("B", decision.receivedB, decision.eligibleB, timing.firstB, timing.secondB)
                ?: "No A+B match",
            decision.eligibleA, decision.fallbackPoolSize, decision.selectedRankA ?: return null,
        )
        "B" -> EnhancedFallbackEvent(
            "B",
            unavailableReason("A", decision.receivedA, decision.eligibleA, timing.firstA, timing.secondA)
                ?: "No A+B match",
            decision.eligibleB, decision.fallbackPoolSize, decision.selectedRankB ?: return null,
        )
        else -> null
    }
}

internal fun <T> enhancedMissingReason(
    decision: EnhancedShufflePlanner.RadioSelection<T>,
    timing: EnhancedPairTiming<T>,
): String {
    val a = unavailableReason("A", decision.receivedA, decision.eligibleA, timing.firstA, timing.secondA)
    val b = unavailableReason("B", decision.receivedB, decision.eligibleB, timing.firstB, timing.secondB)
    return if (a != null && b != null) "$a; $b" else "No selection despite eligible candidates"
}

internal fun enhancedKnownMissingReason(reason: String): Boolean =
    reason == "No selection despite eligible candidates" ||
        unavailableReasons("A").any { a -> unavailableReasons("B").any { b -> reason == "$a; $b" } }

@Serializable
internal data class EnhancedFallbackStatistics(
    val aOnly: Long = 0,
    val bOnly: Long = 0,
    val reasons: Map<String, Long> = emptyMap(),
    val poolSizes: Map<Int, Long> = emptyMap(),
    val ranks: Map<Int, Long> = emptyMap(),
) {
    fun add(event: EnhancedFallbackEvent): EnhancedFallbackStatistics {
        if (event.source !in listOf("A", "B") || event.poolSize !in 1..4 || event.selectedRank !in 1..event.poolSize) return this
        val reason = if (event.reason == "No A+B match" ||
            event.reason in unavailableReasons(if (event.source == "A") "B" else "A")) event.reason else "Other"
        val key = "${event.source}-only: $reason"
        return copy(
            aOnly = aOnly + if (event.source == "A") 1 else 0,
            bOnly = bOnly + if (event.source == "B") 1 else 0,
            reasons = reasons + (key to ((reasons[key] ?: 0L) + 1)),
            poolSizes = poolSizes + (event.poolSize to ((poolSizes[event.poolSize] ?: 0L) + 1)),
            ranks = ranks + (event.selectedRank to ((ranks[event.selectedRank] ?: 0L) + 1)),
        )
    }

    fun asText(): String = buildString {
        appendLine("Single-radio fallback (since supported / reset)")
        appendLine("A-only: $aOnly; B-only: $bOnly")
        if (reasons.isEmpty()) appendLine("Fallback reasons: None")
        else reasons.toSortedMap().forEach { (reason, count) -> appendLine("$reason: $count") }
        appendLine("Candidate pool sizes: " + (1..4).joinToString("; ") { "$it: ${poolSizes[it] ?: 0L}" })
        append("Selected eligible ranks: " + (1..4).joinToString("; ") { "$it: ${ranks[it] ?: 0L}" })
    }
}
