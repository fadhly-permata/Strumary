package fp.strumary.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fp.strumary.ui.components.ChordDiagramDialog
import fp.strumary.ui.components.StrumaryTooltip
import fp.strumary.ui.components.YouTubeWebViewPlayer
import fp.strumary.ui.theme.*
import fp.strumary.ui.viewmodel.SongViewModel
import fp.strumary.util.AppLanguage
import fp.strumary.util.ChordProParser
import fp.strumary.util.FormattedLine
import fp.strumary.util.Localization
import fp.strumary.util.StringKey
import fp.strumary.util.TransposeEngine
import kotlinx.coroutines.delay
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SongReaderScreen(
    songId: Long,
    viewModel: SongViewModel,
    onBack: () -> Unit,
    onEditSong: (Long) -> Unit = {},
    onMetronomeClick: () -> Unit = {}
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val transposeSemitones by viewModel.transposeSemitones.collectAsState()
    val capoFret by viewModel.capoFret.collectAsState()
    val fontSizeSp by viewModel.lyricsFontSizeSp.collectAsState()
    val isAutoScrolling by viewModel.isAutoScrolling.collectAsState()
    val scrollSpeed by viewModel.scrollSpeed.collectAsState()
    val youtubeState by viewModel.youtubeState.collectAsState()
    val youtubeSearchResults by viewModel.youtubeSearchResults.collectAsState()
    val isSearchingYouTube by viewModel.isSearchingYouTube.collectAsState()
    val selectedChordForDiagram by viewModel.selectedChordForDiagram.collectAsState()
    val isTimestampEditMode by viewModel.isTimestampEditMode.collectAsState()
    val stageModeEnabled by viewModel.stageModeEnabled.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()

    var showYtSearchDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Load song details on launch
    LaunchedEffect(songId) {
        viewModel.loadSong(songId)
    }

    val formattedLines = remember(currentSong?.contentChordPro, transposeSemitones) {
        currentSong?.let { ChordProParser.parse(it.contentChordPro, transposeSemitones) } ?: emptyList()
    }

    // Update estimated song duration based on total lines of lyrics
    LaunchedEffect(formattedLines.size) {
        if (formattedLines.isNotEmpty()) {
            viewModel.updateLyricDuration(formattedLines.size)
        }
    }

    // Extract and flatten all timestamp occurrences across all lines for loop & repeat handling
    val allTimestampOccurrences = remember(formattedLines) {
        val list = mutableListOf<Pair<Int, Float>>()
        formattedLines.forEachIndexed { lineIdx, line ->
            line.timestampsSec.forEach { ts ->
                list.add(Pair(lineIdx, ts))
            }
        }
        list.sortBy { it.second }
        list
    }

    // Calculate active line index based on YouTube current playback position
    val activeLineIndex = remember(allTimestampOccurrences, formattedLines, youtubeState.currentPositionFloatSec, youtubeState.durationSec) {
        if (formattedLines.isEmpty() || youtubeState.durationSec <= 0) -1
        else {
            val currPos = youtubeState.currentPositionFloatSec
            if (allTimestampOccurrences.isNotEmpty()) {
                var foundLineIdx = -1
                for (occ in allTimestampOccurrences) {
                    if (occ.second <= currPos) {
                        foundLineIdx = occ.first
                    } else {
                        break
                    }
                }
                foundLineIdx
            } else {
                -1
            }
        }
    }

    // Auto-scroll loop when autoscroll is enabled
    LaunchedEffect(isAutoScrolling, scrollSpeed, formattedLines.size, youtubeState.syncWithScroll, allTimestampOccurrences.size) {
        val isTimestampSyncing = youtubeState.syncWithScroll && allTimestampOccurrences.isNotEmpty()
        if (isAutoScrolling && formattedLines.isNotEmpty() && !isTimestampSyncing) {
            val stepPixel = (0.8f + (scrollSpeed * 0.4f)).coerceIn(1.0f, 6.0f)
            val delayMs = 50L
            while (isAutoScrolling) {
                delay(delayMs)
                listState.scrollBy(stepPixel)
            }
        }
    }

    // Sync scroll smoothly to active line index during YouTube video playback
    LaunchedEffect(activeLineIndex, youtubeState.syncWithScroll, youtubeState.isPlaying, isTimestampEditMode) {
        if (youtubeState.syncWithScroll && activeLineIndex >= 0 && youtubeState.isPlaying) {
            val targetIndex = if (isTimestampEditMode) activeLineIndex + 2 else activeLineIndex + 1
            if (targetIndex in 0 until formattedLines.size) {
                val currentVisible = listState.firstVisibleItemIndex
                if (kotlin.math.abs(currentVisible - targetIndex) > 1 && !listState.isScrollInProgress) {
                    listState.animateScrollToItem(targetIndex)
                }
            }
        }
    }

    // Handle tapping on a line of lyrics to jump music playback to that timestamp
    val onLineClick: (Int) -> Unit = remember(formattedLines, youtubeState.durationSec) {
        { lineIdx ->
            if (formattedLines.isNotEmpty() && lineIdx in formattedLines.indices) {
                val targetLine = formattedLines[lineIdx]
                val targetSec: Float = if (targetLine.timestampsSec.isNotEmpty()) {
                    targetLine.timestampsSec.first()
                } else {
                    var prevIdx = -1
                    var prevTime = 0f
                    for (i in lineIdx - 1 downTo 0) {
                        if (formattedLines[i].timestampsSec.isNotEmpty()) {
                            prevIdx = i
                            prevTime = formattedLines[i].timestampsSec.first()
                            break
                        }
                    }

                    var nextIdx = -1
                    var nextTime = 0f
                    for (i in lineIdx + 1 until formattedLines.size) {
                        if (formattedLines[i].timestampsSec.isNotEmpty()) {
                            nextIdx = i
                            nextTime = formattedLines[i].timestampsSec.first()
                            break
                        }
                    }

                    when {
                        prevIdx != -1 && nextIdx != -1 -> {
                            val frac = (lineIdx - prevIdx).toFloat() / (nextIdx - prevIdx)
                            prevTime + frac * (nextTime - prevTime)
                        }
                        prevIdx != -1 -> {
                            val totalDur = youtubeState.durationSec.toFloat()
                            if (totalDur > prevTime) {
                                val frac = (lineIdx - prevIdx).toFloat() / (formattedLines.size - prevIdx)
                                prevTime + frac * (totalDur - prevTime)
                            } else {
                                prevTime + (lineIdx - prevIdx) * 3f
                            }
                        }
                        nextIdx != -1 -> {
                            val frac = lineIdx.toFloat() / nextIdx
                            frac * nextTime
                        }
                        else -> {
                            val totalDur = youtubeState.durationSec.toFloat()
                            if (totalDur > 0) {
                                (lineIdx.toFloat() / formattedLines.size) * totalDur
                            } else {
                                lineIdx * 3.5f
                            }
                        }
                    }
                }

                viewModel.seekYouTubeTo(targetSec)
                if (!youtubeState.isPlaying) {
                    viewModel.setYouTubeIsPlaying(true)
                }
            }
        }
    }

    selectedChordForDiagram?.let { chord ->
        ChordDiagramDialog(
            chordName = chord,
            onDismiss = { viewModel.hideChordDiagram() }
        )
    }

    if (showYtSearchDialog) {
        fp.strumary.ui.components.YouTubeSearchDialog(
            searchResults = youtubeSearchResults,
            isSearching = isSearchingYouTube,
            onSearch = { query -> viewModel.searchYouTubeBacksounds(query) },
            onSelectVideo = { item ->
                viewModel.selectYouTubeTrack(item.videoId, item.title)
                showYtSearchDialog = false
            },
            onDismiss = { showYtSearchDialog = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_BACK, appLanguage)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryPink)
                        }
                    }

                    val rawTitle = currentSong?.title ?: "Loading..."
                    val rawArtist = currentSong?.artist ?: ""

                    // Clean artist & title display if title contains ' - '
                    val (displayArtist, displayTitle) = remember(rawArtist, rawTitle) {
                        if (rawTitle.contains("-") || rawTitle.contains("–")) {
                            val parts = rawTitle.split("-", "–")
                            if (parts.size >= 2) {
                                val a = parts[0].trim(' ', '.', '-', '–')
                                val t = parts.subList(1, parts.size).joinToString(" - ").trim(' ', '.', '-', '–')
                                val finalA = if (rawArtist.isBlank() || rawArtist.equals("ChordTela", ignoreCase = true)) a else rawArtist
                                Pair(if (finalA != "ChordTela") finalA else "", if (t.isNotBlank()) t else rawTitle)
                            } else {
                                Pair(if (rawArtist != "ChordTela") rawArtist else "", rawTitle)
                            }
                        } else {
                            Pair(if (rawArtist != "ChordTela") rawArtist else "", rawTitle)
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        if (displayArtist.isNotBlank()) {
                            Text(
                                text = displayArtist,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = SecondaryPurple,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Metronome Button
                    StrumaryTooltip(tooltipText = "Metronome") {
                        IconButton(
                            onClick = { onMetronomeClick() },
                            modifier = Modifier.testTag("reader_metronome_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Metronome",
                                tint = PrimaryPink
                            )
                        }
                    }

                    // Theme Switch button near Liked button
                    StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_TOGGLE_THEME, appLanguage)) {
                        IconButton(
                            onClick = { viewModel.toggleStageMode() },
                            modifier = Modifier.testTag("reader_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (stageModeEnabled) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = "Theme Toggle",
                                tint = if (stageModeEnabled) PrimaryPink else SoftYellow
                            )
                        }
                    }

                    // Liked button
                    StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_FAVORITE, appLanguage)) {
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
                    contentPadding = PaddingValues(top = 8.dp, bottom = 260.dp)
                ) {
                    // Timestamp Edit Mode Info Banner
                    item {
                        AnimatedVisibility(visible = isTimestampEditMode) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PrimaryPink.copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPink.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreTime,
                                        contentDescription = null,
                                        tint = PrimaryPink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = Localization.getString(StringKey.TIMESTAMP_EDIT_MODE_TITLE, appLanguage),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                color = PrimaryPink,
                                                fontSize = 11.sp
                                            )
                                        )
                                        Text(
                                            text = Localization.getString(StringKey.TIMESTAMP_EDIT_MODE_DESC, appLanguage),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Informasi Lagu Card (Genre, Tahun Rilis, Album, Komposer)
                    item {
                        if (song.genre.isNotBlank() || song.releaseYear.isNotBlank() || song.album.isNotBlank() || song.composer.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp), tint = PrimaryPink)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Informasi Detail Lagu",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = PrimaryPink)
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        if (song.genre.isNotBlank()) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Genre: ${song.genre}", style = MaterialTheme.typography.labelSmall) },
                                                colors = AssistChipDefaults.assistChipColors(containerColor = PrimaryPink.copy(alpha = 0.12f), labelColor = PrimaryPink)
                                            )
                                        }
                                        if (song.releaseYear.isNotBlank()) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Tahun: ${song.releaseYear}", style = MaterialTheme.typography.labelSmall) },
                                                colors = AssistChipDefaults.assistChipColors(containerColor = SecondaryPurple.copy(alpha = 0.12f), labelColor = SecondaryPurple)
                                            )
                                        }
                                        if (song.album.isNotBlank()) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Album: ${song.album}", style = MaterialTheme.typography.labelSmall) },
                                                colors = AssistChipDefaults.assistChipColors(containerColor = SoftYellow.copy(alpha = 0.15f), labelColor = MaterialTheme.colorScheme.onSurface)
                                            )
                                        }
                                        if (song.composer.isNotBlank()) {
                                            AssistChip(
                                                onClick = {},
                                                label = { Text("Komposer: ${song.composer}", style = MaterialTheme.typography.labelSmall) },
                                                colors = AssistChipDefaults.assistChipColors(containerColor = MintGreen.copy(alpha = 0.15f), labelColor = MaterialTheme.colorScheme.onSurface)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Lyric & ChordPro Sheet Render Items
                    itemsIndexed(formattedLines, key = { index, _ -> index }) { index, line ->
                        ChordProLineComposable(
                            lineIndex = index,
                            formattedLine = line,
                            fontSizeSp = fontSizeSp,
                            isActive = (index == activeLineIndex),
                            isEditMode = isTimestampEditMode,
                            currentPlaybackTimeSec = if (isTimestampEditMode) youtubeState.currentPositionFloatSec else 0f,
                            onChordClick = { chordName ->
                                viewModel.showChordDiagram(chordName)
                            },
                            onAddTimestamp = { lineIdx ->
                                viewModel.addTimestampToLine(lineIdx)
                            },
                            onRemoveTimestamp = { lineIdx, tsIdx ->
                                viewModel.removeTimestampFromLine(lineIdx, tsIdx)
                            },
                            onLineClick = { lineIdx ->
                                onLineClick(lineIdx)
                            }
                        )
                    }

                    // --- REVISI #14: YOUTUBE-STYLE LIKE & DISLIKE REACTION BAR ---
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    // Like Button
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { viewModel.toggleLike(song) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("like_button")
                                    ) {
                                        Icon(
                                            imageVector = if (song.userReaction == "LIKE") Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = "Like",
                                            tint = if (song.userReaction == "LIKE") PrimaryPink else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${song.likeCount}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (song.userReaction == "LIKE") PrimaryPink else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }

                                    VerticalDivider(
                                        modifier = Modifier
                                            .height(18.dp)
                                            .padding(horizontal = 8.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )

                                    // Dislike Button
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { viewModel.toggleDislike(song) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("dislike_button")
                                    ) {
                                        Icon(
                                            imageVector = if (song.userReaction == "DISLIKE") Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                            contentDescription = "Dislike",
                                            tint = if (song.userReaction == "DISLIKE") Color.Red else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${song.dislikeCount}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (song.userReaction == "DISLIKE") Color.Red else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // --- REVISI #13: SONG COMMENTS & COMMUNITY DISCUSSION SECTION ---
                    item {
                        val commentsState by viewModel.getCommentsForSong(song.id).collectAsState(initial = emptyList())
                        var newCommentText by remember { mutableStateOf("") }
                        var authorText by remember { mutableStateOf("Musisi Strumary") }

                        Spacer(modifier = Modifier.height(24.dp))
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Comment, contentDescription = null, tint = PrimaryPink)
                                        Text(
                                            text = "Komentar & Diskusi (${commentsState.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }

                                // Input Comment Box
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = newCommentText,
                                        onValueChange = { newCommentText = it },
                                        placeholder = { Text("Tulis komentar atau tips bermain...") },
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryPink),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Button(
                                            onClick = {
                                                if (newCommentText.isNotBlank()) {
                                                    viewModel.addComment(song.id, authorText, newCommentText)
                                                    newCommentText = ""
                                                }
                                            },
                                            enabled = newCommentText.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("Kirim", fontWeight = FontWeight.Bold)
                                                Icon(Icons.Default.Send, contentDescription = "Kirim", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                // Comments List
                                if (commentsState.isEmpty()) {
                                    Text(
                                        text = "Belum ada komentar. Jadilah yang pertama memberikan masukan!",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        commentsState.forEach { c ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = c.author,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                color = SecondaryPurple
                                                            )
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = c.content,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Consolidated Floating YouTube & Control Dock (Anchored at Bottom-Right)
            FloatingYouTubeWidget(
                youtubeState = youtubeState,
                transposeSemitones = transposeSemitones,
                capoFret = capoFret,
                isTimestampEditMode = isTimestampEditMode,
                appLanguage = appLanguage,
                onSetTranspose = { semitones -> viewModel.setTranspose(semitones) },
                onSetPitch = { pitch -> viewModel.setAudioPitch(pitch) },
                onSetCapo = { capo -> viewModel.setCapo(capo) },
                onSetSpeed = { speed -> viewModel.setPlaybackSpeed(speed) },
                onProgressUpdate = { curr, dur ->
                    viewModel.updateYouTubeProgress(curr, dur)
                },
                onStateChanged = { playing ->
                    viewModel.setYouTubeIsPlaying(playing)
                },
                onTogglePlay = { viewModel.toggleYouTubePlayback() },
                onToggleSync = { viewModel.toggleSyncScrollWithVideo() },
                onToggleTimestampEdit = { viewModel.toggleTimestampEditMode() },
                onEditSongClick = { currentSong?.let { onEditSong(it.id) } },
                onSeek = { targetSec -> viewModel.seekYouTubeTo(targetSec) },
                onJump = { deltaSec -> viewModel.jumpYouTubeTime(deltaSec) },
                onSearchClick = {
                    val q = "${currentSong?.artist ?: ""} ${currentSong?.title ?: ""}".trim()
                    if (q.isNotBlank()) viewModel.searchYouTubeBacksounds(q)
                    showYtSearchDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, end = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordProLineComposable(
    lineIndex: Int = 0,
    formattedLine: FormattedLine,
    fontSizeSp: Int,
    isActive: Boolean = false,
    isEditMode: Boolean = false,
    currentPlaybackTimeSec: Float = 0f,
    onChordClick: (String) -> Unit,
    onAddTimestamp: (Int) -> Unit = {},
    onRemoveTimestamp: (Int, Int) -> Unit = { _, _ -> },
    onLineClick: (Int) -> Unit = {}
) {
    if (formattedLine.chords.isEmpty() && formattedLine.lyricText.isBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
    } else {
        val bgColor = if (isActive) PrimaryPink.copy(alpha = 0.12f) else Color.Transparent
        val borderColor = if (isActive) PrimaryPink.copy(alpha = 0.5f) else Color.Transparent

        Surface(
            onClick = { onLineClick(lineIndex) },
            shape = RoundedCornerShape(8.dp),
            color = bgColor,
            border = if (isActive) androidx.compose.foundation.BorderStroke(1.dp, borderColor) else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                // Display timestamp badges in normal mode if present
                if (!isEditMode && formattedLine.timestampsSec.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        formattedLine.timestampsSec.forEach { ts ->
                            val tsText = ChordProParser.formatTimestamp(ts)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PrimaryPink.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPink.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Lompat ke $tsText",
                                        tint = PrimaryPink,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = tsText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryPink
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Edit Mode Header: Stamp current playback time button & existing timestamps
                if (isEditMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val posFormatted = remember(currentPlaybackTimeSec) { ChordProParser.formatTimestamp(currentPlaybackTimeSec) }
                        Surface(
                            onClick = { onAddTimestamp(lineIndex) },
                            shape = RoundedCornerShape(6.dp),
                            color = PrimaryPink,
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Stamp",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "+ Stamp $posFormatted",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }

                        // Display existing timestamp badges with delete trash icons
                        if (formattedLine.timestampsSec.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                formattedLine.timestampsSec.forEachIndexed { tsIdx, ts ->
                                    val tsText = ChordProParser.formatTimestamp(ts)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = PrimaryPink.copy(alpha = 0.15f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPink.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tsText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PrimaryPink
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Hapus Timestamp",
                                                tint = Color.Red,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable { onRemoveTimestamp(lineIndex, tsIdx) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isActive) {
                        Text(
                            text = "▶",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryPink,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            ),
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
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
                                        color = if (isActive) MintGreen.copy(alpha = 0.35f) else MintGreen.copy(alpha = 0.2f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen)
                                    ) {
                                        Text(
                                            text = chordToken.chord,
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
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    lineHeight = (fontSizeSp * 1.5).sp,
                                    color = if (isActive) PrimaryPink else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingYouTubeWidget(
    youtubeState: fp.strumary.ui.viewmodel.YouTubePlayerState,
    transposeSemitones: Int,
    capoFret: Int,
    isTimestampEditMode: Boolean = false,
    appLanguage: AppLanguage = AppLanguage.INDONESIAN,
    onSetTranspose: (Int) -> Unit,
    onSetPitch: (Int) -> Unit,
    onSetCapo: (Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onProgressUpdate: (Float, Float) -> Unit = { _, _ -> },
    onStateChanged: (Boolean) -> Unit = {},
    onTogglePlay: () -> Unit,
    onToggleSync: () -> Unit,
    onToggleTimestampEdit: () -> Unit = {},
    onEditSongClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onJump: (Float) -> Unit = {},
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showControls by remember { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 12.dp,
        modifier = modifier
            .width(320.dp)
            .testTag("floating_youtube_widget")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Embedded YouTube WebView Player (invisible background audio player)
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .clipToBounds()
            ) {
                YouTubeWebViewPlayer(
                    videoId = youtubeState.videoId,
                    isPlaying = youtubeState.isPlaying,
                    seekToSec = youtubeState.seekToSec,
                    playbackRate = youtubeState.speedRate,
                    pitchSemitones = 0,
                    onProgressUpdate = onProgressUpdate,
                    onStateChanged = onStateChanged,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Header Row: Track Title & Essential Tools
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = youtubeState.trackTitle.ifEmpty { "YouTube Backsound" },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Search Backing Track
                StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_SEARCH_TRACK, appLanguage)) {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari Track YouTube",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Expand/Collapse Musical Controls
                StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_TOGGLE_CONTROLS, appLanguage)) {
                    IconButton(
                        onClick = { showControls = !showControls },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = if (showControls) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Controls",
                            tint = SecondaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (showControls) {
                Spacer(modifier = Modifier.height(6.dp))

                // GROUP 1: SONG & TIMING EDIT TOOLBAR (Grouped components moved from top bar)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Edit Song Button
                        StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_EDIT_SONG, appLanguage)) {
                            Surface(
                                onClick = onEditSongClick,
                                shape = RoundedCornerShape(8.dp),
                                color = SecondaryPurple.copy(alpha = 0.12f),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = SecondaryPurple, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = Localization.getString(StringKey.EDIT_SONG, appLanguage),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SecondaryPurple
                                        )
                                    )
                                }
                            }
                        }

                        // Timestamp Mode Button
                        StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_EDIT_TIMESTAMPS, appLanguage)) {
                            Surface(
                                onClick = onToggleTimestampEdit,
                                shape = RoundedCornerShape(8.dp),
                                color = if (isTimestampEditMode) PrimaryPink else PrimaryPink.copy(alpha = 0.12f),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MoreTime,
                                        contentDescription = null,
                                        tint = if (isTimestampEditMode) Color.White else PrimaryPink,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = Localization.getString(StringKey.EDIT_TIMESTAMPS, appLanguage),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isTimestampEditMode) Color.White else PrimaryPink
                                        )
                                    )
                                }
                            }
                        }

                        // Sync Scroll Button
                        StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_SYNC_SCROLL, appLanguage)) {
                            Surface(
                                onClick = onToggleSync,
                                shape = RoundedCornerShape(8.dp),
                                color = if (youtubeState.syncWithScroll) MintGreen.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Sync,
                                        contentDescription = null,
                                        tint = if (youtubeState.syncWithScroll) MintGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Sync",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (youtubeState.syncWithScroll) MintGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // GROUP 2: TRANSPOSE CHORD & CAPO
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp, horizontal = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = Localization.getString(StringKey.TRANSPOSE_CHORDS, appLanguage),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                )
                                Text(
                                    text = if (transposeSemitones >= 0) "+$transposeSemitones" else "$transposeSemitones",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = PrimaryPink,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Capo Dropdown
                                var capoExpanded by remember { mutableStateOf(false) }
                                Box {
                                    StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_CAPO, appLanguage)) {
                                        Surface(
                                            onClick = { capoExpanded = true },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (capoFret == 0) "Capo: Off" else "Capo: $capoFret",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = SecondaryPurple,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                Icon(Icons.Default.ExpandMore, contentDescription = null, tint = SecondaryPurple, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = capoExpanded,
                                        onDismissRequest = { capoExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Capo: Off", fontSize = 11.sp) },
                                            onClick = { onSetCapo(0); capoExpanded = false }
                                        )
                                        for (c in 1..12) {
                                            DropdownMenuItem(
                                                text = { Text("Capo $c", fontSize = 11.sp) },
                                                onClick = { onSetCapo(c); capoExpanded = false }
                                            )
                                        }
                                    }
                                }

                                // Reset Transpose
                                StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_RESET_TRANSPOSE, appLanguage)) {
                                    IconButton(
                                        onClick = { onSetTranspose(0) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset Transpose Chord", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "—",
                                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .clickable { onSetTranspose((transposeSemitones - 1).coerceIn(-12, 12)) }
                                    .padding(horizontal = 4.dp)
                            )
                            Slider(
                                value = transposeSemitones.toFloat(),
                                onValueChange = { onSetTranspose(it.toInt()) },
                                valueRange = -12f..12f,
                                steps = 23,
                                colors = SliderDefaults.colors(
                                    thumbColor = PrimaryPink,
                                    activeTrackColor = PrimaryPink,
                                    inactiveTrackColor = PrimaryPink.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(20.dp)
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .clickable { onSetTranspose((transposeSemitones + 1).coerceIn(-12, 12)) }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // GROUP 3: SPEED (TEMPO) - MATCHES TRANSPOSE CARD DESIGN EXACTLY!
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp, horizontal = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = Localization.getString(StringKey.SPEED_TEMPO, appLanguage),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                )
                                val speedPct = (youtubeState.speedRate * 100).toInt()
                                Text(
                                    text = "$speedPct%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = PrimaryPink,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                )
                            }

                            StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_RESET_SPEED, appLanguage)) {
                                IconButton(
                                    onClick = { onSetSpeed(1.0f) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reset Speed", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "—",
                                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .clickable { onSetSpeed((youtubeState.speedRate - 0.05f).coerceIn(0.5f, 1.5f)) }
                                    .padding(horizontal = 4.dp)
                            )
                            Slider(
                                value = youtubeState.speedRate.coerceIn(0.5f, 1.5f),
                                onValueChange = { onSetSpeed(it) },
                                valueRange = 0.5f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PrimaryPink,
                                    activeTrackColor = PrimaryPink,
                                    inactiveTrackColor = PrimaryPink.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(20.dp)
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .clickable { onSetSpeed((youtubeState.speedRate + 0.05f).coerceIn(0.5f, 1.5f)) }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // GROUP 4: PLAYBACK CONTROLS & SEEK SLIDER
            var sliderPos by remember { mutableFloatStateOf(0f) }
            var isDragging by remember { mutableStateOf(false) }

            val maxDur = if (youtubeState.durationSec > 0) youtubeState.durationSec.toFloat() else 1f
            val currPos = if (isDragging) sliderPos else youtubeState.currentPositionFloatSec

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Jump -10s (<)
                StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_JUMP_BACK, appLanguage)) {
                    IconButton(
                        onClick = { onJump(-10f) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "Mundur 10 detik",
                            tint = PrimaryPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Play / Pause Button (|>)
                StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_PLAY_PAUSE, appLanguage)) {
                    Surface(
                        onClick = onTogglePlay,
                        shape = CircleShape,
                        color = PrimaryPink,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (youtubeState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause Backsound",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Jump +10s (>)
                StrumaryTooltip(tooltipText = Localization.getString(StringKey.TOOLTIP_JUMP_FORWARD, appLanguage)) {
                    IconButton(
                        onClick = { onJump(10f) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "Maju 10 detik",
                            tint = PrimaryPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Draggable Slider & Time text
                Column(modifier = Modifier.weight(1f)) {
                    Slider(
                        value = currPos.coerceIn(0f, maxDur),
                        onValueChange = { newValue ->
                            isDragging = true
                            sliderPos = newValue
                        },
                        onValueChangeFinished = {
                            onSeek(sliderPos)
                            isDragging = false
                        },
                        valueRange = 0f..maxDur,
                        colors = SliderDefaults.colors(
                            thumbColor = PrimaryPink,
                            activeTrackColor = PrimaryPink,
                            inactiveTrackColor = PrimaryContainer.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                    )

                    val displayPosSec = currPos.toInt()
                    val currMin = displayPosSec / 60
                    val currSec = displayPosSec % 60
                    val totalMin = youtubeState.durationSec / 60
                    val totalSec = youtubeState.durationSec % 60
                    Text(
                        text = String.format("%02d:%02d / %02d:%02d", currMin, currSec, totalMin, totalSec),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
            }
        }
    }
}
