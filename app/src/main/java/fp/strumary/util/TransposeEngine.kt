package fp.strumary.util

object TransposeEngine {
    private val NOTES_SHARP = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val NOTES_FLAT = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

    private val FLAT_MAP = mapOf(
        "Db" to 1, "Eb" to 3, "Gb" to 6, "Ab" to 8, "Bb" to 10
    )

    fun transposeChord(chord: String, semitones: Int): String {
        if (semitones == 0 || chord.isBlank()) return chord

        // Handle slash chords like G/B
        if (chord.contains("/")) {
            val parts = chord.split("/")
            return transposeSingleChord(parts[0], semitones) + "/" + transposeSingleChord(parts[1], semitones)
        }
        return transposeSingleChord(chord, semitones)
    }

    private fun transposeSingleChord(chord: String, semitones: Int): String {
        var rootLength = 1
        if (chord.length >= 2 && (chord[1] == '#' || chord[1] == 'b')) {
            rootLength = 2
        }

        val rootNote = chord.substring(0, rootLength)
        val suffix = chord.substring(rootLength)

        val rootIndex = findNoteIndex(rootNote) ?: return chord

        val newIndex = (rootIndex + semitones).mod(12)
        val useFlat = rootNote.contains("b") || (semitones < 0 && !rootNote.contains("#"))
        val newNote = if (useFlat) NOTES_FLAT[newIndex] else NOTES_SHARP[newIndex]

        return newNote + suffix
    }

    private fun findNoteIndex(note: String): Int? {
        val upperNote = note.capitalizeNote()
        var idx = NOTES_SHARP.indexOf(upperNote)
        if (idx != -1) return idx

        idx = NOTES_FLAT.indexOf(upperNote)
        if (idx != -1) return idx

        return FLAT_MAP[upperNote]
    }

    private fun String.capitalizeNote(): String {
        if (isEmpty()) return this
        val first = this[0].uppercaseChar()
        val rest = if (length > 1) this.substring(1) else ""
        return first + rest
    }
}
