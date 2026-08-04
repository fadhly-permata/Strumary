package com.example.data.local

import androidx.room.*
import com.example.data.model.Setlist
import com.example.data.model.SetlistSong
import com.example.data.model.Song
import kotlinx.coroutines.flow.Flow

@Dao
interface SetlistDao {

    @Query("SELECT * FROM setlists ORDER BY id DESC")
    fun getAllSetlists(): Flow<List<Setlist>>

    @Query("SELECT * FROM setlists WHERE id = :id")
    suspend fun getSetlistById(id: Long): Setlist?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetlist(setlist: Setlist): Long

    @Delete
    suspend fun deleteSetlist(setlist: Setlist)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetlistSong(setlistSong: SetlistSong)

    @Query("DELETE FROM setlist_songs WHERE setlistId = :setlistId AND songId = :songId")
    suspend fun removeSongFromSetlist(setlistId: Long, songId: Long)

    @Query("""
        SELECT s.* FROM songs s
        INNER JOIN setlist_songs ss ON s.id = ss.songId
        WHERE ss.setlistId = :setlistId
        ORDER BY ss.songOrder ASC
    """)
    fun getSongsForSetlist(setlistId: Long): Flow<List<Song>>

    @Query("SELECT COUNT(*) FROM setlist_songs WHERE setlistId = :setlistId")
    fun getSongCountForSetlist(setlistId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM setlists")
    suspend fun getSetlistCount(): Int
}
