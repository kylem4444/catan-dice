package com.kyle.catandice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = GameRepository(app)
    private val controller = GameController(initial = repository.loadState())

    private val _state = MutableStateFlow(controller.state)
    private val _nonce = MutableStateFlow(controller.animationNonce)
    private val _archive = MutableStateFlow(repository.loadArchive())

    val state: StateFlow<GameState> = _state.asStateFlow()
    val rollNonce: StateFlow<Int> = _nonce.asStateFlow()
    val archive: StateFlow<List<SavedGame>> = _archive.asStateFlow()

    fun roll() {
        if (!controller.roll()) return
        publish()
    }

    fun undo() {
        controller.undo()
        publish()
    }

    fun replaceSeats(seats: List<Seat>, nextSeatId: Long) {
        controller.replaceSeats(seats, nextSeatId)
        publish()
    }

    /** Keeps the rolls, the first-to-last duration, notes, and the winner, then clears the table dice. */
    fun finishGame(winner: String?, notes: String): SavedGame? {
        val current = controller.state
        if (current.rolls.isEmpty()) return null
        val endedAt = System.currentTimeMillis()
        val saved = SavedGame(
            id = endedAt,
            endedAtMillis = endedAt,
            durationMillis = recordedDuration(current.rolls),
            seats = current.seats.map { SavedSeat(it.id, it.name) },
            winnerName = winner?.trim()?.ifEmpty { null },
            notes = notes.trim(),
            rolls = current.rolls,
        )
        val games = listOf(saved) + _archive.value
        _archive.value = games
        repository.saveArchive(games)
        controller.clearRolls()
        publish()
        return saved
    }

    fun discardGame() {
        if (controller.state.rolls.isEmpty()) return
        controller.clearRolls()
        publish()
    }

    fun deleteGame(id: Long) {
        val games = _archive.value.filterNot { it.id == id }
        if (games.size == _archive.value.size) return
        _archive.value = games
        repository.saveArchive(games)
    }

    private fun publish() {
        _state.value = controller.state
        _nonce.value = controller.animationNonce
        repository.saveState(controller.state)
    }
}
