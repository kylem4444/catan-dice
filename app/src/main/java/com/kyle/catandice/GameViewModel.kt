package com.kyle.catandice

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = GameRepository(app)
    private val controller = GameController(initial = repository.loadState())

    private val _state = MutableStateFlow(controller.state)
    private val _nonce = MutableStateFlow(controller.animationNonce)
    private val _archive = MutableStateFlow(repository.loadArchive())
    private val _speed = MutableStateFlow(repository.loadSpeed())

    val state: StateFlow<GameState> = _state.asStateFlow()
    val rollNonce: StateFlow<Int> = _nonce.asStateFlow()
    val archive: StateFlow<List<SavedGame>> = _archive.asStateFlow()
    val speed: StateFlow<SpeedSettings> = _speed.asStateFlow()

    fun updateSpeed(settings: SpeedSettings) {
        val clean = settings.copy(
            seconds = coerceTurnSeconds(settings.seconds),
            buildSeconds = coerceBuildSeconds(settings.buildSeconds),
        )
        _speed.value = clean
        repository.saveSpeed(clean)
    }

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

    /** Keeps the rolls, the first-to-last duration, notes, pictures, and the winner, then clears the table dice. */
    fun finishGame(winner: String?, notes: String, photoUris: List<Uri> = emptyList()) {
        val current = controller.state
        if (current.rolls.isEmpty()) return
        val endedAt = System.currentTimeMillis()
        val seats = current.seats.map { SavedSeat(it.id, it.name) }
        val rolls = current.rolls
        val duration = recordedDuration(rolls)
        val cleanWinner = winner?.trim()?.ifEmpty { null }
        val cleanNotes = notes.trim()
        controller.clearRolls()
        publish()
        viewModelScope.launch(Dispatchers.IO) {
            val photos = repository.importPhotos(endedAt, photoUris)
            val saved = SavedGame(
                id = endedAt,
                endedAtMillis = endedAt,
                durationMillis = duration,
                seats = seats,
                winnerName = cleanWinner,
                notes = cleanNotes,
                rolls = rolls,
                photoPaths = photos,
            )
            withContext(Dispatchers.Main) {
                val games = listOf(saved) + _archive.value
                _archive.value = games
                repository.saveArchive(games)
            }
        }
    }

    fun photoFile(relative: String): File = repository.photoFile(relative)

    fun discardGame() {
        if (controller.state.rolls.isEmpty()) return
        controller.clearRolls()
        publish()
    }

    fun deleteGame(id: Long) {
        val removed = _archive.value.firstOrNull { it.id == id } ?: return
        _archive.value = _archive.value.filterNot { it.id == id }
        repository.saveArchive(_archive.value)
        repository.deletePhotos(removed.photoPaths)
    }

    private fun publish() {
        _state.value = controller.state
        _nonce.value = controller.animationNonce
        repository.saveState(controller.state)
    }
}
