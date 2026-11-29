package com.kyle.catandice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = GameRepository(app)
    private val controller = GameController(initial = GameState(repository.load()))

    private val _state = MutableStateFlow(controller.state)
    private val _nonce = MutableStateFlow(controller.animationNonce)

    val state: StateFlow<GameState> = _state.asStateFlow()
    val rollNonce: StateFlow<Int> = _nonce.asStateFlow()

    fun roll() {
        if (!controller.roll()) return
        publish()
    }

    fun undo() {
        controller.undo()
        publish()
    }

    fun newGame() {
        controller.newGame()
        publish()
    }

    private fun publish() {
        _state.value = controller.state
        _nonce.value = controller.animationNonce
        repository.save(controller.state.rolls)
    }
}
