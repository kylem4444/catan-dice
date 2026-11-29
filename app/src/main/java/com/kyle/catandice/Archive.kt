package com.kyle.catandice

import kotlin.math.roundToInt

/** A player as they were seated when the game was saved. */
data class SavedSeat(
    val id: Long,
    val name: String,
)

/** One finished game. Dice time is the first roll to the last roll. */
data class SavedGame(
    val id: Long,
    val endedAtMillis: Long,
    val durationMillis: Long,
    val seats: List<SavedSeat>,
    val winnerName: String?,
    val notes: String,
    val rolls: List<DieRoll>,
    val photoPaths: List<String> = emptyList(),
) {
    val playerNames: List<String> get() = seats.map { it.name }

    fun nameFor(playerId: Long?): String? =
        playerId?.let { id -> seats.firstOrNull { it.id == id && id != 0L }?.name }
}

data class LeaderboardRow(
    val name: String,
    val wins: Int,
    val games: Int,
)

/** Whole-number percent of games won. Null when the player has no games. */
fun winRatePercent(wins: Int, games: Int): Int? {
    if (games <= 0) return null
    return ((wins * 100.0) / games).roundToInt().coerceIn(0, 100)
}

fun formatWinRate(wins: Int, games: Int): String =
    winRatePercent(wins, games)?.let { "$it%" } ?: "—"

fun leaderboard(games: List<SavedGame>): List<LeaderboardRow> {
    data class Acc(var name: String, var wins: Int = 0, var games: Int = 0)
    val rows = LinkedHashMap<String, Acc>()
    for (game in games.asReversed()) {
        val seated = LinkedHashSet<String>()
        for (raw in game.playerNames) {
            val key = raw.boardKey()
            if (key.isEmpty() || !seated.add(key)) continue
            val acc = rows.getOrPut(key) { Acc(raw.trim()) }
            acc.games += 1
            acc.name = raw.trim()
        }
        val winner = game.winnerName?.trim().orEmpty()
        val winnerKey = winner.boardKey()
        if (winnerKey.isEmpty()) continue
        val acc = rows.getOrPut(winnerKey) { Acc(winner) }
        acc.wins += 1
        acc.name = winner
        if (winnerKey !in seated) acc.games += 1
    }
    return rows.values
        .map { LeaderboardRow(it.name, it.wins, it.games) }
        .sortedWith(
            compareByDescending<LeaderboardRow> { it.wins }
                .thenByDescending { it.games }
                .thenBy { it.name.lowercase() },
        )
}

private fun String.boardKey(): String = trim().lowercase()

private const val RECORD = "\u001e"
private const val FIELD = "\u001f"
private const val NAME = "\u001d"
private const val PAIR = "\u001c"

object ArchiveCodec {
    fun encode(games: List<SavedGame>): String =
        games.joinToString(RECORD) { game ->
            listOf(
                game.id.toString(),
                game.endedAtMillis.toString(),
                game.durationMillis.toString(),
                game.winnerName.orEmpty().flat(),
                game.notes.flat(),
                game.seats.joinToString(NAME) { seat ->
                    "${seat.id}$PAIR${seat.name.flat()}"
                },
                game.rolls.joinToString(";") { roll ->
                    "${roll.first},${roll.second},${roll.atMillis},${roll.playerId ?: "-"}"
                },
                game.photoPaths.joinToString(NAME) { it.flat() },
            ).joinToString(FIELD)
        }

    fun decode(raw: String): List<SavedGame> {
        if (raw.isEmpty()) return emptyList()
        val games = ArrayList<SavedGame>()
        for (record in raw.split(RECORD)) {
            if (record.isEmpty()) continue
            val fields = record.split(FIELD)
            if (fields.size != 7 && fields.size != 8) return emptyList()
            val id = fields[0].toLongOrNull() ?: return emptyList()
            val ended = fields[1].toLongOrNull() ?: return emptyList()
            val duration = fields[2].toLongOrNull() ?: return emptyList()
            val winner = fields[3].ifEmpty { null }
            val notes = fields[4]
            val names = if (fields[5].isEmpty()) {
                emptyList()
            } else {
                fields[5].split(NAME).map { token ->
                    val pair = token.split(PAIR, limit = 2)
                    val id = pair.getOrNull(0)?.toLongOrNull()
                    if (pair.size == 2 && id != null) {
                        SavedSeat(id, pair[1])
                    } else {
                        SavedSeat(0L, token)
                    }
                }
            }
            val rolls = ArrayList<DieRoll>()
            if (fields[6].isNotEmpty()) {
                for (token in fields[6].split(';')) {
                    val parts = token.split(',')
                    if (parts.size != 4) return emptyList()
                    val first = parts[0].toIntOrNull() ?: return emptyList()
                    val second = parts[1].toIntOrNull() ?: return emptyList()
                    val at = parts[2].toLongOrNull() ?: return emptyList()
                    val player = if (parts[3] == "-") null else parts[3].toLongOrNull() ?: return emptyList()
                    if (first !in 1..6 || second !in 1..6) return emptyList()
                    rolls += DieRoll(first, second, at, player)
                }
            }
            val photos = if (fields.size < 8 || fields[7].isEmpty()) {
                emptyList()
            } else {
                fields[7].split(NAME).filter { it.isNotEmpty() && !it.contains("..") }
            }
            games += SavedGame(
                id = id,
                endedAtMillis = ended,
                durationMillis = duration.coerceAtLeast(0L),
                seats = names,
                winnerName = winner,
                notes = notes,
                rolls = rolls,
                photoPaths = photos,
            )
        }
        return games
    }
}

private fun String.flat(): String =
    replace(RECORD, " ").replace(FIELD, " ").replace(NAME, " ")
