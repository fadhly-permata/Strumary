package fp.strumary.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import fp.strumary.ui.theme.MintGreen
import fp.strumary.ui.theme.PrimaryPink
import fp.strumary.ui.theme.SecondaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeDialog(
    onDismiss: () -> Unit
) {
    var bpm by remember { mutableIntStateOf(120) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentBeat by remember { mutableIntStateOf(0) }
    var beatsPerMeasure by remember { mutableIntStateOf(4) }
    val tapTimes = remember { mutableStateListOf<Long>() }

    // Visual Beat Pulse Scale Effect
    val pulseScale by animateFloatAsState(
        targetValue = if (currentBeat == 0 && isPlaying) 1.25f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "BeatPulse"
    )

    // Metronome Beep Sound Engine using AudioTrack
    LaunchedEffect(isPlaying, bpm, beatsPerMeasure) {
        if (!isPlaying) {
            currentBeat = 0
            return@LaunchedEffect
        }

        val sampleRate = 44100
        val highPitchFreq = 1000.0 // Accent beat 1 pitch (1000 Hz)
        val lowPitchFreq = 800.0   // Normal beats pitch (800 Hz)
        val beepDurationMs = 40

        // Generate audio PCM buffers for accent beat and normal beat
        fun generateBeepBuffer(freq: Double): ByteArray {
            val numSamples = (beepDurationMs * sampleRate) / 1000
            val buffer = ByteArray(numSamples * 2)
            for (i in 0 until numSamples) {
                val angle = 2.0 * Math.PI * i / (sampleRate / freq)
                val sample = (sin(angle) * Short.MAX_VALUE * 0.7).toInt().toShort()
                buffer[i * 2] = (sample.toInt() and 0x00FF).toByte()
                buffer[i * 2 + 1] = (sample.toInt() shr 8 and 0x00FF).toByte()
            }
            return buffer
        }

        val highBeep = generateBeepBuffer(highPitchFreq)
        val lowBeep = generateBeepBuffer(lowPitchFreq)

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

        while (isActive && isPlaying) {
            val beatIntervalMs = (60000L / bpm).coerceAtLeast(100L)
            val isFirstBeat = (currentBeat == 0)
            val bufferToPlay = if (isFirstBeat) highBeep else lowBeep

            audioTrack?.write(bufferToPlay, 0, bufferToPlay.size)

            delay(beatIntervalMs)
            currentBeat = (currentBeat + 1) % beatsPerMeasure
        }

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (ignored: Exception) {}
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("metronome_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        Icon(Icons.Default.Timer, contentDescription = null, tint = PrimaryPink)
                        Text(
                            text = "Metronome Strumary",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                // Visual Rhythm Beats Indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    for (beat in 0 until beatsPerMeasure) {
                        val isCurrent = isPlaying && (beat == (if (currentBeat == 0) beatsPerMeasure - 1 else currentBeat - 1))
                        val isAccent = beat == 0

                        Surface(
                            shape = CircleShape,
                            color = when {
                                isCurrent && isAccent -> PrimaryPink
                                isCurrent -> MintGreen
                                isAccent -> PrimaryPink.copy(alpha = 0.3f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .size(if (isAccent) 24.dp else 20.dp)
                                .scale(if (isCurrent) pulseScale else 1.0f)
                        ) {}
                    }
                }

                // BPM Display Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$bpm",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 48.sp,
                                color = PrimaryPink
                            )
                        )
                        Text(
                            text = "BPM (Beats Per Minute)",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }

                // BPM Adjuster Controls (-5, -1, Slider, +1, +5)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { bpm = (bpm - 5).coerceAtLeast(40) }) {
                        Text("-5", fontWeight = FontWeight.Bold, color = PrimaryPink)
                    }
                    IconButton(onClick = { bpm = (bpm - 1).coerceAtLeast(40) }) {
                        Icon(Icons.Default.Remove, contentDescription = "-1")
                    }

                    Slider(
                        value = bpm.toFloat(),
                        onValueChange = { bpm = it.toInt() },
                        valueRange = 40f..240f,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = { bpm = (bpm + 1).coerceAtMost(240) }) {
                        Icon(Icons.Default.Add, contentDescription = "+1")
                    }
                    IconButton(onClick = { bpm = (bpm + 5).coerceAtMost(240) }) {
                        Text("+5", fontWeight = FontWeight.Bold, color = PrimaryPink)
                    }
                }

                // Time Signature Selector & Tap Tempo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Time Signature Chips
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 3, 4, 6).forEach { measure ->
                            Surface(
                                onClick = { beatsPerMeasure = measure },
                                shape = RoundedCornerShape(12.dp),
                                color = if (beatsPerMeasure == measure) SecondaryPurple else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "$measure/4",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (beatsPerMeasure == measure) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Tap Tempo Button
                    Button(
                        onClick = {
                            val now = System.currentTimeMillis()
                            tapTimes.add(now)
                            if (tapTimes.size > 4) tapTimes.removeAt(0)
                            if (tapTimes.size >= 2) {
                                val intervals = tapTimes.zipWithNext { a, b -> b - a }
                                val avgInterval = intervals.average()
                                if (avgInterval > 0) {
                                    val calculatedBpm = (60000.0 / avgInterval).toInt()
                                    bpm = calculatedBpm.coerceIn(40, 240)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Tap Tempo", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                // Start / Stop Big Action Button
                Button(
                    onClick = { isPlaying = !isPlaying },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) Color.Red else PrimaryPink
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = "Metronome Control",
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPlaying) "Hentikan Metronome" else "Mulai Metronome",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
