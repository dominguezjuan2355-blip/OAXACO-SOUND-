package com.oaxaco.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Audio engine for the app's own MediaPlayer session.
 * Android may omit or restrict individual effects on a device or output route.
 */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var player: MediaPlayer? = null
    private var loudness: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private var equalizer: Equalizer? = null
    private var virtualizer: Virtualizer? = null

    private var requestedBoostDb = 4f
    private var requestedBass = 35f
    private var requestedVirtualizer = false
    private var stereoBalance = 0f
    private val eqValues = floatArrayOf(0f, 0f, 0f, 0f, 0f)

    var availableEffects: Int = 0
        private set

    fun play(
        uri: Uri,
        onStarted: () -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        val newPlayer = MediaPlayer()
        player = newPlayer
        applyStereoBalance()

        try {
            newPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            newPlayer.setOnPreparedListener { readyPlayer ->
                attachEffects(readyPlayer.audioSessionId)
                readyPlayer.start()
                onStarted()
            }
            newPlayer.setOnCompletionListener {
                onCompleted()
            }
            newPlayer.setOnErrorListener { _, what, extra ->
                onError("No se pudo reproducir este archivo (código $what/$extra).")
                true
            }
            newPlayer.setDataSource(appContext, uri)
            newPlayer.prepareAsync()
        } catch (error: Exception) {
            stop()
            onError(error.localizedMessage ?: "No se pudo abrir el audio.")
        }
    }

    fun pause() {
        runCatching {
            if (player?.isPlaying == true) player?.pause()
        }
    }

    fun resume() {
        runCatching {
            val current = player ?: return
            current.start()
        }
    }

    fun isPlaying(): Boolean = runCatching { player?.isPlaying == true }.getOrDefault(false)

    fun currentPositionMs(): Long =
        runCatching { player?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

    fun durationMs(): Long =
        runCatching { player?.duration?.toLong() ?: 0L }.getOrDefault(0L)

    fun seekTo(positionMs: Long) {
        runCatching {
            val duration = player?.duration ?: return@runCatching
            player?.seekTo(positionMs.coerceIn(0L, duration.toLong()).toInt())
        }
    }

    fun setBoost(db: Float) {
        requestedBoostDb = db.coerceIn(0f, 12f)
        runCatching { loudness?.setTargetGain((requestedBoostDb * 100f).roundToInt()) }
    }

    fun setBass(percent: Float) {
        requestedBass = percent.coerceIn(0f, 100f)
        runCatching {
            bassBoost?.setStrength((requestedBass * 10f).roundToInt().toShort())
        }
    }

    fun setVirtualizerEnabled(enabled: Boolean) {
        requestedVirtualizer = enabled
        runCatching { virtualizer?.setEnabled(enabled) }
    }

    /** -1.0 = left, 0.0 = center, 1.0 = right. */
    fun setStereoBalance(value: Float) {
        stereoBalance = value.coerceIn(-1f, 1f)
        applyStereoBalance()
    }

    private fun applyStereoBalance() {
        val left = if (stereoBalance > 0f) 1f - stereoBalance else 1f
        val right = if (stereoBalance < 0f) 1f + stereoBalance else 1f
        runCatching { player?.setVolume(left, right) }
    }

    fun setEqualizerBand(index: Int, db: Float) {
        if (index !in eqValues.indices) return
        eqValues[index] = db.coerceIn(-12f, 12f)
        val eq = equalizer ?: return
        runCatching {
            val count = eq.numberOfBands.toInt()
            if (count <= 0) return@runCatching
            val targetHz = intArrayOf(60, 250, 1000, 4000, 12000)[index]
            var selectedBand = 0
            var smallestDistance = Int.MAX_VALUE
            for (band in 0 until count) {
                val centerHz = eq.getCenterFreq(band.toShort()) / 1000
                val distance = abs(centerHz - targetHz)
                if (distance < smallestDistance) {
                    smallestDistance = distance
                    selectedBand = band
                }
            }
            val range = eq.bandLevelRange
            val requested = (eqValues[index] * 100f).roundToInt()
                .coerceIn(range[0].toInt(), range[1].toInt())
                .toShort()
            eq.setBandLevel(selectedBand.toShort(), requested)
        }
    }

    fun systemVolumePercent(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return current.toFloat() / max.toFloat()
    }

    fun setSystemVolumePercent(percent: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val value = (percent.coerceIn(0f, 1f) * max).roundToInt()
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0)
        }
    }

    fun outputName(): String {
        return runCatching {
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bluetooth = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            }
            if (bluetooth != null) {
                "Bluetooth · ${bluetooth.productName}"
            } else {
                "Salida administrada por Android"
            }
        }.getOrDefault("Salida administrada por Android")
    }

    fun effectStatus(): String = when {
        availableEffects == 4 -> "Todos los efectos disponibles en esta sesión."
        availableEffects > 0 -> "$availableEffects de 4 efectos disponibles en esta sesión."
        else -> "Android no expuso efectos compatibles para esta sesión."
    }

    private fun attachEffects(sessionId: Int) {
        releaseEffects()
        availableEffects = 0

        loudness = runCatching {
            LoudnessEnhancer(sessionId).apply {
                setTargetGain((requestedBoostDb * 100f).roundToInt())
                setEnabled(true)
                availableEffects++
            }
        }.getOrNull()

        bassBoost = runCatching {
            BassBoost(0, sessionId).apply {
                setStrength((requestedBass * 10f).roundToInt().toShort())
                setEnabled(true)
                availableEffects++
            }
        }.getOrNull()

        equalizer = runCatching {
            Equalizer(0, sessionId).apply {
                setEnabled(true)
                availableEffects++
            }
        }.getOrNull()

        virtualizer = runCatching {
            Virtualizer(0, sessionId).apply {
                setEnabled(requestedVirtualizer)
                availableEffects++
            }
        }.getOrNull()

        for (index in eqValues.indices) {
            setEqualizerBand(index, eqValues[index])
        }
    }

    private fun releaseEffects() {
        runCatching { loudness?.release() }
        runCatching { bassBoost?.release() }
        runCatching { equalizer?.release() }
        runCatching { virtualizer?.release() }
        loudness = null
        bassBoost = null
        equalizer = null
        virtualizer = null
    }

    fun stop() {
        runCatching { player?.setOnPreparedListener(null) }
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        releaseEffects()
        availableEffects = 0
    }

    fun release() = stop()
}
