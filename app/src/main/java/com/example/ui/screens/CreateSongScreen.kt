package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.SongViewModel
import com.example.util.ChordProParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSongScreen(
    viewModel: SongViewModel,
    onSongCreated: (Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("C") }
    var youtubeUrl by remember { mutableStateOf("") }
    var chordProContent by remember { mutableStateOf("[C] Enter your lyrics [G] and chords here...\n[Am] Strumming along [F] with Strumary!") }

    val extractedChords = remember(chordProContent) {
        ChordProParser.extractAllChords(chordProContent)
    }

    val lineCount = remember(chordProContent) {
        chordProContent.split("\n").size
    }

    val quickChords = listOf("C", "G", "D", "Am", "Em", "F", "A", "E", "Dm", "Cmaj7", "G7", "Bm")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "ChordPro Editor",
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        // Title and Artist Fields
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Song Title *") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryPink,
                            focusedLabelColor = PrimaryPink
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("song_title_input")
                    )

                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryPink,
                            focusedLabelColor = PrimaryPink
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("song_artist_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = youtubeUrl,
                            onValueChange = { youtubeUrl = it },
                            label = { Text("YouTube Backsound URL") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryPink,
                                focusedLabelColor = PrimaryPink
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("youtube_url_input")
                        )

                        // Key Selector Dropdown
                        var keyExpanded by remember { mutableStateOf(false) }
                        Box {
                            Button(
                                onClick = { keyExpanded = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryContainer),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Key: $key", color = OnPrimaryContainer, fontWeight = FontWeight.Bold)
                            }

                            DropdownMenu(
                                expanded = keyExpanded,
                                onDismissRequest = { keyExpanded = false }
                            ) {
                                val keys = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B", "Am", "Em")
                                keys.forEach { k ->
                                    DropdownMenuItem(
                                        text = { Text(k) },
                                        onClick = {
                                            key = k
                                            keyExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Chord Insert Toolbar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Chord Insert",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = SecondaryPurple,
                        fontWeight = FontWeight.Bold
                    )
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickChords) { chord ->
                        Surface(
                            onClick = {
                                chordProContent += " [$chord]"
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MintGreen.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen),
                            modifier = Modifier.testTag("insert_chord_$chord")
                        ) {
                            Text(
                                text = "+[$chord]",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MintGreen,
                                    fontWeight = FontWeight.Black
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live ChordPro Editor Box
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ChordPro Notation Sheet",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = PrimaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "$lineCount lines",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.sp,
                                        color = OnPrimaryContainer
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MintGreen.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "${extractedChords.size} chords",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.sp,
                                        color = MintGreen,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = chordProContent,
                        onValueChange = { chordProContent = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.sp
                        ),
                        minLines = 8,
                        maxLines = 14,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryPink
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chordpro_editor_input")
                    )
                }
            }
        }

        // Save Button
        item {
            Button(
                onClick = {
                    viewModel.saveCustomSong(
                        title = title,
                        artist = artist,
                        key = key,
                        youtubeUrl = youtubeUrl,
                        chordProContent = chordProContent,
                        onSuccess = { newId ->
                            onSongCreated(newId)
                        }
                    )
                },
                enabled = title.isNotBlank() && chordProContent.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_song_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save to Songbook",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
