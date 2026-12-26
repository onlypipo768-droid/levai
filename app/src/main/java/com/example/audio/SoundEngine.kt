package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-asset procedural sound synthesizer for crisp low-latency shooter SFX.
 * Pre-generates short PCM buffers once at startup and dispatches playback on a dedicated pool.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val maxConcurrentTracks = 4
    private val activeTracks = AtomicInteger(0)
    private val executor = Executors.newFixedThreadPool(maxConcurrentTracks)
    @Volatile
    var enabled: Boolean = true
    @Volatile
    private var released = false

    private val riflePcm: ShortArray by lazy { synthesizeRifle() }
    private val shotgunPcm: ShortArray by lazy { synthesizeShotgun() }
    private val plasmaPcm: ShortArray by lazy { synthesizePlasma() }
    private val enemyShotPcm: ShortArray by lazy { synthesizeEnemyShot() }
    private val reloadStartPcm: ShortArray by lazy { synthesizeReloadStart() }
    private val reloadEndPcm: ShortArray by lazy { synthesizeReloadEnd() }
    private val jumpPcm: ShortArray by lazy { synthesizeJump() }
    private val dashPcm: ShortArray by lazy { synthesizeDash() }
    private val hitPcm: ShortArray by lazy { synthesizeHit() }
    private val enemyDeathPcm: ShortArray by lazy { synthesizeEnemyDeath() }
    private val playerHitPcm: ShortArray by lazy { synthesizePlayerHit() }
    private val playerDeathPcm: ShortArray by lazy { synthesizePlayerDeath() }
    private val stepPcm: ShortArray by lazy { synthesizeStep() }
    private val pickupPcm: ShortArray by lazy { synthesizePickup() }
    private val emptyClickPcm: ShortArray by lazy { synthesizeEmptyClick() }
    private val waveClearPcm: ShortArray by lazy { synthesizeWaveClear() }
    private val frostRiflePcm: ShortArray by lazy { synthesizeFrostRifle() }
    private val iceShatterPcm: ShortArray by lazy { synthesizeIceShatter() }

    private fun play(samples: ShortArray, volume: Float = 0.85f) {
        if (!enabled || released) return
        if (activeTracks.get() >= maxConcurrentTracks) return
        activeTracks.incrementAndGet()
        try {
            executor.execute {
                try {
                    if (released) return@execute
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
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
                    try {
                        track.setVolume(volume.coerceIn(0f, 1f))
                        track.write(samples, 0, samples.size)
                        track.play()
                        val durationMs = (samples.size * 1000L / sampleRate) + 40L
                        Thread.sleep(durationMs)
                        track.stop()
                    } finally {
                        track.release()
                    }
                } catch (_: Throwable) {
                    // Ignore audio hardware issues on headless devices/emulators
                } finally {
                    activeTracks.decrementAndGet()
                }
            }
        } catch (_: Throwable) {
            activeTracks.decrementAndGet()
        }
    }

    fun playRifle() = play(riflePcm, 0.72f)
    fun playFrostRifle() = play(frostRiflePcm, 0.82f)
    fun playIceShatter() = play(iceShatterPcm, 0.86f)
    fun playShotgun() = play(shotgunPcm, 0.90f)
    fun playPlasma() = play(plasmaPcm, 0.62f)
    fun playEnemyShot() = play(enemyShotPcm, 0.35f)
    fun playReloadStart() = play(reloadStartPcm, 0.65f)
    fun playReloadEnd() = play(reloadEndPcm, 0.78f)
    fun playJump() = play(jumpPcm, 0.45f)
    fun playDash() = play(dashPcm, 0.58f)
    fun playHit(critical: Boolean) = play(hitPcm, if (critical) 0.85f else 0.55f)
    fun playEnemyDeath() = play(enemyDeathPcm, 0.82f)
    fun playPlayerHit() = play(playerHitPcm, 0.80f)
    fun playPlayerDeath() = play(playerDeathPcm, 0.95f)
    fun playStep() = play(stepPcm, 0.22f)
    fun playPickup() = play(pickupPcm, 0.65f)
    fun playEmptyClick() = play(emptyClickPcm, 0.55f)
    fun playWaveClear() = play(waveClearPcm, 0.75f)
    fun playWeaponSwap() = play(reloadStartPcm, 0.72f)
    fun playMythicCharge() {
        play(synthesizeMythicCharge(), 0.85f)
    }
    fun playMythicRoar(baseHz: Float) {
        play(synthesizeMythicRoar(baseHz), 0.95f)
    }

    private fun synthesizeMythicCharge(): ShortArray {
        val rng = Random(808)
        var phase = 0f
        return buildBuffer(0.42f) { t, _ ->
            val p = t / 0.42f
            val freq = 140f + p * p * 760f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val hum = sin(phase) * 0.55f + sin(phase * 1.5f) * 0.25f
            val crackle = (rng.nextFloat() * 2f - 1f) * p * 0.28f
            (hum + crackle) * (0.25f + 0.75f * p) * 0.85f
        }
    }

    private fun synthesizeMythicRoar(baseHz: Float): ShortArray {
        val rng = Random(909)
        var phase = 0f
        var phase2 = 0f
        return buildBuffer(0.95f) { t, _ ->
            val p = (t / 0.95f).coerceIn(0f, 1f)
            val env = when {
                p < 0.12f -> p / 0.12f
                p < 0.68f -> 1.0f - (p - 0.12f) * 0.25f
                else -> (1f - (p - 0.68f) / 0.32f).coerceAtLeast(0f)
            }
            val wobble = 1f + 0.18f * sin(2f * PI.toFloat() * 14f * t)
            val f = (baseHz * (1.25f - p * 0.52f)) * wobble
            phase += (2f * PI.toFloat() * f) / sampleRate
            phase2 += (2f * PI.toFloat() * f * 2.08f) / sampleRate
            val growl = sin(phase) * 0.55f + sin(phase2) * 0.32f + sin(phase * 3.1f) * 0.20f
            val scream = sin(2f * PI.toFloat() * (baseHz * 3.6f * (1f - p * 0.45f)) * t) * 0.26f
            val breath = (rng.nextFloat() * 2f - 1f) * 0.42f
            (growl + scream + breath) * env * 0.92f
        }
    }

    fun release() {
        released = true
        executor.shutdownNow()
    }

    private fun buildBuffer(seconds: Float, generator: (t: Float, i: Int) -> Float): ShortArray {
        val len = (sampleRate * seconds).toInt().coerceAtLeast(64)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val v = generator(t, i).coerceIn(-1f, 1f)
            (v * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthesizeRifle(): ShortArray {
        val rng = Random(11)
        var phase = 0f
        return buildBuffer(0.11f) { t, _ ->
            val freq = 260f * exp(-t * 28f) + 62f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val body = sin(phase) * exp(-t * 32f)
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 58f)
            val punch = sin(2f * PI.toFloat() * 110f * t) * exp(-t * 45f)
            (crack * 0.68f + body * 0.42f + punch * 0.35f) * 0.85f
        }
    }

    private fun synthesizeShotgun(): ShortArray {
        val rng = Random(23)
        var phase = 0f
        return buildBuffer(0.24f) { t, _ ->
            val freq = 190f * exp(-t * 16f) + 38f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val boom = sin(phase) * exp(-t * 14f)
            val blast = (rng.nextFloat() * 2f - 1f) * exp(-t * 20f)
            val tail = (rng.nextFloat() * 2f - 1f) * exp(-t * 8f) * 0.25f
            (blast * 0.72f + boom * 0.62f + tail) * 0.92f
        }
    }

    private fun synthesizePlasma(): ShortArray {
        var phase = 0f
        return buildBuffer(0.09f) { t, _ ->
            val freq = 1280f * exp(-t * 26f) + 210f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val zap = sin(phase) * 0.7f + sin(phase * 2.0f) * 0.22f
            zap * exp(-t * 32f) * 0.78f
        }
    }

    private fun synthesizeEnemyShot(): ShortArray {
        val rng = Random(41)
        return buildBuffer(0.08f) { t, _ ->
            val tone = sin(2f * PI.toFloat() * (340f - t * 1800f).coerceAtLeast(90f) * t)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.5f
            (tone * 0.55f + noise) * exp(-t * 40f) * 0.7f
        }
    }

    private fun synthesizeReloadStart(): ShortArray = buildBuffer(0.07f) { t, _ ->
        val click = sin(2f * PI.toFloat() * 760f * t) * exp(-t * 85f)
        val slide = sin(2f * PI.toFloat() * 320f * t) * exp(-t * 45f)
        (click * 0.6f + slide * 0.4f) * 0.75f
    }

    private fun synthesizeReloadEnd(): ShortArray = buildBuffer(0.11f) { t, _ ->
        val snap1 = if (t < 0.045f) sin(2f * PI.toFloat() * 980f * t) * exp(-t * 90f) else 0f
        val snap2 = if (t >= 0.04f) {
            val dt = t - 0.04f
            sin(2f * PI.toFloat() * 1450f * dt) * exp(-dt * 65f)
        } else 0f
        (snap1 * 0.65f + snap2 * 0.85f) * 0.85f
    }

    private fun synthesizeJump(): ShortArray {
        var phase = 0f
        return buildBuffer(0.12f) { t, _ ->
            val freq = 180f + t * 1650f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            sin(phase) * exp(-t * 18f) * 0.55f
        }
    }

    private fun synthesizeDash(): ShortArray {
        val rng = Random(57)
        return buildBuffer(0.16f) { t, _ ->
            val env = sin(PI.toFloat() * (t / 0.16f).coerceIn(0f, 1f))
            val whoosh = (rng.nextFloat() * 2f - 1f) * env
            val sub = sin(2f * PI.toFloat() * (240f - t * 800f).coerceAtLeast(80f) * t) * env
            (whoosh * 0.58f + sub * 0.35f) * 0.7f
        }
    }

    private fun synthesizeHit(): ShortArray = buildBuffer(0.055f) { t, _ ->
        val tick = sin(2f * PI.toFloat() * 1800f * t) * exp(-t * 95f)
        val thud = sin(2f * PI.toFloat() * 280f * t) * exp(-t * 65f)
        (tick * 0.6f + thud * 0.45f) * 0.8f
    }

    private fun synthesizeEnemyDeath(): ShortArray {
        val rng = Random(79)
        var phase = 0f
        return buildBuffer(0.32f) { t, _ ->
            val freq = 200f * exp(-t * 8f) + 36f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val crunch = (rng.nextFloat() * 2f - 1f) * exp(-t * 12f)
            val sub = sin(phase) * exp(-t * 9f)
            (crunch * 0.55f + sub * 0.65f) * 0.88f
        }
    }

    private fun synthesizePlayerHit(): ShortArray = buildBuffer(0.14f) { t, _ ->
        val buzz = sin(2f * PI.toFloat() * 135f * t) + 0.5f * sin(2f * PI.toFloat() * 92f * t)
        buzz * exp(-t * 20f) * 0.72f
    }

    private fun synthesizePlayerDeath(): ShortArray {
        val rng = Random(91)
        var phase = 0f
        return buildBuffer(0.75f) { t, _ ->
            val freq = 180f * exp(-t * 3.8f) + 28f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val sub = sin(phase) * exp(-t * 2.8f)
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 8f) * 0.45f
            (sub * 0.75f + crack) * 0.9f
        }
    }

    private fun synthesizeStep(): ShortArray {
        val rng = Random(13)
        return buildBuffer(0.04f) { t, _ ->
            val tap = (rng.nextFloat() * 2f - 1f) * exp(-t * 120f)
            val thud = sin(2f * PI.toFloat() * 95f * t) * exp(-t * 85f)
            (tap * 0.4f + thud * 0.6f) * 0.65f
        }
    }

    private fun synthesizePickup(): ShortArray = buildBuffer(0.18f) { t, _ ->
        val f = if (t < 0.08f) 660f else 990f
        sin(2f * PI.toFloat() * f * t) * exp(-((t % 0.08f) * 28f)) * 0.65f
    }

    private fun synthesizeEmptyClick(): ShortArray = buildBuffer(0.04f) { t, _ ->
        sin(2f * PI.toFloat() * 1400f * t) * exp(-t * 160f) * 0.7f
    }

    private fun synthesizeWaveClear(): ShortArray = buildBuffer(0.36f) { t, _ ->
        val f = when {
            t < 0.11f -> 523.25f
            t < 0.22f -> 659.25f
            else -> 783.99f
        }
        val localT = t % 0.11f
        sin(2f * PI.toFloat() * f * t) * exp(-localT * 10f) * 0.65f
    }

    private fun synthesizeFrostRifle(): ShortArray {
        val rng = Random(313)
        var phase = 0f
        return buildBuffer(0.14f) { t, _ ->
            // Deep M4A1 bolt punch + crisp gunshot crack + high crystalline frost ring + blue flame hiss!
            val freq = 240f * exp(-t * 24f) + 52f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val punch = sin(phase) * exp(-t * 28f) * 0.65f
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 48f) * 0.65f
            val frostPing = (sin(2f * PI.toFloat() * 2340f * t) + 0.45f * sin(2f * PI.toFloat() * 3480f * t)) * exp(-t * 36f) * 0.22f
            val hiss = (rng.nextFloat() * 2f - 1f) * exp(-t * 18f) * 0.18f
            (punch + crack + frostPing + hiss).coerceIn(-1f, 1f)
        }
    }

    private fun synthesizeIceShatter(): ShortArray {
        val rng = Random(419)
        return buildBuffer(0.34f) { t, _ ->
            val shard1 = sin(2f * PI.toFloat() * 2650f * t) * exp(-t * 18f) * 0.28f
            val shard2 = sin(2f * PI.toFloat() * 3920f * t) * exp(-t * 24f) * 0.24f
            val shard3 = sin(2f * PI.toFloat() * 1940f * t) * exp(-t * 14f) * 0.24f
            val burst = (rng.nextFloat() * 2f - 1f) * exp(-t * 15f) * 0.62f
            val bass = sin(2f * PI.toFloat() * 92f * t) * exp(-t * 11f) * 0.48f
            (shard1 + shard2 + shard3 + burst + bass).coerceIn(-1f, 1f)
        }
    }
}
