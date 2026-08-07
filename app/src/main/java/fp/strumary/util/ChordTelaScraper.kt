package fp.strumary.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.regex.Pattern

data class ChordTelaSongResult(
    val title: String,
    val artist: String,
    val originalKey: String,
    val chordProContent: String,
    val sourceUrl: String,
    val genre: String = "ChordTela"
)

data class ChordTelaSearchResult(
    val title: String,
    val artist: String,
    val url: String,
    val snippet: String = ""
)

object ChordTelaScraper {

    private const val BASE_URL = "https://www.chordtela.com"
    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

    /**
     * Search ChordTela for a query or fetch directly if query is a URL.
     */
    suspend fun searchOrScrape(query: String): ChordTelaSongResult? = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        AppLogger.i("ChordTelaScraper", "searchOrScrape called with: '$trimmedQuery'")

        // 1. Direct URL case
        if (trimmedQuery.startsWith("http://") || trimmedQuery.startsWith("https://") || trimmedQuery.contains("chordtela.com")) {
            val targetUrl = if (trimmedQuery.startsWith("http")) trimmedQuery else "https://$trimmedQuery"
            return@withContext scrapeFromUrl(targetUrl)
        }

        // 2. Perform search on ChordTela
        val searchResults = searchChordTela(trimmedQuery)
        if (searchResults.isNotEmpty()) {
            val topResult = searchResults.first()
            val scraped = scrapeFromUrl(topResult.url)
            if (scraped != null) return@withContext scraped
        }

        return@withContext null
    }

    /**
     * Search ChordTela search results using official Blogger JSON Feed API, Yahoo & DuckDuckGo fallbacks.
     * Works reliably across real Android devices and mobile data networks.
     */
    suspend fun searchChordTela(query: String): List<ChordTelaSearchResult> = withContext(Dispatchers.IO) {
        AppLogger.i("ChordTelaScraper", "Inisiasi pencarian ChordTela: '$query'")
        val candidateResults = mutableListOf<ChordTelaSearchResult>()
        val encodedQuery = URLEncoder.encode(query, "UTF-8")

        // 1. Primary Method: Google Blogger JSON Feed API for chordtela.com
        try {
            val feedUrl = "$BASE_URL/feeds/posts/default?alt=json&q=$encodedQuery&max-results=15"
            AppLogger.i("ChordTelaScraper", "Method 1: Fetching Blogger Feed JSON ($feedUrl)")
            val urlObj = URL(feedUrl)
            val conn = urlObj.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

            val code = conn.responseCode
            AppLogger.i("ChordTelaScraper", "Blogger Feed Response Code: $code")

            if (code == 200) {
                val jsonString = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonObject = JSONObject(jsonString)
                val feed = jsonObject.optJSONObject("feed")
                val entries = feed?.optJSONArray("entry")

                if (entries != null) {
                    for (i in 0 until entries.length()) {
                        val entry = entries.getJSONObject(i)
                        val titleObj = entry.optJSONObject("title")
                        val rawTitleText = titleObj?.optString("\$t") ?: ""

                        var targetUrl = ""
                        val linkArray = entry.optJSONArray("link")
                        if (linkArray != null) {
                            for (j in 0 until linkArray.length()) {
                                val linkObj = linkArray.getJSONObject(j)
                                if (linkObj.optString("rel") == "alternate") {
                                    targetUrl = linkObj.optString("href")
                                    break
                                }
                            }
                        }

                        if (targetUrl.isNotBlank() && rawTitleText.isNotBlank()) {
                            val (artistName, songTitle) = parseSearchResultTitle(rawTitleText)
                            if (candidateResults.none { it.url == targetUrl }) {
                                candidateResults.add(
                                    ChordTelaSearchResult(
                                        title = songTitle,
                                        artist = artistName,
                                        url = targetUrl
                                    )
                                )
                            }
                        }
                    }
                    AppLogger.s("ChordTelaScraper", "Blogger Feed berhasil menemukan ${candidateResults.size} hasil")
                }
            }
        } catch (e: Exception) {
            AppLogger.e("ChordTelaScraper", "Blogger Feed gagal", e)
        }

        // 2. Secondary Method: Yahoo Search Fallback
        if (candidateResults.size < 5) {
            try {
                val yahooUrl = "https://search.yahoo.com/search?p=" + URLEncoder.encode("site:chordtela.com $query", "UTF-8")
                val yahooDoc = Jsoup.connect(yahooUrl)
                    .userAgent(USER_AGENT)
                    .referrer("https://search.yahoo.com/")
                    .ignoreHttpErrors(true)
                    .ignoreContentType(true)
                    .followRedirects(true)
                    .timeout(8000)
                    .get()

                val links = yahooDoc.select("a[href*=chordtela.com]")
                for (link in links) {
                    val hrefAttr = link.attr("href")
                    var targetUrl = ""

                    if (hrefAttr.contains("RU=")) {
                        val rawRu = hrefAttr.substringAfter("RU=").substringBefore("/RK=")
                        targetUrl = java.net.URLDecoder.decode(rawRu, "UTF-8")
                    } else if (hrefAttr.contains("chordtela.com")) {
                        targetUrl = hrefAttr
                    }

                    if (targetUrl.startsWith("http") && targetUrl.contains("chordtela.com")) {
                        if (targetUrl.endsWith(".html") || targetUrl.contains("/kumpulan-chord/") || targetUrl.contains("/chord/")) {
                            val (artistName, songTitle) = parseSearchResultTitle(link.text())
                            if ((artistName.isNotBlank() || songTitle.isNotBlank()) && !link.text().contains("Yahoo", ignoreCase = true) && candidateResults.none { it.url == targetUrl }) {
                                candidateResults.add(ChordTelaSearchResult(title = songTitle, artist = artistName, url = targetUrl))
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 3. Third Method: DuckDuckGo HTML Search Fallback
        if (candidateResults.isEmpty()) {
            try {
                val ddgUrl = "https://html.duckduckgo.com/html/?q=" + URLEncoder.encode("site:chordtela.com $query", "UTF-8")
                val ddgDoc = Jsoup.connect(ddgUrl)
                    .userAgent(USER_AGENT)
                    .referrer("https://duckduckgo.com/")
                    .ignoreHttpErrors(true)
                    .ignoreContentType(true)
                    .followRedirects(true)
                    .timeout(8000)
                    .get()

                val links = ddgDoc.select("a.result__url, a.result__a")
                for (link in links) {
                    val href = link.attr("abs:href")
                    if (href.contains("chordtela.com") && candidateResults.none { it.url == href }) {
                        val (artistName, songTitle) = parseSearchResultTitle(link.text())
                        candidateResults.add(ChordTelaSearchResult(title = songTitle, artist = artistName, url = href))
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 4. Strict Keyword Relevance Filtering & Scoring
        val queryKeywords = query.lowercase()
            .split("\\s+".toRegex())
            .map { it.replace("[^a-zA-Z0-9]".toRegex(), "") }
            .filter { it.length > 1 && it !in listOf("lagu", "chord", "kunci", "gitar", "dasar", "dan", "atau", "dari") }

        if (queryKeywords.isEmpty()) {
            return@withContext candidateResults
        }

        val filteredAndScored = candidateResults.mapNotNull { result ->
            val textToSearch = (result.title + " " + result.artist + " " + result.url).lowercase()
            var score = 0

            for (kw in queryKeywords) {
                if (textToSearch.contains(kw)) {
                    score += 2
                }
            }

            if (textToSearch.contains(query.lowercase())) {
                score += 5
            }

            if (result.url.endsWith(".html")) {
                score += 1
            }

            if (score > 0) {
                Pair(score, result)
            } else {
                null
            }
        }

        val sortedResults = filteredAndScored
            .sortedByDescending { it.first }
            .map { it.second }

        return@withContext if (sortedResults.isNotEmpty()) sortedResults else candidateResults
    }

    /**
     * Helper to fetch Jsoup Document with multiple URL variations and HttpURLConnection fallback.
     */
    private fun fetchDocument(targetUrl: String): Document? {
        val urlsToTry = mutableListOf<String>()
        urlsToTry.add(targetUrl)

        if (targetUrl.contains("www.chordtela.com")) {
            urlsToTry.add(targetUrl.replace("www.chordtela.com", "chordtela.com"))
        } else if (targetUrl.contains("://chordtela.com")) {
            urlsToTry.add(targetUrl.replace("://chordtela.com", "://www.chordtela.com"))
        }

        if (targetUrl.startsWith("https://")) {
            urlsToTry.add(targetUrl.replace("https://", "http://"))
        }

        for (attemptUrl in urlsToTry.distinct()) {
            try {
                AppLogger.i("ChordTelaScraper", "Mencoba koneksi Jsoup ke: $attemptUrl")
                val doc = Jsoup.connect(attemptUrl)
                    .userAgent(USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                    .referrer("https://www.google.com/")
                    .ignoreHttpErrors(true)
                    .ignoreContentType(true)
                    .followRedirects(true)
                    .timeout(12000)
                    .get()

                if (doc != null && doc.text().isNotBlank()) {
                    return doc
                }
            } catch (e: Exception) {
                AppLogger.w("ChordTelaScraper", "Koneksi Jsoup gagal ke $attemptUrl: ${e.javaClass.simpleName} - ${e.message}")
            }

            // Fallback to HttpURLConnection
            try {
                AppLogger.i("ChordTelaScraper", "Mencoba fallback HttpURLConnection ke: $attemptUrl")
                val urlObj = URL(attemptUrl)
                val conn = urlObj.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", USER_AGENT)
                conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                conn.setRequestProperty("Accept-Language", "id-ID,id;q=0.9")
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.instanceFollowRedirects = true

                val code = conn.responseCode
                if (code in 200..308) {
                    val stream = if (code >= 400) conn.errorStream else conn.inputStream
                    val html = stream?.bufferedReader()?.use { it.readText() } ?: ""
                    if (html.isNotBlank()) {
                        val doc = Jsoup.parse(html, attemptUrl)
                        AppLogger.s("ChordTelaScraper", "HttpURLConnection berhasil mengunduh ${html.length} bytes")
                        return doc
                    }
                }
            } catch (e: Exception) {
                AppLogger.w("ChordTelaScraper", "HttpURLConnection fallback gagal ke $attemptUrl: ${e.message}")
            }
        }
        return null
    }

    fun isCloudflareBlocked(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("attention required") ||
                lower.contains("cloudflare") ||
                lower.contains("please enable cookies") ||
                lower.contains("sorry you have been blocked") ||
                lower.contains("just a moment...") ||
                lower.contains("security check") ||
                lower.contains("verify you are human") ||
                lower.contains("ray id:")
    }

    /**
     * Scrape ChordTela song data directly from HTML string captured in WebView.
     */
    fun scrapeFromHtml(rawHtml: String, pageUrl: String): ChordTelaSongResult? {
        try {
            val doc = Jsoup.parse(rawHtml, pageUrl)

            val rawTitle = doc.select("h1.entry-title, h1.post-title, h1, title").first()?.text() ?: "ChordTela Song"
            val (artist, title) = parseArtistAndTitle(rawTitle)

            if (isCloudflareBlocked(rawTitle) || isCloudflareBlocked(doc.text().take(400))) {
                AppLogger.w("ChordTelaScraper", "HTML yang diparse dari WebView masih memuat proteksi Cloudflare!")
                return null
            }

            val preElements = doc.select("pre.chord, pre.kunci, div.post-body pre, div.entry-content pre, pre")
            val postContainer = doc.select("div.post-body, div.entry-content, article, div[itemprop=articleBody]").firstOrNull()

            val formattedRawText = extractPlainTextWithLines(doc, preElements, postContainer)
            if (formattedRawText.isBlank()) return null

            val chordPro = convertToChordPro(formattedRawText)
            val detectedKey = extractKeyFromText(formattedRawText)

            return ChordTelaSongResult(
                title = title,
                artist = artist,
                originalKey = detectedKey,
                chordProContent = chordPro,
                sourceUrl = pageUrl,
                genre = "ChordTela WebView"
            )
        } catch (e: Exception) {
            AppLogger.e("ChordTelaScraper", "Gagal mengurai HTML dari WebView", e)
            return null
        }
    }

    /**
     * Scrape single song page from ChordTela URL with robust HTTP connection parameters.
     */
    suspend fun scrapeFromUrl(url: String): ChordTelaSongResult? = withContext(Dispatchers.IO) {
        AppLogger.i("ChordTelaScraper", "Memulai scraping URL lagu: $url")
        try {
            var targetUrl = url.trim()
            if (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")) {
                targetUrl = "https://$targetUrl"
            }

            // Remove mobile parameter artifacts
            val cleanUrl = targetUrl.substringBefore("?m=").substringBefore("&m=")

            // 1. If user clicked a collection/category link (/kumpulan-chord/ or /chord/)
            if (cleanUrl.contains("/kumpulan-chord/") || cleanUrl.contains("/chord/")) {
                try {
                    AppLogger.i("ChordTelaScraper", "URL adalah kumpulan chord, mencari tautan lagu utama...")
                    val collDoc = fetchDocument(cleanUrl)
                    if (collDoc != null) {
                        val songLink = collDoc.select("a[href*=.html]").firstOrNull { l ->
                            val h = l.attr("abs:href")
                            h.contains("chordtela.com") && !h.contains("/kumpulan-chord/") && !h.contains("/chord/")
                        }
                        if (songLink != null) {
                            targetUrl = songLink.attr("abs:href")
                            AppLogger.i("ChordTelaScraper", "Tautan lagu ditemukan dari kumpulan: $targetUrl")
                        }
                    }
                } catch (e: Exception) {
                    AppLogger.w("ChordTelaScraper", "Gagal mengurai halaman kumpulan chord", e.message)
                }
            }

            AppLogger.i("ChordTelaScraper", "Connecting Target URL: $targetUrl")
            val doc: Document? = fetchDocument(targetUrl)

            if (doc == null) {
                AppLogger.e("ChordTelaScraper", "Dokumen gagal diunduh untuk $targetUrl (semua percubaan gagal)")
                return@withContext ChordTelaSongResult(
                    title = "Cloudflare Blocked",
                    artist = "Cloudflare",
                    originalKey = "C",
                    chordProContent = "",
                    sourceUrl = targetUrl,
                    genre = "CLOUDFLARE_BLOCKED"
                )
            }

            val docTextSnippet = doc.text().take(500)
            val rawTitle = doc.select("h1.entry-title, h1.post-title, h1, title").first()?.text() ?: "ChordTela Song"

            if (isCloudflareBlocked(rawTitle) || isCloudflareBlocked(docTextSnippet)) {
                AppLogger.w("ChordTelaScraper", "Terdeteksi rintangan Cloudflare / Captcha pada $targetUrl")
                return@withContext ChordTelaSongResult(
                    title = "Cloudflare Blocked",
                    artist = "Cloudflare",
                    originalKey = "C",
                    chordProContent = "",
                    sourceUrl = targetUrl,
                    genre = "CLOUDFLARE_BLOCKED"
                )
            }

            val (artist, title) = parseArtistAndTitle(rawTitle)
            AppLogger.i("ChordTelaScraper", "Dokumen terambil: Title='$title', Artist='$artist'")

            // Extract main chord/lyrics container
            val preElements = doc.select("pre.chord, pre.kunci, div.post-body pre, div.entry-content pre, pre")
            val postContainer = doc.select("div.post-body, div.entry-content, article, div[itemprop=articleBody]").firstOrNull()

            val formattedRawText = extractPlainTextWithLines(doc, preElements, postContainer)

            if (formattedRawText.isBlank()) {
                AppLogger.w("ChordTelaScraper", "Konten chord/lirik kosong di $targetUrl")
                return@withContext null
            }

            // Convert raw chord text to ChordPro format
            val chordPro = convertToChordPro(formattedRawText)

            // Detect key from content
            val detectedKey = extractKeyFromText(formattedRawText)

            AppLogger.s(
                "ChordTelaScraper",
                "Berhasil ekstraksi chord! Title='$title', Artist='$artist', Key='$detectedKey', Length=${chordPro.length} karakter"
            )

            return@withContext ChordTelaSongResult(
                title = title,
                artist = artist,
                originalKey = detectedKey,
                chordProContent = chordPro,
                sourceUrl = targetUrl,
                genre = "ChordTela Web"
            )
        } catch (e: Exception) {
            AppLogger.e("ChordTelaScraper", "Gagal scraping URL: $url", e)
            return@withContext ChordTelaSongResult(
                title = "Cloudflare Blocked",
                artist = "Cloudflare",
                originalKey = "C",
                chordProContent = "",
                sourceUrl = url,
                genre = "CLOUDFLARE_BLOCKED"
            )
        }
    }

    private fun parseArtistAndTitle(rawTitle: String): Pair<String, String> {
        var clean = rawTitle
            .replace("(?i)Kunci Gitar".toRegex(), "")
            .replace("(?i)Chord".toRegex(), "")
            .replace("(?i)ChordTela.com".toRegex(), "")
            .replace("(?i)ChordTela".toRegex(), "")
            .replace("(?i)Beda Key".toRegex(), "")
            .replace("(?i)Lirik dan".toRegex(), "")
            .replace("(?i)Dasar".toRegex(), "")
            .trim(' ', '-', '|', ':')

        val parts = clean.split("-", "–", "by")
        return if (parts.size >= 2) {
            val artist = parts[0].trim()
            val songTitle = parts.subList(1, parts.size).joinToString("-").trim()
            Pair(artist.ifBlank { "Unknown Artist" }, songTitle.ifBlank { "Untitled Song" })
        } else {
            Pair("ChordTela", clean.ifBlank { "Scraped Song" })
        }
    }

    private fun parseSearchResultTitle(rawText: String): Pair<String, String> {
        var text = rawText
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("www\\.\\S+"), "")
            .replace(Regex(".*?›\\s*\\d*\\s*›?\\s*\\d*\\s*"), "")
            .replace(Regex("(?i)Kunci\\s+Gitar"), "")
            .replace(Regex("(?i)Chord\\s+Dasar"), "")
            .replace(Regex("(?i)Daftar\\s+Koleksi"), "")
            .replace(Regex("(?i)Kumpulan"), "")
            .replace(Regex("(?i)ChordTela\\.com"), "")
            .replace(Regex("(?i)ChordTela"), "")
            .replace(Regex("(?i)Chord"), "")
            .replace(Regex("(?i)Lirik\\s+dan"), "")
            .replace(Regex("(?i)Beda\\s+Key"), "")
            .replace(Regex("(?i)Lirik"), "")
            .trim(' ', '-', '|', ':', '›', '.', '–')

        val parts = text.split("-", "–", "by")
        return if (parts.size >= 2) {
            val artist = parts[0].trim(' ', '.', '-', '–')
            val songTitle = parts.subList(1, parts.size).joinToString(" - ").trim(' ', '.', '-', '–')
            Pair(
                if (artist.isNotBlank()) artist else "ChordTela",
                if (songTitle.isNotBlank()) songTitle else "Lagu ChordTela"
            )
        } else {
            Pair(
                "ChordTela",
                if (text.isNotBlank()) text else "Lagu ChordTela"
            )
        }
    }

    private fun extractKeyFromText(text: String): String {
        val keyRegex = Regex("(?i)(?:Key|Nada Dasar)\\s*[:=]?\\s*([A-G][#b]?m?)")
        val match = keyRegex.find(text)
        if (match != null) {
            return match.groupValues[1].uppercase()
        }
        val firstChordRegex = Regex("\\b([A-G][#b]?(?:m|maj|min|7|add9)?)\\b")
        val chordMatch = firstChordRegex.find(text)
        return chordMatch?.groupValues?.get(1)?.take(3) ?: "C"
    }

    fun convertToChordPro(rawText: String): String {
        val lines = rawText.lines()
        val result = StringBuilder()

        var i = 0
        while (i < lines.size) {
            val currentLine = lines[i]

            if (isChordLine(currentLine)) {
                val nextLine = if (i + 1 < lines.size) lines[i + 1] else ""

                if (nextLine.isNotEmpty() && !isChordLine(nextLine) && !isSectionHeader(nextLine)) {
                    val mergedLine = mergeChordsAndLyrics(currentLine, nextLine)
                    result.append(mergedLine).append("\n")
                    i += 2
                    continue
                } else {
                    val formattedChordLine = wrapChordsInBrackets(currentLine)
                    result.append(formattedChordLine).append("\n")
                }
            } else {
                result.append(currentLine).append("\n")
            }
            i++
        }

        return result.toString().trim()
    }

    private fun isChordLine(line: String): Boolean {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) return false
        if (isSectionHeader(trimmed)) return false

        val words = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        if (words.isEmpty()) return false

        val chordPattern = Pattern.compile("^[A-G][#b]?(m|maj|min|dim|aug|sus|add|7|9|11|13)*(/([A-G][#b]?))?$")
        var chordCount = 0

        for (word in words) {
            val cleanWord = word.replace(":", "").replace("(", "").replace(")", "").replace("-", "")
            if (chordPattern.matcher(cleanWord).matches() || cleanWord.equals("N.C", ignoreCase = true)) {
                chordCount++
            }
        }

        return (chordCount.toDouble() / words.size) >= 0.5 || trimmed.startsWith("Intro", ignoreCase = true) || trimmed.startsWith("Interlude", ignoreCase = true) || trimmed.startsWith("Outro", ignoreCase = true)
    }

    private fun isSectionHeader(line: String): Boolean {
        val trimmed = line.trim().lowercase()
        return trimmed.startsWith("[") ||
               trimmed.startsWith("reff") ||
               trimmed.startsWith("chorus") ||
               trimmed.startsWith("verse") ||
               trimmed.startsWith("bridge") ||
               trimmed.startsWith("tab")
    }

    private fun extractPlainTextWithLines(
        doc: Document,
        preElements: org.jsoup.select.Elements,
        postContainer: org.jsoup.nodes.Element?
    ): String {
        if (preElements.isNotEmpty()) {
            val sb = StringBuilder()
            preElements.forEach { pre ->
                sb.append(pre.wholeText()).append("\n")
            }
            if (sb.isNotBlank()) return sb.toString()
        }

        val target = postContainer ?: doc.body() ?: doc
        val clone = target.clone()
        clone.select("br").after("\n")
        clone.select("p, div, tr, li, pre").before("\n")
        val rawText = clone.wholeText()

        return rawText.lines()
            .map { it.trimEnd() }
            .filter { line ->
                val l = line.lowercase()
                !l.contains("facebook") && !l.contains("twitter") && !l.contains("whatsapp") && !l.contains("bagikan")
            }
            .joinToString("\n")
            .replace("\n\n\n+".toRegex(), "\n\n")
    }

    private fun wrapChordsInBrackets(line: String): String {
        val chordPattern = Regex("\\b([A-G][#b]?(?:m|maj|min|dim|aug|sus|add|7|9|11|13)*(?:/[A-G][#b]?)?)\\b")
        return chordPattern.replace(line) { "[${it.value}]" }
    }

    private fun mergeChordsAndLyrics(chordLine: String, lyricLine: String): String {
        val chordRegex = Regex("\\b([A-G][#b]?(?:m|maj|min|dim|aug|sus|add|7|9|11|13)*(?:/[A-G][#b]?)?)\\b")
        val matches = chordRegex.findAll(chordLine).toList()

        if (matches.isEmpty()) return lyricLine

        val sb = StringBuilder(lyricLine)
        var addedOffset = 0

        for (match in matches) {
            val chord = match.value
            val originalIndex = match.range.first
            val targetIndex = (originalIndex + addedOffset).coerceAtMost(sb.length)

            val tag = "[$chord]"
            sb.insert(targetIndex, tag)
            addedOffset += tag.length
        }

        return sb.toString()
    }
}

