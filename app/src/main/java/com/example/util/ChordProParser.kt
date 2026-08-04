package com.example.util

data class ChordToken(
    val chord: String,
    val charOffset: Int
)

data class FormattedLine(
    val chords: List<ChordToken>,
    val lyricText: String
)

object ChordProParser {

    fun parse(content: String, transposeSemitones: Int = 0): List<FormattedLine> {
        val lines = content.split("\n")
        return lines.map { parseLine(it, transposeSemitones) }
    }

    private fun parseLine(line: String, transposeSemitones: Int): FormattedLine {
        val chords = mutableListOf<ChordToken>()
        val lyricBuilder = StringBuilder()

        var i = 0
        while (i < line.length) {
            if (line[i] == '[') {
                val closeBracket = line.indexOf(']', i)
                if (closeBracket != -1) {
                    val rawChord = line.substring(i + 1, closeBracket).trim()
                    if (rawChord.isNotEmpty()) {
                        val transposed = TransposeEngine.transposeChord(rawChord, transposeSemitones)
                        chords.add(ChordToken(chord = transposed, charOffset = lyricBuilder.length))
                    }
                    i = closeBracket + 1
                    continue
                }
            }
            lyricBuilder.append(line[i])
            i++
        }

        return FormattedLine(
            chords = chords,
            lyricText = lyricBuilder.toString()
        )
    }

    fun extractAllChords(content: String): List<String> {
        val regex = Regex("\\[([^\\]]+)\\]")
        return regex.findAll(content)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }
}
