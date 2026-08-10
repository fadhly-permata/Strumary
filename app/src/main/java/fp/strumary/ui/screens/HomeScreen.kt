package fp.strumary.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fp.strumary.R
import fp.strumary.data.model.Song
import fp.strumary.ui.components.StrumaryTooltip
import fp.strumary.ui.theme.*
import fp.strumary.ui.viewmodel.SongViewModel
import fp.strumary.util.Localization
import fp.strumary.util.StringKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: SongViewModel,
    onOpenSong: (Long) -> Unit,
    onMetronomeClick: () -> Unit = {},
    onGuitarTunerClick: () -> Unit = {}
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()

    var showFilterMenu by remember { mutableStateOf(false) }
    var selectedGenre by remember { mutableStateOf("All") }

    val filteredSongs = remember(searchResults, selectedGenre) {
        if (selectedGenre == "All") searchResults
        else searchResults.filter { it.genre.contains(selectedGenre, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Search & Filter Header Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = Localization.getString(StringKey.HOME_TITLE, appLanguage),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                // Search Bar Box
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = PrimaryPink,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        TextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = {
                                Text(
                                    Localization.getString(StringKey.SEARCH_PLACEHOLDER, appLanguage),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                )
                            },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_input_field")
                        )

                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = PrimaryPink)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = PrimaryPink,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = { showFilterMenu = !showFilterMenu },
                                modifier = Modifier.testTag("filter_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Filter",
                                    tint = OnPrimary
                                )
                            }
                        }
                    }
                }

                // Filter Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    val genres = listOf("All", "Pop", "Rock", "Acoustic", "Chill", "Custom")
                    items(genres) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { selectedGenre = genre },
                            label = { Text(genre, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryPink,
                                selectedLabelColor = OnPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }
        }

        // --- REVISI #16: MUSICIAN TOOLS CARDS (METRONOME & GUITAR TUNER) ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Peralatan Musik",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Metronome Card
                    Surface(
                        onClick = { onMetronomeClick() },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPink.copy(alpha = 0.4f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_metronome_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PrimaryPink.copy(alpha = 0.2f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Timer, contentDescription = "Metronome", tint = PrimaryPink, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column {
                                Text("Metronome", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Pengatur Ritme", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                            }
                        }
                    }

                    // Guitar Tuner Card
                    Surface(
                        onClick = { onGuitarTunerClick() },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryPurple.copy(alpha = 0.4f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_guitar_tuner_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SecondaryPurple.copy(alpha = 0.2f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.GraphicEq, contentDescription = "Guitar Tuner", tint = SecondaryPurple, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column {
                                Text("Guitar Tuner", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Penyetem Gitar", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                            }
                        }
                    }
                }
            }
        }

        // Empty Local Search Results Banner
        if (searchQuery.isNotBlank() && filteredSongs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_search_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = Localization.getString(StringKey.SEARCH_NO_RESULTS_TITLE, appLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "${Localization.getString(StringKey.SEARCH_NO_RESULTS_DESC, appLanguage)} \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        // Trending Carousel Section (If not searching)
        if (searchQuery.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${Localization.getString(StringKey.TRENDING_NOW, appLanguage)} ",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black
                                )
                            )
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Trending",
                                tint = PrimaryPink
                            )
                        }
                    }

                    // Hero Banner / Trending Cards
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        item {
                            TrendingCard(
                                title = "Gummy Heartbeat",
                                artist = "Lollipop Vibes",
                                genreTag = "POP • DANCE",
                                imageResId = R.drawable.img_hero_banner,
                                onClick = {
                                    allSongs.find { it.title == "Gummy Heartbeat" }?.let { onOpenSong(it.id) }
                                }
                            )
                        }
                        item {
                            TrendingCard(
                                title = "Sweet Home Alabama",
                                artist = "Lynyrd Skynyrd",
                                genreTag = "ROCK • CLASSIC",
                                imageResId = R.drawable.img_hero_banner,
                                onClick = {
                                    allSongs.find { it.title == "Sweet Home Alabama" }?.let { onOpenSong(it.id) }
                                }
                            )
                        }
                        item {
                            TrendingCard(
                                title = "Wonderwall",
                                artist = "Oasis",
                                genreTag = "BRITPOP • FAV",
                                imageResId = R.drawable.img_hero_banner,
                                onClick = {
                                    allSongs.find { it.title == "Wonderwall" }?.let { onOpenSong(it.id) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Songbook List Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val titleText = if (searchQuery.isBlank()) Localization.getString(StringKey.SONG_LIBRARY, appLanguage) else Localization.getString(StringKey.SEARCH_RESULTS, appLanguage)
                Text(
                    text = "$titleText (${filteredSongs.size})",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )

                if (searchQuery.isBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = PrimaryContainer.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = Localization.getString(StringKey.OFFLINE_CACHED, appLanguage),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = OnPrimaryContainer,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        items(filteredSongs, key = { it.id }) { song ->
            SongListItem(
                song = song,
                appLanguage = appLanguage,
                onFavoriteToggle = { viewModel.toggleFavorite(song) },
                onClick = { onOpenSong(song.id) }
            )
        }
    }
}

@Composable
fun TrendingCard(
    title: String,
    artist: String,
    genreTag: String,
    imageResId: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(260.dp)
            .height(200.dp)
            .clickable(onClick = onClick)
            .testTag("trending_card_$title")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = imageResId),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                PrimaryPink.copy(alpha = 0.85f)
                            ),
                            startY = 100f
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = genreTag,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.White.copy(alpha = 0.9f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.3f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

private fun getCleanSongDisplay(song: Song, appLanguage: fp.strumary.util.AppLanguage = fp.strumary.util.AppLanguage.INDONESIAN): Pair<String, String> {
    var title = song.title
        .replace("(?i)Kunci Gitar".toRegex(), "")
        .replace("(?i)Chord Dasar".toRegex(), "")
        .replace("(?i)Daftar Koleksi".toRegex(), "")
        .replace("(?i)Kumpulan".toRegex(), "")
        .replace("(?i)ChordTela\\.com".toRegex(), "")
        .replace("(?i)ChordTela".toRegex(), "")
        .replace("(?i)Chord".toRegex(), "")
        .replace("(?i)Lirik dan".toRegex(), "")
        .replace("(?i)Beda Key".toRegex(), "")
        .replace("(?i)Lirik".toRegex(), "")
        .trim(' ', '-', '|', ':', '›', '.', '–')

    var artist = song.artist
        .replace("(?i)ChordTela\\.com".toRegex(), "")
        .replace("(?i)ChordTela".toRegex(), "")
        .trim(' ', '-', '|', ':', '›', '.', '–')

    if (title.contains("-") || title.contains("–")) {
        val parts = title.split("-", "–")
        if (parts.size >= 2) {
            val extractedArtist = parts[0].trim(' ', '.', '-', '–')
            val extractedTitle = parts.subList(1, parts.size).joinToString(" - ").trim(' ', '.', '-', '–')

            if (extractedArtist.isNotBlank() && extractedTitle.isNotBlank()) {
                if (artist.isBlank() || artist.equals("ChordTela", ignoreCase = true) || artist.equals("Unknown Artist", ignoreCase = true)) {
                    artist = extractedArtist
                }
                title = extractedTitle
            }
        }
    }

    if (artist.isNotBlank() && title.lowercase().startsWith(artist.lowercase())) {
        title = title.substring(artist.length).trim(' ', '-', '|', ':', '›', '.', '–')
    }

    if (artist.isBlank() || artist.equals("ChordTela", ignoreCase = true)) {
        artist = Localization.getString(StringKey.UNKNOWN_ARTIST, appLanguage)
    }

    if (title.isBlank()) {
        title = Localization.getString(StringKey.UNTITLED_SONG, appLanguage)
    }

    return Pair(artist, title)
}

@Composable
fun SongListItem(
    song: Song,
    appLanguage: fp.strumary.util.AppLanguage = fp.strumary.util.AppLanguage.INDONESIAN,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit
) {
    val (cleanArtist, cleanTitle) = getCleanSongDisplay(song, appLanguage)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("song_item_${song.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PrimaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = OnPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = cleanArtist,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onFavoriteToggle) {
                Icon(
                    imageVector = if (song.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (song.isFavorite) PrimaryPink else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
