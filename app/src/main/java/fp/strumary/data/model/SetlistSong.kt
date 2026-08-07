package fp.strumary.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "setlist_songs")
data class SetlistSong(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val setlistId: Long,
    val songId: Long,
    val songOrder: Int
)
