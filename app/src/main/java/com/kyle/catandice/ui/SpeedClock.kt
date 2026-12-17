package com.kyle.catandice.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kyle.catandice.TurnCue
import com.kyle.catandice.turnCue
import kotlinx.coroutines.delay

data class SpeedClock(
    val remainingMs: Long,
    val paused: Boolean,
    val togglePause: () -> Unit,
)

@Composable
fun rememberSpeedClock(
    enabled: Boolean,
    seconds: Int,
    autoRoll: Boolean,
    hold: Boolean,
    rollNonce: Int,
    onAutoRoll: () -> Unit,
): SpeedClock {
    var deadline by remember { mutableLongStateOf(0L) }
    var frozen by remember { mutableLongStateOf(seconds * 1000L) }
    var manualPause by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var remaining by remember { mutableLongStateOf(seconds * 1000L) }
    var appliedSeconds by remember { mutableIntStateOf(seconds) }
    val chime = remember { TurnChime() }
    DisposableEffect(chime) { onDispose { chime.release() } }

    fun freeze() {
        val live = deadline - SystemClock.elapsedRealtime()
        if (live > 0L) frozen = live
        remaining = frozen
    }

    fun resumeFromFrozen() {
        deadline = SystemClock.elapsedRealtime() + frozen
    }

    LaunchedEffect(enabled, rollNonce) {
        frozen = seconds * 1000L
        remaining = frozen
        appliedSeconds = seconds
        if (enabled && !manualPause && !hold) {
            deadline = SystemClock.elapsedRealtime() + frozen
        }
    }

    LaunchedEffect(seconds) {
        val delta = (seconds - appliedSeconds) * 1000L
        appliedSeconds = seconds
        if (delta == 0L) return@LaunchedEffect
        val base = if (deadline > SystemClock.elapsedRealtime() && !manualPause && !hold) {
            deadline - SystemClock.elapsedRealtime()
        } else {
            frozen
        }
        frozen = (base + delta).coerceIn(0L, seconds * 1000L)
        remaining = frozen
        if (enabled && !manualPause && !hold) {
            deadline = SystemClock.elapsedRealtime() + frozen
        }
    }

    LaunchedEffect(hold, enabled) {
        if (!enabled) return@LaunchedEffect
        if (hold && !holding) {
            if (!manualPause) freeze()
            holding = true
        } else if (!hold && holding) {
            holding = false
            if (!manualPause) resumeFromFrozen()
        }
    }

    val running = enabled && !manualPause && !holding
    LaunchedEffect(running, deadline, autoRoll) {
        if (!running) return@LaunchedEffect
        var lastSecond = ((remaining + 999) / 1000).toInt()
        while (true) {
            val left = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            remaining = left
            val second = ((left + 999) / 1000L).toInt()
            when (turnCue(lastSecond, second)) {
                TurnCue.Tick -> chime.tick()
                TurnCue.Warn -> chime.warn()
                TurnCue.Done -> {
                    chime.done()
                    if (autoRoll) onAutoRoll()
                }
                TurnCue.None -> Unit
            }
            lastSecond = second
            if (left == 0L) break
            delay(80)
        }
    }

    return SpeedClock(
        remainingMs = if (enabled) remaining else seconds * 1000L,
        paused = manualPause || holding,
        togglePause = {
            if (!enabled) return@SpeedClock
            if (manualPause) {
                manualPause = false
                if (!hold) resumeFromFrozen()
            } else {
                if (!holding) freeze()
                manualPause = true
            }
        },
    )
}

private class TurnChime {
    private val tones: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 100)
    } catch (_: RuntimeException) {
        null
    }

    fun tick() = play(ToneGenerator.TONE_PROP_BEEP, 90)

    fun warn() = play(ToneGenerator.TONE_PROP_BEEP2, 160)

    fun done() = play(ToneGenerator.TONE_CDMA_ABBR_ALERT, 520)

    fun release() {
        tones?.release()
    }

    private fun play(tone: Int, durationMs: Int) {
        try {
            tones?.startTone(tone, durationMs)
        } catch (_: RuntimeException) {
            // A missing audio stream should not stop the turn.
        }
    }
}
