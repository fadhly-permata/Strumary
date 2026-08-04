package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Setlist
import com.example.data.model.Song
import com.example.ui.theme.*
import com.example.ui.viewmodel.SongViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistScreen(
    viewModel: SongViewModel,
    onOpenSong: (Long) -> Unit
) {
    val setlists by viewModel.allSetlists.collectAsState()
    val selectedSetlist by viewModel.selectedSetlist.collectAsState()
    val setlistSongs by viewModel.setlistSongs.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreateSetlistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, tag ->
                viewModel.createSetlist(name, tag)
                showCreateDialog = false
            }
        )
    }

    if (selectedSetlist != null) {
        // Setlist Detail View
        SetlistDetailView(
            setlist = selectedSetlist!!,
            songs = setlistSongs,
            onBack = { viewModel.selectSetlist(Setlist(0, "")) }, // Deselect
            onOpenSong = onOpenSong
        )
    } else {
        // Bento Setlist Grid View
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Gigs & Setlists",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "Organize songs for live performances",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    FloatingActionButton(
                        onClick = { showCreateDialog = true },
                        containerColor = PrimaryPink,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.testTag("create_setlist_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Setlist")
                    }
                }
            }

            items(setlists.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    pair.forEach { setlist ->
                        SetlistCard(
                            setlist = setlist,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.selectSetlist(setlist) }
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SetlistCard(
    setlist: Setlist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SecondaryContainer,
        shadowElevation = 4.dp,
        modifier = modifier
            .height(150.dp)
            .clickable(onClick = onClick)
            .testTag("setlist_card_${setlist.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = SecondaryPurple,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = setlist.tag,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = OnSecondaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Column {
                Text(
                    text = setlist.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = OnSecondaryContainer,
                        fontWeight = FontWeight.Black
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to open stage list",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = OnSecondaryContainer.copy(alpha = 0.7f)
                    )
                )
            }
        }
    }
}

@Composable
fun SetlistDetailView(
    setlist: Setlist,
    songs: List<Song>,
    onBack: () -> Unit,
    onOpenSong: (Long) -> Unit
) {
    var stageSongIndex by remember { mutableStateOf(0) }
    var inStageMode by remember { mutableStateOf(false) }

    if (inStageMode && songs.isNotEmpty()) {
        val currentStageSong = songs[stageSongIndex.coerceIn(0, songs.size - 1)]
        // Stage Performance Overlay
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { inStageMode = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Exit Stage Mode", tint = PrimaryPink)
                    }
                    Text(
                        text = "STAGE MODE • ${stageSongIndex + 1}/${songs.size}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryPink,
                            fontWeight = FontWeight.Black
                        )
                    )
                    IconButton(onClick = { onOpenSong(currentStageSong.id) }) {
                        Icon(Icons.Default.OpenInFull, contentDescription = "Full Reader", tint = PrimaryPink)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentStageSong.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 32.sp
                        )
                    )
                    Text(
                        text = currentStageSong.artist,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MintGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SecondaryPurple.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = "Key: ${currentStageSong.originalKey}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = { if (stageSongIndex > 0) stageSongIndex-- },
                        enabled = stageSongIndex > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryPurple),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = null)
                        Text("Prev Song")
                    }

                    Button(
                        onClick = { if (stageSongIndex < songs.size - 1) stageSongIndex++ },
                        enabled = stageSongIndex < songs.size - 1,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Next Song")
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryPink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = setlist.name,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black
                            )
                        )
                        Text(
                            text = "${songs.size} songs in setlist",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    Button(
                        onClick = { inStageMode = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("stage_performance_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stage Mode")
                    }
                }
            }

            items(songs, key = { it.id }) { song ->
                SongListItem(
                    song = song,
                    onFavoriteToggle = {},
                    onClick = { onOpenSong(song.id) }
                )
            }
        }
    }
}

@Composable
fun CreateSetlistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("Gig") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("create_setlist_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "New Setlist",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = PrimaryPink,
                        fontWeight = FontWeight.Bold
                    )
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Setlist Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryPink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Tag (e.g. Gig, Acoustic, Practice)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryPink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(name, tag) },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }
}
