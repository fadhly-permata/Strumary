package fp.strumary.data.remote

import fp.strumary.data.model.Comment
import fp.strumary.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class SongGistPayload(
    val songId: Long = 0,
    val title: String = "",
    val artist: String = "",
    val originalKey: String = "C",
    val contentChordPro: String = "",
    val genre: String = "Pop",
    val likeCount: Int = 0,
    val dislikeCount: Int = 0,
    val comments: List<GistComment> = emptyList()
)

@Serializable
data class GistComment(
    val author: String,
    val content: String,
    val createdAt: Long
)

class GistService {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun fetchGistContent(gistId: String, personalAccessToken: String? = null): SongGistPayload? = withContext(Dispatchers.IO) {
        if (gistId.isBlank()) return@withContext null
        try {
            val url = URL("https://api.github.com/gists/$gistId")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            if (!personalAccessToken.isNullOrBlank()) {
                conn.setRequestProperty("Authorization", "Bearer $personalAccessToken")
            }
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

            if (conn.responseCode == 200) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                // Parse response to get file raw_url or content
                val parsedJson = json.parseToJsonElement(response)
                val filesObj = parsedJson.kotlinxSerializationJsonObject("files")
                val songFile = filesObj?.values?.firstOrNull()?.kotlinxSerializationJsonObject("content")?.let { it }
                val contentText = filesObj?.entries?.firstOrNull()?.value?.let { fileElement ->
                    val fileObj = json.parseToJsonElement(fileElement.toString())
                    fileObj.kotlinxSerializationJsonObject("content")?.toString()?.trim('"')
                        ?: json.parseToJsonElement(fileElement.toString()).let {
                            // Extract content field directly
                            val match = Regex("\"content\"\\s*:\\s*\"([^\"]+)\"").find(fileElement.toString())
                            match?.groupValues?.get(1)?.replace("\\n", "\n")?.replace("\\\"", "\"")
                        }
                }
                if (!contentText.isNullOrBlank()) {
                    return@withContext json.decodeFromString<SongGistPayload>(contentText)
                }
            }
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun createOrUpdateGist(
        gistId: String?,
        filename: String,
        payload: SongGistPayload,
        personalAccessToken: String
    ): String? = withContext(Dispatchers.IO) {
        if (personalAccessToken.isBlank()) return@withContext null
        try {
            val jsonString = json.encodeToString(payload)
            val isUpdate = !gistId.isNullOrBlank()
            val urlString = if (isUpdate) "https://api.github.com/gists/$gistId" else "https://api.github.com/gists"
            val url = URL(urlString)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = if (isUpdate) "PATCH" else "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            conn.setRequestProperty("Authorization", "Bearer $personalAccessToken")
            conn.doOutput = true
            conn.connectTimeout = 10000
            conn.readTimeout = 10000

            // Escape json string for github API request body
            val escapedContent = jsonString.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
            val requestBody = """
                {
                  "description": "Strumary Song Storage Data: ${payload.title}",
                  "public": false,
                  "files": {
                    "$filename": {
                      "content": "$escapedContent"
                    }
                  }
                }
            """.trimIndent()

            OutputStreamWriter(conn.outputStream, "UTF-8").use {
                it.write(requestBody)
                it.flush()
            }

            if (conn.responseCode in 200..201) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                // Extract "id": "..." from response JSON
                val match = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").find(responseText)
                return@withContext match?.groupValues?.get(1)
            } else {
                val errorStream = conn.errorStream?.bufferedReader()?.use { it.readText() }
                println("Gist API error: ${conn.responseCode} - $errorStream")
            }
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun kotlinx.serialization.json.JsonElement.kotlinxSerializationJsonObject(key: String): Map<String, kotlinx.serialization.json.JsonElement>? {
        return try {
            (this as? kotlinx.serialization.json.JsonObject)?.get(key) as? kotlinx.serialization.json.JsonObject
        } catch (e: Exception) {
            null
        }
    }
}
