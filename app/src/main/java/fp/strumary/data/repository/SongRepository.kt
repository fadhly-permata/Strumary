package fp.strumary.data.repository

import fp.strumary.data.local.CommentDao
import fp.strumary.data.local.SetlistDao
import fp.strumary.data.local.SongDao
import fp.strumary.data.model.Comment
import fp.strumary.data.model.Setlist
import fp.strumary.data.model.SetlistSong
import fp.strumary.data.model.Song
import fp.strumary.data.remote.GistComment
import fp.strumary.data.remote.GistService
import fp.strumary.data.remote.SongGistPayload
import fp.strumary.data.remote.SupabaseCredentialManager
import kotlinx.coroutines.flow.Flow

class SongRepository(
    private val songDao: SongDao,
    private val setlistDao: SetlistDao,
    private val commentDao: CommentDao? = null,
    private val gistService: GistService = GistService(),
    private val credentialManager: SupabaseCredentialManager? = null
) {
    val allSongs: Flow<List<Song>> = songDao.getAllSongs()
    val favoriteSongs: Flow<List<Song>> = songDao.getFavoriteSongs()
    val recentlyPlayedSongs: Flow<List<Song>> = songDao.getRecentlyPlayedSongs()
    val allSetlists: Flow<List<Setlist>> = setlistDao.getAllSetlists()

    fun searchSongs(query: String): Flow<List<Song>> = songDao.searchSongs(query)

    suspend fun getSongById(id: Long): Song? = songDao.getSongById(id)

    suspend fun insertSong(song: Song): Long = songDao.insertSong(song)

    suspend fun updateSong(song: Song) = songDao.updateSong(song)

    suspend fun deleteSong(song: Song) = songDao.deleteSong(song)

    suspend fun toggleFavorite(song: Song) {
        songDao.updateSong(song.copy(isFavorite = !song.isFavorite))
    }

    suspend fun recordSongPlayed(song: Song) {
        songDao.updateSong(song.copy(lastPlayedAt = System.currentTimeMillis()))
    }

    // Like / Dislike feature (YouTube style)
    suspend fun toggleLike(song: Song) {
        val updatedSong = when (song.userReaction) {
            "LIKE" -> song.copy(likeCount = (song.likeCount - 1).coerceAtLeast(0), userReaction = "")
            "DISLIKE" -> song.copy(
                likeCount = song.likeCount + 1,
                dislikeCount = (song.dislikeCount - 1).coerceAtLeast(0),
                userReaction = "LIKE"
            )
            else -> song.copy(likeCount = song.likeCount + 1, userReaction = "LIKE")
        }
        songDao.updateSong(updatedSong)
        syncSongToGist(updatedSong)
    }

    suspend fun toggleDislike(song: Song) {
        val updatedSong = when (song.userReaction) {
            "DISLIKE" -> song.copy(dislikeCount = (song.dislikeCount - 1).coerceAtLeast(0), userReaction = "")
            "LIKE" -> song.copy(
                dislikeCount = song.dislikeCount + 1,
                likeCount = (song.likeCount - 1).coerceAtLeast(0),
                userReaction = "DISLIKE"
            )
            else -> song.copy(dislikeCount = song.dislikeCount + 1, userReaction = "DISLIKE")
        }
        songDao.updateSong(updatedSong)
        syncSongToGist(updatedSong)
    }

    // Comments feature
    fun getCommentsForSong(songId: Long): Flow<List<Comment>>? = commentDao?.getCommentsForSong(songId)

    suspend fun addComment(comment: Comment) {
        commentDao?.insertComment(comment)
        // Sync to Gist if available
        songDao.getSongById(comment.songId)?.let { song ->
            syncSongToGist(song)
        }
    }

    // Gist Integration
    suspend fun syncSongToGist(song: Song): Boolean {
        val pat = credentialManager?.githubPAT ?: return false
        if (pat.isBlank()) return false

        val payload = SongGistPayload(
            songId = song.id,
            title = song.title,
            artist = song.artist,
            originalKey = song.originalKey,
            contentChordPro = song.contentChordPro,
            genre = song.genre,
            likeCount = song.likeCount,
            dislikeCount = song.dislikeCount,
            comments = emptyList() // Will be populated from DB if commentDao exists
        )

        val newGistId = gistService.createOrUpdateGist(
            gistId = song.gistId.ifBlank { credentialManager.defaultGistId },
            filename = "strumary_song_${song.id}.json",
            payload = payload,
            personalAccessToken = pat
        )

        return if (!newGistId.isNullOrBlank()) {
            if (song.gistId != newGistId) {
                songDao.updateSong(song.copy(gistId = newGistId))
            }
            true
        } else false
    }

    suspend fun insertSetlist(setlist: Setlist): Long = setlistDao.insertSetlist(setlist)

    suspend fun addSongToSetlist(setlistId: Long, songId: Long, order: Int = 1) {
        setlistDao.insertSetlistSong(SetlistSong(setlistId = setlistId, songId = songId, songOrder = order))
    }

    fun getSongsForSetlist(setlistId: Long): Flow<List<Song>> = setlistDao.getSongsForSetlist(setlistId)

    suspend fun getStats(): Pair<Int, Int> {
        val songCount = songDao.getSongCount()
        val setlistCount = setlistDao.getSetlistCount()
        return Pair(songCount, setlistCount)
    }
}
