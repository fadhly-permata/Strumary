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
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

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
)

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
    audioData: ShortArray,
    minFreqHz: Double,
    maxFreqHz: Double
): Pair<Double, Double> {
    val size = audioData.size
    val minLag = (sampleRate / maxFreqHz).toInt().coerceAtLeast(1)
    val maxLag = (sampleRate / minFreqHz).toInt().coerceAtMost(size / 2)

    if (maxLag <= minLag) return Pair(0.0, 0.0)

    val d = DoubleArray(maxLag + 1)
    for (tau in minLag..maxLag) {
        var sum = 0.0
        for (i in 0 until size - tau) {
            val delta = audioData[i].toDouble() - audioData[i + tau].toDouble()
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
    val refinedPitch = refinePitchZeroCrossing(sampleRate, audioData, rawPitch)
    val clarity = (1.0 - dPrime[bestTau]).coerceIn(0.0, 1.0)
    return Pair(refinedPitch, clarity)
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
    LaunchedEffect(hasMicPermission, isAutoMode, selectedInstrumentIndex, selectedStringIndex, isNoiseCancellationEnabled) {
        if (!hasMicPermission) return@LaunchedEffect

        val sampleRate = 44100
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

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
                val buffer = ShortArray(2048)

                var smoothedFreq = 0.0
                var silentFrameCount = 0
                val rmsThreshold = if (isNoiseCancellationEnabled) 320.0 else 180.0

                while (isActive) {
                    val readCount = recorder.read(buffer, 0, buffer.size)
                    if (readCount > 0) {
                        val rms = calculateRMS(buffer)

                        if (rms > rmsThreshold) {
                            val (rawFreq, clarity) = detectPitchYin(
                                actualSampleRate,
                                buffer,
                                currentInstrument.minFreqHz,
                                currentInstrument.maxFreqHz
                            )

                            if (rawFreq in currentInstrument.minFreqHz..currentInstrument.maxFreqHz && clarity > 0.40) {
                                silentFrameCount = 0
                                isAudioDetected = true

                                // EMA Frequency Smoothing
                                smoothedFreq = if (smoothedFreq == 0.0) rawFreq else (0.35 * rawFreq + 0.65 * smoothedFreq)
                                liveFrequency = smoothedFreq

                                val targetFreq = if (isAutoMode) {
                                    val closest = currentStrings.minByOrNull { abs(it.frequencyHz - smoothedFreq) }
                                        ?: currentStrings[0]
                                    detectedNoteName = closest.name
                                    closest.frequencyHz
                                } else {
                                    detectedNoteName = currentTargetString.name
                                    currentTargetString.frequencyHz
                                }

                                // Continuous Raw Delta Frequency Calculation
                                val rawDeltaHz = smoothedFreq - targetFreq

                                // Deadband hysteresis: if within ±0.6 Hz, lock to 0.0 Hz so the needle stays centered nicely when in tune
                                val effectiveDelta = if (abs(rawDeltaHz) <= 0.6) 0.0 else rawDeltaHz

                                // Smooth continuous EMA for delta Hz to eliminate micro-jitter
                                smoothDeltaHz = if (smoothDeltaHz == 0.0) effectiveDelta else (0.25 * effectiveDelta + 0.75 * smoothDeltaHz)

                                val rawCents = 1200.0 * (log2(smoothedFreq / targetFreq))
                                centsDeviation = rawCents.coerceIn(-50.0, 50.0)

                                tunerStatusText = when {
                                    abs(smoothDeltaHz) <= 0.8 -> "Sempurna! Dawai ${detectedNoteName} In Tune (Pas! 🎉)"
                                    smoothDeltaHz < -0.8 -> "Kurang Kencang: ${String.format("%.1f", abs(smoothDeltaHz))} Hz (Putar Peg Ke Kanan ↗️)"
                                    else -> "Kurang Kendor: +${String.format("%.1f", smoothDeltaHz)} Hz (Putar Peg Ke Kiri ↙️)"
                                }
                            } else {
                                silentFrameCount++
                            }
                        } else {
                            silentFrameCount++
                        }

                        if (silentFrameCount > 3) {
                            isAudioDetected = false
                            smoothedFreq = 0.0
                            liveFrequency = 0.0
                            centsDeviation = 0.0
                            smoothDeltaHz = 0.0
                            tunerStatusText = "Petik ${currentInstrument.name} Anda dekat mikrofon..."
                        }
                    }
                    delay(60)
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

    // Audio Reference Tone Loop
    LaunchedEffect(isPlayingTone, selectedInstrumentIndex, selectedStringIndex) {
        if (!isPlayingTone) return@LaunchedEffect

        val sampleRate = 44100
        val freq = currentTargetString.frequencyHz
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

    // Smooth Continuous Slider Needle Alignment Target (-15 Hz to +15 Hz scale)
    val sliderNeedleBias by animateFloatAsState(
        targetValue = if (isAudioDetected) (smoothDeltaHz / 15.0).toFloat().coerceIn(-1.0f, 1.0f) else 0.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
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
                // Header Title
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
                            text = "Presisi Pitch Tuner (5 Hz Step)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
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
                                currentStrings.find { it.name == detectedNoteName }?.frequencyHz ?: currentTargetString.frequencyHz
                            } else currentTargetString.frequencyHz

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

                            // --- PRECISE STEPPED 5Hz SLIDER GAUGE ---
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .padding(top = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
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
                                                .height(if (label == "PAS") 20.dp else 10.dp)
                                                .background(
                                                    if (label == "PAS") MintGreen else MaterialTheme.colorScheme.outlineVariant
                                                )
                                        )
                                    }
                                }

                                // Discrete Stepped Needle Ball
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
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("-15 Hz", style = MaterialTheme.typography.labelSmall.copy(color = SoftYellow))
                                Text(
                                    text = if (isAudioDetected) {
                                        if (abs(smoothDeltaHz) <= 0.8) "0.0 Hz (PAS)"
                                        else String.format("%+.1f Hz", smoothDeltaHz)
                                    } else "0.0 Hz (PAS)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (abs(smoothDeltaHz) <= 0.8) MintGreen else SoftYellow,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text("+15 Hz", style = MaterialTheme.typography.labelSmall.copy(color = SoftYellow))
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
                            text = if (isPlayingTone) "Hentikan Nada Acuan Audio" else "Bunyikan Nada Acuan (${currentTargetString.note} - ${currentTargetString.frequencyHz} Hz)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
