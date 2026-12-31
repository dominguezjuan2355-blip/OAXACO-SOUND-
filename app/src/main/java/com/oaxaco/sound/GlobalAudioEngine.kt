package com.oaxaco.sound

import android.media.audiofx.DynamicsProcessing
import android.os.Build

/**
 * Best-effort system-wide audio processing on output mix session 0.
 * Android deprecates global insert effects and some vendor audio stacks reject them.
 * A created effect is not proof that every third-party app is routed through it.
 */
object GlobalAudioEngine {
    private var processor: DynamicsProcessing? = null

    @Synchronized
    fun start(eqDb: FloatArray): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return "Este Android no incluye DynamicsProcessing (se necesita Android 9 o posterior)."
        }

        stop()
        return try {
            val effect = DynamicsProcessing(0, 0, buildConfig(eqDb))
            effect.enabled = true
            processor = effect

            if (effect.hasControl()) {
                "Motor global creado y con control. Prueba YouTube Music para confirmar que Samsung enruta el audio por él."
            } else {
                "Motor creado, pero Android no entregó el control. Desactiva otros ecualizadores y vuelve a probar."
            }
        } catch (error: Exception) {
            processor = null
            "Modo global no disponible en este Samsung: ${error.localizedMessage ?: error.javaClass.simpleName}"
        }
    }

    @Synchronized
    fun update(eqDb: FloatArray): String {
        if (processor == null) return start(eqDb)

        return try {
            val effect = processor ?: return start(eqDb)
            val bandEdges = floatArrayOf(120f, 500f, 2000f, 8000f, 18000f)

            effect.setInputGainAllChannelsTo(-3.0f)

            for (channel in 0 until effect.channelCount) {
                val eq = DynamicsProcessing.Eq(true, true, bandEdges.size)
                for (band in bandEdges.indices) {
                    val gain = eqDb.getOrElse(band) { 0f }.coerceIn(-8f, 4f)
                    eq.setBand(
                        band,
                        DynamicsProcessing.EqBand(true, bandEdges[band], gain)
                    )
                }

                effect.setPostEqByChannelIndex(channel, eq)
                effect.setLimiterByChannelIndex(
                    channel,
                    DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        5.0f,
                        120.0f,
                        20.0f,
                        -3.0f,
                        0.0f
                    )
                )
            }

            if (effect.hasControl()) {
                "Procesamiento global activo. Haz una prueba auditiva con YouTube Music."
            } else {
                "El efecto perdió el control; otro procesador de audio puede estar ocupándolo."
            }
        } catch (error: Exception) {
            "No se pudieron actualizar los efectos globales: ${error.localizedMessage ?: error.javaClass.simpleName}"
        }
    }

    @Synchronized
    fun stop() {
        runCatching { processor?.enabled = false }
        runCatching { processor?.release() }
        processor = null
    }

    @Synchronized
    fun isActive(): Boolean = processor != null

    private fun buildConfig(eqDb: FloatArray): DynamicsProcessing.Config {
        val bandEdges = floatArrayOf(120f, 500f, 2000f, 8000f, 18000f)
        val eq = DynamicsProcessing.Eq(true, true, bandEdges.size)

        for (band in bandEdges.indices) {
            val gain = eqDb.getOrElse(band) { 0f }.coerceIn(-8f, 4f)
            eq.setBand(
                band,
                DynamicsProcessing.EqBand(true, bandEdges[band], gain)
            )
        }

        val limiter = DynamicsProcessing.Limiter(
            true,
            true,
            0,
            5.0f,
            120.0f,
            20.0f,
            -3.0f,
            0.0f
        )

        val channel = DynamicsProcessing.Channel(
            -3.0f,
            false,
            0,
            false,
            0,
            true,
            bandEdges.size,
            true
        ).apply {
            setPostEq(eq)
            setLimiter(limiter)
        }

        return DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            false,
            0,
            false,
            0,
            true,
            bandEdges.size,
            true
        ).setAllChannelsTo(channel).build()
    }
}
