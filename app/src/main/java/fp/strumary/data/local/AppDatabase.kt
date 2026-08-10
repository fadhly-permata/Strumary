package fp.strumary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import fp.strumary.data.model.Comment
import fp.strumary.data.model.Setlist
import fp.strumary.data.model.SetlistSong
import fp.strumary.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Song::class, Setlist::class, SetlistSong::class, Comment::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao
    abstract fun setlistDao(): SetlistDao
    abstract fun commentDao(): CommentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "strumary_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback(context))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val context: Context
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateInitialData(database.songDao(), database.setlistDao())
                }
            }
        }

        private suspend fun populateInitialData(songDao: SongDao, setlistDao: SetlistDao) {
            val songs = listOf(
                Song(
                    title = "Sweet Home Alabama",
                    artist = "Lynyrd Skynyrd",
                    originalKey = "D",
                    youtubeUrl = "https://www.youtube.com/watch?v=ye5BuYf8q4o",
                    youtubeVideoId = "ye5BuYf8q4o",
                    genre = "Classic Rock",
                    durationSeconds = 283,
                    isFavorite = true,
                    contentChordPro = """
[D] Big wheels keep on [C] turning
[G] Carry me home to see my kin
[D] Singing songs about the [C] Southland
[G] I miss Alabamy once again and I think its a sin, yes

[D] Well I heard Mister [C] Young sing about her
[G] Well I heard old Neil put her down
[D] Well I hope Neil Young will [C] remember
[G] A Southern man don't need him around anyhow

[D] Sweet [C] home Alaba[G]ma
[D] Where the [C] skies are so [G] blue
[D] Sweet [C] home Alaba[G]ma
[D] Lord I'm [C] coming home to [G] you
                    """.trimIndent()
                ),
                Song(
                    title = "Gummy Heartbeat",
                    artist = "Lollipop Vibes",
                    originalKey = "G",
                    youtubeUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                    youtubeVideoId = "dQw4w9WgXcQ",
                    genre = "Pop • Dance",
                    durationSeconds = 212,
                    isFavorite = true,
                    contentChordPro = """
[G] Sugar sweet in the [D] neon rain
[Em] Dancing through the [C] candy pane
[G] Hear the heartbeat [D] in the bass
[Em] Sweetest smiles upon your [C] face

[G] Oh gummy heartbeat, [D] pulse so bright
[Em] We are glowing in the [C] pink twilight
[G] Strumming rhythm on a [D] sugar string
[Em] Feel the melody that [C] summer brings
                    """.trimIndent()
                ),
                Song(
                    title = "Candy Coated Dreams",
                    artist = "Sugar High Band",
                    originalKey = "C",
                    genre = "Indie • Chill",
                    durationSeconds = 178,
                    contentChordPro = """
[C] Soft pastel clouds in a [G] lavender sky
[Am] Watching all the candy [F] stars float by
[C] Acoustic strums in a [G] quiet room
[Am] Chasing away the [F] twilight gloom

[C] Sugar dreams [G] sweet and low
[Am] Strumming chords in the [F] neon glow
                    """.trimIndent()
                ),
                Song(
                    title = "Neon Sunset",
                    artist = "Violet Dreamers",
                    originalKey = "A",
                    genre = "Chill",
                    durationSeconds = 225,
                    contentChordPro = """
[A] Purple horizon, [E] ocean breeze
[F#m] Acoustic chords under [D] palm tree trees
[A] Hold on tight to the [E] rhythm now
[F#m] We will shine together [D] anyhow
                    """.trimIndent()
                ),
                Song(
                    title = "Wonderwall",
                    artist = "Oasis",
                    originalKey = "Em",
                    genre = "Britpop",
                    durationSeconds = 258,
                    isFavorite = true,
                    contentChordPro = """
[Em] Today is gonna be the day that they're [G] gonna throw it back to you
[D] By now you should've somehow reali[C]zed what you gotta do
[Em] I don't believe that [G] anybody [D] feels the way I do a[C]bout you now

[C] And all the roads we [D] have to walk are [Em] winding
[C] And all the lights that [D] lead us there are [Em] blinding
[C] There are many [D] things that I would [G] like to say to [Em] you
but I don't know [A] how [C]

Because [C] maybe [Em] [G]
You're gonna be the one that [Em] saves me [C] [Em] [G]
And after [Em] all [C] [Em] [G]
You're my wonder[Em]wall [C] [Em] [G]
                    """.trimIndent()
                ),
                Song(
                    title = "Sweet Serenade",
                    artist = "The Pastels",
                    originalKey = "C",
                    genre = "Acoustic",
                    durationSeconds = 222,
                    contentChordPro = """
[C] Strumming soft notes in the [G] morning light
[Am] Singing a tune so [F] sweet and bright
[C] Every single chord is [G] full of grace
[Am] Bringing a smile to your [F] happy face
                    """.trimIndent()
                )
            )

            val songIds = mutableListOf<Long>()
            songs.forEach { song ->
                val id = songDao.insertSong(song)
                songIds.add(id)
            }

            // Initial setlists
            val setlist1Id = setlistDao.insertSetlist(
                Setlist(name = "Saturday Jam", tag = "Upcoming")
            )
            val setlist2Id = setlistDao.insertSetlist(
                Setlist(name = "Acoustic Night", tag = "Chill")
            )
            val setlist3Id = setlistDao.insertSetlist(
                Setlist(name = "Rock Anthems", tag = "Favorite")
            )

            // Add songs to setlists
            if (songIds.size >= 4) {
                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist1Id, songId = songIds[0], songOrder = 1))
                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist1Id, songId = songIds[1], songOrder = 2))
                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist1Id, songId = songIds[2], songOrder = 3))

                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist2Id, songId = songIds[2], songOrder = 1))
                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist2Id, songId = songIds[3], songOrder = 2))
                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist2Id, songId = songIds[5], songOrder = 3))

                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist3Id, songId = songIds[0], songOrder = 1))
                setlistDao.insertSetlistSong(SetlistSong(setlistId = setlist3Id, songId = songIds[4], songOrder = 2))
            }
        }
    }
}
