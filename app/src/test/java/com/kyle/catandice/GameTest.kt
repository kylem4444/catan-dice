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
        assertEquals(GameState(), GameCodec.decode(""))
        assertEquals(GameState(), GameCodec.decode("nope"))
        assertTrue(GameCodec.decode("1:").rolls.isEmpty())
        assertTrue(GameCodec.decode("2:1,2").rolls.isEmpty())
        assertTrue(GameCodec.decode("1:1,7").rolls.isEmpty())
        assertTrue(GameCodec.decode("1:0,1").rolls.isEmpty())
        assertTrue(GameCodec.decode("1:1,2;3").rolls.isEmpty())
        assertTrue(GameCodec.decode("1:1,2;3,4x").rolls.isEmpty())

        val rolls = List(80) { DiceRoller(SecureRandom()).roll() }
        val state = GameState(rolls = rolls)
        assertEquals(rolls, GameCodec.decode(GameCodec.encode(state)).rolls)
        assertEquals(
            listOf(DieRoll(3, 4), DieRoll(6, 1)),
            GameCodec.decode("1:3,4;6,1").rolls,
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
        controller.clearRolls()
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
        assertEquals(1, controller.state.rolls[0].first)
        assertEquals(2, controller.state.rolls[0].second)
        assertEquals(3, controller.state.rolls[1].first)
        assertEquals(4, controller.state.rolls[1].second)
        assertEquals(2, controller.animationNonce)
    }
}

internal class ScriptedInts(values: List<Int>) : java.util.Random() {
    private val pending = ArrayDeque(values)

    override fun nextInt(bound: Int): Int {
        check(bound == 6)
        return pending.removeFirst()
    }

    override fun next(bits: Int): Int = error("use nextInt(6)")
}
