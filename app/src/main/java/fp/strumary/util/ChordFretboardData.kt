package fp.strumary.util

data class FingerPosition(
    val stringIndex: Int, // 0 = Low E, 5 = High E
    val fret: Int          // 1, 2, 3... 0 = Open, -1 = Muted
)

data class ChordDiagramData(
    val name: String,
    val positions: List<FingerPosition>,
    val fingerTips: Map<Int, Int> = emptyMap() // stringIndex -> finger number (1-4)
)

object ChordFretboardData {

    // Standard open chord diagrams
    private val DIAGRAMS = mapOf(
        "C" to ChordDiagramData(
            "C",
            listOf(
                FingerPosition(0, -1), // Muted Low E
                FingerPosition(1, 3),  // A string, fret 3
                FingerPosition(2, 2),  // D string, fret 2
                FingerPosition(3, 0),  // G string, open
                FingerPosition(4, 1),  // B string, fret 1
                FingerPosition(5, 0)   // High E, open
            ),
            mapOf(1 to 3, 2 to 2, 4 to 1)
        ),
        "G" to ChordDiagramData(
            "G",
            listOf(
                FingerPosition(0, 3),
                FingerPosition(1, 2),
                FingerPosition(2, 0),
                FingerPosition(3, 0),
                FingerPosition(4, 0),
                FingerPosition(5, 3)
            ),
            mapOf(0 to 2, 1 to 1, 5 to 3)
        ),
        "D" to ChordDiagramData(
            "D",
            listOf(
                FingerPosition(0, -1),
                FingerPosition(1, -1),
                FingerPosition(2, 0),
                FingerPosition(3, 2),
                FingerPosition(4, 3),
                FingerPosition(5, 2)
            ),
            mapOf(3 to 1, 4 to 3, 5 to 2)
        ),
        "Am" to ChordDiagramData(
            "Am",
            listOf(
                FingerPosition(0, -1),
                FingerPosition(1, 0),
                FingerPosition(2, 2),
                FingerPosition(3, 2),
                FingerPosition(4, 1),
                FingerPosition(5, 0)
            ),
            mapOf(2 to 2, 3 to 3, 4 to 1)
        ),
        "Em" to ChordDiagramData(
            "Em",
            listOf(
                FingerPosition(0, 0),
                FingerPosition(1, 2),
                FingerPosition(2, 2),
                FingerPosition(3, 0),
                FingerPosition(4, 0),
                FingerPosition(5, 0)
            ),
            mapOf(1 to 2, 2 to 3)
        ),
        "F" to ChordDiagramData(
            "F",
            listOf(
                FingerPosition(0, 1),
                FingerPosition(1, 3),
                FingerPosition(2, 3),
                FingerPosition(3, 2),
                FingerPosition(4, 1),
                FingerPosition(5, 1)
            ),
            mapOf(0 to 1, 1 to 3, 2 to 4, 3 to 2, 4 to 1, 5 to 1)
        ),
        "E" to ChordDiagramData(
            "E",
            listOf(
                FingerPosition(0, 0),
                FingerPosition(1, 2),
                FingerPosition(2, 2),
                FingerPosition(3, 1),
                FingerPosition(4, 0),
                FingerPosition(5, 0)
            ),
            mapOf(1 to 2, 2 to 3, 3 to 1)
        ),
        "A" to ChordDiagramData(
            "A",
            listOf(
                FingerPosition(0, -1),
                FingerPosition(1, 0),
                FingerPosition(2, 2),
                FingerPosition(3, 2),
                FingerPosition(4, 2),
                FingerPosition(5, 0)
            ),
            mapOf(2 to 1, 3 to 2, 4 to 3)
        ),
        "Dm" to ChordDiagramData(
            "Dm",
            listOf(
                FingerPosition(0, -1),
                FingerPosition(1, -1),
                FingerPosition(2, 0),
                FingerPosition(3, 2),
                FingerPosition(4, 3),
                FingerPosition(5, 1)
            ),
            mapOf(3 to 2, 4 to 3, 5 to 1)
        ),
        "Bm" to ChordDiagramData(
            "Bm",
            listOf(
                FingerPosition(0, -1),
                FingerPosition(1, 2),
                FingerPosition(2, 4),
                FingerPosition(3, 4),
                FingerPosition(4, 3),
                FingerPosition(5, 2)
            ),
            mapOf(1 to 1, 2 to 3, 3 to 4, 4 to 2, 5 to 1)
        )
    )

    fun getDiagram(rawChordName: String): ChordDiagramData {
        // Strip slash chords or normalize name
        val cleanName = rawChordName.split("/")[0].trim()
        return DIAGRAMS[cleanName] ?: ChordDiagramData(
            cleanName,
            listOf(
                FingerPosition(0, -1),
                FingerPosition(1, 1),
                FingerPosition(2, 2),
                FingerPosition(3, 2),
                FingerPosition(4, 1),
                FingerPosition(5, 0)
            )
        )
    }
}
