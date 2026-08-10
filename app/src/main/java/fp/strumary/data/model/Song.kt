package fp.strumary.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val originalKey: String = "C",
    val contentChordPro: String,
    val youtubeUrl: String = "",
    val youtubeVideoId: String = "",
    val isScraped: Boolean = false,
    val isFavorite: Boolean = false,
    val genre: String = "Pop",
    val durationSeconds: Int = 240,
    val createdAt: Long = System.currentTimeMillis(),
    val likeCount: Int = 0,
    val dislikeCount: Int = 0,
    val userReaction: String = "",
    val lastPlayedAt: Long = 0L,
    val gistId: String = "",
    val releaseYear: String = "",
    val album: String = "",
    val composer: String = ""
)
