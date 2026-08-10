package fp.strumary.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fp.strumary.ui.components.ChordTelaSearchResultsDialog
import fp.strumary.ui.components.ChordTelaWebViewDialog
import fp.strumary.ui.components.YouTubeWebViewPlayer
import fp.strumary.ui.theme.*
import fp.strumary.ui.viewmodel.SongViewModel
import fp.strumary.util.AppLogger
import fp.strumary.util.ChordProParser
import fp.strumary.util.ChordTelaScraper
import fp.strumary.util.Localization
import fp.strumary.util.StringKey
import kotlinx.coroutines.launch
import java.net.URLEncoder

data class BacksoundPreset(val title: String, val url: String, val icon: String)

val backsoundPresets = listOf(
    BacksoundPreset("Acoustic Strumming (C Major)", "https://www.youtube.com/watch?v=5qap5aO4i9A", "🎸"),
    BacksoundPreset("Acoustic Fingerpicking (G Major)", "https://www.youtube.com/watch?v=3JZ_D3ELwOQ", "🎸"),
    BacksoundPreset("Pop Rock Drums & Bass (120 BPM)", "https://www.youtube.com/watch?v=fJ9rUzIMcZQ", "🥁"),
    BacksoundPreset("Smooth Blues Track (A Minor)", "https://www.youtube.com/watch?v=ye5BuYf8q4o", "🎷"),
    BacksoundPreset("Chill Jazz Chords (C Major)", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", "🎹"),
    BacksoundPreset("Metronome Rhythm (100 BPM)", "https://www.youtube.com/watch?v=2OEL4P1Rz0U", "⏱️"),
    BacksoundPreset("Tanpa Backsound", "", "🚫"),
    BacksoundPreset("Input Custom URL / Link Lain...", "CUSTOM", "🔗")
)

val defaultGenres = listOf(
    "Pop", "Rock", "Acoustic", "Indie", "Jazz", "Blues", 
    "Dangdut", "Metal", "Folk", "Country", "Gospel", "Reggae"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSongScreen(
    viewModel: SongViewModel,
    onSongCreated: (Long) -> Unit,
    onBack: (() -> Unit)? = null,
    songId: Long = -1L,
    onBindSaveAction: (onSave: () -> Unit) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val allSongs by viewModel.allSongs.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val isEditing = songId > 0

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("C") }
    var selectedGenre by remember { mutableStateOf("Pop") }
    var customGenresList by remember { mutableStateOf(defaultGenres.toMutableList()) }
    var newCustomGenreInput by remember { mutableStateOf("") }
    var showAddGenreDialog by remember { mutableStateOf(false) }

    var releaseYear by remember { mutableStateOf("") }
    var album by remember { mutableStateOf("") }
    var composer by remember { mutableStateOf("") }

    var youtubeUrl by remember { mutableStateOf(backsoundPresets[0].url) }
    var selectedBacksoundTitle by remember { mutableStateOf(backsoundPresets[0].title) }
    var showCustomYoutubeInput by remember { mutableStateOf(false) }
    var chordProContent by remember { mutableStateOf("[C] Enter your lyrics [G] and chords here...\n[Am] Strumming along [F] with Strumary!") }

    val performSave = remember(isEditing, songId, title, artist, key, youtubeUrl, chordProContent, selectedGenre, releaseYear, album, composer) {
        {
            if (title.isNotBlank() && chordProContent.isNotBlank()) {
                if (isEditing) {
                    viewModel.updateSong(
                        songId = songId,
                        title = title,
                        artist = artist,
                        key = key,
                        youtubeUrl = youtubeUrl,
                        chordProContent = chordProContent,
                        genre = selectedGenre,
                        releaseYear = releaseYear,
                        album = album,
                        composer = composer,
                        onSuccess = { onSongCreated(songId) }
                    )
                } else {
                    viewModel.saveCustomSong(
                        title = title,
                        artist = artist,
                        key = key,
                        youtubeUrl = youtubeUrl,
                        chordProContent = chordProContent,
                        genre = selectedGenre,
                        releaseYear = releaseYear,
                        album = album,
                        composer = composer,
                        onSuccess = { newId -> onSongCreated(newId) }
                    )
                }
            } else {
                Toast.makeText(context, "Judul dan Lirik/Chord tidak boleh kosong!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(performSave) {
        onBindSaveAction { performSave() }
    }

    // Selected Editor Tab Index (0: Lirik & Kord, 1: Metadata & Genre, 2: Backsound & Audio)
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // Prefill data if in Edit Mode
    LaunchedEffect(songId, allSongs) {
        if (songId > 0) {
            val existingSong = allSongs.firstOrNull { it.id == songId }
            if (existingSong != null) {
                title = existingSong.title
                artist = existingSong.artist
                key = existingSong.originalKey
                selectedGenre = existingSong.genre.ifBlank { "Pop" }
                if (!customGenresList.contains(selectedGenre)) {
                    customGenresList.add(selectedGenre)
                }
                releaseYear = existingSong.releaseYear
                album = existingSong.album
                composer = existingSong.composer
                youtubeUrl = existingSong.youtubeUrl
                selectedBacksoundTitle = "${existingSong.title} Backing Track"
                chordProContent = existingSong.contentChordPro
            }
        }
    }

    val youtubeSearchResults by viewModel.youtubeSearchResults.collectAsState()
    val isSearchingYouTube by viewModel.isSearchingYouTube.collectAsState()
    val youtubeState by viewModel.youtubeState.collectAsState()

    var ytSearchText by remember { mutableStateOf("") }
    var youtubeDropdownExpanded by remember { mutableStateOf(false) }

    val extractedChords = remember(chordProContent) {
        ChordProParser.extractAllChords(chordProContent)
    }

    val lineCount = remember(chordProContent) {
        chordProContent.split("\n").size
    }

    val quickChords = listOf("C", "G", "D", "Am", "Em", "F", "A", "E", "Dm", "Cmaj7", "G7", "Bm")

    // Import Dialog States
    var importUrl by remember { mutableStateOf("") }
    var isImporting by remember { mutableStateOf(false) }
    var searchResultsDialogList by remember { mutableStateOf<List<fp.strumary.util.ChordTelaSearchResult>?>(null) }
    var webViewUrlToOpen by remember { mutableStateOf<String?>(null) }

    if (webViewUrlToOpen != null) {
        ChordTelaWebViewDialog(
            initialUrl = webViewUrlToOpen!!,
            appLanguage = appLanguage,
            onSongExtracted = { res ->
                title = res.title
                artist = res.artist
                key = res.originalKey
                if (res.genre.isNotBlank() && res.genre != "CLOUDFLARE_BLOCKED") {
                    selectedGenre = res.genre
                    if (!customGenresList.contains(res.genre)) {
                        customGenresList.add(res.genre)
                    }
                }
                chordProContent = res.chordProContent
                webViewUrlToOpen = null
            },
            onDismiss = { webViewUrlToOpen = null }
        )
    }

    if (searchResultsDialogList != null) {
        ChordTelaSearchResultsDialog(
            searchResults = searchResultsDialogList,
            isSearching = false,
            appLanguage = appLanguage,
            onSelectResult = { selectedUrl ->
                searchResultsDialogList = null
                isImporting = true
                coroutineScope.launch {
                    AppLogger.i("CreateSongScreen", "User memilih lagu dari dialog popup: $selectedUrl")
                    val res = ChordTelaScraper.scrapeFromUrl(selectedUrl)
                    if (res != null && res.genre == "CLOUDFLARE_BLOCKED") {
                        AppLogger.w("CreateSongScreen", "Cloudflare terdeteksi di $selectedUrl. Membuka WebView dialog...")
                        Toast.makeText(context, "Proteksi Cloudflare terdeteksi. Silakan verifikasi di browser...", Toast.LENGTH_LONG).show()
                        webViewUrlToOpen = selectedUrl
                    } else if (res != null && res.chordProContent.isNotBlank()) {
                        title = res.title
                        artist = res.artist
                        key = res.originalKey
                        if (res.genre.isNotBlank() && res.genre != "CLOUDFLARE_BLOCKED") {
                            selectedGenre = res.genre
                            if (!customGenresList.contains(res.genre)) {
                                customGenresList.add(res.genre)
                            }
                        }
                        chordProContent = res.chordProContent
                        AppLogger.s("CreateSongScreen", "Form berhasil terisi otomatis! Judul='${res.title}', Genre='${res.genre}'")
                        Toast.makeText(context, "Berhasil mengimpor: ${res.title}!", Toast.LENGTH_SHORT).show()
                    } else {
                        AppLogger.e("CreateSongScreen", "Gagal mengimpor dari $selectedUrl. Membuka WebView browser...")
                        webViewUrlToOpen = selectedUrl
                    }
                    isImporting = false
                }
            },
            onDismiss = { searchResultsDialogList = null }
        )
    }

    // Custom Add Genre Dialog
    if (showAddGenreDialog) {
        AlertDialog(
            onDismissRequest = { showAddGenreDialog = false },
            title = { Text("Tambah Genre Baru") },
            text = {
                OutlinedTextField(
                    value = newCustomGenreInput,
                    onValueChange = { newCustomGenreInput = it },
                    label = { Text("Nama Genre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCustomGenreInput.trim()
                        if (trimmed.isNotBlank()) {
                            if (!customGenresList.contains(trimmed)) {
                                customGenresList.add(trimmed)
                            }
                            selectedGenre = trimmed
                            newCustomGenreInput = ""
                            showAddGenreDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink)
                ) {
                    Text("Tambah")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGenreDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- REVISI #20: TAB NAVIGATION BAR (Metadata, Backsound, Lirik & Kord) ---
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = PrimaryPink,
            divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) }
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Metadata", fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Backsound", fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            )
            Tab(
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Lirik & Kord", fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            )
        }

        // --- TAB CONTENT CONTENT BODY ---
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            when (selectedTabIndex) {
                // TAB 0: METADATA & GENRE
                0 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // ChordTela Import Row
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SecondaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Language, contentDescription = "Web", tint = PrimaryPink)
                                            Text(
                                                text = Localization.getString(StringKey.AUTO_IMPORT_CHORDTELA, appLanguage),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = importUrl,
                                                onValueChange = { importUrl = it },
                                                placeholder = { Text(Localization.getString(StringKey.IMPORT_URL_HINT, appLanguage)) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = PrimaryPink
                                                )
                                            )
                                            Button(
                                                onClick = {
                                                    if (importUrl.isNotBlank()) {
                                                        isImporting = true
                                                        coroutineScope.launch {
                                                            val trimmed = importUrl.trim()
                                                            AppLogger.i("CreateSongScreen", "Tombol Import diklik: '$trimmed'")
                                                            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.contains("chordtela.com")) {
                                                                val res = ChordTelaScraper.scrapeFromUrl(trimmed)
                                                                if (res != null && res.genre == "CLOUDFLARE_BLOCKED") {
                                                                    AppLogger.w("CreateSongScreen", "Cloudflare terdeteksi untuk $trimmed. Membuka WebView...")
                                                                    Toast.makeText(context, "Proteksi Cloudflare terdeteksi. Silakan verifikasi di browser...", Toast.LENGTH_LONG).show()
                                                                    webViewUrlToOpen = trimmed
                                                                } else if (res != null && res.chordProContent.isNotBlank()) {
                                                                    title = res.title
                                                                    artist = res.artist
                                                                    key = res.originalKey
                                                                    if (res.genre.isNotBlank() && res.genre != "CLOUDFLARE_BLOCKED") {
                                                                        selectedGenre = res.genre
                                                                        if (!customGenresList.contains(res.genre)) {
                                                                            customGenresList.add(res.genre)
                                                                        }
                                                                    }
                                                                    if (res.releaseYear.isNotBlank()) releaseYear = res.releaseYear
                                                                    if (res.album.isNotBlank()) album = res.album
                                                                    if (res.composer.isNotBlank()) composer = res.composer
                                                                    chordProContent = res.chordProContent
                                                                    AppLogger.s("CreateSongScreen", "Berhasil mengimpor URL langsung: ${res.title}")
                                                                    Toast.makeText(context, "Berhasil mengimpor: ${res.title}!", Toast.LENGTH_SHORT).show()
                                                                } else {
                                                                    AppLogger.e("CreateSongScreen", "Gagal mengambil chord dari URL langsung: $trimmed. Membuka WebView...")
                                                                    webViewUrlToOpen = trimmed
                                                                }
                                                            } else {
                                                                val results = ChordTelaScraper.searchChordTela(trimmed)
                                                                if (results.isNotEmpty()) {
                                                                    searchResultsDialogList = results
                                                                } else {
                                                                    Toast.makeText(context, "Tidak ditemukan lagu. Membuka browser pencarian...", Toast.LENGTH_SHORT).show()
                                                                    webViewUrlToOpen = "https://www.chordtela.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
                                                                }
                                                            }
                                                            isImporting = false
                                                        }
                                                    } else {
                                                        webViewUrlToOpen = "https://www.chordtela.com"
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                                                enabled = !isImporting,
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                if (isImporting) {
                                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                                                } else {
                                                    Text(Localization.getString(StringKey.IMPORT, appLanguage))
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    val urlToOpen = if (importUrl.isNotBlank() && (importUrl.contains("http") || importUrl.contains("chordtela"))) {
                                                        importUrl.trim()
                                                    } else if (importUrl.isNotBlank()) {
                                                        "https://www.chordtela.com/search?q=${URLEncoder.encode(importUrl.trim(), "UTF-8")}"
                                                    } else {
                                                        "https://www.chordtela.com"
                                                    }
                                                    webViewUrlToOpen = urlToOpen
                                                }
                                            ) {
                                                Icon(Icons.Default.OpenInBrowser, contentDescription = "Buka Browser WebView", tint = PrimaryPink)
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text(Localization.getString(StringKey.SONG_TITLE_LABEL, appLanguage)) },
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
                                    label = { Text(Localization.getString(StringKey.ARTIST_NAME_LABEL, appLanguage)) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryPink,
                                        focusedLabelColor = PrimaryPink
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("song_artist_input")
                                )

                                // Key Selector
                                var keyExpanded by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Nada Dasar (Key):",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )

                                    Box {
                                        Button(
                                            onClick = { keyExpanded = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryContainer),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("$key", color = OnPrimaryContainer, fontWeight = FontWeight.Bold)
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

                                // --- REVISI #7 & #21: GENRE SELECTION & GOOGLE SEARCH AUTO-FETCH ---
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Genre Lagu:",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Button(
                                                onClick = {
                                                    if (title.isNotBlank() || artist.isNotBlank()) {
                                                        coroutineScope.launch {
                                                            Toast.makeText(context, "Mencari detail & genre via Google Search...", Toast.LENGTH_SHORT).show()
                                                            val meta = ChordTelaScraper.fetchSongMetadataFromGoogle(artist, title)
                                                            if (meta.genre.isNotBlank()) {
                                                                selectedGenre = meta.genre
                                                                if (!customGenresList.contains(meta.genre)) {
                                                                    customGenresList.add(meta.genre)
                                                                }
                                                            }
                                                            if (meta.releaseYear.isNotBlank()) releaseYear = meta.releaseYear
                                                            if (meta.album.isNotBlank()) album = meta.album
                                                            if (meta.composer.isNotBlank()) composer = meta.composer
                                                            if (meta.cleanTitle.isNotBlank()) title = meta.cleanTitle
                                                            if (meta.cleanArtist.isNotBlank()) artist = meta.cleanArtist
                                                            Toast.makeText(context, "Detail & Genre berhasil diset otomatis!", Toast.LENGTH_SHORT).show()
                                                        }
                                                    } else {
                                                        Toast.makeText(context, "Isi Judul atau Artis dulu!", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = SecondaryPurple),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Fetch Detail Google", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                            }

                                            IconButton(
                                                onClick = { showAddGenreDialog = true },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AddCircle,
                                                    contentDescription = "Tambah Genre",
                                                    tint = PrimaryPink
                                                )
                                            }
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        items(customGenresList) { genreOption ->
                                            val isSelected = selectedGenre.equals(genreOption, ignoreCase = true)
                                            Surface(
                                                onClick = { selectedGenre = genreOption },
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isSelected) PrimaryPink else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = androidx.compose.foundation.BorderStroke(
                                                    1.dp,
                                                    if (isSelected) PrimaryPink else MaterialTheme.colorScheme.outlineVariant
                                                )
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = genreOption,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    )
                                                    if (!defaultGenres.contains(genreOption) && customGenresList.size > 1) {
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Hapus Genre",
                                                            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier
                                                                .size(14.dp)
                                                                .clickable {
                                                                    customGenresList.remove(genreOption)
                                                                    if (selectedGenre == genreOption) {
                                                                        selectedGenre = customGenresList.firstOrNull() ?: "Pop"
                                                                    }
                                                                }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // --- INFORMASI TAMBAHAN (Tahun Rilis, Album, Komposer) ---
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Text(
                                        text = "Informasi Tambahan Lagu:",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = PrimaryPink)
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = releaseYear,
                                            onValueChange = { releaseYear = it },
                                            label = { Text("Tahun Rilis") },
                                            placeholder = { Text("mis. 2020") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryPink)
                                        )

                                        OutlinedTextField(
                                            value = album,
                                            onValueChange = { album = it },
                                            label = { Text("Album") },
                                            placeholder = { Text("Nama Album") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.5f),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryPink)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = composer,
                                        onValueChange = { composer = it },
                                        label = { Text("Komposer / Penulis Lagu") },
                                        placeholder = { Text("Pencipta lagu") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryPink)
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 1: BACKSOUND & AUDIO
                1 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = Localization.getString(StringKey.YOUTUBE_BACKSOUND_LABEL, appLanguage),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = SecondaryPurple,
                                        fontWeight = FontWeight.Bold
                                    )
                                )

                                // Search Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = ytSearchText,
                                        onValueChange = { ytSearchText = it },
                                        placeholder = { Text(if (title.isBlank()) Localization.getString(StringKey.SEARCH_YOUTUBE_HINT, appLanguage) else "${Localization.getString(StringKey.SEARCH_YOUTUBE_HINT, appLanguage)} ($title $artist)...") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryPink
                                        )
                                    )

                                    Button(
                                        onClick = {
                                            val query = ytSearchText.ifBlank { "$title $artist" }
                                            if (query.isNotBlank()) {
                                                viewModel.searchYouTubeBacksounds(query)
                                                youtubeDropdownExpanded = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryPurple),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (isSearchingYouTube) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                                        } else {
                                            Icon(Icons.Default.Search, contentDescription = "Search YT", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val query = ytSearchText.ifBlank { "$title $artist" }
                                            if (query.isNotBlank()) {
                                                val encoded = URLEncoder.encode(query, "UTF-8")
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$encoded"))
                                                context.startActivity(intent)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0000)),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.MusicNote, contentDescription = "YT Music", modifier = Modifier.size(18.dp), tint = Color.White)
                                    }
                                }

                                // Selected Backsound Dropdown
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        onClick = {
                                            val query = ytSearchText.ifBlank { "$title $artist" }
                                            if (youtubeSearchResults.isEmpty() && query.isNotBlank()) {
                                                viewModel.searchYouTubeBacksounds(query)
                                            }
                                            youtubeDropdownExpanded = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("youtube_backsound_dropdown")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color(0xFFFF0000),
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                                Text(
                                                    text = selectedBacksoundTitle,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Select Backsound",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = youtubeDropdownExpanded,
                                        onDismissRequest = { youtubeDropdownExpanded = false },
                                        modifier = Modifier.fillMaxWidth(0.9f)
                                    ) {
                                        if (isSearchingYouTube) {
                                            DropdownMenuItem(
                                                text = {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                                        Text(Localization.getString(StringKey.SEARCHING_YOUTUBE, appLanguage))
                                                    }
                                                },
                                                onClick = {}
                                            )
                                        } else {
                                            if (youtubeSearchResults.isNotEmpty()) {
                                                Text(
                                                    text = Localization.getString(StringKey.SEARCH_YOUTUBE_RESULTS, appLanguage),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = PrimaryPink),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                                youtubeSearchResults.forEach { ytResult ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(Icons.Default.PlayCircleFilled, contentDescription = null, tint = Color(0xFFFF0000), modifier = Modifier.size(18.dp))
                                                                Text(ytResult.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                                            }
                                                        },
                                                        onClick = {
                                                            youtubeUrl = ytResult.url
                                                            selectedBacksoundTitle = ytResult.title
                                                            youtubeDropdownExpanded = false
                                                            showCustomYoutubeInput = false
                                                        }
                                                    )
                                                }
                                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            }

                                            Text(
                                                text = Localization.getString(StringKey.PRESETS_AND_MORE, appLanguage),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = SecondaryPurple),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )

                                            backsoundPresets.forEach { preset ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(preset.icon)
                                                            Text(preset.title, style = MaterialTheme.typography.bodyMedium)
                                                        }
                                                    },
                                                    onClick = {
                                                        youtubeDropdownExpanded = false
                                                        if (preset.url != "CUSTOM") {
                                                            youtubeUrl = preset.url
                                                            selectedBacksoundTitle = preset.title
                                                            showCustomYoutubeInput = false
                                                        } else {
                                                            showCustomYoutubeInput = true
                                                            selectedBacksoundTitle = "Custom YouTube Link"
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                val currentVideoId = remember(youtubeUrl, youtubeState.videoId) {
                                    when {
                                        youtubeUrl.contains("v=") -> youtubeUrl.substringAfter("v=").substringBefore("&")
                                        youtubeUrl.contains("youtu.be/") -> youtubeUrl.substringAfter("youtu.be/").substringBefore("?")
                                        else -> youtubeState.videoId.ifEmpty { "5qap5aO4i9A" }
                                    }
                                }

                                // Play Backsound Preview Button
                                Button(
                                    onClick = { viewModel.toggleYouTubePlayback() },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (youtubeState.isPlaying) PrimaryPink else SecondaryPurple),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = if (youtubeState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (youtubeState.isPlaying) Localization.getString(StringKey.PAUSE_BACKSOUND, appLanguage) else Localization.getString(StringKey.PLAY_BACKSOUND, appLanguage))
                                }

                                // Embedded Player Preview
                                YouTubeWebViewPlayer(
                                    videoId = currentVideoId,
                                    isPlaying = youtubeState.isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (youtubeState.isPlaying) 200.dp else 1.dp)
                                )

                                if (showCustomYoutubeInput) {
                                    OutlinedTextField(
                                        value = youtubeUrl,
                                        onValueChange = { youtubeUrl = it },
                                        label = { Text(Localization.getString(StringKey.CUSTOM_YOUTUBE_URL_LABEL, appLanguage)) },
                                        placeholder = { Text("https://www.youtube.com/watch?v=...") },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryPink,
                                            focusedLabelColor = PrimaryPink
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("youtube_url_input")
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 2: LIRIK & KORD
                2 -> {
                    item {
                        // Quick Chord Insert Toolbar
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = Localization.getString(StringKey.QUICK_CHORD_INSERT, appLanguage),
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
                                            text = chord,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = MintGreen,
                                                fontWeight = FontWeight.Black
                                            ),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                                        text = Localization.getString(StringKey.NOTATION_SHEET_TITLE, appLanguage),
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
                                                text = "$lineCount baris",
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
                                                text = "${extractedChords.size} chord",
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
                                    minLines = 10,
                                    maxLines = 20,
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
                }
            }
        }
    }
}
