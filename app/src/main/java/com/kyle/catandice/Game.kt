package com.kyle.catandice

data class GameState(
    val rolls: List<DieRoll> = emptyList(),
) {
    val count: Int get() = rolls.size
    val last: DieRoll? get() = rolls.lastOrNull()
    val distribution: List<TotalStat> get() = rollDistribution(rolls)

    fun add(roll: DieRoll): GameState = copy(rolls = rolls + roll)

    fun undo(): GameState = if (rolls.isEmpty()) this else copy(rolls = rolls.dropLast(1))
}

/**
 * Persisted history, oldest first.
 * Format: `1:first,second;first,second`. Empty and corrupt input load as a new game.
 */
object GameCodec {
    fun encode(rolls: List<DieRoll>): String {
        if (rolls.isEmpty()) return "1:"
        return buildString {
            append("1:")
            rolls.forEachIndexed { index, roll ->
                if (index > 0) append(';')
                append(roll.first)
                append(',')
                append(roll.second)
            }
        }
    }

    fun decode(raw: String): List<DieRoll> {
        if (raw.isEmpty()) return emptyList()
        val header = raw.indexOf(':')
        if (header <= 0 || raw.substring(0, header) != "1") return emptyList()
        val body = raw.substring(header + 1)
        if (body.isEmpty()) return emptyList()
        val rolls = ArrayList<DieRoll>()
        for (token in body.split(';')) {
            val parts = token.split(',')
            if (parts.size != 2) return emptyList()
            val first = parts[0].toIntOrNull() ?: return emptyList()
            val second = parts[1].toIntOrNull() ?: return emptyList()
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
        state = state.add(roller.roll())
        animationNonce += 1
        return true
    }

    fun undo() {
        state = state.undo()
    }

    fun newGame() {
        state = GameState()
        animationNonce = 0
        lastRollAtMs = Long.MIN_VALUE / 4
    }
}
