package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class ProceduralAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambientJob: Job? = null
    private var ambientTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    @Volatile private var masterVolume = 0.7f
    @Volatile private var musicVolume = 0.6f
    @Volatile private var sfxVolume = 0.8f
    @Volatile private var muted = false
    @Volatile private var sfxEnabled = true
    @Volatile private var loopEnabled = true

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeLabel = MutableStateFlow("Ambient Off")
    val activeLabel: StateFlow<String> = _activeLabel.asStateFlow()

    private val _activeType = MutableStateFlow("none")
    val activeType: StateFlow<String> = _activeType.asStateFlow()

    private var activeCustomPath: String? = null
    private var activeCustomName: String? = null

    fun applyPreferences(
        master: Float,
        music: Float,
        sfx: Float,
        isMuted: Boolean,
        isSfxEnabled: Boolean,
        loop: Boolean
    ) {
        masterVolume = master.coerceIn(0f, 1f)
        musicVolume = music.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
        muted = isMuted
        sfxEnabled = isSfxEnabled
        loopEnabled = loop
        val effMusic = effectiveMusicVolume()
        runCatching { ambientTrack?.setVolume(effMusic) }
        runCatching {
            mediaPlayer?.isLooping = loopEnabled
            mediaPlayer?.setVolume(effMusic, effMusic)
        }
    }

    private fun effectiveMusicVolume(): Float = if (muted) 0f else (masterVolume * musicVolume).coerceIn(0f, 1f)
    private fun effectiveSfxVolume(): Float = if (muted || !sfxEnabled) 0f else (masterVolume * sfxVolume).coerceIn(0f, 1f)

    fun startAmbient(type: String) {
        stopAmbient()
        if (type == "none") {
            _activeType.value = "none"
            _activeLabel.value = "Ambient Off"
            return
        }
        activeCustomPath = null
        activeCustomName = null
        _activeType.value = type
        _isPlaying.value = true
        _activeLabel.value = "Playing: ${type.replaceFirstChar { it.uppercase() }}"

        ambientJob = scope.launch {
            val sampleRate = 22050
            val chunkSize = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSize * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            ambientTrack = track
            track.setVolume(effectiveMusicVolume())
            track.play()

            val buffer = ShortArray(chunkSize)
            var lastOut = 0.0
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var lp = 0.0
            var sampleIdx = 0L
            val pianoScale = doubleArrayOf(261.63, 293.66, 329.63, 392.0, 440.0, 523.25)
            var pianoNoteStart = 0L
            var pianoBaseFreq = pianoScale[0]
            var pianoStep = 0
            val chimeFreqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77)
            var chimeStart = -100000L
            var chimeFreq = chimeFreqs[0]

            try {
                while (isActive) {
                    val vol = effectiveMusicVolume()
                    for (i in 0 until chunkSize) {
                        val t = sampleIdx.toDouble() / sampleRate
                        val white = Random.nextDouble() * 2.0 - 1.0
                        val s: Double = when (type) {
                            "rain" -> {
                                b0 = 0.99765 * b0 + white * 0.099046
                                b1 = 0.96300 * b1 + white * 0.2965164
                                b2 = 0.57000 * b2 + white * 1.0526913
                                val pink = (b0 + b1 + b2 + white * 0.1848) * 0.12
                                lp += 0.25 * (pink - lp)
                                lp * 0.85
                            }
                            "ocean" -> {
                                lastOut = (lastOut + 0.02 * white) / 1.02
                                val brown = lastOut * 2.6
                                val lfo = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t))
                                val alpha = 0.04 + 0.12 * lfo
                                lp += alpha * (brown - lp)
                                lp * 0.55
                            }
                            "forest" -> {
                                b0 = 0.99765 * b0 + white * 0.099046
                                b1 = 0.96300 * b1 + white * 0.2965164
                                val pink = (b0 + b1 + white * 0.12) * 0.08
                                lp += 0.10 * (pink - lp)
                                if (sampleIdx - chimeStart > sampleRate * 4L) {
                                    chimeStart = sampleIdx
                                    chimeFreq = chimeFreqs[Random.nextInt(chimeFreqs.size)]
                                }
                                val ct = (sampleIdx - chimeStart).toDouble() / sampleRate
                                val chime = if (ct in 0.0..1.2) {
                                    sin(2.0 * PI * chimeFreq * ct) * exp(-ct * 4.0) * 0.09
                                } else 0.0
                                lp + chime
                            }
                            "piano" -> {
                                if (sampleIdx - pianoNoteStart >= (sampleRate * 2.4).toLong()) {
                                    pianoNoteStart = sampleIdx
                                    pianoBaseFreq = pianoScale[pianoStep % pianoScale.size]
                                    pianoStep += 2
                                }
                                val nt = (sampleIdx - pianoNoteStart).toDouble() / sampleRate
                                val env = (1.0 - exp(-nt * 28.0)) * exp(-nt * 1.4)
                                (sin(2.0 * PI * pianoBaseFreq * nt) * 0.22 +
                                    sin(2.0 * PI * pianoBaseFreq * 1.5 * nt) * 0.10 +
                                    sin(2.0 * PI * pianoBaseFreq * 2.0 * nt) * 0.04) * env
                            }
                            "meditation" -> {
                                (sin(2.0 * PI * 174.0 * t) * 0.16 +
                                    sin(2.0 * PI * 261.0 * t) * 0.09 +
                                    sin(2.0 * PI * 348.0 * t) * 0.06) *
                                    (0.85 + 0.15 * sin(2.0 * PI * 0.08 * t))
                            }
                            else -> { // focus warm brown noise
                                lastOut = (lastOut + 0.02 * white) / 1.02
                                lp += 0.09 * ((lastOut * 2.8) - lp)
                                lp * 0.55
                            }
                        }
                        buffer[i] = (s.coerceIn(-0.98, 0.98) * vol * 32000.0).toInt().toShort()
                        sampleIdx++
                    }
                    if (!isActive) break
                    track.write(buffer, 0, chunkSize)
                }
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                if (ambientTrack === track) ambientTrack = null
            }
        }
    }

    fun playCustomTrack(localPath: String, displayName: String) {
        stopAmbient()
        val file = File(localPath)
        if (!file.exists()) return
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = loopEnabled
                val v = effectiveMusicVolume()
                setVolume(v, v)
                setOnCompletionListener {
                    if (!loopEnabled) {
                        _isPlaying.value = false
                        _activeLabel.value = "Ambient Off"
                    }
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            activeCustomPath = localPath
            activeCustomName = displayName
            _activeType.value = "custom"
            _activeLabel.value = displayName
            _isPlaying.value = true
        }
    }

    fun togglePauseOrResume(fallbackType: String) {
        if (_isPlaying.value) {
            stopAmbient()
        } else {
            val path = activeCustomPath
            val name = activeCustomName
            if (path != null && name != null && File(path).exists()) {
                playCustomTrack(path, name)
            } else {
                startAmbient(if (fallbackType == "none") "rain" else fallbackType)
            }
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _isPlaying.value = false
        _activeLabel.value = "Ambient Off"
    }

    fun playEffect(type: String) {
        val vol = effectiveSfxVolume()
        if (vol <= 0.01f) return
        scope.launch {
            when (type) {
                "click", "nav" -> playTone(480.0, 70, vol * 0.14f)
                "calendar" -> playTone(540.0, 70, vol * 0.14f)
                "task" -> {
                    playTone(523.25, 110, vol * 0.22f)
                    delay(65)
                    playTone(659.25, 150, vol * 0.22f)
                }
                "habit" -> {
                    playTone(587.33, 120, vol * 0.22f)
                    delay(75)
                    playTone(880.0, 180, vol * 0.22f)
                }
                "goal", "milestone" -> {
                    listOf(523.25, 659.25, 783.99).forEach { freq ->
                        playTone(freq, 170, vol * 0.24f)
                        delay(80)
                    }
                }
                "celebration" -> {
                    listOf(523.25, 659.25, 783.99, 1046.5).forEach { freq ->
                        playTone(freq, 220, vol * 0.26f)
                        delay(90)
                    }
                }
            }
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, gain: Float) {
        val sampleRate = 22050
        val numSamples = (sampleRate * durationMs) / 1000
        if (numSamples <= 0) return
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 80.0)) * exp(-t * (1000.0 / durationMs) * 3.0)
            samples[i] = (sin(2.0 * PI * freqHz * t) * env * gain * 32000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        runCatching {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durationMs + 40).toLong())
            track.stop()
            track.release()
        }
    }

    fun release() {
        stopAmbient()
    }
}
