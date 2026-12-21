package com.kyle.catandice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TableTest {
    private val start = 1_700_000_000_000L

    @Test
    fun rollKeepsTheNameUntilTheNextPlayerTaps() {
        var time = start
        val table = seated(time = { time })
        assertEquals("Alice", table.state.currentSeat()?.name)
        assertFalse(table.state.turnClaimed)

        assertTrue(table.roll())
        assertEquals("Alice", table.state.currentSeat()?.name)
        assertTrue(table.state.turnClaimed)
        assertEquals(1L, table.state.last?.playerId)
        assertEquals("Bob", table.state.nextSeat()?.name)

        time += 1_000
        assertTrue(table.roll())
        assertEquals("Bob", table.state.currentSeat()?.name)
        assertEquals(2L, table.state.last?.playerId)
        assertEquals("Cara", table.state.nextSeat()?.name)

        time += 1_000
        assertTrue(table.roll())
        assertEquals("Cara", table.state.currentSeat()?.name)

        time += 1_000
        assertTrue(table.roll())
        assertEquals("Alice", table.state.currentSeat()?.name)
    }

    @Test
    fun openingRollsStayUnassignedUntilTheOrderIsSet() {
        var time = start
        val table = GameController(roller = DiceRoller(ScriptedInts(listOf(0, 0, 1, 1))), now = { time })
        assertTrue(table.roll())
        assertNull(table.state.currentSeat())
        assertNull(table.state.last?.playerId)

        time += 500
        table.replaceSeats(listOf(Seat(1, "Bob"), Seat(2, "Alice")), nextSeatId = 3)
        assertEquals("Bob", table.state.currentSeat()?.name)
        assertFalse(table.state.turnClaimed)

        assertTrue(table.roll())
        assertEquals("Bob", table.state.currentSeat()?.name)
        assertEquals(listOf<Long?>(null, 1L), table.state.rolls.map { it.playerId })
    }

    @Test
    fun undoReturnsThePreviousTurn() {
        var time = start
        val table = seated(time = { time })
        assertTrue(table.roll())
        time += 500
        assertTrue(table.roll())
        assertEquals("Bob", table.state.currentSeat()?.name)
        table.undo()
        assertEquals("Alice", table.state.currentSeat()?.name)
        assertTrue(table.state.turnClaimed)
        table.undo()
        assertEquals("Alice", table.state.currentSeat()?.name)
        assertFalse(table.state.turnClaimed)
        assertTrue(table.state.rolls.isEmpty())
    }

    @Test
    fun renamingAndReorderingKeepThePlayerWhoAlreadyRolled() {
        var time = start
        val table = seated(time = { time })
        assertTrue(table.roll())
        table.replaceSeats(
            listOf(Seat(2, "Robert"), Seat(3, "Cara"), Seat(1, "Allison")),
            nextSeatId = 4,
        )
        assertEquals("Allison", table.state.currentSeat()?.name)
        assertTrue(table.state.turnClaimed)
        assertEquals("Robert", table.state.nextSeat()?.name)

        time += 500
        assertTrue(table.roll())
        assertEquals("Robert", table.state.currentSeat()?.name)
    }

    @Test
    fun removingTheCurrentPlayerHandsTheDiceToTheTopOfTheNewOrder() {
        var time = start
        val table = seated(time = { time })
        assertTrue(table.roll())
        table.replaceSeats(listOf(Seat(2, "Bob"), Seat(3, "Cara")), nextSeatId = 4)
        assertEquals("Bob", table.state.currentSeat()?.name)
        assertFalse(table.state.turnClaimed)
    }

    @Test
    fun recordedTimeRunsFromFirstRollToLastRoll() {
        val rolls = listOf(
            DieRoll(1, 1, atMillis = start),
            DieRoll(2, 2, atMillis = start + 90_000),
            DieRoll(3, 3, atMillis = start + 3_661_000),
        )
        assertEquals(3_661_000L, recordedDuration(rolls))
        assertEquals(0L, recordedDuration(listOf(DieRoll(1, 1, atMillis = start))))
        assertEquals(0L, recordedDuration(listOf(DieRoll(1, 1, atMillis = 0L))))
        assertEquals("1:01:01", formatDuration(3_661_000))
        assertEquals("1:30", formatDuration(90_000))
        assertEquals("0:00", formatDuration(0))
    }

    @Test
    fun clearRollsKeepsTheSeatingForTheNextGame() {
        var time = start
        val table = seated(time = { time })
        assertTrue(table.roll())
        table.clearRolls()
        assertTrue(table.rollsEmpty())
        assertEquals(listOf("Alice", "Bob", "Cara"), table.state.seats.map { it.name })
        assertFalse(table.state.turnClaimed)
        assertEquals("Alice", table.state.currentSeat()?.name)
    }

    @Test
    fun stateCodecRoundTripsAndStillReadsLegacyRolls() {
        val state = GameState(
            rolls = listOf(DieRoll(3, 4, start, 2L), DieRoll(6, 1, start + 5_000, null)),
            seats = listOf(Seat(2, "Bob"), Seat(9, "Ann Marie")),
            activeSeat = 1,
            turnClaimed = true,
            nextSeatId = 10,
        )
        assertEquals(state, GameCodec.decode(GameCodec.encode(state)))
        val legacy = GameCodec.decode("1:3,4;6,1")
        assertEquals(listOf(DieRoll(3, 4), DieRoll(6, 1)), legacy.rolls)
        assertTrue(legacy.seats.isEmpty())
        assertEquals(GameState(), GameCodec.decode(""))
        assertEquals(GameState(), GameCodec.decode("nope"))
    }

    @Test
    fun archiveRoundTripsAndLeaderboardCountsWins() {
        val games = listOf(
            SavedGame(
                id = 2,
                endedAtMillis = start + 10,
                durationMillis = 90_000,
                seats = listOf(SavedSeat(1, "Alice"), SavedSeat(2, "Bob")),
                winnerName = "Alice",
                notes = "Long road",
                rolls = listOf(DieRoll(6, 1, start, 1L)),
            ),
            SavedGame(
                id = 1,
                endedAtMillis = start,
                durationMillis = 0,
                seats = listOf(SavedSeat(2, "bob"), SavedSeat(3, "Cara")),
                winnerName = null,
                notes = "",
                rolls = emptyList(),
            ),
        )
        assertEquals(games, ArchiveCodec.decode(ArchiveCodec.encode(games)))
        assertEquals("Alice", games[0].nameFor(1L))
        assertTrue(games[0].photoPaths.isEmpty())
        val withPhotos = games[0].copy(photoPaths = listOf("2/0.jpg", "2/1.jpg"))
        assertEquals(withPhotos, ArchiveCodec.decode(ArchiveCodec.encode(listOf(withPhotos))).single())
        assertEquals(emptyList<SavedGame>(), ArchiveCodec.decode(""))
        assertEquals(emptyList<SavedGame>(), ArchiveCodec.decode("bad"))

        val older = listOf(
            "9",
            start.toString(),
            "50",
            "Alice",
            "note",
            "Alice\u001dBob",
            "3,4,$start,1",
        ).joinToString("\u001f")
        val loaded = ArchiveCodec.decode(older).single()
        assertEquals(listOf("Alice", "Bob"), loaded.playerNames)
        assertNull(loaded.nameFor(1L))

        val board = leaderboard(games)
        assertEquals(listOf("Alice", "Bob", "Cara"), board.map { it.name })
        assertEquals(LeaderboardRow("Alice", wins = 1, games = 1), board[0])
        assertEquals(LeaderboardRow("Bob", wins = 0, games = 2), board[1])
        assertEquals(100, winRatePercent(1, 1))
        assertEquals(50, winRatePercent(1, 2))
        assertEquals(0, winRatePercent(0, 4))
        assertEquals(null, winRatePercent(0, 0))
        assertEquals("50%", formatWinRate(1, 2))
        assertEquals("—", formatWinRate(0, 0))
    }

    @Test
    fun namesCapitalizeOnlyTheFirstLetter() {
        assertEquals("Kyle", capitalizeName("kyle"))
        assertEquals("Kyle", capitalizeName("Kyle"))
        assertEquals("", capitalizeName(""))
        assertEquals("A", capitalizeName("a"))
        assertEquals("McKay", capitalizeName("McKay"))
    }

    @Test
    fun speedBeepsOnlyOnTheWayDown() {
        assertEquals(TurnCue.None, turnCue(30, 30))
        assertEquals(TurnCue.None, turnCue(12, 11))
        assertEquals(TurnCue.Tick, turnCue(6, 5))
        assertEquals(TurnCue.Tick, turnCue(4, 3))
        assertEquals(TurnCue.Warn, turnCue(3, 2))
        assertEquals(TurnCue.Warn, turnCue(2, 1))
        assertEquals(TurnCue.Done, turnCue(1, 0))
        assertEquals(TurnCue.None, turnCue(0, 0))
        assertEquals(SpeedSettings(), SpeedSettings.decode(""))
        assertEquals(
            SpeedSettings(enabled = true, seconds = 45, autoRoll = false, buildSeconds = 15, elevatorMusic = false),
            SpeedSettings.decode(
                SpeedSettings(enabled = true, seconds = 45, autoRoll = false, buildSeconds = 15, elevatorMusic = false)
                    .encode(),
            ),
        )
        assertEquals(
            SpeedSettings(enabled = true, seconds = 45, autoRoll = false, buildSeconds = 10, elevatorMusic = true),
            SpeedSettings.decode("1|1|45|0"),
        )
        assertEquals(5, coerceBuildSeconds(0))
        assertEquals(60, coerceBuildSeconds(99))
    }

    @Test
    fun turnPillsStartWithWhoeverIsUp() {
        val seats = listOf(Seat(1, "A"), Seat(2, "B"), Seat(3, "C"), Seat(4, "D"), Seat(5, "E"), Seat(6, "F"))
        val state = GameState(seats = seats, activeSeat = 4, turnClaimed = true)
        assertEquals(listOf("E", "F", "A", "B", "C", "D"), state.seatsInTurnOrder().map { it.name })
        assertEquals(listOf("A", "B", "C", "D", "E", "F"), state.copy(activeSeat = 0).seatsInTurnOrder().map { it.name })
    }

    private fun seated(time: () -> Long): GameController {
        val table = GameController(
            roller = DiceRoller(ScriptedInts(List(48) { it % 6 })),
            now = time,
            debounceMs = 100,
        )
        table.replaceSeats(
            listOf(Seat(1, "Alice"), Seat(2, "Bob"), Seat(3, "Cara")),
            nextSeatId = 4,
        )
        return table
    }

    private fun GameController.rollsEmpty(): Boolean = state.rolls.isEmpty()
}
