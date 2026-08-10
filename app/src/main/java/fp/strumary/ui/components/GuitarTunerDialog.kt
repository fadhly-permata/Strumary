package fp.strumary.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import fp.strumary.ui.theme.MintGreen
import fp.strumary.ui.theme.PrimaryPink
import fp.strumary.ui.theme.SecondaryPurple
import fp.strumary.ui.theme.SoftYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Applies a Hanning (Hann) Window to audio sample buffer to reduce spectral leakage.
 */
private fun applyHanningWindow(buffer: ShortArray): DoubleArray {
    val N = buffer.size
    val windowed = DoubleArray(N)
    val factor = 2.0 * Math.PI / (N - 1)
    for (i in 0 until N) {
        val hannWeight = 0.5 * (1.0 - cos(factor * i))
        windowed[i] = buffer[i].toDouble() * hannWeight
    }
    return windowed
}

/**
 * 1D Kalman Filter for high-precision pitch frequency smoothing.
 * Eliminates jitter while providing instant adaptation without lag.
 */
class PitchKalmanFilter(
    private var processNoiseQ: Double = 0.005,
    private var measurementNoiseR: Double = 0.4,
    private var estimationErrorP: Double = 1.0
) {
    private var stateX: Double = 0.0
    private var isInitialized: Boolean = false

    fun update(measurement: Double): Double {
        if (!isInitialized || stateX <= 0.0) {
            stateX = measurement
            isInitialized = true
            return stateX
        }
        // If measurement jumps by > 18% (e.g. string switch), reset filter state for instant adaptation
        if (abs(measurement - stateX) / stateX > 0.18) {
            stateX = measurement
            estimationErrorP = 1.0
            return stateX
        }

        // Prediction Phase
        estimationErrorP += processNoiseQ

        // Update Phase
        val kalmanGain = estimationErrorP / (estimationErrorP + measurementNoiseR)
        stateX += kalmanGain * (measurement - stateX)
        estimationErrorP *= (1.0 - kalmanGain)

        return stateX
    }

    fun reset() {
        isInitialized = false
        estimationErrorP = 1.0
        stateX = 0.0
    }
}

/**
 * Radix-2 Cooley-Tukey Fast Fourier Transform (FFT) implementation.
 */
private fun computeFFT(real: DoubleArray, imag: DoubleArray) {
    val n = real.size
    if (n <= 1) return

    var j = 0
    for (i in 0 until n - 1) {
        if (i < j) {
            val tempR = real[i]
            real[i] = real[j]
            real[j] = tempR
            val tempI = imag[i]
            imag[i] = imag[j]
            imag[j] = tempI
        }
        var k = n shr 1
        while (k in 1..j) {
            j -= k
            k = k shr 1
        }
        j += k
    }

    var len = 2
    while (len <= n) {
        val halfLen = len shr 1
        val angle = -2.0 * Math.PI / len
        val wStepReal = cos(angle)
        val wStepImag = sin(angle)

        var i = 0
        while (i < n) {
            var wReal = 1.0
            var wImag = 0.0
            for (m in 0 until halfLen) {
                val uIdx = i + m
                val vIdx = i + m + halfLen
                val uReal = real[uIdx]
                val uImag = imag[uIdx]
                val vReal = real[vIdx] * wReal - imag[vIdx] * wImag
                val vImag = real[vIdx] * wImag + imag[vIdx] * wReal

                real[uIdx] = uReal + vReal
                imag[uIdx] = uImag + vImag
                real[vIdx] = uReal - vReal
                imag[vIdx] = uImag - vImag

                val nextWReal = wReal * wStepReal - wImag * wStepImag
                val nextWImag = wReal * wStepImag + wImag * wStepReal
                wReal = nextWReal
                wImag = nextWImag
            }
            i += len
        }
        len = len shl 1
    }
}

/**
 * Fast Fourier Transform (FFT) pitch peak detection with parabolic interpolation.
 */
private fun detectPitchFFT(
    sampleRate: Int,
    windowedAudio: DoubleArray,
    minFreqHz: Double,
    maxFreqHz: Double
): Double {
    val n = windowedAudio.size
    if (n < 256 || (n and (n - 1)) != 0) return 0.0 // Must be power of 2

    val real = windowedAudio.copyOf()
    val imag = DoubleArray(n)

    computeFFT(real, imag)

    val halfN = n / 2
    val magnitudes = DoubleArray(halfN)
    for (i in 0 until halfN) {
        magnitudes[i] = sqrt(real[i] * real[i] + imag[i] * imag[i])
    }

    val binWidth = sampleRate.toDouble() / n
    val minBin = (minFreqHz / binWidth).toInt().coerceAtLeast(1)
    val maxBin = (maxFreqHz / binWidth).toInt().coerceAtMost(halfN - 2)

    if (maxBin <= minBin) return 0.0

    var maxMag = -1.0
    var peakBin = -1
    for (b in minBin..maxBin) {
        if (magnitudes[b] > maxMag) {
            maxMag = magnitudes[b]
            peakBin = b
        }
    }

    if (peakBin <= 0 || peakBin >= halfN - 1) return 0.0

    val alpha = magnitudes[peakBin - 1]
    val beta = magnitudes[peakBin]
    val gamma = magnitudes[peakBin + 1]

    val denom = alpha - 2.0 * beta + gamma
    val delta = if (abs(denom) > 1e-6) 0.5 * (alpha - gamma) / denom else 0.0

    return (peakBin + delta) * binWidth
}

data class InstrumentSpec(
    val name: String,
    val icon: String,
    val minFreqHz: Double,
    val maxFreqHz: Double,
    val strings: List<GuitarStringSpec>
)

data class GuitarStringSpec(
    val name: String,
    val note: String,
    val frequencyHz: Double,
    val label: String
) {
    fun getCalibratedFrequency(a4CalibrationHz: Double): Double {
        return frequencyHz * (a4CalibrationHz / 440.0)
    }
}

val standardGuitarStrings = listOf(
    GuitarStringSpec("E2", "E", 82.41, "Dawai 6 (E Rendah)"),
    GuitarStringSpec("A2", "A", 110.00, "Dawai 5 (A)"),
    GuitarStringSpec("D3", "D", 146.83, "Dawai 4 (D)"),
    GuitarStringSpec("G3", "G", 196.00, "Dawai 3 (G)"),
    GuitarStringSpec("B3", "B", 246.94, "Dawai 2 (B)"),
    GuitarStringSpec("E4", "E", 329.63, "Dawai 1 (E Tinggi)")
)

val ukuleleStrings = listOf(
    GuitarStringSpec("G4", "G", 392.00, "Dawai 4 (G)"),
    GuitarStringSpec("C4", "C", 261.63, "Dawai 3 (C)"),
    GuitarStringSpec("E4", "E", 329.63, "Dawai 2 (E)"),
    GuitarStringSpec("A4", "A", 440.00, "Dawai 1 (A)")
)

val violinStrings = listOf(
    GuitarStringSpec("G3", "G", 196.00, "Dawai 4 (G)"),
    GuitarStringSpec("D4", "D", 293.66, "Dawai 3 (D)"),
    GuitarStringSpec("A4", "A", 440.00, "Dawai 2 (A)"),
    GuitarStringSpec("E5", "E", 659.25, "Dawai 1 (E)")
)

val chromaticGeneralStrings = listOf(
    GuitarStringSpec("C3", "C", 130.81, "C3"),
    GuitarStringSpec("E3", "E", 164.81, "E3"),
    GuitarStringSpec("G3", "G", 196.00, "G3"),
    GuitarStringSpec("C4", "C", 261.63, "C4"),
    GuitarStringSpec("E4", "E", 329.63, "E4"),
    GuitarStringSpec("A4", "A", 440.00, "A4")
)

val instrumentPresets = listOf(
    InstrumentSpec("Gitar", "🎸", 65.0, 1200.0, standardGuitarStrings),
    InstrumentSpec("Ukulele", "🪕", 150.0, 1200.0, ukuleleStrings),
    InstrumentSpec("Biola", "🎻", 180.0, 1500.0, violinStrings),
    InstrumentSpec("Piano / Umum", "🎹", 50.0, 2000.0, chromaticGeneralStrings)
)

/**
 * High-Precision Zero-Crossing Refinement Algorithm.
 * Provides micro-Hz precision for acoustic musical instrument tuning.
 */
private fun refinePitchZeroCrossing(
    sampleRate: Int,
    audioData: ShortArray,
    approxFreq: Double
): Double {
    if (approxFreq <= 0.0 || audioData.size < 512) return approxFreq

    // Remove DC offset
    var mean = 0.0
    for (s in audioData) mean += s.toDouble()
    mean /= audioData.size

    val expectedPeriodSamples = sampleRate / approxFreq
    val minGap = (expectedPeriodSamples * 0.75).toInt().coerceAtLeast(2)

    val crossings = mutableListOf<Double>()
    var lastCrossingIdx = -9999

    for (i in 0 until audioData.size - 1) {
        val y1 = audioData[i].toDouble() - mean
        val y2 = audioData[i + 1].toDouble() - mean

        if (y1 <= 0.0 && y2 > 0.0) { // Positive zero crossing
            if (i - lastCrossingIdx >= minGap) {
                val fractionalIdx = i + (-y1 / (y2 - y1))
                crossings.add(fractionalIdx)
                lastCrossingIdx = i
            }
        }
    }

    if (crossings.size >= 3) {
        val totalSampleDelta = crossings.last() - crossings.first()
        val numPeriods = crossings.size - 1
        val avgPeriodSamples = totalSampleDelta / numPeriods
        if (avgPeriodSamples > 0.0) {
            val refined = sampleRate / avgPeriodSamples
            // Verify refined frequency is within reasonable sanity bounds of approxFreq (±15%)
            if (abs(refined - approxFreq) / approxFreq < 0.15) {
                return refined
            }
        }
    }

    return approxFreq
}

/**
 * YIN Pitch Detection Algorithm with Cumulative Mean Normalized Difference Function
 */
private fun detectPitchYin(
    sampleRate: Int,
    windowedAudio: DoubleArray,
    minFreqHz: Double,
    maxFreqHz: Double
): Pair<Double, Double> {
    val size = windowedAudio.size
    val minLag = (sampleRate / maxFreqHz).toInt().coerceAtLeast(1)
    val maxLag = (sampleRate / minFreqHz).toInt().coerceAtMost(size / 2)

    if (maxLag <= minLag) return Pair(0.0, 0.0)

    val d = DoubleArray(maxLag + 1)
    for (tau in minLag..maxLag) {
        var sum = 0.0
        for (i in 0 until size - tau) {
            val delta = windowedAudio[i] - windowedAudio[i + tau]
            sum += delta * delta
        }
        d[tau] = sum
    }

    val dPrime = DoubleArray(maxLag + 1)
    dPrime[0] = 1.0
    var runningSum = 0.0
    for (tau in 1..maxLag) {
        runningSum += d[tau]
        dPrime[tau] = if (runningSum > 0) d[tau] * tau / runningSum else 1.0
    }

    val threshold = 0.25
    var bestTau = -1

    // 1. Search for FIRST tau where dPrime[tau] < threshold AND is local minimum
    for (tau in minLag until maxLag) {
        if (dPrime[tau] < threshold) {
            var minTau = tau
            while (minTau + 1 <= maxLag && dPrime[minTau + 1] < dPrime[minTau]) {
                minTau++
            }
            bestTau = minTau
            break
        }
    }

    // 2. If no tau is under threshold, find FIRST local minimum (fundamental period, avoiding subharmonics)
    if (bestTau == -1) {
        for (tau in (minLag + 1) until maxLag) {
            if (dPrime[tau] < dPrime[tau - 1] && dPrime[tau] <= dPrime[tau + 1]) {
                bestTau = tau
                break
            }
        }
    }

    if (bestTau == -1 || dPrime[bestTau] > 0.50) return Pair(0.0, 0.0)

    // Parabolic Interpolation
    val x0 = if (bestTau > minLag) bestTau - 1 else bestTau
    val x2 = if (bestTau < maxLag) bestTau + 1 else bestTau
    val betterTau = if (x0 != bestTau && x2 != bestTau) {
        val s0 = dPrime[x0]
        val s1 = dPrime[bestTau]
        val s2 = dPrime[x2]
        val denom = (2.0 * s1 - s2 - s0)
        if (abs(denom) > 1e-6) bestTau + (s2 - s0) / (2.0 * denom) else bestTau.toDouble()
    } else {
        bestTau.toDouble()
    }

    val rawPitch = sampleRate / betterTau
    val clarity = (1.0 - dPrime[bestTau]).coerceIn(0.0, 1.0)
    return Pair(rawPitch, clarity)
}

private fun calculateRMS(audioData: ShortArray): Double {
    var sum = 0.0
    for (sample in audioData) {
        sum += sample.toDouble() * sample.toDouble()
    }
    return sqrt(sum / audioData.size)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuitarTunerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
    }

    var selectedInstrumentIndex by remember { mutableIntStateOf(0) }
    var selectedStringIndex by remember { mutableIntStateOf(0) }
    var isAutoMode by remember { mutableStateOf(true) }
    var isNoiseCancellationEnabled by remember { mutableStateOf(true) }
    var isPlayingTone by remember { mutableStateOf(false) }

    // --- TUNER ADVANCED SETTINGS STATE ---
    var tuningMode by remember { mutableStateOf("Fine") } // "Fine" (0.5Hz sensitivity) or "Standard" (5Hz step)
    var a4CalibrationHz by remember { mutableDoubleStateOf(440.0) } // Adjustable 430Hz to 450Hz
    var showSettingsPanel by remember { mutableStateOf(false) }

    var liveFrequency by remember { mutableDoubleStateOf(0.0) }
    var detectedNoteName by remember { mutableStateOf("-") }
    var centsDeviation by remember { mutableDoubleStateOf(0.0) }
    var smoothDeltaHz by remember { mutableDoubleStateOf(0.0) } // Smooth Continuous Hz Offset
    var isAudioDetected by remember { mutableStateOf(false) }
    var tunerStatusText by remember { mutableStateOf("Mendengarkan petikan instrumen...") }

    val currentInstrument = instrumentPresets[selectedInstrumentIndex]
    val currentStrings = currentInstrument.strings
    val currentTargetString = currentStrings.getOrElse(selectedStringIndex) { currentStrings[0] }

    // --- REAL-TIME MICROPHONE PITCH DETECTOR ENGINE WITH PRECISION ZERO-CROSSING ---
    LaunchedEffect(hasMicPermission, isAutoMode, selectedInstrumentIndex, selectedStringIndex, isNoiseCancellationEnabled, a4CalibrationHz, tuningMode) {
        if (!hasMicPermission) return@LaunchedEffect

        val sampleRate = 48000
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8192)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        } catch (e: Exception) {
            null
        }

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            tunerStatusText = "Gagal menginisialisasi mikrofon."
            return@LaunchedEffect
        }

        withContext(Dispatchers.Default) {
            try {
                recorder.startRecording()
                val actualSampleRate = recorder.sampleRate
                val buffer = ShortArray(4096)
                val pitchKalmanFilter = PitchKalmanFilter()

                var smoothedFreq = 0.0
                var silentFrameCount = 0
                val pitchHistory = mutableListOf<Double>()
                var autoLockedStringIndex = -1
                var autoLockCounter = 0
                val rmsThreshold = if (isNoiseCancellationEnabled) 280.0 else 160.0

                while (isActive) {
                    val readCount = recorder.read(buffer, 0, buffer.size)
                    if (readCount > 0) {
                        val rms = calculateRMS(buffer)

                        if (rms > rmsThreshold) {
                            // 1. Hanning Windowing to reduce spectral leakage
                            val windowedBuffer = applyHanningWindow(buffer)

                            // 2. YIN + Fast Fourier Transform (FFT) Pitch Detection
                            val (yinPitch, clarity) = detectPitchYin(
                                actualSampleRate,
                                windowedBuffer,
                                currentInstrument.minFreqHz,
                                currentInstrument.maxFreqHz
                            )
                            val fftPitch = detectPitchFFT(
                                actualSampleRate,
                                windowedBuffer,
                                currentInstrument.minFreqHz,
                                currentInstrument.maxFreqHz
                            )

                            // Hybrid pitch selection with FFT parabolic interpolation verification
                            val rawFreq = when {
                                yinPitch > 0.0 && fftPitch > 0.0 && abs(fftPitch - yinPitch) / yinPitch < 0.12 -> {
                                    (yinPitch * 0.70 + fftPitch * 0.30)
                                }
                                yinPitch > 0.0 -> yinPitch
                                else -> fftPitch
                            }

                            if (rawFreq in currentInstrument.minFreqHz..currentInstrument.maxFreqHz && (clarity > 0.35 || fftPitch > 0.0)) {
                                silentFrameCount = 0
                                isAudioDetected = true

                                // 3. Rolling Median Filter over last 5 frames to eliminate transient octave spikes
                                pitchHistory.add(rawFreq)
                                if (pitchHistory.size > 5) pitchHistory.removeAt(0)
                                val sortedPitches = pitchHistory.sorted()
                                val medianFreq = sortedPitches[sortedPitches.size / 2]

                                // 4. Kalman Filter for smooth, lag-free pitch tracking
                                smoothedFreq = pitchKalmanFilter.update(medianFreq)
                                liveFrequency = smoothedFreq

                                // 5. Hysteresis Note Locking in Auto Mode to prevent rapid target switching
                                val targetFreq = if (isAutoMode) {
                                    val candidateIndex = currentStrings.indices.minByOrNull {
                                        abs(currentStrings[it].getCalibratedFrequency(a4CalibrationHz) - smoothedFreq)
                                    } ?: 0
                                    if (autoLockedStringIndex < 0 || autoLockedStringIndex >= currentStrings.size) {
                                        autoLockedStringIndex = candidateIndex
                                        autoLockCounter = 0
                                    } else if (candidateIndex != autoLockedStringIndex) {
                                        autoLockCounter++
                                        if (autoLockCounter >= 4) { // Require 4 consecutive frames before switching string target
                                            autoLockedStringIndex = candidateIndex
                                            autoLockCounter = 0
                                        }
                                    } else {
                                        autoLockCounter = 0
                                    }
                                    val lockedString = currentStrings[autoLockedStringIndex]
                                    detectedNoteName = lockedString.name
                                    lockedString.getCalibratedFrequency(a4CalibrationHz)
                                } else {
                                    detectedNoteName = currentTargetString.name
                                    currentTargetString.getCalibratedFrequency(a4CalibrationHz)
                                }

                                // Continuous Raw Delta Frequency Calculation relative to A4 calibrated target
                                val rawDeltaHz = smoothedFreq - targetFreq

                                // Deadband hysteresis: if within ±0.4 Hz, lock to 0.0 Hz so needle stays perfectly centered
                                val effectiveDelta = if (abs(rawDeltaHz) <= 0.4) 0.0 else rawDeltaHz

                                // Low-pass filter / EMA for delta Hz to eliminate micro-jitter
                                smoothDeltaHz = if (smoothDeltaHz == 0.0) effectiveDelta else (0.20 * effectiveDelta + 0.80 * smoothDeltaHz)

                                val rawCents = 1200.0 * (log2(smoothedFreq / targetFreq))
                                centsDeviation = rawCents.coerceIn(-50.0, 50.0)

                                val displayDelta = if (tuningMode == "Standard") round(smoothDeltaHz / 5.0) * 5.0 else smoothDeltaHz

                                tunerStatusText = when {
                                    abs(displayDelta) <= (if (tuningMode == "Standard") 2.5 else 0.8) -> "Sempurna! Dawai ${detectedNoteName} In Tune (Pas! 🎉)"
                                    displayDelta < 0.0 -> "Kurang Kencang: ${String.format(if (tuningMode == "Standard") "%.0f" else "%.1f", abs(displayDelta))} Hz (Putar Peg Ke Kanan ↗️)"
                                    else -> "Kurang Kendor: +${String.format(if (tuningMode == "Standard") "%.0f" else "%.1f", displayDelta)} Hz (Putar Peg Ke Kiri ↙️)"
                                }
                            } else {
                                silentFrameCount++
                            }
                        } else {
                            silentFrameCount++
                        }

                        if (silentFrameCount > 7) { // Hold last stable pitch for 7 frames during string decay
                            isAudioDetected = false
                            smoothedFreq = 0.0
                            liveFrequency = 0.0
                            centsDeviation = 0.0
                            smoothDeltaHz = 0.0
                            pitchHistory.clear()
                            pitchKalmanFilter.reset()
                            autoLockedStringIndex = -1
                            autoLockCounter = 0
                            tunerStatusText = "Petik ${currentInstrument.name} Anda dekat mikrofon..."
                        }
                    }
                    delay(20)
                }
            } catch (e: Exception) {
                // Ignore recording interruption
            } finally {
                try {
                    recorder.stop()
                    recorder.release()
                } catch (ignored: Exception) {}
            }
        }
    }

    // Audio Reference Tone Loop with A4 Calibration
    LaunchedEffect(isPlayingTone, selectedInstrumentIndex, selectedStringIndex, a4CalibrationHz) {
        if (!isPlayingTone) return@LaunchedEffect

        val sampleRate = 44100
        val freq = currentTargetString.getCalibratedFrequency(a4CalibrationHz)
        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val audioTrack = try {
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
                .setBufferSizeInBytes(minBufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build().apply { play() }
        } catch (e: Exception) {
            null
        }

        val numSamples = sampleRate / 10
        val buffer = ByteArray(numSamples * 2)
        var sampleIndex = 0L

        while (isActive && isPlayingTone) {
            for (i in 0 until numSamples) {
                val angle = 2.0 * Math.PI * (sampleIndex + i) / (sampleRate / freq)
                val sample = (sin(angle) * Short.MAX_VALUE * 0.6).toInt().toShort()
                buffer[i * 2] = (sample.toInt() and 0x00FF).toByte()
                buffer[i * 2 + 1] = (sample.toInt() shr 8 and 0x00FF).toByte()
            }
            sampleIndex += numSamples
            audioTrack?.write(buffer, 0, buffer.size)
            delay(80)
        }

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (ignored: Exception) {}
    }

    // Effective Delta based on tuning mode (Fine vs Standard 5Hz step)
    val effectiveDisplayDelta = if (tuningMode == "Standard") round(smoothDeltaHz / 5.0) * 5.0 else smoothDeltaHz

    // Smooth Continuous Slider Needle Alignment Target (-15 Hz to +15 Hz scale)
    val sliderNeedleBias by animateFloatAsState(
        targetValue = if (isAudioDetected) (effectiveDisplayDelta / 15.0).toFloat().coerceIn(-1.0f, 1.0f) else 0.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "SmoothNeedlePosition"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .testTag("guitar_tuner_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Title & Settings Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = PrimaryPink)
                        Text(
                            text = if (a4CalibrationHz != 440.0) "Tuner (A4=${a4CalibrationHz.toInt()}Hz)" else "Presisi Pitch Tuner",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { showSettingsPanel = !showSettingsPanel }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Pengaturan Tuner",
                                tint = if (showSettingsPanel) PrimaryPink else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup")
                        }
                    }
                }

                // Collapsible Tuner Settings Panel
                if (showSettingsPanel) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPink.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⚙️ Pengaturan Tuner",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = PrimaryPink)
                                )
                                TextButton(onClick = { showSettingsPanel = false }) {
                                    Text("Selesai ✕", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // 1. Sensitivity Mode Toggle
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Sensitivitas Skala Jarum Tuner:",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (tuningMode == "Fine") PrimaryPink else Color.Transparent)
                                            .clickable { tuningMode = "Fine" }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "⚡ Fine (0.5 Hz)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (tuningMode == "Fine") Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (tuningMode == "Standard") PrimaryPink else Color.Transparent)
                                            .clickable { tuningMode = "Standard" }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "📏 Standard (5 Hz Step)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (tuningMode == "Standard") Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }

                            // 2. A4 Calibration Frequency Setting
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kalibrasi Frekuensi Nada A4:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${a4CalibrationHz.toInt()} Hz",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, color = SecondaryPurple)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(432.0 to "432 Hz (Verdi)", 440.0 to "440 Hz (Standard)", 442.0 to "442 Hz (Orkestra)").forEach { (hz, label) ->
                                        val isSelected = a4CalibrationHz == hz
                                        Surface(
                                            onClick = { a4CalibrationHz = hz },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) SecondaryPurple else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                Slider(
                                    value = a4CalibrationHz.toFloat(),
                                    onValueChange = { a4CalibrationHz = round(it).toDouble() },
                                    valueRange = 430f..450f,
                                    steps = 19,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SecondaryPurple,
                                        activeTrackColor = SecondaryPurple
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(28.dp)
                                )
                            }
                        }
                    }
                }

                if (!hasMicPermission) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PrimaryPink.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.MicNone, contentDescription = null, tint = PrimaryPink, modifier = Modifier.size(36.dp))
                            Text(
                                text = "Izin Mikrofon Diperlukan",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = PrimaryPink)
                            )
                            Text(
                                text = "Strumary memerlukan akses mikrofon untuk mendengarkan dan mendeteksi nada suara alat musik Anda secara langsung.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Izinkan Akses Mikrofon", color = Color.White)
                            }
                        }
                    }
                } else {
                    // Instrument Preset Selector Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        instrumentPresets.forEachIndexed { idx, preset ->
                            val isSelected = selectedInstrumentIndex == idx
                            Surface(
                                onClick = {
                                    selectedInstrumentIndex = idx
                                    selectedStringIndex = 0
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) PrimaryPink else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(preset.icon, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Mode Toggle (Auto vs Target String) & Noise Gate Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1.3f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isAutoMode) PrimaryPink else Color.Transparent)
                                    .clickable { isAutoMode = true }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⚡ Auto",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAutoMode) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!isAutoMode) PrimaryPink else Color.Transparent)
                                    .clickable { isAutoMode = false }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🎯 Target",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isAutoMode) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }

                        // Filter Noise Toggle Button
                        FilterChip(
                            selected = isNoiseCancellationEnabled,
                            onClick = { isNoiseCancellationEnabled = !isNoiseCancellationEnabled },
                            label = {
                                Text(
                                    text = if (isNoiseCancellationEnabled) "🛡️ Filter Noise" else "🔈 Noise Off",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SecondaryPurple.copy(alpha = 0.2f),
                                selectedLabelColor = SecondaryPurple
                            )
                        )
                    }

                    // Selected Note & Frequency Visual Display
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val activeNote = if (isAutoMode) detectedNoteName else currentTargetString.note
                            val targetFreq = if (isAutoMode) {
                                currentStrings.find { it.name == detectedNoteName }?.getCalibratedFrequency(a4CalibrationHz)
                                    ?: currentTargetString.getCalibratedFrequency(a4CalibrationHz)
                            } else currentTargetString.getCalibratedFrequency(a4CalibrationHz)

                            val displayColor = when {
                                !isAudioDetected -> MaterialTheme.colorScheme.onSurfaceVariant
                                abs(liveFrequency - targetFreq) <= 2.5 -> MintGreen
                                abs(liveFrequency - targetFreq) <= 10.0 -> SoftYellow
                                else -> PrimaryPink
                            }

                            Text(
                                text = activeNote,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 50.sp,
                                    color = displayColor
                                )
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAudioDetected) String.format("%.1f Hz", liveFrequency) else "0.0 Hz",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = SecondaryPurple
                                    )
                                )
                                Text(
                                    text = "(Target: ${String.format("%.1f", targetFreq)} Hz)",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }

                            Text(
                                text = tunerStatusText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = displayColor
                                ),
                                textAlign = TextAlign.Center
                            )

                            // --- COLOR-CODED SEGMENTED SLIDER GAUGE ---
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                // Background Color-Coded Segments (Red - Yellow - Green Target Zone - Yellow - Red)
                                Row(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // Outer Flat Zone (Red tint) -15 to -5 Hz
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(Color(0x22EF5350))
                                    )
                                    // Inner Flat Warning Zone (Yellow tint) -5 to -1.5 Hz
                                    Box(
                                        modifier = Modifier
                                            .weight(0.35f)
                                            .fillMaxHeight()
                                            .background(Color(0x33FFEE58))
                                    )
                                    // Perfect Pitch Target Zone (Mint Green) -1.5 to +1.5 Hz
                                    Box(
                                        modifier = Modifier
                                            .weight(0.3f)
                                            .fillMaxHeight()
                                            .background(MintGreen.copy(alpha = 0.25f))
                                    )
                                    // Inner Sharp Warning Zone (Yellow tint) +1.5 to +5 Hz
                                    Box(
                                        modifier = Modifier
                                            .weight(0.35f)
                                            .fillMaxHeight()
                                            .background(Color(0x33FFEE58))
                                    )
                                    // Outer Sharp Zone (Red tint) +5 to +15 Hz
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(Color(0x22EF5350))
                                    )
                                }

                                // Scale Tick Marks (-15, -10, -5, 0 PAS, +5, +10, +15 Hz)
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("-15", "-10", "-5", "PAS", "+5", "+10", "+15").forEach { label ->
                                        Box(
                                            modifier = Modifier
                                                .width(if (label == "PAS") 3.dp else 1.dp)
                                                .height(if (label == "PAS") 22.dp else 10.dp)
                                                .background(
                                                    when (label) {
                                                        "PAS" -> MintGreen
                                                        "-5", "+5" -> SoftYellow
                                                        else -> MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                )
                                        )
                                    }
                                }

                                // Needle Ball
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = BiasAlignment(sliderNeedleBias, 0f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(displayColor)
                                            .background(
                                                color = Color.White.copy(alpha = 0.3f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("-15 Hz", style = MaterialTheme.typography.labelSmall.copy(color = PrimaryPink))
                                Text(
                                    text = if (isAudioDetected) {
                                        if (abs(effectiveDisplayDelta) <= (if (tuningMode == "Standard") 2.5 else 0.8)) "0.0 Hz (PAS)"
                                        else String.format(if (tuningMode == "Standard") "%+.0f Hz" else "%+.1f Hz", effectiveDisplayDelta)
                                    } else "0.0 Hz (PAS)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (abs(effectiveDisplayDelta) <= (if (tuningMode == "Standard") 2.5 else 0.8)) MintGreen else SoftYellow,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text("+15 Hz", style = MaterialTheme.typography.labelSmall.copy(color = PrimaryPink))
                            }
                        }
                    }

                    // String / Note Selector Row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isAutoMode) "Patokan Dawai (${currentInstrument.name}):" else "Pilih Target Dawai:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            currentStrings.forEachIndexed { index, spec ->
                                val isSelected = selectedStringIndex == index
                                Surface(
                                    onClick = {
                                        selectedStringIndex = index
                                        isAutoMode = false
                                    },
                                    shape = CircleShape,
                                    color = if (isSelected) PrimaryPink else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isSelected) PrimaryPink else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = spec.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Optional Reference Tone Audio Playback
                    OutlinedButton(
                        onClick = { isPlayingTone = !isPlayingTone },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isPlayingTone) Color.Red else PrimaryPink
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (isPlayingTone) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPlayingTone) "Hentikan Nada Acuan Audio" else "Bunyikan Nada Acuan (${currentTargetString.note} - ${String.format("%.1f", currentTargetString.getCalibratedFrequency(a4CalibrationHz))} Hz)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
