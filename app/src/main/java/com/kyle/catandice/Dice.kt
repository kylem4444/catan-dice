package com.kyle.catandice

import java.security.SecureRandom
import java.util.Random

/**
 * Two independent fair d6.
 *
 * Each face is [Random.nextInt] of 6, plus one. That call is rejection-sampled,
 * so it is uniform on 0..5 with no modulo bias. [SecureRandom] is the default
 * source. The two draws are separate, so each of the 36 outcomes has
 * probability 1/36 and P(sum = t) = [ways] / 36.
 */
class DiceRoller(
    internal val random: Random = SecureRandom(),
) {
    fun roll(): DieRoll {
        val first = random.nextInt(6) + 1
        val second = random.nextInt(6) + 1
        return DieRoll(first, second)
    }
}

data class DieRoll(
    val first: Int,
    val second: Int,
    val atMillis: Long = 0L,
    val playerId: Long? = null,
) {
    init {
        require(first in 1..6) { "first die out of range: $first" }
        require(second in 1..6) { "second die out of range: $second" }
    }

    val total: Int get() = first + second
}

/** Ways to roll [total] with two d6. Zero outside 2..12. Sums to 36. */
fun ways(total: Int): Int = when (total) {
    in 2..7 -> total - 1
    in 8..12 -> 13 - total
    else -> 0
}

/** Fair expected count of [total] after [rolls] independent throws. */
fun expectedCount(total: Int, rolls: Int): Double = rolls * ways(total) / 36.0

data class TotalStat(
    val total: Int,
    val count: Int,
    val expected: Double,
)

fun rollDistribution(rolls: List<DieRoll>): List<TotalStat> {
    val counts = IntArray(13)
    for (roll in rolls) {
        counts[roll.total]++
    }
    val n = rolls.size
    return (2..12).map { total ->
        TotalStat(
            total = total,
            count = counts[total],
            expected = expectedCount(total, n),
        )
    }
}
