package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Setlist
import com.example.data.model.Song
import com.example.data.repository.SongRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class YouTubePlayerState(
    val videoId: String = "",
    val trackTitle: String = "",
    val isPlaying: Boolean = false,
    val currentPositionSec: Int = 0,
    val durationSec: Int = 240,
    val syncWithScroll: Boolean = true
)

class SongViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = SongRepository(db.songDao(), db.setlistDao())

    val allSongs: StateFlow<List<Song>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<Song>> = repository.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSetlists: StateFlow<List<Setlist>> = repository.allSetlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search Query State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Song>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allSongs
            } else {
                repository.searchSongs(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current Song Reader State
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    // Transpose & Capo & Font size
    private val _transposeSemitones = MutableStateFlow(0)
    val transposeSemitones: StateFlow<Int> = _transposeSemitones.asStateFlow()

    private val _capoFret = MutableStateFlow(0)
    val capoFret: StateFlow<Int> = _capoFret.asStateFlow()

    private val _lyricsFontSizeSp = MutableStateFlow(18)
    val lyricsFontSizeSp: StateFlow<Int> = _lyricsFontSizeSp.asStateFlow()

    // Auto-Scroll State
    private val _isAutoScrolling = MutableStateFlow(false)
    val isAutoScrolling: StateFlow<Boolean> = _isAutoScrolling.asStateFlow()

    private val _scrollSpeed = MutableStateFlow(3) // 1 to 10
    val scrollSpeed: StateFlow<Int> = _scrollSpeed.asStateFlow()

    // Floating YouTube Backsound State
    private val _youtubeState = MutableStateFlow(YouTubePlayerState())
    val youtubeState: StateFlow<YouTubePlayerState> = _youtubeState.asStateFlow()

    // Chord Popover Dialog State
    private val _selectedChordForDiagram = MutableStateFlow<String?>(null)
    val selectedChordForDiagram: StateFlow<String?> = _selectedChordForDiagram.asStateFlow()

    // Web Scraping Simulator State
    private val _isScraping = MutableStateFlow(false)
    val isScraping: StateFlow<Boolean> = _isScraping.asStateFlow()

    private val _scrapingMessage = MutableStateFlow("")
    val scrapingMessage: StateFlow<String> = _scrapingMessage.asStateFlow()

    // Stage Mode (Dark Mode)
    private val _stageModeEnabled = MutableStateFlow(false)
    val stageModeEnabled: StateFlow<Boolean> = _stageModeEnabled.asStateFlow()

    // Selected Setlist Detail
    private val _selectedSetlist = MutableStateFlow<Setlist?>(null)
    val selectedSetlist: StateFlow<Setlist?> = _selectedSetlist.asStateFlow()

    private val _setlistSongs = MutableStateFlow<List<Song>>(emptyList())
    val setlistSongs: StateFlow<List<Song>> = _setlistSongs.asStateFlow()

    private var playbackJob: Job? = null

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun loadSong(songId: Long) {
        viewModelScope.launch {
            val song = repository.getSongById(songId)
            _currentSong.value = song
            _transposeSemitones.value = 0
            _capoFret.value = 0
            _isAutoScrolling.value = false

            song?.let {
                val videoId = it.youtubeVideoId.ifEmpty { "ye5BuYf8q4o" }
                _youtubeState.value = YouTubePlayerState(
                    videoId = videoId,
                    trackTitle = "${it.title} - Backing Track",
                    isPlaying = false,
                    currentPositionSec = 0,
                    durationSec = it.durationSeconds
                )
            }
        }
    }

    fun setTranspose(semitones: Int) {
        _transposeSemitones.value = semitones.coerceIn(-12, 12)
    }

    fun adjustTranspose(delta: Int) {
        setTranspose(_transposeSemitones.value + delta)
    }

    fun setCapo(capo: Int) {
        _capoFret.value = capo.coerceIn(0, 12)
    }

    fun setFontSize(sizeSp: Int) {
        _lyricsFontSizeSp.value = sizeSp.coerceIn(12, 28)
    }

    fun toggleAutoScroll() {
        val newScrolling = !_isAutoScrolling.value
        _isAutoScrolling.value = newScrolling

        // If sync with video is enabled and YouTube is idle, start video too
        if (newScrolling && _youtubeState.value.syncWithScroll && !_youtubeState.value.isPlaying) {
            toggleYouTubePlayback()
        }
    }

    fun setScrollSpeed(speed: Int) {
        _scrollSpeed.value = speed.coerceIn(1, 10)
    }

    fun toggleYouTubePlayback() {
        val current = _youtubeState.value
        val newIsPlaying = !current.isPlaying
        _youtubeState.value = current.copy(isPlaying = newIsPlaying)

        // If sync with scroll is active, mirror autoscroll state
        if (current.syncWithScroll) {
            _isAutoScrolling.value = newIsPlaying
        }

        if (newIsPlaying) {
            startPlaybackTimer()
        } else {
            playbackJob?.cancel()
        }
    }

    private fun startPlaybackTimer() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (_youtubeState.value.isPlaying) {
                delay(1000)
                val curr = _youtubeState.value
                val nextPos = curr.currentPositionSec + 1
                if (nextPos >= curr.durationSec) {
                    _youtubeState.value = curr.copy(isPlaying = false, currentPositionSec = 0)
                    _isAutoScrolling.value = false
                    break
                } else {
                    _youtubeState.value = curr.copy(currentPositionSec = nextPos)
                }
            }
        }
    }

    fun toggleSyncScrollWithVideo() {
        val current = _youtubeState.value
        _youtubeState.value = current.copy(syncWithScroll = !current.syncWithScroll)
    }

    fun showChordDiagram(chordName: String) {
        _selectedChordForDiagram.value = chordName
    }

    fun hideChordDiagram() {
        _selectedChordForDiagram.value = null
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            repository.toggleFavorite(song)
            if (_currentSong.value?.id == song.id) {
                _currentSong.value = song.copy(isFavorite = !song.isFavorite)
            }
        }
    }

    fun toggleStageMode() {
        _stageModeEnabled.value = !_stageModeEnabled.value
    }

    fun selectSetlist(setlist: Setlist) {
        _selectedSetlist.value = setlist
        viewModelScope.launch {
            repository.getSongsForSetlist(setlist.id).collect { songs ->
                _setlistSongs.value = songs
            }
        }
    }

    fun createSetlist(name: String, tag: String = "Gig") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertSetlist(Setlist(name = name, tag = tag))
        }
    }

    fun addSongToSetlist(setlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.addSongToSetlist(setlistId, songId)
        }
    }

    fun saveCustomSong(
        title: String,
        artist: String,
        key: String,
        youtubeUrl: String,
        chordProContent: String,
        onSuccess: (Long) -> Unit
    ) {
        if (title.isBlank() || chordProContent.isBlank()) return
        viewModelScope.launch {
            val videoId = extractVideoId(youtubeUrl)
            val newSong = Song(
                title = title.trim(),
                artist = artist.ifBlank { "Custom Artist" }.trim(),
                originalKey = key.ifBlank { "C" },
                youtubeUrl = youtubeUrl.trim(),
                youtubeVideoId = videoId,
                contentChordPro = chordProContent.trim(),
                genre = "Custom"
            )
            val newId = repository.insertSong(newSong)
            onSuccess(newId)
        }
    }

    // Web Scraping On-Demand Fallback
    fun triggerWebScrape(query: String, onScrapeComplete: (Long) -> Unit) {
        viewModelScope.launch {
            _isScraping.value = true
            _scrapingMessage.value = "Searching online music library for '$query'..."
            delay(1000)

            _scrapingMessage.value = "Found match! Converting HTML chords to ChordPro..."
            delay(1200)

            _scrapingMessage.value = "Saving to database & syncing offline cache..."
            delay(800)

            val parts = query.split("-", "by", "–")
            val scrapedTitle = if (parts.isNotEmpty()) parts[0].trim().capitalizeWords() else query.capitalizeWords()
            val scrapedArtist = if (parts.size > 1) parts[1].trim().capitalizeWords() else "Web Community"

            val scrapedSong = Song(
                title = scrapedTitle,
                artist = scrapedArtist,
                originalKey = "G",
                isScraped = true,
                genre = "Web Import",
                contentChordPro = """
[G] Strumming along to [D] $scrapedTitle
[Em] Scraped on-demand for [C] your jam session
[G] ChordPro auto-formatted [D] automatically
[Em] Saved to local offline [C] songbook!

Chorus:
[G] Play it loud, [D] play it proud
[Em] Strumary brings music to the [C] crowd
[G] Transpose keys, [D] auto-scroll smooth
[Em] Keep on playing in the [C] rhythm groove
                """.trimIndent()
            )

            val newId = repository.insertSong(scrapedSong)
            _isScraping.value = false
            onScrapeComplete(newId)
        }
    }

    private fun extractVideoId(url: String): String {
        return when {
            url.contains("v=") -> url.substringAfter("v=").substringBefore("&")
            url.contains("youtu.be/") -> url.substringAfter("youtu.be/").substringBefore("?")
            else -> ""
        }
    }

    private fun String.capitalizeWords(): String =
        split(" ").joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
}
