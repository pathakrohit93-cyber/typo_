package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import java.util.Random
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Synthesizes authentic 1930s vintage mechanical typewriter acoustics (Underwood No. 5 / Royal De Luxe):
 * - Multi-stage physical key strike: cast-iron lever linkage thud -> steel typebar slug hitting the
 *   rubber platen roller through cotton ribbon -> oiled-steel escapement star-wheel pawl catch -> felt rest rebound.
 * - Resonant 2-pole state-variable bandpass filtering & pitch-dropping impact envelopes (zero synthetic piezo beeps).
 * - Warm analog soft-clipping (`tanh`) and polyphonic AudioTrack pool management running on a dedicated
 *   background HandlerThread so AudioFlinger IPC never stalls the Compose UI thread during carriage returns.
 */
class TypewriterSoundEngine {

    private val sampleRate = 44100
    @Volatile
    var isSoundEnabled: Boolean = true

    private val activeTracks = ConcurrentLinkedQueue<AudioTrack>()
    private val audioHandler: Handler? = try {
        val thread = HandlerThread("typewriter-audio", Process.THREAD_PRIORITY_AUDIO)
        thread.start()
        Handler(thread.looper)
    } catch (_: Exception) {
        null
    }

    private val keyClickVariations: List<ShortArray> by lazy {
        listOf(
            generateVintageKeyStrikePcm(pitchFactor = 0.94, pawlDelaySec = 0.0155, seed = 101L),
            generateVintageKeyStrikePcm(pitchFactor = 0.97, pawlDelaySec = 0.0170, seed = 202L),
            generateVintageKeyStrikePcm(pitchFactor = 1.00, pawlDelaySec = 0.0160, seed = 303L),
            generateVintageKeyStrikePcm(pitchFactor = 1.03, pawlDelaySec = 0.0180, seed = 404L),
            generateVintageKeyStrikePcm(pitchFactor = 0.95, pawlDelaySec = 0.0165, seed = 505L),
            generateVintageKeyStrikePcm(pitchFactor = 1.05, pawlDelaySec = 0.0150, seed = 606L),
            generateVintageKeyStrikePcm(pitchFactor = 0.99, pawlDelaySec = 0.0175, seed = 707L),
            generateVintageKeyStrikePcm(pitchFactor = 1.02, pawlDelaySec = 0.0162, seed = 808L)
        )
    }

    private val spacebarPcm: ShortArray by lazy { generateVintageSpacebarPcm() }
    private val backspacePcm: ShortArray by lazy { generateVintageBackspacePcm() }
    private val carriageReturnPcm: ShortArray by lazy { generateVintageCarriageReturnWithBellPcm() }
    private val marginBellPcm: ShortArray by lazy { generateVintageMarginBellPcm() }
    private val sliderRatchetVariations: List<ShortArray> by lazy {
        listOf(
            generateVintageRatchetToothPcm(pitchFactor = 0.95, seed = 901L),
            generateVintageRatchetToothPcm(pitchFactor = 1.00, seed = 902L),
            generateVintageRatchetToothPcm(pitchFactor = 1.06, seed = 903L),
            generateVintageRatchetToothPcm(pitchFactor = 0.98, seed = 904L)
        )
    }
    private val carriageSlideReturnPcm: ShortArray by lazy { generateVintageCarriageSlideReturnPcm() }
    private val paperDeletePcm: ShortArray by lazy { generateVintagePaperDeletePcm() }

    private var lastRatchetPlayedAtMs: Long = 0L
    private var ratchetStepCounter: Int = 0
    private var keyVariationCounter: Int = 0

    init {
        // Pre-warm all PCM waveforms on the background audio thread so the very first keystroke or
        // carriage return never triggers synchronous DSP synthesis on the UI thread.
        audioHandler?.post {
            try {
                keyClickVariations
                spacebarPcm
                backspacePcm
                carriageReturnPcm
                marginBellPcm
                sliderRatchetVariations
                carriageSlideReturnPcm
                paperDeletePcm
            } catch (_: Exception) {
            }
        }
    }

    fun playKeyStrike(charCode: Int = 0) {
        if (!isSoundEnabled) return
        val index = ((charCode.coerceAtLeast(0)) + (keyVariationCounter++)) % 8
        dispatchAsync { playPcmBufferInternal(keyClickVariations[index]) }
    }

    fun playSpacebar() {
        if (!isSoundEnabled) return
        dispatchAsync { playPcmBufferInternal(spacebarPcm) }
    }

    fun playBackspace() {
        if (!isSoundEnabled) return
        dispatchAsync { playPcmBufferInternal(backspacePcm) }
    }

    fun playCarriageReturn() {
        if (!isSoundEnabled) return
        dispatchAsync { playPcmBufferInternal(carriageReturnPcm) }
    }

    fun playMarginBell() {
        if (!isSoundEnabled) return
        dispatchAsync { playPcmBufferInternal(marginBellPcm) }
    }

    fun playSliderRatchetClick() {
        if (!isSoundEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastRatchetPlayedAtMs < 30L) return
        lastRatchetPlayedAtMs = now
        val index = (ratchetStepCounter++) % 4
        dispatchAsync { playPcmBufferInternal(sliderRatchetVariations[index]) }
    }

    fun playCarriageSlideReturn() {
        if (!isSoundEnabled) return
        dispatchAsync { playPcmBufferInternal(carriageSlideReturnPcm) }
    }

    fun playPaperDelete() {
        if (!isSoundEnabled) return
        dispatchAsync { playPcmBufferInternal(paperDeletePcm) }
    }

    private fun dispatchAsync(block: () -> Unit) {
        val handler = audioHandler
        if (handler != null) {
            handler.post(block)
        } else {
            block()
        }
    }

    private fun playPcmBufferInternal(pcmData: ShortArray) {
        try {
            // Keep active tracks bounded so rapid burst typing never exhausts AudioMixer tracks
            while (activeTracks.size > 10) {
                val oldest = activeTracks.poll() ?: break
                try {
                    oldest.stop()
                    oldest.release()
                } catch (_: Exception) {
                }
            }

            val byteSize = pcmData.size * 2
            val audioTrack = AudioTrack.Builder()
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
                .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(pcmData, 0, pcmData.size)
            audioTrack.setNotificationMarkerPosition(pcmData.size)
            activeTracks.add(audioTrack)

            val cleanupListener = object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(track: AudioTrack?) {
                    if (track != null) {
                        activeTracks.remove(track)
                        try {
                            track.stop()
                            track.release()
                        } catch (_: Exception) {
                        }
                    }
                }

                override fun onPeriodicNotification(track: AudioTrack?) = Unit
            }
            if (audioHandler != null) {
                audioTrack.setPlaybackPositionUpdateListener(cleanupListener, audioHandler)
            } else {
                audioTrack.setPlaybackPositionUpdateListener(cleanupListener)
            }
            audioTrack.setVolume(0.68f)
            audioTrack.play()
        } catch (_: Exception) {
            // Gracefully ignore audio hardware unavailability in JVM unit tests
        }
    }

    /**
     * 2-pole Chamberlain State-Variable Resonant Filter for shaping broadband impact impulses
     * into authentic woody/rubber platen cavities and metallic escapement transients.
     */
    private class ResonantBandFilter(
        centerFreqHz: Double,
        qFactor: Double,
        sampleRate: Int
    ) {
        private val f = (2.0 * sin(PI * (centerFreqHz / sampleRate.toDouble()))).coerceIn(0.01, 0.85)
        private val q = (1.0 / qFactor).coerceIn(0.08, 1.8)
        private var low = 0.0
        private var band = 0.0

        fun processBandpass(input: Double): Double {
            low += f * band
            val high = input - low - q * band
            band += f * high
            return band
        }

        fun processLowpass(input: Double): Double {
            low += f * band
            val high = input - low - q * band
            band += f * high
            return low
        }
    }

    /**
     * Authentic 62ms vintage mechanical key strike:
     * 1) 0..14ms: Steel typebar slug striking dense rubber platen through paper (pitch-swept platen thud + woody cavity formants)
     * 2) 15..34ms: Escapement star-wheel pawl tooth catch ("chik") as carriage steps 1 column
     * 3) 30..58ms: Typebar falling back onto the felt rest segment ("thump")
     */
    private fun generateVintageKeyStrikePcm(
        pitchFactor: Double,
        pawlDelaySec: Double,
        seed: Long
    ): ShortArray {
        val durationSec = 0.064
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(seed)

        val platenBodyFilter = ResonantBandFilter(360.0 * pitchFactor, 2.2, sampleRate)
        val paperSnapFilter = ResonantBandFilter(1180.0 * pitchFactor, 2.8, sampleRate)
        val typebarMetalFilter = ResonantBandFilter(2650.0 * pitchFactor, 3.6, sampleRate)
        val pawlTickFilter = ResonantBandFilter(3450.0 * pitchFactor, 4.2, sampleRate)
        val chassisLowFilter = ResonantBandFilter(175.0 * pitchFactor, 1.6, sampleRate)

        var phasePlaten = 0.0
        var phaseChassis = 0.0

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val rawWhite = rng.nextDouble() * 2.0 - 1.0

            // 1. Typebar slug impact against rubber platen & paper (0..18ms)
            // Rapid pitch drop models physical compression of the rubber platen roller
            val impactEnv = exp(-t * 195.0)
            val bodyEnv = exp(-t * 95.0)
            val instPlatenFreq = (155.0 + 340.0 * exp(-t * 420.0)) * pitchFactor
            val instChassisFreq = (92.0 + 130.0 * exp(-t * 280.0)) * pitchFactor
            phasePlaten += 2.0 * PI * instPlatenFreq / sampleRate
            phaseChassis += 2.0 * PI * instChassisFreq / sampleRate

            val platenThud = sin(phasePlaten) * 0.52 * bodyEnv +
                sin(phaseChassis) * 0.38 * exp(-t * 78.0)

            val woodyPlatenResonance = platenBodyFilter.processBandpass(rawWhite) * 0.85 * bodyEnv
            val paperCrack = paperSnapFilter.processBandpass(rawWhite) * 1.15 * impactEnv
            val slugTransient = typebarMetalFilter.processBandpass(rawWhite) * 0.72 * exp(-t * 310.0)

            var sample = platenThud + woodyPlatenResonance + paperCrack + slugTransient

            // 2. Escapement star-wheel pawl catch ("chik") at ~16ms
            if (t >= pawlDelaySec) {
                val tPawl = t - pawlDelaySec
                val pawlEnv = exp(-tPawl * 290.0)
                val pawlBody = platenBodyFilter.processBandpass(rawWhite) * 0.36 * exp(-tPawl * 170.0)
                val pawlSnap = pawlTickFilter.processBandpass(rawWhite) * 0.68 * pawlEnv
                val pawlSpringTone = sin(2.0 * PI * (1880.0 * pitchFactor) * tPawl) * 0.22 * pawlEnv
                sample += (pawlBody + pawlSnap + pawlSpringTone) * 0.78
            }

            // 3. Typebar rebound onto felt cushion ring at ~31ms
            val feltTime = pawlDelaySec + 0.015
            if (t >= feltTime) {
                val tFelt = t - feltTime
                val feltEnv = exp(-tFelt * 140.0)
                val feltThump = chassisLowFilter.processLowpass(rawWhite) * 0.45 * feltEnv +
                    sin(2.0 * PI * 118.0 * tFelt) * 0.24 * feltEnv
                sample += feltThump * 0.55
            }

            // Warm analog tape/platen soft saturation
            val saturated = tanh(sample * 1.45) * 0.92
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    /**
     * Authentic 78ms vintage wooden/bakelite spacebar sound:
     * Heavy cast-iron frame thump ("ker-thump") + double mechanical escapement pawl release.
     */
    private fun generateVintageSpacebarPcm(): ShortArray {
        val durationSec = 0.078
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(1505L)

        val woodFormantFilter = ResonantBandFilter(285.0, 2.0, sampleRate)
        val frameSnapFilter = ResonantBandFilter(840.0, 2.5, sampleRate)
        val pawlFilter = ResonantBandFilter(2450.0, 3.4, sampleRate)

        var lowPhase = 0.0

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0

            // Down-stroke heavy wooden bar + cast-iron stop thud
            val instLowFreq = 74.0 + 115.0 * exp(-t * 240.0)
            lowPhase += 2.0 * PI * instLowFreq / sampleRate

            val bassThump = sin(lowPhase) * 0.68 * exp(-t * 75.0)
            val woodBody = woodFormantFilter.processBandpass(noise) * 0.95 * exp(-t * 110.0)
            val barClack = frameSnapFilter.processBandpass(noise) * 0.80 * exp(-t * 190.0)

            var sample = bassThump + woodBody + barClack

            // Up-stroke escapement dog release click at 24ms
            if (t >= 0.024) {
                val tUp = t - 0.024
                val upEnv = exp(-tUp * 210.0)
                val upPawl = pawlFilter.processBandpass(noise) * 0.55 * upEnv +
                    woodFormantFilter.processBandpass(noise) * 0.48 * exp(-tUp * 145.0) +
                    sin(2.0 * PI * 142.0 * tUp) * 0.30 * exp(-tUp * 130.0)
                sample += upPawl * 0.72
            }

            val saturated = tanh(sample * 1.40) * 0.92
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    /**
     * Authentic 56ms vintage mechanical back-spacer key sound:
     * Tensioned steel lever engagement ("ka-chik") pushing the carriage rack backward one tooth.
     */
    private fun generateVintageBackspacePcm(): ShortArray {
        val durationSec = 0.056
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(1606L)

        val leverBodyFilter = ResonantBandFilter(520.0, 2.3, sampleRate)
        val gearToothFilter = ResonantBandFilter(1920.0, 3.2, sampleRate)

        var phase = 0.0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0

            val freq = 140.0 + 180.0 * exp(-t * 260.0)
            phase += 2.0 * PI * freq / sampleRate

            val leverThud = sin(phase) * 0.45 * exp(-t * 125.0)
            val leverClack = leverBodyFilter.processBandpass(noise) * 0.85 * exp(-t * 170.0)
            var sample = leverThud + leverClack

            // Reverse rack tooth lock at 13ms
            if (t >= 0.013) {
                val tLock = t - 0.013
                val lockEnv = exp(-tLock * 260.0)
                val toothClick = gearToothFilter.processBandpass(noise) * 0.75 * lockEnv +
                    sin(2.0 * PI * 1480.0 * tLock) * 0.28 * lockEnv
                sample += toothClick * 0.82
            }

            val saturated = tanh(sample * 1.35) * 0.86
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    /**
     * Authentic 460ms vintage carriage return lever zip + platen ratchet clicks + carriage stop thud +
     * warm spun-brass margin bell ring.
     */
    private fun generateVintageCarriageReturnWithBellPcm(): ShortArray {
        val durationSec = 0.46
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(1707L)

        val ratchetFilter = ResonantBandFilter(1350.0, 3.0, sampleRate)
        val railSlideFilter = ResonantBandFilter(680.0, 1.9, sampleRate)
        val stopThudFilter = ResonantBandFilter(190.0, 1.7, sampleRate)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0
            var sample = 0.0

            // 1. Platen line-space ratchet clicks + carriage drawband slide (0..115ms)
            if (t < 0.118) {
                val slideProgress = t / 0.118
                // 5 crisp platen ratchet teeth clicks as the lever advances the paper roller
                val toothPhase = (t * 52.0) % 1.0
                val toothPulse = exp(-toothPhase * 11.0)
                val ratchetClick = ratchetFilter.processBandpass(noise) * toothPulse * 0.72
                val railRoll = railSlideFilter.processBandpass(noise) * (0.28 + 0.35 * sin(PI * slideProgress))
                sample += (ratchetClick + railRoll) * 0.78
            }

            // 2. Heavy cushioned carriage stop thud at 105ms
            if (t >= 0.102 && t < 0.190) {
                val ts = t - 0.102
                val stopEnv = exp(-ts * 95.0)
                val stopThump = sin(2.0 * PI * (95.0 + 120.0 * exp(-ts * 240.0)) * ts) * 0.56 * stopEnv +
                    stopThudFilter.processLowpass(noise) * 0.62 * stopEnv
                sample += stopThump * 0.85
            }

            // 3. Spun-brass clapper bell ring starting at 108ms
            if (t >= 0.108) {
                val tb = t - 0.108
                sample += synthesizeSpunBrassBellSample(tb, noise) * 0.84
            }

            val saturated = tanh(sample * 1.28) * 0.90
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    /**
     * Authentic 440ms 1930s spun-brass typewriter margin bell:
     * Metal clapper strike transient followed by warm bronze inharmonic partials with natural acoustic shimmer.
     */
    private fun generateVintageMarginBellPcm(): ShortArray {
        val durationSec = 0.44
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(1808L)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0
            val sample = synthesizeSpunBrassBellSample(t, noise)
            val saturated = tanh(sample * 1.22) * 0.88
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun synthesizeSpunBrassBellSample(t: Double, noise: Double): Double {
        // Metallic clapper strike impulse (0..6ms)
        val clapperStrike = (sin(2.0 * PI * 920.0 * t) * 0.35 + noise * 0.45) * exp(-t * 380.0)

        // Warm vintage spun-brass bell partials with dual-mode beating shimmer (1984 Hz + 1988.2 Hz)
        val envFund = exp(-t * 7.8)
        val envMode2 = exp(-t * 13.5)
        val envMode3 = exp(-t * 21.0)
        val envMode4 = exp(-t * 32.0)

        val fundamentalPair = (sin(2.0 * PI * 1984.0 * t) * 0.42 + sin(2.0 * PI * 1988.2 * t) * 0.24) * envFund
        val bronzeSecond = sin(2.0 * PI * 3972.0 * t) * 0.22 * envMode2
        val bronzeThird = sin(2.0 * PI * 5615.0 * t) * 0.13 * envMode3
        val bronzeFourth = sin(2.0 * PI * 7390.0 * t) * 0.07 * envMode4

        return clapperStrike + fundamentalPair + bronzeSecond + bronzeThird + bronzeFourth
    }

    /**
     * Authentic 28ms oiled-steel escapement ratchet tooth tick when moving the carriage slider.
     */
    private fun generateVintageRatchetToothPcm(pitchFactor: Double, seed: Long): ShortArray {
        val durationSec = 0.028
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(seed)

        val toothBodyFilter = ResonantBandFilter(760.0 * pitchFactor, 2.4, sampleRate)
        val toothTipFilter = ResonantBandFilter(2280.0 * pitchFactor, 3.8, sampleRate)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0
            val env = exp(-t * 245.0)

            val body = toothBodyFilter.processBandpass(noise) * 0.72 * exp(-t * 165.0)
            val tip = toothTipFilter.processBandpass(noise) * 0.65 * env
            val pawlClick = sin(2.0 * PI * (1280.0 * pitchFactor) * t) * 0.26 * env

            val sample = tanh((body + tip + pawlClick) * 1.35) * 0.74
            buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    /**
     * Authentic 105ms ball-bearing carriage rail slide + damped spring-pawl lock when the slider
     * returns to its active typing position.
     */
    private fun generateVintageCarriageSlideReturnPcm(): ShortArray {
        val durationSec = 0.105
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(1919L)

        val railFilter = ResonantBandFilter(620.0, 2.1, sampleRate)
        val lockFilter = ResonantBandFilter(1520.0, 2.9, sampleRate)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0
            var sample = 0.0

            if (t < 0.072) {
                val p = t / 0.072
                val toothPulse = exp(-((t * 95.0) % 1.0) * 8.5)
                val railWhir = railFilter.processBandpass(noise) * (0.45 + 0.40 * toothPulse)
                sample += railWhir * (1.0 - p * 0.30) * 0.75
            } else {
                val tc = t - 0.072
                val lockEnv = exp(-tc * 195.0)
                val lockThud = sin(2.0 * PI * (135.0 + 140.0 * exp(-tc * 250.0)) * tc) * 0.44 * lockEnv
                val lockSnap = lockFilter.processBandpass(noise) * 0.68 * lockEnv
                sample += (lockThud + lockSnap) * 0.85
            }

            val saturated = tanh(sample * 1.30) * 0.78
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    /**
     * Authentic 340ms vintage cotton-paper pull, tear, and crumple sound when deleting a saved sheet:
     * 1) 0..95ms: Swift upward paper pull from the platen roller with rapid roller-tooth ticks & friction sweep
     * 2) 90..265ms: Three crisp cotton-fiber paper tear & crumple crinkles
     * 3) 255..340ms: Soft paper-ball fold & settle thump
     */
    private fun generateVintagePaperDeletePcm(): ShortArray {
        val durationSec = 0.34
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val rng = Random(2029L)

        val paperBodyFilter = ResonantBandFilter(640.0, 1.8, sampleRate)
        val paperTearMidFilter = ResonantBandFilter(1580.0, 2.4, sampleRate)
        val paperCrinkleHighFilter = ResonantBandFilter(3250.0, 3.1, sampleRate)
        val lowFoldFilter = ResonantBandFilter(185.0, 1.5, sampleRate)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble() * 2.0 - 1.0
            var sample = 0.0

            // 1. Swift paper pull from the rubber platen roller (0..95ms)
            if (t < 0.095) {
                val pullProgress = t / 0.095
                val pullEnv = sin(PI * pullProgress)
                val rollerToothPulse = exp(-((t * 115.0) % 1.0) * 9.0)
                val pullFriction = paperTearMidFilter.processBandpass(noise) * (0.55 + 0.35 * rollerToothPulse) +
                    paperCrinkleHighFilter.processBandpass(noise) * 0.42
                sample += pullFriction * pullEnv * 0.85
            }

            // 2. Crisp cotton-paper tear & crumple bursts at 88ms, 152ms, and 212ms
            if (t >= 0.088 && t < 0.285) {
                val burst1 = if (t >= 0.088) exp(-(t - 0.088) * 42.0) else 0.0
                val burst2 = if (t >= 0.152) exp(-(t - 0.152) * 46.0) else 0.0
                val burst3 = if (t >= 0.212) exp(-(t - 0.212) * 52.0) else 0.0
                val microCrinkle = 0.65 + 0.35 * sin(2.0 * PI * 145.0 * t + sin(2.0 * PI * 37.0 * t) * 2.2)
                val crumpleEnv = (burst1 * 1.0 + burst2 * 0.88 + burst3 * 0.74) * microCrinkle

                val body = paperBodyFilter.processBandpass(noise) * 0.72
                val tearMid = paperTearMidFilter.processBandpass(noise) * 0.95
                val crinkleHigh = paperCrinkleHighFilter.processBandpass(noise) * 0.82
                sample += (body + tearMid + crinkleHigh) * crumpleEnv * 0.86
            }

            // 3. Soft low paper-fold settle thump (245..340ms)
            if (t >= 0.245) {
                val tf = t - 0.245
                val foldEnv = exp(-tf * 38.0)
                val foldThump = lowFoldFilter.processLowpass(noise) * 0.55 * foldEnv +
                    sin(2.0 * PI * (110.0 + 70.0 * exp(-tf * 140.0)) * tf) * 0.30 * foldEnv
                sample += foldThump * 0.75
            }

            val saturated = tanh(sample * 1.42) * 0.90
            buffer[i] = (saturated.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }
}
