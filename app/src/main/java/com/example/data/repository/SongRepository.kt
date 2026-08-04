package com.example.data.repository

import com.example.data.local.SetlistDao
import com.example.data.local.SongDao
import com.example.data.model.Setlist
import com.example.data.model.SetlistSong
import com.example.data.model.Song
import kotlinx.coroutines.flow.Flow

class SongRepository(
    private val songDao: SongDao,
    private val setlistDao: SetlistDao
) {
    val allSongs: Flow<List<Song>> = songDao.getAllSongs()
    val favoriteSongs: Flow<List<Song>> = songDao.getFavoriteSongs()
    val allSetlists: Flow<List<Setlist>> = setlistDao.getAllSetlists()

    fun searchSongs(query: String): Flow<List<Song>> = songDao.searchSongs(query)

    suspend fun getSongById(id: Long): Song? = songDao.getSongById(id)

    suspend fun insertSong(song: Song): Long = songDao.insertSong(song)

    suspend fun updateSong(song: Song) = songDao.updateSong(song)

    suspend fun deleteSong(song: Song) = songDao.deleteSong(song)

    suspend fun toggleFavorite(song: Song) {
        songDao.updateSong(song.copy(isFavorite = !song.isFavorite))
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
