package com.kyle.catandice

import java.security.SecureRandom
import java.util.ArrayDeque
import java.util.Random
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiceFairnessTest {
    @Test
    fun waysAreTheExactThirtySixths() {
        assertEquals(
            listOf(1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1),
            (2..12).map { ways(it) },
        )
        assertEquals(36, (2..12).sumOf { ways(it) })
        assertEquals(0, ways(1))
        assertEquals(0, ways(13))
        assertEquals(6.0, expectedCount(7, 36), 0.0)
        assertEquals(1.0, expectedCount(2, 36), 0.0)
        assertEquals(1.0, expectedCount(12, 36), 0.0)
        assertEquals(50.0 * 6.0 / 36.0, expectedCount(7, 50), 1e-12)
    }

    @Test
    fun facesComeFromUnbiasedNextInt6() {
        val script = mutableListOf<Int>()
        for (first in 0..5) {
            for (second in 0..5) {
                script += first
                script += second
            }
        }
        val roller = DiceRoller(ScriptedRandom(script))
        val seen = mutableSetOf<Pair<Int, Int>>()
        repeat(36) {
            val roll = roller.roll()
            assertTrue(roll.first in 1..6)
            assertTrue(roll.second in 1..6)
            assertEquals(roll.first + roll.second, roll.total)
            assertTrue(roll.total in 2..12)
            seen += roll.first to roll.second
        }
        assertEquals(36, seen.size)
        assertEquals(1 to 1, DiceRoller(ScriptedRandom(listOf(0, 0))).roll().let { it.first to it.second })
        assertEquals(6 to 6, DiceRoller(ScriptedRandom(listOf(5, 5))).roll().let { it.first to it.second })
    }

    @Test
    fun defaultRollerUsesSecureRandom() {
        val roller = DiceRoller()
        assertTrue(roller.random is SecureRandom)
        val roll = roller.roll()
        assertTrue(roll.first in 1..6 && roll.second in 1..6)
        assertEquals(roll.first + roll.second, roll.total)
    }

    @Test(timeout = 120_000)
    fun largeSampleMatchesFairThirtySixths() {
        val roller = DiceRoller(SecureRandom())
        val n = 360_000
        val perOutcome = n / 36.0
        val joint = Array(6) { IntArray(6) }
        val sums = IntArray(13)
        repeat(n) {
            val roll = roller.roll()
            assertTrue("die ${roll.first}", roll.first in 1..6)
            assertTrue("die ${roll.second}", roll.second in 1..6)
            assertEquals(roll.first + roll.second, roll.total)
            assertTrue(roll.total in 2..12)
            joint[roll.first - 1][roll.second - 1]++
            sums[roll.total]++
        }

        var jointChi = 0.0
        var jointMin = Int.MAX_VALUE
        var jointMax = 0
        for (i in 0..5) {
            for (j in 0..5) {
                val count = joint[i][j]
                jointMin = minOf(jointMin, count)
                jointMax = maxOf(jointMax, count)
                val delta = count - perOutcome
                jointChi += delta * delta / perOutcome
            }
        }
        assertTrue(
            "36 outcomes chi=$jointChi min=$jointMin max=$jointMax expected=$perOutcome",
            jointChi < 80.0,
        )

        var sumChi = 0.0
        for (total in 2..12) {
            val expected = n * ways(total) / 36.0
            val actual = sums[total]
            val delta = actual - expected
            sumChi += delta * delta / expected
            val relative = abs(delta) / expected
            assertTrue(
                "total $total count=$actual expected=$expected relative=$relative",
                relative < 0.08,
            )
        }
        assertTrue("sum chi=$sumChi counts=${sums.slice(2..12)}", sumChi < 40.0)
        assertEquals(n, (2..12).sumOf { sums[it] })
    }

    @Test
    fun distributionReportsCountsAndFairExpectation() {
        val rolls = List(36) { DieRoll(1, 1) } + List(50) { DieRoll(3, 4) }
        val stats = rollDistribution(rolls)
        assertEquals((2..12).toList(), stats.map { it.total })
        val two = stats.first { it.total == 2 }
        assertEquals(36, two.count)
        assertEquals(86 * 1 / 36.0, two.expected, 1e-12)
        val seven = stats.first { it.total == 7 }
        assertEquals(50, seven.count)
        assertEquals(86 * 6 / 36.0, seven.expected, 1e-12)
        assertTrue(rollDistribution(emptyList()).all { it.count == 0 && it.expected == 0.0 })
    }
}

private class ScriptedRandom(values: List<Int>) : Random() {
    private val pending = ArrayDeque(values)

    override fun nextInt(bound: Int): Int {
        check(bound == 6) { "expected nextInt(6), was nextInt($bound)" }
        check(pending.isNotEmpty()) { "script exhausted" }
        return pending.removeFirst()
    }

    override fun next(bits: Int): Int = error("production roll must call nextInt(6)")
}
