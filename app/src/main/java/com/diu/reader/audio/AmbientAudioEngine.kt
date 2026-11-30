package com.diu.reader.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.diu.reader.model.AmbientTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class AmbientAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var desiredTrack: AmbientTrack = AmbientTrack.OFF

    @Volatile
    private var userVolume: Float = 0.45f

    @Volatile
    private var timerFadeFactor: Float = 1f

    @Volatile
    private var focusMultiplier: Float = 1f

    private var playbackJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                desiredTrack = AmbientTrack.OFF
                stopInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                focusMultiplier = 0f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusMultiplier = 0.25f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusMultiplier = 1f
            }
        }
    }

    fun configure(track: AmbientTrack, volume: Float, fadeFactor: Float) {
        val clampedVolume = volume.coerceIn(0f, 1f)
        val clampedFade = fadeFactor.coerceIn(0f, 1f)
        val previousTrack = desiredTrack
        desiredTrack = track
        userVolume = clampedVolume
        timerFadeFactor = clampedFade

        if (track == AmbientTrack.OFF || clampedFade <= 0.001f) {
            stopInternal()
            return
        }

        if (playbackJob?.isActive != true || previousTrack == AmbientTrack.OFF) {
            focusMultiplier = 1f
            startLoop()
        }
    }

    fun updateFadeFactor(fadeFactor: Float) {
        timerFadeFactor = fadeFactor.coerceIn(0f, 1f)
        if (timerFadeFactor <= 0.001f) {
            stopInternal()
        }
    }

    fun stop() {
        desiredTrack = AmbientTrack.OFF
        stopInternal()
    }

    fun isPlaying(): Boolean = playbackJob?.isActive == true && desiredTrack != AmbientTrack.OFF

    private fun startLoop() {
        playbackJob?.cancel()
        requestAudioFocus()
        playbackJob = scope.launch {
            val sampleRate = AmbientSynthesizer.DEFAULT_SAMPLE_RATE
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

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
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val synthesizer = AmbientSynthesizer(sampleRate = sampleRate)
            val chunkSize = 2048
            val buffer = ShortArray(chunkSize)
            var currentGain = 0f
            var activeTrack = desiredTrack

            try {
                track.play()
                while (isActive) {
                    val requested = desiredTrack
                    if (requested == AmbientTrack.OFF) break
                    if (requested != activeTrack) {
                        activeTrack = requested
                        synthesizer.reset()
                        currentGain = 0f
                    }

                    val targetGain = (userVolume * userVolume * timerFadeFactor * focusMultiplier)
                        .coerceIn(0f, 1f)
                    val step = 0.08f
                    val nextGain = when {
                        abs(targetGain - currentGain) <= step -> targetGain
                        targetGain > currentGain -> currentGain + step
                        else -> currentGain - step
                    }

                    synthesizer.fillBuffer(
                        track = activeTrack,
                        output = buffer,
                        startGain = currentGain,
                        endGain = nextGain
                    )
                    currentGain = nextGain

                    val written = track.write(buffer, 0, buffer.size)
                    if (written < 0) break
                }
            } catch (_: Exception) {
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                runCatching { track.release() }
                abandonAudioFocus()
            }
        }
    }

    private fun stopInternal() {
        playbackJob?.cancel()
        playbackJob = null
        abandonAudioFocus()
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        audioFocusRequest = request
        runCatching { manager.requestAudioFocus(request) }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        val request = audioFocusRequest ?: return
        audioFocusRequest = null
        runCatching { manager.abandonAudioFocusRequest(request) }
    }
}
