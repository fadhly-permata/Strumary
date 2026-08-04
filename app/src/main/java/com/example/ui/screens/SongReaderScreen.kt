package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ChordDiagramDialog
import com.example.ui.theme.*
import com.example.ui.viewmodel.SongViewModel
import com.example.util.ChordProParser
import com.example.util.FormattedLine
import com.example.util.TransposeEngine
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SongReaderScreen(
    songId: Long,
    viewModel: SongViewModel,
    onBack: () -> Unit
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val transposeSemitones by viewModel.transposeSemitones.collectAsState()
    val capoFret by viewModel.capoFret.collectAsState()
    val fontSizeSp by viewModel.lyricsFontSizeSp.collectAsState()
    val isAutoScrolling by viewModel.isAutoScrolling.collectAsState()
    val scrollSpeed by viewModel.scrollSpeed.collectAsState()
    val youtubeState by viewModel.youtubeState.collectAsState()
    val selectedChordForDiagram by viewModel.selectedChordForDiagram.collectAsState()

    val listState = rememberLazyListState()

    // Load song details on launch
    LaunchedEffect(songId) {
        viewModel.loadSong(songId)
    }

    // Auto-scroll loop
    LaunchedEffect(isAutoScrolling, scrollSpeed) {
        if (isAutoScrolling) {
            val delayMs = (200 / scrollSpeed).coerceIn(10, 200).toLong()
            while (isAutoScrolling) {
                delay(delayMs)
                listState.scrollBy(2f)
            }
        }
    }

    selectedChordForDiagram?.let { chord ->
        ChordDiagramDialog(
            chordName = chord,
            onDismiss = { viewModel.hideChordDiagram() }
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryPink)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentSong?.title ?: "Loading...",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = currentSong?.artist ?: "",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SecondaryPurple,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    IconButton(
                        onClick = { currentSong?.let { viewModel.toggleFavorite(it) } },
                        modifier = Modifier.testTag("reader_fav_button")
                    ) {
                        Icon(
                            imageVector = if (currentSong?.isFavorite == true) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (currentSong?.isFavorite == true) PrimaryPink else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val song = currentSong
            if (song == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryPink)
                }
            } else {
                val formattedLines = remember(song.contentChordPro, transposeSemitones) {
                    ChordProParser.parse(song.contentChordPro, transposeSemitones)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 220.dp)
                ) {
                    // Control Toolbar Item
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Row 1: Transpose & Capo & Font size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Transpose Control
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "KEY",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Black
                                            )
                                        )

                                        Surface(
                                            onClick = { viewModel.adjustTranspose(-1) },
                                            shape = CircleShape,
                                            color = PrimaryContainer,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Remove, contentDescription = "-1", tint = OnPrimaryContainer)
                                            }
                                        }

                                        Text(
                                            text = if (transposeSemitones >= 0) "+$transposeSemitones" else "$transposeSemitones",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                color = PrimaryPink,
                                                fontWeight = FontWeight.Black
                                            )
                                        )

                                        Surface(
                                            onClick = { viewModel.adjustTranspose(1) },
                                            shape = CircleShape,
                                            color = PrimaryContainer,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Add, contentDescription = "+1", tint = OnPrimaryContainer)
                                            }
                                        }
                                    }

                                    // Capo Selector Dropdown
                                    var capoExpanded by remember { mutableStateOf(false) }
                                    Box {
                                        Surface(
                                            onClick = { capoExpanded = true },
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = if (capoFret == 0) "Capo: None" else "Capo: $capoFret",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        color = SecondaryPurple,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                Icon(Icons.Default.ExpandMore, contentDescription = null, tint = SecondaryPurple)
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = capoExpanded,
                                            onDismissRequest = { capoExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Capo: None") },
                                                onClick = {
                                                    viewModel.setCapo(0)
                                                    capoExpanded = false
                                                }
                                            )
                                            for (c in 1..12) {
                                                DropdownMenuItem(
                                                    text = { Text("Capo $c") },
                                                    onClick = {
                                                        viewModel.setCapo(c)
                                                        capoExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                // Row 2: Auto-scroll Play/Pause & Speed Slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        onClick = { viewModel.toggleAutoScroll() },
                                        shape = CircleShape,
                                        color = if (isAutoScrolling) PrimaryPink else SecondaryPurple,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("autoscroll_toggle")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isAutoScrolling) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Auto Scroll",
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "SCROLL SPEED",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                            Text(
                                                text = "${scrollSpeed}x",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = PrimaryPink
                                                )
                                            )
                                        }
                                        Slider(
                                            value = scrollSpeed.toFloat(),
                                            onValueChange = { viewModel.setScrollSpeed(it.toInt()) },
                                            valueRange = 1f..10f,
                                            steps = 8,
                                            colors = SliderDefaults.colors(
                                                thumbColor = PrimaryPink,
                                                activeTrackColor = PrimaryPink
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Lyric & ChordPro Sheet Render Items
                    itemsIndexed(formattedLines) { index, line ->
                        ChordProLineComposable(
                            formattedLine = line,
                            fontSizeSp = fontSizeSp,
                            onChordClick = { chordName ->
                                viewModel.showChordDiagram(chordName)
                            }
                        )
                    }
                }
            }

            // Floating YouTube Backsound Player Widget (Anchored near bottom)
            FloatingYouTubeWidget(
                youtubeState = youtubeState,
                onTogglePlay = { viewModel.toggleYouTubePlayback() },
                onToggleSync = { viewModel.toggleSyncScrollWithVideo() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordProLineComposable(
    formattedLine: FormattedLine,
    fontSizeSp: Int,
    onChordClick: (String) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        if (formattedLine.chords.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                formattedLine.chords.forEach { chordToken ->
                    Surface(
                        onClick = { onChordClick(chordToken.chord) },
                        shape = RoundedCornerShape(8.dp),
                        color = MintGreen.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen)
                    ) {
                        Text(
                            text = "[${chordToken.chord}]",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                color = MintGreen,
                                fontSize = (fontSizeSp + 1).sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (formattedLine.lyricText.isNotBlank()) {
            Text(
                text = formattedLine.lyricText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.5).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
fun FloatingYouTubeWidget(
    youtubeState: com.example.ui.viewmodel.YouTubePlayerState,
    onTogglePlay: () -> Unit,
    onToggleSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("floating_youtube_widget")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Red YouTube Play Icon
            Surface(
                shape = CircleShape,
                color = Color(0xFFFF0000),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "YouTube Backsound",
                        tint = Color.White
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = youtubeState.trackTitle.ifEmpty { "YouTube Backsound Track" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )

                    val currMin = youtubeState.currentPositionSec / 60
                    val currSec = youtubeState.currentPositionSec % 60
                    val totalMin = youtubeState.durationSec / 60
                    val totalSec = youtubeState.durationSec % 60
                    Text(
                        text = String.format("%02d:%02d / %02d:%02d", currMin, currSec, totalMin, totalSec),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val progress = if (youtubeState.durationSec > 0) {
                    (youtubeState.currentPositionSec.toFloat() / youtubeState.durationSec.toFloat()).coerceIn(0f, 1f)
                } else 0f

                LinearProgressIndicator(
                    progress = { progress },
                    color = PrimaryPink,
                    trackColor = PrimaryContainer.copy(alpha = 0.3f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }

            // Sync Toggle Button
            IconButton(
                onClick = onToggleSync,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = "Sync Scroll",
                    tint = if (youtubeState.syncWithScroll) PrimaryPink else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Play / Pause Button
            Surface(
                onClick = onTogglePlay,
                shape = CircleShape,
                color = PrimaryPink,
                shadowElevation = 4.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (youtubeState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause Backsound",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
