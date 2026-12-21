package com.kyle.catandice

/** A seated player. [id] stays put when the name or the order changes. */
data class Seat(
    val id: Long,
    val name: String,
)

data class GameState(
    val rolls: List<DieRoll> = emptyList(),
    val seats: List<Seat> = emptyList(),
    /** Index into [seats] of the name currently on screen. */
    val activeSeat: Int = 0,
    /**
     * True after the player on screen has rolled.
     * The name stays until the next Roll, which moves it to the following seat.
     */
    val turnClaimed: Boolean = false,
    val nextSeatId: Long = 1L,
) {
    val count: Int get() = rolls.size
    val last: DieRoll? get() = rolls.lastOrNull()
    val distribution: List<TotalStat> get() = rollDistribution(rolls)
}

fun GameState.currentSeat(): Seat? = seats.getOrNull(activeSeat)

/** Current player first, then the rest of the table in turn order. */
fun GameState.seatsInTurnOrder(): List<Seat> {
    if (seats.isEmpty()) return emptyList()
    val start = activeSeat.coerceIn(0, seats.lastIndex)
    return seats.drop(start) + seats.take(start)
}

/** Who rolls on the next tap. Null when the person on screen has not rolled yet. */
fun GameState.nextSeat(): Seat? {
    if (seats.size < 2 || !turnClaimed) return null
    return seats[(activeSeat + 1) % seats.size]
}

fun GameState.nameFor(playerId: Long?): String? =
    playerId?.let { id -> seats.firstOrNull { it.id == id }?.name }

/** Millis from the first real roll to the last. That span is the recorded game length. */
fun recordedDuration(rolls: List<DieRoll>): Long {
    val times = rolls.map { it.atMillis }.filter { it.isRecordedClock() }
    if (times.size < 2) return 0L
    return (times.last() - times.first()).coerceAtLeast(0L)
}

fun elapsedSinceFirstRoll(rolls: List<DieRoll>, now: Long): Long {
    val start = rolls.firstOrNull { it.atMillis.isRecordedClock() }?.atMillis ?: return 0L
    return (now - start).coerceAtLeast(0L)
}

fun Long.isRecordedClock(): Boolean = this >= CLOCK_EPOCH

const val CLOCK_EPOCH = 1_000_000_000_000L

fun formatDuration(millis: Long): String {
    val total = millis.coerceAtLeast(0L) / 1000L
    val hours = total / 3600L
    val minutes = (total % 3600L) / 60L
    val seconds = total % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun sanitizeSeats(seats: List<Seat>): List<Seat> {
    val seen = HashSet<Long>()
    val clean = ArrayList<Seat>(seats.size)
    for (seat in seats) {
        if (seat.id <= 0L || !seen.add(seat.id)) continue
        val name = seat.name
            .replace('\n', ' ')
            .replace('\t', ' ')
            .replace('\r', ' ')
            .trim()
            .take(24)
        if (name.isEmpty()) continue
        clean += seat.copy(name = name)
        if (clean.size == MAX_SEATS) break
    }
    return clean
}

const val MAX_SEATS = 8

/** Capitalizes only the first letter, so typing a name does not force the rest. */
fun capitalizeName(text: String): String {
    if (text.isEmpty()) return text
    val first = text[0]
    if (!first.isLowerCase()) return text
    return first.titlecase(java.util.Locale.getDefault()) + text.substring(1)
}

enum class TurnCue { None, Tick, Warn, Done }

/** A cue when the displayed second changes. Five, four, and three tick. Two and one warn. Zero is the final beep. */
fun turnCue(previousSecond: Int, secondLeft: Int): TurnCue {
    if (secondLeft == previousSecond || secondLeft < 0) return TurnCue.None
    return when (secondLeft) {
        5, 4, 3 -> TurnCue.Tick
        2, 1 -> TurnCue.Warn
        0 -> TurnCue.Done
        else -> TurnCue.None
    }
}

fun coerceTurnSeconds(seconds: Int): Int = seconds.coerceIn(10, 120)

fun coerceBuildSeconds(seconds: Int): Int = seconds.coerceIn(5, 60)

/** Speed-mode preferences. Stored apart from games, so they do not touch saved history. */
data class SpeedSettings(
    val enabled: Boolean = false,
    val seconds: Int = 30,
    val autoRoll: Boolean = true,
    val buildSeconds: Int = 10,
    val elevatorMusic: Boolean = true,
) {
    fun encode(): String =
        "2|${if (enabled) 1 else 0}|${coerceTurnSeconds(seconds)}|${if (autoRoll) 1 else 0}|${coerceBuildSeconds(buildSeconds)}|${if (elevatorMusic) 1 else 0}"

    companion object {
        fun decode(raw: String): SpeedSettings {
            val parts = raw.split('|')
            return when {
                parts.size == 4 && parts[0] == "1" -> SpeedSettings(
                    enabled = parts[1] == "1",
                    seconds = parts[2].toIntOrNull()?.let(::coerceTurnSeconds) ?: 30,
                    autoRoll = parts[3] != "0",
                )
                parts.size == 6 && parts[0] == "2" -> SpeedSettings(
                    enabled = parts[1] == "1",
                    seconds = parts[2].toIntOrNull()?.let(::coerceTurnSeconds) ?: 30,
                    autoRoll = parts[3] != "0",
                    buildSeconds = parts[4].toIntOrNull()?.let(::coerceBuildSeconds) ?: 10,
                    elevatorMusic = parts[5] != "0",
                )
                else -> SpeedSettings()
            }
        }
    }
}

/**
 * Current game, oldest roll first.
 *
 * Version 3 stores seats, whose turn is showing, and each roll's time and player.
 * Version 1 (`1:first,second;...`) still loads as rolls with no seating.
 */
object GameCodec {
    fun encode(state: GameState): String = buildString {
        append("3\n")
        state.seats.forEach { seat ->
            append("S\t").append(seat.id).append('\t').append(seat.name).append('\n')
        }
        append("T\t")
            .append(state.activeSeat).append('\t')
            .append(if (state.turnClaimed) 1 else 0).append('\t')
            .append(state.nextSeatId).append('\n')
        state.rolls.forEach { roll ->
            append("R\t")
                .append(roll.first).append('\t')
                .append(roll.second).append('\t')
                .append(roll.atMillis).append('\t')
                .append(roll.playerId?.toString() ?: "-")
                .append('\n')
        }
    }

    fun decode(raw: String): GameState {
        if (raw.isEmpty()) return GameState()
        if (raw.startsWith("1:")) {
            return GameState(rolls = decodeLegacyRolls(raw))
        }
        if (!raw.startsWith("3\n") && raw != "3") return GameState()
        val seats = ArrayList<Seat>()
        val rolls = ArrayList<DieRoll>()
        var activeSeat = 0
        var claimed = false
        var nextId = 1L
        for (line in raw.lineSequence().drop(1)) {
            if (line.isEmpty()) continue
            val parts = line.split('\t')
            when (parts[0]) {
                "S" -> {
                    if (parts.size < 3) return GameState()
                    val id = parts[1].toLongOrNull() ?: return GameState()
                    seats += Seat(id, parts.subList(2, parts.size).joinToString("\t"))
                }
                "T" -> {
                    if (parts.size < 4) return GameState()
                    activeSeat = parts[1].toIntOrNull() ?: return GameState()
                    claimed = parts[2] == "1"
                    nextId = parts[3].toLongOrNull() ?: return GameState()
                }
                "R" -> {
                    if (parts.size != 5) return GameState()
                    val first = parts[1].toIntOrNull() ?: return GameState()
                    val second = parts[2].toIntOrNull() ?: return GameState()
                    val at = parts[3].toLongOrNull() ?: return GameState()
                    val player = if (parts[4] == "-") null else parts[4].toLongOrNull() ?: return GameState()
                    if (first !in 1..6 || second !in 1..6) return GameState()
                    rolls += DieRoll(first, second, at, player)
                }
                else -> return GameState()
            }
        }
        val clean = sanitizeSeats(seats)
        val seatIndex = if (clean.isEmpty()) 0 else activeSeat.coerceIn(0, clean.lastIndex)
        val safeNext = maxOf(nextId, (clean.maxOfOrNull { it.id } ?: 0L) + 1L)
        return GameState(
            rolls = rolls,
            seats = clean,
            activeSeat = if (clean.isEmpty()) 0 else seatIndex,
            turnClaimed = claimed && clean.isNotEmpty(),
            nextSeatId = safeNext,
        )
    }

    private fun decodeLegacyRolls(raw: String): List<DieRoll> {
        val header = raw.indexOf(':')
        if (header <= 0) return emptyList()
        val version = raw.substring(0, header)
        if (version != "1") return emptyList()
        val body = raw.substring(header + 1)
        if (body.isEmpty()) return emptyList()
        val rolls = ArrayList<DieRoll>()
        for (token in body.split(';')) {
            val nums = token.split(',')
            if (nums.size != 2) return emptyList()
            val first = nums[0].toIntOrNull() ?: return emptyList()
            val second = nums[1].toIntOrNull() ?: return emptyList()
            if (first !in 1..6 || second !in 1..6) return emptyList()
            rolls += DieRoll(first, second)
        }
        return rolls
    }
}

class GameController(
    private val roller: DiceRoller = DiceRoller(),
    initial: GameState = GameState(),
    private val now: () -> Long = { System.currentTimeMillis() },
    private val debounceMs: Long = 480L,
) {
    var state: GameState = initial
        private set

    var animationNonce: Int = 0
        private set

    private var lastRollAtMs: Long = Long.MIN_VALUE / 4

    /** @return false when a roll is ignored because the previous one is still settling. */
    fun roll(): Boolean {
        val time = now()
        if (time - lastRollAtMs < debounceMs) return false
        lastRollAtMs = time
        val seats = state.seats
        val seatIndex: Int
        val playerId: Long?
        if (seats.isEmpty()) {
            seatIndex = 0
            playerId = null
        } else if (!state.turnClaimed) {
            seatIndex = state.activeSeat.coerceIn(0, seats.lastIndex)
            playerId = seats[seatIndex].id
        } else {
            seatIndex = (state.activeSeat + 1) % seats.size
            playerId = seats[seatIndex].id
        }
        val rolled = roller.roll().copy(atMillis = time, playerId = playerId)
        state = state.copy(
            rolls = state.rolls + rolled,
            activeSeat = seatIndex,
            turnClaimed = seats.isNotEmpty(),
        )
        animationNonce += 1
        return true
    }

    fun undo() {
        if (state.rolls.isEmpty()) return
        val rolls = state.rolls.dropLast(1)
        state = restoreTurn(state.copy(rolls = rolls))
    }

    /** Drops the dice and the clock. Keeps the table order for the next game. */
    fun clearRolls() {
        state = state.copy(rolls = emptyList(), activeSeat = 0, turnClaimed = false)
        animationNonce = 0
        lastRollAtMs = Long.MIN_VALUE / 4
    }

    fun replaceSeats(seats: List<Seat>, nextSeatId: Long) {
        val clean = sanitizeSeats(seats)
        val nextId = maxOf(nextSeatId, (clean.maxOfOrNull { it.id } ?: 0L) + 1L)
        if (clean.isEmpty()) {
            state = state.copy(seats = emptyList(), activeSeat = 0, turnClaimed = false, nextSeatId = nextId)
            return
        }
        if (!state.turnClaimed) {
            state = state.copy(seats = clean, activeSeat = 0, turnClaimed = false, nextSeatId = nextId)
            return
        }
        val currentId = state.currentSeat()?.id
        val index = clean.indexOfFirst { it.id == currentId }
        if (index < 0) {
            state = state.copy(seats = clean, activeSeat = 0, turnClaimed = false, nextSeatId = nextId)
        } else {
            state = state.copy(seats = clean, activeSeat = index, turnClaimed = true, nextSeatId = nextId)
        }
    }

    private fun restoreTurn(cleared: GameState): GameState {
        val seats = cleared.seats
        if (seats.isEmpty()) {
            return cleared.copy(activeSeat = 0, turnClaimed = false)
        }
        val lastPlayer = cleared.rolls.lastOrNull { it.playerId != null }?.playerId
        val index = seats.indexOfFirst { it.id == lastPlayer }
        return if (index < 0) {
            cleared.copy(activeSeat = 0, turnClaimed = false)
        } else {
            cleared.copy(activeSeat = index, turnClaimed = true)
        }
    }
}
