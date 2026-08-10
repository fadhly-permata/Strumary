package fp.strumary.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "song_comments")
data class Comment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val author: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val avatarUrl: String = ""
)
