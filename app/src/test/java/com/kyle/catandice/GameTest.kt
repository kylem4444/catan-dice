package com.kyle.catandice

import java.security.SecureRandom
import java.util.ArrayDeque
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    @Test
    fun codecRoundTripsAndRejectsCorruptHistory() {
        assertEquals(emptyList<DieRoll>(), GameCodec.decode(""))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("1:"))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("nope"))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("2:1,2"))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("1:1,7"))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("1:0,1"))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("1:1,2;3"))
        assertEquals(emptyList<DieRoll>(), GameCodec.decode("1:1,2;3,4x"))

        val rolls = List(80) { DiceRoller(SecureRandom()).roll() }
        assertEquals(rolls, GameCodec.decode(GameCodec.encode(rolls)))
        assertEquals("1:", GameCodec.encode(emptyList()))
        assertEquals(
            listOf(DieRoll(3, 4), DieRoll(6, 1)),
            GameCodec.decode("1:3,4;6,1"),
        )
    }

    @Test
    fun undoRemovesOnlyTheLastRollAndNewGameClears() {
        var time = 0L
        val controller = GameController(
            roller = DiceRoller(ScriptedInts(listOf(0, 0, 5, 5, 2, 3, 1, 1))),
            now = { time },
            debounceMs = 100,
        )
        assertTrue(controller.roll())
        time += 100
        assertTrue(controller.roll())
        time += 100
        assertTrue(controller.roll())
        assertEquals(listOf(2, 12, 7), controller.state.rolls.map { it.total })
        assertEquals(3, controller.animationNonce)

        controller.undo()
        assertEquals(listOf(2, 12), controller.state.rolls.map { it.total })
        controller.undo()
        controller.undo()
        controller.undo()
        assertTrue(controller.state.rolls.isEmpty())

        time += 100
        assertTrue(controller.roll())
        assertEquals(1, controller.state.count)
        controller.newGame()
        assertTrue(controller.state.rolls.isEmpty())
        assertEquals(0, controller.animationNonce)
    }

    @Test
    fun debouncedRollDoesNotConsumeRandomness() {
        var time = 0L
        val controller = GameController(
            roller = DiceRoller(ScriptedInts(listOf(0, 1, 2, 3))),
            now = { time },
            debounceMs = 500,
        )
        assertTrue(controller.roll())
        time += 10
        assertFalse(controller.roll())
        assertEquals(1, controller.state.count)
        time += 500
        assertTrue(controller.roll())
        assertEquals(DieRoll(1, 2), controller.state.rolls[0])
        assertEquals(DieRoll(3, 4), controller.state.rolls[1])
        assertEquals(2, controller.animationNonce)
    }
}

private class ScriptedInts(values: List<Int>) : java.util.Random() {
    private val pending = ArrayDeque(values)

    override fun nextInt(bound: Int): Int {
        check(bound == 6)
        return pending.removeFirst()
    }

    override fun next(bits: Int): Int = error("use nextInt(6)")
}
