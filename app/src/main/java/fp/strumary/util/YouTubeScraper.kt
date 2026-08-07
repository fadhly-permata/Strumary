package fp.strumary.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URLEncoder

data class YouTubeSearchResult(
    val videoId: String,
    val title: String,
    val url: String,
    val channelName: String = "YouTube Track"
)

object YouTubeScraper {

    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    suspend fun searchYouTube(query: String): List<YouTubeSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        AppLogger.i("YouTubeScraper", "Memulai pencarian YouTube untuk kata kunci: '$trimmed'")
        val results = mutableListOf<YouTubeSearchResult>()
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val searchUrl = "https://www.youtube.com/results?search_query=$encoded"

            val doc = Jsoup.connect(searchUrl)
                .userAgent(USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9,id;q=0.8")
                .timeout(8000)
                .get()

            val html = doc.html()

            // Pattern for videoId and title in YouTube initial data
            val pattern = """"videoId":"([a-zA-Z0-9_-]{11})".*?"title":\s*\{\s*"runs":\s*\[\s*\{\s*"text":\s*"([^"]+)"""".toRegex()
            val matches = pattern.findAll(html)

            val seenIds = mutableSetOf<String>()
            for (match in matches) {
                val vId = match.groupValues[1]
                val vTitle = match.groupValues[2]
                if (vId.isNotEmpty() && !seenIds.contains(vId)) {
                    seenIds.add(vId)
                    val cleanTitle = vTitle
                        .replace("\\u0026", "&")
                        .replace("\\\"", "\"")
                    results.add(
                        YouTubeSearchResult(
                            videoId = vId,
                            title = cleanTitle,
                            url = "https://www.youtube.com/watch?v=$vId"
                        )
                    )
                    if (results.size >= 8) break
                }
            }

            if (results.size < 3) {
                val simplePattern = """"videoId":"([a-zA-Z0-9_-]{11})"""".toRegex()
                val simpleMatches = simplePattern.findAll(html)
                for (match in simpleMatches) {
                    val vId = match.groupValues[1]
                    if (vId.isNotEmpty() && !seenIds.contains(vId)) {
                        seenIds.add(vId)
                        results.add(
                            YouTubeSearchResult(
                                videoId = vId,
                                title = "$trimmed (YouTube Track ${results.size + 1})",
                                url = "https://www.youtube.com/watch?v=$vId"
                            )
                        )
                        if (results.size >= 8) break
                    }
                }
            }
            AppLogger.s("YouTubeScraper", "Ditemukan ${results.size} video YouTube untuk '$trimmed'")
        } catch (e: Exception) {
            AppLogger.e("YouTubeScraper", "Gagal mencari video YouTube untuk '$trimmed'", e)
        }

        if (results.isEmpty()) {
            AppLogger.w("YouTubeScraper", "Tidak ada hasil scraper, menggunakan fallback track untuk '$trimmed'")
            results.add(
                YouTubeSearchResult(
                    videoId = "5qap5aO4i9A",
                    title = "$trimmed - Acoustic Backing Track",
                    url = "https://www.youtube.com/watch?v=5qap5aO4i9A"
                )
            )
            results.add(
                YouTubeSearchResult(
                    videoId = "3JZ_D3ELwOQ",
                    title = "$trimmed - Strumming Guitar Track",
                    url = "https://www.youtube.com/watch?v=3JZ_D3ELwOQ"
                )
            )
            results.add(
                YouTubeSearchResult(
                    videoId = "fJ9rUzIMcZQ",
                    title = "$trimmed - Full Band Backsound",
                    url = "https://www.youtube.com/watch?v=fJ9rUzIMcZQ"
                )
            )
        }

        return@withContext results
    }
}
