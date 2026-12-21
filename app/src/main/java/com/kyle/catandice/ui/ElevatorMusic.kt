package com.kyle.catandice.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Offline synthesized bossa-nova / lounge elevator music played during the
 * build-between-turns window. Generates a seamless 4-bar PCM loop once in
 * memory and plays it via a static looping [AudioTrack].
 */
internal class ElevatorMusic {
    private val lock = Any()
    private val executor = Executors.newSingleThreadExecutor()
    private var track: AudioTrack? = null
    private var wantPlaying = false
    private var released = false
    private var preparing = false

    fun start() {
        synchronized(lock) {
            if (released) return
            wantPlaying = true
            val existing = track
            if (existing != null) {
                playTrack(existing)
                return
            }
            if (preparing) return
            preparing = true
        }
        executor.execute {
            val pcm = synthesizeLoungeLoop()
            synchronized(lock) {
                preparing = false
                if (released) return@execute
                val built = buildTrack(pcm) ?: return@execute
                track = built
                if (wantPlaying) {
                    playTrack(built)
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            wantPlaying = false
            val existing = track ?: return
            try {
                if (existing.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    existing.pause()
                }
                existing.setPlaybackHeadPosition(0)
            } catch (_: RuntimeException) {
                // Audio output may be unavailable on some devices or emulators.
            }
        }
    }

    fun release() {
        synchronized(lock) {
            released = true
            wantPlaying = false
            val existing = track
            track = null
            if (existing != null) {
                try {
                    existing.stop()
                } catch (_: RuntimeException) {
                    // Ignore stop failures on release.
                }
                try {
                    existing.release()
                } catch (_: RuntimeException) {
                    // Ignore release failures.
                }
            }
        }
        executor.shutdownNow()
    }

    private fun playTrack(audioTrack: AudioTrack) {
        try {
            if (audioTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                audioTrack.setPlaybackHeadPosition(0)
                audioTrack.play()
            }
        } catch (_: RuntimeException) {
            // Do not let audio failures interrupt the turn timer.
        }
    }

    private fun buildTrack(pcm: ShortArray): AudioTrack? {
        return try {
            val byteSize = pcm.size * 2
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()
            audioTrack.write(pcm, 0, pcm.size)
            audioTrack.setLoopPoints(0, pcm.size, -1)
            audioTrack.setVolume(0.72f)
            audioTrack
        } catch (_: RuntimeException) {
            null
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
        private const val BPM = 112.0
        private const val BEATS_PER_BAR = 4
        private const val BARS = 4

        /** Synthesizes a seamless 4-bar bossa-nova lounge loop (Cmaj7 -> Am7 -> Dm9 -> G13). */
        internal fun synthesizeLoungeLoop(): ShortArray {
            val beatSec = 60.0 / BPM
            val totalBeats = BARS * BEATS_PER_BAR
            val totalSamples = (totalBeats * beatSec * SAMPLE_RATE).toInt()
            val mix = DoubleArray(totalSamples)

            // MIDI note numbers for warm jazz chords
            val chords = listOf(
                intArrayOf(60, 64, 67, 71), // Cmaj7: C4 E4 G4 B4
                intArrayOf(57, 60, 64, 67), // Am7:   A3 C4 E4 G4
                intArrayOf(62, 65, 69, 72, 76), // Dm9: D4 F4 A4 C5 E5
                intArrayOf(55, 59, 64, 65, 69), // G13: G3 B3 E4 F4 A4
            )
            val bassRoots = intArrayOf(48, 45, 50, 43) // C3, A2, D3, G2
            val bassFifths = intArrayOf(43, 40, 45, 38) // G2, E2, A2, D2

            // Bossa-nova electric piano comping + upright bass
            for (bar in 0 until BARS) {
                val barStartBeat = bar * BEATS_PER_BAR.toDouble()
                val chord = chords[bar]
                val compHits = doubleArrayOf(0.0, 1.5, 3.0)
                val compDurs = doubleArrayOf(1.35, 1.35, 0.95)
                for (i in compHits.indices) {
                    val startSample = ((barStartBeat + compHits[i]) * beatSec * SAMPLE_RATE).toInt()
                    val durSamples = (compDurs[i] * beatSec * SAMPLE_RATE).toInt()
                    for (midi in chord) {
                        addRhodesNote(mix, startSample, durSamples, midiToFreq(midi), gain = 0.085)
                    }
                }

                // Bass pattern: root on 1, fifth on 2.5, root on 3, fifth on 4.5
                val bassBeats = doubleArrayOf(0.0, 1.5, 2.0, 3.5)
                val bassNotes = intArrayOf(bassRoots[bar], bassFifths[bar], bassRoots[bar], bassFifths[bar])
                val bassDurs = doubleArrayOf(1.2, 0.45, 1.2, 0.45)
                for (i in bassBeats.indices) {
                    val startSample = ((barStartBeat + bassBeats[i]) * beatSec * SAMPLE_RATE).toInt()
                    val durSamples = (bassDurs[i] * beatSec * SAMPLE_RATE).toInt()
                    addBassNote(mix, startSample, durSamples, midiToFreq(bassNotes[i]), gain = 0.22)
                }
            }

            // Lighthearted lounge vibraphone melody: (startBeat, durationBeats, midiNote)
            val melody = listOf(
                Triple(0.0, 0.75, 76), // E5
                Triple(0.75, 0.75, 79), // G5
                Triple(1.5, 1.0, 74), // D5
                Triple(2.5, 0.75, 72), // C5
                Triple(3.25, 0.75, 71), // B4
                Triple(4.0, 1.0, 72), // C5
                Triple(5.0, 0.5, 76), // E5
                Triple(5.5, 1.25, 79), // G5
                Triple(7.0, 0.75, 76), // E5
                Triple(8.0, 0.75, 77), // F5
                Triple(8.75, 0.75, 76), // E5
                Triple(9.5, 1.0, 74), // D5
                Triple(10.5, 0.75, 72), // C5
                Triple(11.25, 0.75, 69), // A4
                Triple(12.0, 1.0, 71), // B4
                Triple(13.0, 0.5, 74), // D5
                Triple(13.5, 1.25, 76), // E5
                Triple(15.0, 0.85, 74), // D5
            )
            for ((beat, dur, midi) in melody) {
                val startSample = (beat * beatSec * SAMPLE_RATE).toInt()
                val durSamples = (dur * beatSec * SAMPLE_RATE).toInt()
                addVibesNote(mix, startSample, durSamples, midiToFreq(midi), gain = 0.14)
            }

            // Gentle brushed shaker on eighth notes
            var noiseSeed = 0x5EED1234L
            val eighthSamples = (0.5 * beatSec * SAMPLE_RATE).toInt()
            val shakerLen = (0.045 * SAMPLE_RATE).toInt()
            var step = 0
            while (step * eighthSamples < totalSamples) {
                val start = step * eighthSamples
                val accent = if (step % 2 == 0) 0.018 else 0.010
                var prev = 0.0
                for (i in 0 until shakerLen) {
                    noiseSeed = noiseSeed * 6364136223846793005L + 1442695040888963407L
                    val white = ((noiseSeed ushr 33).toInt() / Int.MAX_VALUE.toDouble()) * 2.0 - 1.0
                    // Simple high-pass for airy brush texture
                    val hp = white - prev * 0.7
                    prev = white
                    val env = exp(-i.toDouble() / (shakerLen * 0.32))
                    val idx = (start + i) % totalSamples
                    mix[idx] += hp * env * accent
                }
                step += 1
            }

            // Normalize softly to 16-bit PCM with headroom
            var peak = 0.0
            for (s in mix) {
                val abs = kotlin.math.abs(s)
                if (abs > peak) peak = abs
            }
            val scale = if (peak > 0.85) 0.85 / peak else 1.0
            return ShortArray(totalSamples) { i ->
                (mix[i] * scale * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
            }
        }

        private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

        /** Warm Fender-Rhodes-style electric piano voice, wrapping tails seamlessly for looping. */
        private fun addRhodesNote(
            mix: DoubleArray,
            startSample: Int,
            durSamples: Int,
            freq: Double,
            gain: Double,
        ) {
            val total = mix.size
            val attack = (0.012 * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val tail = (0.18 * SAMPLE_RATE).toInt()
            val len = durSamples + tail
            val twoPi = 2.0 * PI
            for (i in 0 until len) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = when {
                    i < attack -> i.toDouble() / attack
                    i < durSamples -> exp(-(i - attack).toDouble() / (SAMPLE_RATE * 0.85))
                    else -> {
                        val releasePos = (i - durSamples).toDouble() / tail
                        val base = exp(-(durSamples - attack).toDouble() / (SAMPLE_RATE * 0.85))
                        base * (1.0 - releasePos).coerceAtLeast(0.0)
                    }
                }
                val tine = exp(-t * 14.0) * 0.22 * sin(twoPi * freq * 3.0 * t)
                val body = sin(twoPi * freq * t) + 0.18 * sin(twoPi * freq * 2.0 * t)
                val idx = (startSample + i) % total
                mix[idx] += (body + tine) * env * gain
            }
        }

        /** Warm mellow upright bass voice. */
        private fun addBassNote(
            mix: DoubleArray,
            startSample: Int,
            durSamples: Int,
            freq: Double,
            gain: Double,
        ) {
            val total = mix.size
            val attack = (0.015 * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val twoPi = 2.0 * PI
            for (i in 0 until durSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = if (i < attack) {
                    i.toDouble() / attack
                } else {
                    exp(-(i - attack).toDouble() / (SAMPLE_RATE * 0.42))
                }
                val sample = sin(twoPi * freq * t) + 0.20 * sin(twoPi * freq * 2.0 * t)
                val idx = (startSample + i) % total
                mix[idx] += sample * env * gain
            }
        }

        /** Soft vibraphone / lounge bell melody voice with subtle tremolo. */
        private fun addVibesNote(
            mix: DoubleArray,
            startSample: Int,
            durSamples: Int,
            freq: Double,
            gain: Double,
        ) {
            val total = mix.size
            val attack = (0.008 * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val tail = (0.22 * SAMPLE_RATE).toInt()
            val len = durSamples + tail
            val twoPi = 2.0 * PI
            for (i in 0 until len) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = when {
                    i < attack -> i.toDouble() / attack
                    i < durSamples -> exp(-(i - attack).toDouble() / (SAMPLE_RATE * 0.55))
                    else -> {
                        val releasePos = (i - durSamples).toDouble() / tail
                        val base = exp(-(durSamples - attack).toDouble() / (SAMPLE_RATE * 0.55))
                        base * (1.0 - releasePos).coerceAtLeast(0.0)
                    }
                }
                val tremolo = 0.88 + 0.12 * sin(twoPi * 5.2 * t)
                val harmonic = exp(-t * 18.0) * 0.25 * sin(twoPi * freq * 4.0 * t)
                val sample = (sin(twoPi * freq * t) + harmonic) * tremolo
                val idx = (startSample + i) % total
                mix[idx] += sample * env * gain
            }
        }
    }
}
