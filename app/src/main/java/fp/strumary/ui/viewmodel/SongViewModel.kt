package fp.strumary.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fp.strumary.data.local.AppDatabase
import fp.strumary.data.model.Setlist
import fp.strumary.data.model.Song
import fp.strumary.data.repository.SongRepository
import fp.strumary.data.remote.SupabaseCredentialManager
import fp.strumary.util.AppLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class YouTubePlayerState(
    val videoId: String = "",
    val trackTitle: String = "",
    val isPlaying: Boolean = false,
    val currentPositionSec: Int = 0,
    val currentPositionFloatSec: Float = 0f,
    val durationSec: Int = 240,
    val syncWithScroll: Boolean = true,
    val seekToSec: Float? = null,
    val speedRate: Float = 1.0f,
    val pitchSemitones: Int = 0
)

class SongViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    val credentialManager = SupabaseCredentialManager(application)
    private val repository = SongRepository(
        songDao = db.songDao(),
        setlistDao = db.setlistDao(),
        commentDao = db.commentDao(),
        credentialManager = credentialManager
    )

    val allSongs: StateFlow<List<Song>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<Song>> = repository.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedSongs: StateFlow<List<Song>> = repository.recentlyPlayedSongs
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

    // Online ChordTela Search State
    private val _onlineSearchResults = MutableStateFlow<List<fp.strumary.util.ChordTelaSearchResult>?>(null)
    val onlineSearchResults: StateFlow<List<fp.strumary.util.ChordTelaSearchResult>?> = _onlineSearchResults.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    // Current Song Reader State
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    // YouTube Search State
    private val _youtubeSearchResults = MutableStateFlow<List<fp.strumary.util.YouTubeSearchResult>>(emptyList())
    val youtubeSearchResults: StateFlow<List<fp.strumary.util.YouTubeSearchResult>> = _youtubeSearchResults.asStateFlow()

    private val _isSearchingYouTube = MutableStateFlow(false)
    val isSearchingYouTube: StateFlow<Boolean> = _isSearchingYouTube.asStateFlow()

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

    // Multi-Language Support (Top 10 Languages managed by LocaleManager)
    val appLanguage: StateFlow<fp.strumary.util.AppLanguage> = fp.strumary.util.LocaleManager.currentLanguage

    fun setAppLanguage(language: fp.strumary.util.AppLanguage) {
        fp.strumary.util.LocaleManager.setLanguage(language)
        AppLogger.i("SongViewModel", "Bahasa aplikasi diubah ke: ${language.displayName} (${language.code})")
    }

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
            _isAutoScrolling.value = false

            song?.let { songItem ->
                // Auto capture capo from lyric text if present
                val capturedCapo = fp.strumary.util.ChordProParser.extractCapo(songItem.contentChordPro)
                _capoFret.value = capturedCapo ?: 0

                AppLogger.i("SongViewModel", "Memuat lagu ID $songId: '${songItem.title}' oleh '${songItem.artist}' (Auto Capo: ${_capoFret.value})")
                var videoId = extractVideoId(songItem.youtubeUrl).ifEmpty { songItem.youtubeVideoId }

                if (videoId.isBlank()) {
                    AppLogger.i("SongViewModel", "Video ID YouTube belum diset. Mencari video backing track di YouTube...")
                    val query = "${songItem.artist} ${songItem.title} acoustic backing track"
                    val searchResults = fp.strumary.util.YouTubeScraper.searchYouTube(query)
                    if (searchResults.isNotEmpty()) {
                        val topResult = searchResults.first()
                        videoId = topResult.videoId
                        AppLogger.s("SongViewModel", "Berhasil menemukan YouTube Video ID '$videoId' (${topResult.title})")
                        val updatedWithYt = songItem.copy(youtubeVideoId = videoId)
                        repository.updateSong(updatedWithYt)
                        _currentSong.value = updatedWithYt
                    } else {
                        videoId = "ye5BuYf8q4o"
                        AppLogger.w("SongViewModel", "Tidak menemukan video YouTube spesifik, menggunakan video ID default")
                    }
                } else {
                    AppLogger.s("SongViewModel", "Menggunakan YouTube Video ID terdaftar: '$videoId'")
                }

                _youtubeState.value = YouTubePlayerState(
                    videoId = videoId,
                    trackTitle = "${songItem.title} - Backing Track",
                    isPlaying = false,
                    currentPositionSec = 0,
                    durationSec = if (songItem.durationSeconds > 0) songItem.durationSeconds else 240
                )
            }
        }
    }

    fun selectYouTubeTrack(videoId: String, title: String) {
        val currentSong = _currentSong.value
        _youtubeState.value = _youtubeState.value.copy(
            videoId = videoId,
            trackTitle = title,
            isPlaying = false,
            currentPositionSec = 0
        )
        AppLogger.s("SongViewModel", "Pengguna memilih track YouTube manual: videoId='$videoId' ($title)")
        if (currentSong != null) {
            viewModelScope.launch {
                val updated = currentSong.copy(youtubeVideoId = videoId)
                repository.updateSong(updated)
                _currentSong.value = updated
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val current = _youtubeState.value
        _youtubeState.value = current.copy(speedRate = speed)
        AppLogger.i("SongViewModel", "Set playback speed: $speed")
    }

    fun setAudioPitch(semitones: Int) {
        val current = _youtubeState.value
        val clamped = semitones.coerceIn(-12, 12)
        _youtubeState.value = current.copy(pitchSemitones = clamped)
        AppLogger.i("SongViewModel", "Set audio pitch: $clamped semitones")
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
        AppLogger.i("SongViewModel", "Toggle YouTube Playback: isPlaying = $newIsPlaying untuk videoId = '${current.videoId}'")

        // If sync with scroll is active, mirror autoscroll state
        if (current.syncWithScroll) {
            _isAutoScrolling.value = newIsPlaying
        }
    }

    fun toggleSyncScrollWithVideo() {
        val current = _youtubeState.value
        _youtubeState.value = current.copy(syncWithScroll = !current.syncWithScroll)
    }

    // Timestamp Editing State
    private val _isTimestampEditMode = MutableStateFlow(false)
    val isTimestampEditMode: StateFlow<Boolean> = _isTimestampEditMode.asStateFlow()

    fun toggleTimestampEditMode() {
        _isTimestampEditMode.value = !_isTimestampEditMode.value
        AppLogger.i("SongViewModel", "Toggle timestamp edit mode: ${_isTimestampEditMode.value}")
    }

    fun addTimestampToLine(lineIndex: Int) {
        val song = _currentSong.value ?: return
        val currentSec = _youtubeState.value.currentPositionFloatSec
        val lines = song.contentChordPro.split("\n").toMutableList()
        if (lineIndex in lines.indices) {
            lines[lineIndex] = fp.strumary.util.ChordProParser.addTimestampToRawLine(lines[lineIndex], currentSec)
            val updatedContent = lines.joinToString("\n")
            val updatedSong = song.copy(contentChordPro = updatedContent)
            _currentSong.value = updatedSong
            viewModelScope.launch {
                repository.updateSong(updatedSong)
                AppLogger.s("SongViewModel", "Timestamp ${currentSec}s added to line $lineIndex")
            }
        }
    }

    fun removeTimestampFromLine(lineIndex: Int, timestampIndex: Int) {
        val song = _currentSong.value ?: return
        val lines = song.contentChordPro.split("\n").toMutableList()
        if (lineIndex in lines.indices) {
            lines[lineIndex] = fp.strumary.util.ChordProParser.removeTimestampFromRawLine(lines[lineIndex], timestampIndex)
            val updatedContent = lines.joinToString("\n")
            val updatedSong = song.copy(contentChordPro = updatedContent)
            _currentSong.value = updatedSong
            viewModelScope.launch {
                repository.updateSong(updatedSong)
                AppLogger.s("SongViewModel", "Timestamp index $timestampIndex removed from line $lineIndex")
            }
        }
    }

    fun seekYouTubeTo(targetSec: Float) {
        val current = _youtubeState.value
        val boundedSec = targetSec.coerceIn(0f, current.durationSec.toFloat())
        _youtubeState.value = current.copy(
            currentPositionFloatSec = boundedSec,
            currentPositionSec = boundedSec.toInt(),
            seekToSec = boundedSec
        )
        AppLogger.i("SongViewModel", "Seek YouTube to $boundedSec sec")
    }

    fun jumpYouTubeTime(deltaSec: Float) {
        val current = _youtubeState.value
        val targetSec = (current.currentPositionFloatSec + deltaSec).coerceIn(0f, current.durationSec.toFloat())
        seekYouTubeTo(targetSec)
    }

    fun setYouTubeIsPlaying(playing: Boolean) {
        val current = _youtubeState.value
        if (current.isPlaying != playing) {
            _youtubeState.value = current.copy(isPlaying = playing)
        }
    }

    fun updateYouTubeProgress(currFloatSec: Float, durFloatSec: Float) {
        val current = _youtubeState.value
        val newDur = if (durFloatSec > 0) durFloatSec.toInt() else current.durationSec
        val shouldClearSeek = current.seekToSec != null && kotlin.math.abs(currFloatSec - current.seekToSec) < 1.5f
        _youtubeState.value = current.copy(
            currentPositionFloatSec = currFloatSec,
            currentPositionSec = currFloatSec.toInt(),
            durationSec = newDur,
            seekToSec = if (shouldClearSeek) null else current.seekToSec
        )
        if (current.syncWithScroll && current.isPlaying && !_isAutoScrolling.value) {
            _isAutoScrolling.value = true
        }
    }

    fun updateLyricDuration(lineCount: Int) {
        if (lineCount <= 0) return
        val current = _youtubeState.value
        val songDuration = _currentSong.value?.durationSeconds ?: 0
        val targetDuration = if (songDuration > 0) songDuration else (lineCount * 4.5f).toInt().coerceIn(60, 360)
        if (current.durationSec != targetDuration) {
            _youtubeState.value = current.copy(durationSec = targetDuration)
        }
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
        genre: String = "Pop",
        releaseYear: String = "",
        album: String = "",
        composer: String = "",
        onSuccess: (Long) -> Unit
    ) {
        if (title.isBlank() || chordProContent.isBlank()) return
        viewModelScope.launch {
            val videoId = extractVideoId(youtubeUrl)
            val cleanTitle = fp.strumary.util.ChordTelaScraper.sanitizeText(title)
            val cleanArtist = fp.strumary.util.ChordTelaScraper.sanitizeText(artist)
            val newSong = Song(
                title = cleanTitle.ifBlank { title.trim() },
                artist = cleanArtist.ifBlank { artist.ifBlank { "Custom Artist" }.trim() },
                originalKey = key.ifBlank { "C" },
                youtubeUrl = youtubeUrl.trim(),
                youtubeVideoId = videoId,
                contentChordPro = chordProContent.trim(),
                genre = genre.ifBlank { "Pop" },
                releaseYear = releaseYear.trim(),
                album = album.trim(),
                composer = composer.trim()
            )
            val newId = repository.insertSong(newSong)
            onSuccess(newId)
        }
    }

    fun updateSong(
        songId: Long,
        title: String,
        artist: String,
        key: String,
        youtubeUrl: String,
        chordProContent: String,
        genre: String = "Pop",
        releaseYear: String = "",
        album: String = "",
        composer: String = "",
        onSuccess: () -> Unit
    ) {
        if (title.isBlank() || chordProContent.isBlank()) return
        viewModelScope.launch {
            val existingSong = repository.getSongById(songId)
            val videoId = extractVideoId(youtubeUrl)
            if (existingSong != null) {
                val cleanTitle = fp.strumary.util.ChordTelaScraper.sanitizeText(title)
                val cleanArtist = fp.strumary.util.ChordTelaScraper.sanitizeText(artist)
                val updatedSong = existingSong.copy(
                    title = cleanTitle.ifBlank { title.trim() },
                    artist = cleanArtist.ifBlank { artist.ifBlank { "Custom Artist" }.trim() },
                    originalKey = key.ifBlank { "C" },
                    youtubeUrl = youtubeUrl.trim(),
                    youtubeVideoId = videoId,
                    contentChordPro = chordProContent.trim(),
                    genre = genre.ifBlank { "Pop" },
                    releaseYear = releaseYear.trim(),
                    album = album.trim(),
                    composer = composer.trim()
                )
                repository.updateSong(updatedSong)
                if (_currentSong.value?.id == songId) {
                    _currentSong.value = updatedSong
                    _youtubeState.value = _youtubeState.value.copy(
                        videoId = videoId.ifEmpty { "ye5BuYf8q4o" },
                        trackTitle = "${updatedSong.title} - Backing Track"
                    )
                }
                onSuccess()
            }
        }
    }

    fun searchYouTubeBacksounds(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _youtubeSearchResults.value = emptyList()
            return
        }

        viewModelScope.launch {
            _isSearchingYouTube.value = true
            val results = fp.strumary.util.YouTubeScraper.searchYouTube(trimmed)
            _youtubeSearchResults.value = results
            _isSearchingYouTube.value = false
        }
    }

    // Online ChordTela Search & Scrape
    fun searchOnline(query: String, onDirectScrape: ((Long) -> Unit)? = null) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return

        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.contains("chordtela.com")) {
            val url = if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
            scrapeAndSaveUrl(url) { newId -> onDirectScrape?.invoke(newId) }
            return
        }

        viewModelScope.launch {
            _isSearchingOnline.value = true
            _onlineSearchResults.value = null

            val results = try {
                fp.strumary.util.ChordTelaScraper.searchChordTela(trimmed)
            } catch (e: Exception) {
                emptyList()
            }

            _onlineSearchResults.value = results
            _isSearchingOnline.value = false
        }
    }

    fun scrapeAndSaveUrl(url: String, onScrapeComplete: (Long) -> Unit) {
        _onlineSearchResults.value = null
        _isSearchingOnline.value = false

        viewModelScope.launch {
            _isScraping.value = true
            _scrapingMessage.value = "Mengambil chord & lirik dari ChordTela..."

            val scrapedResult = try {
                fp.strumary.util.ChordTelaScraper.scrapeFromUrl(url)
            } catch (e: Exception) {
                null
            }

            _scrapingMessage.value = "Mengubah chord HTML ke format Strumary..."
            delay(400)

            _scrapingMessage.value = "Menyimpan ke basis data lokal..."
            delay(300)

            val scrapedSong = if (scrapedResult != null) {
                Song(
                    title = scrapedResult.title,
                    artist = scrapedResult.artist,
                    originalKey = scrapedResult.originalKey,
                    isScraped = true,
                    genre = scrapedResult.genre,
                    releaseYear = scrapedResult.releaseYear,
                    album = scrapedResult.album,
                    composer = scrapedResult.composer,
                    contentChordPro = scrapedResult.chordProContent
                )
            } else {
                Song(
                    title = "ChordTela Song",
                    artist = "ChordTela",
                    originalKey = "C",
                    isScraped = true,
                    genre = "ChordTela",
                    contentChordPro = "[C] Lirik & chord tidak dapat [G] diunduh secara penuh."
                )
            }

            val newId = repository.insertSong(scrapedSong)
            _isScraping.value = false
            onScrapeComplete(newId)
        }
    }

    fun clearOnlineSearchResults() {
        _onlineSearchResults.value = null
        _isSearchingOnline.value = false
    }

    fun toggleLike(song: Song) {
        viewModelScope.launch {
            repository.toggleLike(song)
            if (_currentSong.value?.id == song.id) {
                _currentSong.value = repository.getSongById(song.id)
            }
        }
    }

    fun toggleDislike(song: Song) {
        viewModelScope.launch {
            repository.toggleDislike(song)
            if (_currentSong.value?.id == song.id) {
                _currentSong.value = repository.getSongById(song.id)
            }
        }
    }

    fun getCommentsForSong(songId: Long): StateFlow<List<fp.strumary.data.model.Comment>> {
        return repository.getCommentsForSong(songId)
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
            ?: MutableStateFlow(emptyList())
    }

    fun addComment(songId: Long, author: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            val comment = fp.strumary.data.model.Comment(
                songId = songId,
                author = author.ifBlank { "Musisi Strumary" },
                content = content.trim()
            )
            repository.addComment(comment)
        }
    }

    fun recordSongPlayed(song: Song) {
        viewModelScope.launch {
            repository.recordSongPlayed(song)
        }
    }

    fun updateSupabaseCredentials(pat: String, supabaseUrl: String, supabaseKey: String, defaultGistId: String) {
        credentialManager.githubPAT = pat.trim()
        credentialManager.supabaseUrl = supabaseUrl.trim()
        credentialManager.supabaseAnonKey = supabaseKey.trim()
        credentialManager.defaultGistId = defaultGistId.trim()
        AppLogger.s("SongViewModel", "Credentials Supabase/GitHub berhasil diperbarui")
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
