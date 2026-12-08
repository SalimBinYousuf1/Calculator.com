package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object StormEventBus {
    @Volatile
    var flashIntensity: Float = 0f

    @Volatile
    var lastStrikeElapsedMs: Long = 0L

    private val listeners = CopyOnWriteArrayList<(Float) -> Unit>()

    fun emitLightning(strength: Float) {
        val clamped = strength.coerceIn(0f, 1.2f)
        flashIntensity = clamped
        lastStrikeElapsedMs = System.currentTimeMillis()
        for (listener in listeners) {
            listener(clamped)
        }
    }

    fun addListener(listener: (Float) -> Unit) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: (Float) -> Unit) {
        listeners.remove(listener)
    }
}

class RainStormAudioEngine {
    private val lock = Any()

    @Volatile
    private var running = false

    @Volatile
    private var thunderAgeSec = 99f

    @Volatile
    private var thunderStrength = 0f

    private var audioThread: Thread? = null

    private val lightningListener: (Float) -> Unit = { strength ->
        triggerThunder(strength)
    }

    fun triggerThunder(strength: Float) {
        thunderStrength = strength.coerceIn(0.4f, 1.2f)
        thunderAgeSec = 0f
    }

    fun start() {
        synchronized(lock) {
            if (running) return
            running = true
            StormEventBus.addListener(lightningListener)
            val thread = Thread({ runAudioLoop() }, "RainStormAudio")
            audioThread = thread
            thread.start()
        }
    }

    fun stop() {
        val threadToJoin: Thread?
        synchronized(lock) {
            StormEventBus.removeListener(lightningListener)
            if (!running && audioThread == null) return
            running = false
            threadToJoin = audioThread
            audioThread = null
        }
        try {
            threadToJoin?.join(400)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private fun runAudioLoop() {
        val sampleRate = 22050
        var track: AudioTrack? = null
        try {
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufBytes <= 0) return
            val bufBytes = maxOf(minBufBytes, sampleRate / 10 * 2)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bufBytes)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }
            track.play()

            val chunkSamples = 1024
            val pcm = ShortArray(chunkSamples)
            val rng = Random(System.nanoTime())
            var rainLow = 0f
            var thunderLow = 0f
            var dropEnv = 0f
            var dropPhase = 0f
            var dropFreq = 1200f

            while (running) {
                val dt = 1f / sampleRate
                for (i in 0 until chunkSamples) {
                    val white = rng.nextFloat() * 2f - 1f
                    // Warm steady rainfall bed
                    rainLow = rainLow * 0.91f + white * 0.09f
                    val rainBed = rainLow * 0.24f + white * 0.032f

                    // Occasional water-drop plink on glass
                    if (dropEnv < 0.004f && rng.nextInt(3200) == 0) {
                        dropEnv = 0.075f + rng.nextFloat() * 0.055f
                        dropFreq = 750f + rng.nextFloat() * 1400f
                        dropPhase = 0f
                    }
                    dropPhase += 2f * PI.toFloat() * dropFreq * dt
                    val droplet = sin(dropPhase) * dropEnv
                    dropEnv *= 0.9945f

                    // Lightning crack + delayed deep rolling thunder
                    val tAge = thunderAgeSec
                    var lightningAudio = 0f
                    if (tAge < 3.6f) {
                        val s = thunderStrength
                        val crack = if (tAge < 0.28f) {
                            white * exp(-tAge * 17f) * 0.58f * s
                        } else 0f

                        val rAge = (tAge - 0.12f).coerceAtLeast(0f)
                        val rumbleOnset = if (tAge > 0.10f) {
                            (1f - exp(-rAge * 9f)) * exp(-rAge * 1.15f)
                        } else 0f
                        thunderLow = thunderLow * 0.975f + white * 0.025f
                        val subWave = (
                            sin(2f * PI.toFloat() * 44f * tAge) * 0.55f +
                                sin(2f * PI.toFloat() * 71f * tAge) * 0.35f
                            )
                        val rumbleMod = 0.65f + 0.35f * sin(2f * PI.toFloat() * 3.1f * tAge)
                        val thunderRumble = (thunderLow * 3.8f + subWave * 0.38f) * rumbleOnset * rumbleMod * 0.65f * s
                        lightningAudio = crack + thunderRumble
                        thunderAgeSec = tAge + dt
                    }

                    val mixed = ((rainBed + droplet + lightningAudio) * 0.78f).coerceIn(-0.96f, 0.96f)
                    pcm[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                }
                val written = track.write(pcm, 0, chunkSamples)
                if (written < 0) break
            }
        } catch (_: Throwable) {
            // Audio HAL unavailable (e.g., Robolectric host or headless container) — fail silently
        } finally {
            try {
                track?.pause()
                track?.flush()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}

private data class WetStreak(
    val xFrac: Float,
    val phaseOffset: Float,
    val speed: Float,
    val lengthDp: Float,
    val radiusDp: Float,
    val washTint: Color
)

@Composable
fun WetRainForegroundOverlay(
    modifier: Modifier = Modifier
) {
    val isInspection = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioEngine = remember { RainStormAudioEngine() }
    val reduceMotion = isReduceMotionEnabled()

    val infiniteTransition = rememberInfiniteTransition(label = "wet_rain_foreground")
    val animClockSec by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 180f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 180_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_clock_sec"
    )
    val effectiveClockSec = if (reduceMotion || isInspection) 1.5f else animClockSec

    val flashAnim = remember { Animatable(0f) }

    val wetStreaks = remember {
        val rng = Random(918273)
        val washColors = listOf(
            Color(0x286EB9FF),
            Color(0x22FFAE5C),
            Color(0x24CBE6FF),
            Color(0x1E80C8FF)
        )
        List(24) { idx ->
            WetStreak(
                xFrac = ((idx + 0.4f) / 24f + (rng.nextFloat() - 0.5f) * 0.03f).coerceIn(0.02f, 0.98f),
                phaseOffset = rng.nextFloat(),
                speed = 0.16f + rng.nextFloat() * 0.28f,
                lengthDp = 28f + rng.nextFloat() * 54f,
                radiusDp = 1.6f + rng.nextFloat() * 2.2f,
                washTint = washColors[idx % washColors.size]
            )
        }
    }

    DisposableEffect(lifecycleOwner, isInspection) {
        if (isInspection) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioEngine.start()
                Lifecycle.Event.ON_PAUSE -> audioEngine.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            audioEngine.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioEngine.stop()
        }
    }

    // Periodic lightning trigger synced cleanly without blocking Compose test idling
    LaunchedEffect(reduceMotion, isInspection) {
        if (reduceMotion || isInspection) return@LaunchedEffect
        delay(650)
        while (true) {
            val elapsedSinceLastMs = System.currentTimeMillis() - StormEventBus.lastStrikeElapsedMs
            if (elapsedSinceLastMs > 5500L) {
                StormEventBus.emitLightning(0.95f)
            }
            val currentBusFlash = StormEventBus.flashIntensity
            if (currentBusFlash > 0.25f) {
                flashAnim.snapTo(currentBusFlash)
                flashAnim.animateTo(0f, animationSpec = tween(durationMillis = 360))
                StormEventBus.flashIntensity = 0f
            }
            delay(500)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("wet_rain_foreground_overlay")
    ) {
        val w = size.width
        val h = size.height
        val overlayFlash = maxOf(flashAnim.value, StormEventBus.flashIntensity).coerceIn(0f, 1f)

        // Subtle wet film refraction shimmer along top & bottom edges
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color(0x16BFE0FF),
                0.15f to Color.Transparent,
                0.82f to Color.Transparent,
                1.0f to Color(0x1E6BB6FF)
            )
        )

        // Running rainwater streaks & color-bleed wash across buttons/cards
        for (streak in wetStreaks) {
            val cycle = (effectiveClockSec * streak.speed + streak.phaseOffset) % 1f
            val yHead = cycle * (h + streak.lengthDp.dp.toPx()) - 12.dp.toPx()
            val yTail = yHead - streak.lengthDp.dp.toPx()
            val x = w * streak.xFrac + sin((cycle * 8f + streak.phaseOffset * 6f).toDouble()).toFloat() * 2.5.dp.toPx()

            // Vertical diluted color wash trail
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, streak.washTint, Color(0x45DCF0FF)),
                    startY = yTail,
                    endY = yHead
                ),
                start = Offset(x, yTail),
                end = Offset(x, yHead),
                strokeWidth = (streak.radiusDp * 1.15f).dp.toPx(),
                cap = StrokeCap.Round
            )

            // Refractive droplet bead at bottom of streak
            val rPx = streak.radiusDp.dp.toPx()
            drawCircle(
                color = Color(0x2E040A12),
                radius = rPx * 1.35f,
                center = Offset(x, yHead + 1.dp.toPx())
            )
            drawCircle(
                color = Color(0xAADCEFFF).copy(alpha = (0.55f + overlayFlash * 0.45f).coerceIn(0f, 1f)),
                radius = rPx,
                center = Offset(x, yHead)
            )
            drawCircle(
                color = Color.White.copy(alpha = (0.65f + overlayFlash * 0.35f).coerceIn(0f, 1f)),
                radius = rPx * 0.42f,
                center = Offset(x - rPx * 0.25f, yHead - rPx * 0.25f)
            )
        }

        // Electric lightning flash across wet surface in sync with GL & thunder audio
        if (overlayFlash > 0.02f) {
            drawRect(
                color = Color(0xFFCDE5FF).copy(alpha = (overlayFlash * 0.28f).coerceIn(0f, 0.34f))
            )
        }
    }
}
