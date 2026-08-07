package fp.strumary.util

data class ChordToken(
    val chord: String,
    val charOffset: Int
)

data class FormattedLine(
    val chords: List<ChordToken>,
    val lyricText: String,
    val timestampsSec: List<Float> = emptyList()
) {
    val timestampSec: Float? get() = timestampsSec.firstOrNull()
}

object ChordProParser {

    fun extractCapo(content: String): Int? {
        val lines = content.split("\n")
        val capoRegex1 = Regex("(?i)\\{(?:capo|c)\\s*:\\s*(\\d+)\\}|\\{(?:capo|c)\\s+(\\d+)\\}")
        val capoRegex2 = Regex("(?i)^\\s*capo\\s*(?:fret|on|:)?\\s*(\\d+)(?:st|nd|rd|th)?(?:\\s*fret)?\\s*$")
        val capoRegex3 = Regex("(?i)^\\s*capo\\s*:\\s*(\\d+)")

        for (line in lines) {
            val trimmed = line.trim()
            val match1 = capoRegex1.find(trimmed)
            if (match1 != null) {
                val valStr = match1.groupValues[1].ifEmpty { match1.groupValues[2] }
                val num = valStr.toIntOrNull()
                if (num != null) return num
            }
            val match2 = capoRegex2.find(trimmed)
            if (match2 != null) {
                val num = match2.groupValues[1].toIntOrNull()
                if (num != null) return num
            }
            val match3 = capoRegex3.find(trimmed)
            if (match3 != null) {
                val num = match3.groupValues[1].toIntOrNull()
                if (num != null) return num
            }
        }
        return null
    }

    fun isCapoDirectiveLine(line: String): Boolean {
        var lineStr = line.trim()
        val timestampRegex = Regex("^\\[(\\d{2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")
        while (true) {
            val match = timestampRegex.find(lineStr)
            if (match != null) {
                lineStr = lineStr.substring(match.range.last + 1).trim()
            } else break
        }

        if (lineStr.isEmpty()) return false
        val capoRegex1 = Regex("(?i)^\\{(?:capo|c)\\s*:\\s*\\d+\\}|^\\{(?:capo|c)\\s+\\d+\\}")
        val capoRegex2 = Regex("(?i)^capo\\s*(?:fret|on|:)?\\s*\\d+(?:st|nd|rd|th)?(?:\\s*fret)?$")
        val capoRegex3 = Regex("(?i)^capo\\s*:\\s*\\d+")
        return capoRegex1.containsMatchIn(lineStr) || capoRegex2.matches(lineStr) || capoRegex3.containsMatchIn(lineStr)
    }

    fun parse(content: String, transposeSemitones: Int = 0): List<FormattedLine> {
        val lines = content.trim().split("\n")
        return lines.filter { !isCapoDirectiveLine(it) }.map { parseLine(it, transposeSemitones) }
    }

    private fun parseLine(line: String, transposeSemitones: Int): FormattedLine {
        var lineStr = line.trim()
        val timestamps = mutableListOf<Float>()

        // Extract all leading LRC timestamps [mm:ss.xx] or [mm:ss]
        val timestampRegex = Regex("^\\[(\\d{2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")
        while (true) {
            val match = timestampRegex.find(lineStr)
            if (match != null) {
                val mins = match.groupValues[1].toFloatOrNull() ?: 0f
                val secs = match.groupValues[2].toFloatOrNull() ?: 0f
                val msStr = match.groupValues[3]
                val ms = if (msStr.isNotEmpty()) (msStr.toFloatOrNull() ?: 0f) / (if (msStr.length == 2) 100f else 1000f) else 0f
                timestamps.add((mins * 60f) + secs + ms)
                lineStr = lineStr.substring(match.range.last + 1).trim()
            } else {
                break
            }
        }

        val chords = mutableListOf<ChordToken>()
        val lyricBuilder = StringBuilder()

        var i = 0
        while (i < lineStr.length) {
            if (lineStr[i] == '[') {
                val closeBracket = lineStr.indexOf(']', i)
                if (closeBracket != -1) {
                    val rawChord = lineStr.substring(i + 1, closeBracket).trim()
                    if (rawChord.isNotEmpty()) {
                        val transposed = TransposeEngine.transposeChord(rawChord, transposeSemitones)
                        chords.add(ChordToken(chord = transposed, charOffset = lyricBuilder.length))
                    }
                    i = closeBracket + 1
                    continue
                }
            }
            lyricBuilder.append(lineStr[i])
            i++
        }

        return FormattedLine(
            chords = chords,
            lyricText = lyricBuilder.toString(),
            timestampsSec = timestamps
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

    fun formatTimestamp(secFloat: Float): String {
        val totalMs = (secFloat * 1000).toLong()
        val mins = totalMs / 60000
        val secs = (totalMs % 60000) / 1000
        val hundredths = (totalMs % 1000) / 10
        return String.format("[%02d:%02d.%02d]", mins, secs, hundredths)
    }

    fun addTimestampToRawLine(rawLine: String, secFloat: Float): String {
        val tsString = formatTimestamp(secFloat)
        return "$tsString${rawLine.trim()}"
    }

    fun removeTimestampFromRawLine(rawLine: String, timestampIndex: Int): String {
        var lineStr = rawLine.trim()
        val timestampRegex = Regex("^\\[(\\d{2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]")
        var currentIndex = 0
        val builder = StringBuilder()

        while (true) {
            val match = timestampRegex.find(lineStr)
            if (match != null) {
                if (currentIndex != timestampIndex) {
                    builder.append(match.value)
                }
                lineStr = lineStr.substring(match.range.last + 1).trim()
                currentIndex++
            } else {
                builder.append(lineStr)
                break
            }
        }
        return builder.toString()
    }
}
