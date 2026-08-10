package fp.strumary.data.local

import androidx.room.*
import fp.strumary.data.model.Comment
import kotlinx.coroutines.flow.Flow

@Dao
interface CommentDao {

    @Query("SELECT * FROM song_comments WHERE songId = :songId ORDER BY createdAt DESC")
    fun getCommentsForSong(songId: Long): Flow<List<Comment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: Comment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComments(comments: List<Comment>)

    @Delete
    suspend fun deleteComment(comment: Comment)
}
