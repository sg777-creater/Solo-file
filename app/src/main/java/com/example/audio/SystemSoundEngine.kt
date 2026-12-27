package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

enum class SystemSound {
    /** Opening Impact (0s - 1.2s): Deep sub-bass boom + dark brass/sawtooth power swell (LPF 180-600Hz). */
    SCREEN_OPEN,
    /** Notification Alert Opening Impact (same dramatic violet-indigo System alert signature). */
    NOTIFICATION,
    /** Closing Snap / Zap: Sharp high-voltage electric crackle/zap transient on dismiss. */
    DISMISS_ZAP,
    /** Subtle low-mid tactical lock used on standard secondary navigation controls. */
    SELECT,
    /** Heavy sub-bass portal boom + brass swell when launching video playback. */
    PLAY_START,
    /** Dramatic confirmation boom when finishing a folder/video scan. */
    SCAN_COMPLETE,
    /** Extraction zap + low sub drop when deleting a file. */
    DELETE,
    /** Grand S-Rank opening impact + elevated dark brass chord swell. */
    RANK_UP,
}

val LocalSystemSound = staticCompositionLocalOf<SystemSoundEngine?> { null }

/**
 * Native Android AudioTrack DSP engine + local file override for the Solo Leveling-inspired
 * vertical violet-indigo [SYSTEM NOTIFICATION] modal:
 * 1. Opening Impact (0s - 1.2s): Deep sub-bass boom + dark detuned sawtooth/brass swell through LPF (180-600Hz).
 * 2. Hold Drone (1.2s - 13.5s): Subtle looping atmospheric low-frequency rumble/pad while modal stays open.
 * 3. Closing Snap/Zap: High-voltage electric crackle/zap transient on modal dismissal.
 * 4. Override order: Runtime-picked custom file -> assets/audio/system_notify.{mp3,wav} -> Built-in DSP synth.
 */
class SystemSoundEngine(private val context: Context) {
    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeTracks = AtomicInteger(0)
    private val maxConcurrentTracks = 4

    // Anti-stacking cooldowns
    private val lastAlertTimeMs = AtomicLong(0L)
    private val lastClickTimeMs = AtomicLong(0L)
    private val alertCooldownMs = 450L
    private val clickCooldownMs = 70L

    private val customSfxDir: File by lazy {
        File(context.filesDir, "custom_sfx").apply { mkdirs() }
    }

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    var volume: Float = 0.85f
        set(value) {
            field = value.coerceIn(0f, 1f)
            runCatching { droneTrack?.setVolume(if (isMuted) 0f else field * 0.55f) }
        }

    @Volatile
    var hapticsEnabled: Boolean = true

    private val pcmCache = mutableMapOf<SystemSound, ShortArray>()
    private var dronePcm: ShortArray? = null

    @Volatile
    private var droneTrack: AudioTrack? = null
    private val droneActive = AtomicBoolean(false)
    private var droneAutoStopJob: Job? = null

    // SoundPool for zero-latency playback of runtime-loaded or assets/audio override clips
    private val customSoundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    @Volatile
    private var customPoolSampleId: Int = 0

    @Volatile
    private var customPoolLoaded: Boolean = false

    @Volatile
    private var customMediaFallbackFile: File? = null

    @Volatile
    private var bundledAssetPath: String? = null

    init {
        customSoundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (sampleId == customPoolSampleId) {
                customPoolLoaded = (status == 0)
            }
        }
        scope.launch {
            SystemSound.entries.forEach { sound ->
                pcmCache[sound] = synthesize(sound)
            }
            dronePcm = synthesizeHoldDrone()
            // Priority 1: runtime-picked file; Priority 2: assets/audio/system_notify.{mp3,wav}
            val picked = getCustomAudioFile()
            if (picked != null) {
                loadCustomFileIntoPool(picked)
            } else {
                loadBundledAssetIfPresent()
            }
        }
    }

    private fun loadBundledAssetIfPresent() {
        val candidates = listOf("audio/system_notify.mp3", "audio/system_notify.wav")
        for (assetPath in candidates) {
            val found = runCatching {
                context.assets.openFd(assetPath).use { afd ->
                    bundledAssetPath = assetPath
                    customPoolLoaded = false
                    val oldId = customPoolSampleId
                    if (oldId != 0) runCatching { customSoundPool.unload(oldId) }
                    customPoolSampleId = customSoundPool.load(afd, 1)
                    true
                }
            }.getOrDefault(false)
            if (found) break
        }
    }

    private fun loadCustomFileIntoPool(file: File) {
        customMediaFallbackFile = file
        bundledAssetPath = null
        customPoolLoaded = false
        val oldId = customPoolSampleId
        if (oldId != 0) runCatching { customSoundPool.unload(oldId) }
        customPoolSampleId = runCatching { customSoundPool.load(file.absolutePath, 1) }.getOrDefault(0)
    }

    fun getCustomAudioFile(): File? {
        val candidates = customSfxDir.listFiles { f ->
            f.isFile && (f.name.startsWith("system_notify.") || f.name.startsWith("system_open.")) && f.length() > 0L
        }
        return candidates?.maxByOrNull { it.lastModified() }
    }

    suspend fun importCustomAudio(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(uri) ?: "system_notify.mp3"
            val ext = rawName.substringAfterLast('.', "mp3").lowercase()
                .let { if (it in setOf("wav", "mp3", "ogg", "m4a")) it else "mp3" }
            customSfxDir.listFiles()?.forEach { it.delete() }
            val dest = File(customSfxDir, "system_notify.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            if (dest.length() == 0L) {
                dest.delete()
                return@withContext null
            }
            loadCustomFileIntoPool(dest)
            rawName
        }.getOrNull()
    }

    suspend fun clearCustomAudio() = withContext(Dispatchers.IO) {
        runCatching {
            val oldId = customPoolSampleId
            customPoolSampleId = 0
            customPoolLoaded = false
            customMediaFallbackFile = null
            if (oldId != 0) customSoundPool.unload(oldId)
            customSfxDir.listFiles()?.forEach { it.delete() }
            loadBundledAssetIfPresent()
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    fun hasOverrideAudio(): Boolean = customMediaFallbackFile != null || bundledAssetPath != null

    fun play(sound: SystemSound, bypassCooldown: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        val isAlertEvent = sound != SystemSound.SELECT && sound != SystemSound.DISMISS_ZAP

        if (!bypassCooldown) {
            if (isAlertEvent) {
                val prev = lastAlertTimeMs.get()
                if (now - prev < alertCooldownMs) return
                lastAlertTimeMs.set(now)
            } else {
                val prev = lastClickTimeMs.get()
                if (now - prev < clickCooldownMs) return
                lastClickTimeMs.set(now)
            }
        }

        if (hapticsEnabled) {
            triggerHaptic(sound)
        }
        if (isMuted || volume <= 0.005f) return

        // If user dropped assets/audio/system_notify.{mp3,wav} or picked a file, use it for alerts
        val useOverride = hasOverrideAudio() &&
            (sound == SystemSound.NOTIFICATION || sound == SystemSound.SCREEN_OPEN || sound == SystemSound.RANK_UP)

        if (useOverride) {
            val v = volume.coerceIn(0f, 1f)
            if (customPoolLoaded && customPoolSampleId != 0) {
                val streamId = runCatching {
                    customSoundPool.play(customPoolSampleId, v, v, 1, 0, 1.0f)
                }.getOrDefault(0)
                if (streamId != 0) return
            }
            val file = customMediaFallbackFile ?: getCustomAudioFile()
            if (file != null && file.exists()) {
                scope.launch {
                    val played = playCustomFile(file)
                    if (!played) playSynth(sound)
                }
                return
            }
            val asset = bundledAssetPath
            if (asset != null) {
                scope.launch {
                    val played = playBundledAsset(asset)
                    if (!played) playSynth(sound)
                }
                return
            }
        }

        playSynth(sound)
    }

    /** Starts the subtle low-frequency atmospheric hold drone while the notification modal is visible. */
    fun startHoldDrone(maxDurationMs: Long = 12_300L) {
        if (isMuted || volume <= 0.005f || hasOverrideAudio()) return
        stopHoldDrone()
        droneActive.set(true)
        droneAutoStopJob = scope.launch {
            delay(1_050L) // Crossfade right as Opening Impact tail settles (1.2s)
            if (!droneActive.get() || isMuted) return@launch
            val pcm = dronePcm ?: synthesizeHoldDrone().also { dronePcm = it }
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                track.setVolume(volume.coerceIn(0f, 1f) * 0.55f)
                track.play()
                droneTrack = track
            }
            delay(maxDurationMs)
            stopHoldDrone()
        }
    }

    /** Stops and releases the hold drone immediately when the modal dismisses or user mutes. */
    fun stopHoldDrone() {
        droneActive.set(false)
        droneAutoStopJob?.cancel()
        droneAutoStopJob = null
        val track = droneTrack
        droneTrack = null
        if (track != null) {
            scope.launch {
                runCatching {
                    // Brief smooth gain ramp-down to avoid pop
                    val steps = 4
                    val startVol = volume.coerceIn(0f, 1f) * 0.55f
                    for (i in steps downTo 0) {
                        track.setVolume(startVol * (i.toFloat() / steps))
                        delay(20L)
                    }
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun playSynth(sound: SystemSound) {
        if (activeTracks.get() >= maxConcurrentTracks) return
        scope.launch {
            val samples = pcmCache[sound] ?: synthesize(sound).also { pcmCache[sound] = it }
            playPcm(samples)
        }
    }

    private fun playCustomFile(file: File): Boolean {
        if (activeTracks.incrementAndGet() > maxConcurrentTracks) {
            activeTracks.decrementAndGet()
            return false
        }
        return runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(file.absolutePath)
                val v = volume.coerceIn(0f, 1f)
                setVolume(v, v)
                setOnCompletionListener { p ->
                    runCatching { p.release() }
                    activeTracks.decrementAndGet()
                }
                setOnErrorListener { p, _, _ ->
                    runCatching { p.release() }
                    activeTracks.decrementAndGet()
                    true
                }
                prepare()
                start()
            }
            true
        }.getOrElse {
            activeTracks.decrementAndGet()
            false
        }
    }

    private fun playBundledAsset(assetPath: String): Boolean {
        if (activeTracks.incrementAndGet() > maxConcurrentTracks) {
            activeTracks.decrementAndGet()
            return false
        }
        return runCatching {
            context.assets.openFd(assetPath).use { afd ->
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    val v = volume.coerceIn(0f, 1f)
                    setVolume(v, v)
                    setOnCompletionListener { p ->
                        runCatching { p.release() }
                        activeTracks.decrementAndGet()
                    }
                    setOnErrorListener { p, _, _ ->
                        runCatching { p.release() }
                        activeTracks.decrementAndGet()
                        true
                    }
                    prepare()
                    start()
                }
            }
            true
        }.getOrElse {
            activeTracks.decrementAndGet()
            false
        }
    }

    private fun triggerHaptic(sound: SystemSound) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val (duration, amp) = when (sound) {
                    SystemSound.SELECT -> 14L to 85
                    SystemSound.DISMISS_ZAP -> 22L to 160
                    SystemSound.NOTIFICATION, SystemSound.SCREEN_OPEN -> 55L to 190
                    SystemSound.PLAY_START -> 48L to 175
                    SystemSound.SCAN_COMPLETE -> 40L to 150
                    SystemSound.DELETE -> 45L to 165
                    SystemSound.RANK_UP -> 70L to 220
                }
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(28L)
            }
        }
    }

    private fun playPcm(samples: ShortArray) {
        if (activeTracks.incrementAndGet() > maxConcurrentTracks) {
            activeTracks.decrementAndGet()
            return
        }
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.setVolume(volume.coerceIn(0f, 1f))
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L) / sampleRate + 50L)
        } catch (_: Throwable) {
            // Safely ignore in headless environments
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
            activeTracks.decrementAndGet()
        }
    }

    private fun sawtooth(phase: Double): Double {
        val norm = (phase / (2.0 * PI)) % 1.0
        val u = if (norm < 0.0) norm + 1.0 else norm
        return 2.0 * u - 1.0
    }

    private fun deterministicNoise(seed: Int): Double {
        var x = seed * 374761393 + 668265263
        x = (x xor (x ushr 13)) * 1274126177
        x = x xor (x ushr 16)
        return ((x and 0x7FFFFFFF).toDouble() / 0x3FFFFFFF.toDouble()) - 1.0
    }

    /**
     * 1. Opening Impact (0s - 1.2s):
     * Deep sub-bass boom (112Hz -> 40Hz) + dark detuned sawtooth/brass power swell
     * routed through a sweeping 1-pole low-pass filter (180Hz -> 600Hz -> 240Hz).
     */
    private fun synthesizeOpeningImpact(totalSec: Double = 1.20, brassRootHz: Double = 55.0): DoubleArray {
        val count = (sampleRate * totalSec).toInt()
        val buf = DoubleArray(count)

        var subPhase = 0.0
        var saw1Phase = 0.0
        var saw2Phase = 0.0
        var fifthPhase = 0.0
        var lpfState = 0.0
        var rumbleLpf = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate

            // Deep sub-bass boom (instant punch + sweeping drop 112Hz -> 40Hz)
            val subFreq = 40.0 + 72.0 * exp(-t * 8.5)
            subPhase += 2.0 * PI * subFreq / sampleRate
            val subEnv = (1.0 - exp(-t * 140.0)) * exp(-t * 2.55)
            val subBoom = (sin(subPhase) * 0.85 + sin(subPhase * 0.5) * 0.15) * subEnv * 0.72

            // Dark brass / detuned sawtooth power swell
            val f1 = brassRootHz
            val f2 = brassRootHz * 1.008 // Dark detuned chorus beat
            val fFifth = brassRootHz * 1.498
            saw1Phase += 2.0 * PI * f1 / sampleRate
            saw2Phase += 2.0 * PI * f2 / sampleRate
            fifthPhase += 2.0 * PI * fFifth / sampleRate
            val rawBrass = sawtooth(saw1Phase) * 0.42 + sawtooth(saw2Phase) * 0.40 + sawtooth(fifthPhase) * 0.28

            // Slow-to-medium brass swell envelope (peak around 0.22s, heavy tail to 1.2s)
            val brassAttack = 1.0 - exp(-t * 9.5)
            val brassDecay = exp(-t * 2.15)
            val brassEnv = brassAttack * brassDecay

            // Sweeping low-pass filter: 180Hz -> 600Hz swell -> 240Hz dark tail
            val cutoffHz = if (t < 0.26) {
                180.0 + 420.0 * (t / 0.26)
            } else {
                240.0 + 360.0 * exp(-(t - 0.26) * 3.8)
            }
            val rc = 1.0 / (2.0 * PI * cutoffHz)
            val dt = 1.0 / sampleRate
            val alpha = (dt / (rc + dt)).coerceIn(0.001, 0.99)
            lpfState += alpha * (rawBrass - lpfState)

            // Dark atmospheric storm rumble transient (low-passed noise)
            val n = deterministicNoise(i * 3 + 91)
            rumbleLpf += 0.045 * (n - rumbleLpf)
            val rumbleEnv = (1.0 - exp(-t * 24.0)) * exp(-t * 2.9)

            // Subtle initial electric surge crack (first 40ms) for high-voltage border lock
            val spark = if (t < 0.045) {
                deterministicNoise(i + 7) * exp(-t * 110.0) * 0.16
            } else 0.0

            buf[i] = subBoom + lpfState * brassEnv * 0.78 + rumbleLpf * rumbleEnv * 0.36 + spark
        }
        return buf
    }

    /**
     * 2. Hold Drone (seamlessly loopable 2.0s pad played quietly beneath alert text).
     */
    private fun synthesizeHoldDrone(): ShortArray {
        val loopSec = 2.0
        val count = (sampleRate * loopSec).toInt()
        val buf = DoubleArray(count)
        var lpfNoise = 0.0
        var lpfPad = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Integer cycles per 2.0s loop for seamless looping without clicks: 55Hz (110 cyc), 82.5Hz (165 cyc)
            val breath = 0.72 + 0.28 * sin(2.0 * PI * 0.5 * t)
            val sub = sin(2.0 * PI * 55.0 * t) * 0.34
            val fifth = sin(2.0 * PI * 82.5 * t) * 0.16
            val rawHarm = sawtooth(2.0 * PI * 55.0 * t) * 0.20 + sawtooth(2.0 * PI * 110.0 * t) * 0.12
            lpfPad += 0.025 * (rawHarm - lpfPad)

            val n = deterministicNoise(i * 5 + 31)
            lpfNoise += 0.03 * (n - lpfNoise)

            buf[i] = (sub + fifth + lpfPad * 0.65 + lpfNoise * 0.22) * breath * 0.42
        }
        return applyLimiter(buf, fadeTail = false)
    }

    /**
     * 3. Closing Snap / Zap (0.26s):
     * Sharp high-voltage electric crackle/zap transient dismissing the modal.
     */
    private fun synthesizeDismissZap(): DoubleArray {
        val totalSec = 0.26
        val count = (sampleRate * totalSec).toInt()
        val buf = DoubleArray(count)
        var arcPhase = 0.0
        var subPhase = 0.0
        var hpPrevX = 0.0
        var hpPrevY = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Jagged high-voltage arc sweep 2400Hz -> 340Hz with crackle modulation
            val zapFreq = 340.0 + 2060.0 * exp(-t * 28.0) + 180.0 * sin(2.0 * PI * 92.0 * t)
            arcPhase += 2.0 * PI * zapFreq / sampleRate
            val arc = tanh(sin(arcPhase) * 3.5) * exp(-t * 24.0) * (1.0 - exp(-t * 2200.0))

            // Electric crackle impulses (high-passed gated bursts)
            val crackleGate = if (sin(2.0 * PI * 135.0 * t) > 0.2 || t < 0.02) 1.0 else 0.18
            val rawN = deterministicNoise(i * 7 + 13) * crackleGate * exp(-t * 19.0)
            val hpN = 0.78 * (hpPrevY + rawN - hpPrevX)
            hpPrevX = rawN
            hpPrevY = hpN

            // Tight closing snap sub punch
            val subFreq = 50.0 + 95.0 * exp(-t * 36.0)
            subPhase += 2.0 * PI * subFreq / sampleRate
            val sub = sin(subPhase) * exp(-t * 28.0) * 0.44

            buf[i] = arc * 0.34 + hpN * 0.42 + sub
        }
        return buf
    }

    /** Soft-knee compressor + brickwall peak limiter. */
    private fun applyLimiter(raw: DoubleArray, fadeTail: Boolean = true): ShortArray {
        val out = ShortArray(raw.size)
        val threshold = 0.68
        val ratio = 4.0
        val fadeSamples = (0.012 * sampleRate).toInt().coerceAtLeast(1)

        for (i in raw.indices) {
            var x = raw[i]
            if (fadeTail && i >= raw.size - fadeSamples) {
                val tail = (raw.size - 1 - i).toDouble() / fadeSamples
                x *= tail.coerceIn(0.0, 1.0)
            }
            val mag = abs(x)
            val comp = if (mag > threshold) {
                val excess = mag - threshold
                val lim = threshold + excess / ratio
                if (x >= 0) lim else -lim
            } else x
            val safe = (tanh(comp * 1.15) * 0.92).coerceIn(-0.92, 0.92)
            out[i] = (safe * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesize(sound: SystemSound): ShortArray = when (sound) {
        SystemSound.SCREEN_OPEN, SystemSound.NOTIFICATION -> applyLimiter(synthesizeOpeningImpact(1.20, brassRootHz = 55.0))
        SystemSound.RANK_UP -> applyLimiter(synthesizeOpeningImpact(1.38, brassRootHz = 65.41))
        SystemSound.PLAY_START -> applyLimiter(synthesizeOpeningImpact(0.95, brassRootHz = 49.0))
        SystemSound.SCAN_COMPLETE -> applyLimiter(synthesizeOpeningImpact(0.85, brassRootHz = 61.74))
        SystemSound.DISMISS_ZAP, SystemSound.DELETE -> applyLimiter(synthesizeDismissZap())
        SystemSound.SELECT -> {
            // Compact low-mid electric lock pulse (no thin whistle, no soft whoosh)
            val count = (sampleRate * 0.14).toInt()
            val buf = DoubleArray(count)
            var subP = 0.0
            var hpX = 0.0
            var hpY = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val subF = 58.0 + 78.0 * exp(-t * 42.0)
                subP += 2.0 * PI * subF / sampleRate
                val sub = sin(subP) * exp(-t * 28.0) * 0.42
                val n = deterministicNoise(i + 41) * exp(-t * 165.0)
                val hp = 0.72 * (hpY + n - hpX)
                hpX = n
                hpY = hp
                buf[i] = sub + hp * 0.34
            }
            applyLimiter(buf)
        }
    }
}
