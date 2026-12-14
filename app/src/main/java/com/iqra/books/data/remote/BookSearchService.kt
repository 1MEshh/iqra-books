package com.iqra.books.data.remote

import com.iqra.books.data.model.BookSearchResult
import com.iqra.books.data.model.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object BookSearchService {

    @Volatile
    private var httpCache: Cache? = null

    fun initCache(cacheDir: File) {
        if (httpCache == null) {
            synchronized(this) {
                if (httpCache == null) {
                    httpCache = Cache(File(cacheDir, "iqra_http_cache"), 10L * 1024L * 1024L)
                }
            }
        }
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(5, 30, TimeUnit.SECONDS))
            .apply { httpCache?.let { cache(it) } }
            .build()
    }

    suspend fun searchBooks(query: String): List<BookSearchResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        val encoded = URLEncoder.encode(clean, "UTF-8")
        val googleResults = fetchGoogleBooks(encoded)
        if (googleResults.size >= 6) {
            return@withContext googleResults
        }

        val openLibraryResults = fetchOpenLibrary(encoded)
        val seenKeys = googleResults.map { "${it.title.lowercase()}|${it.author.lowercase()}" }.toMutableSet()
        val combined = googleResults.toMutableList()
        for (item in openLibraryResults) {
            val key = "${item.title.lowercase()}|${item.author.lowercase()}"
            if (seenKeys.add(key)) {
                combined.add(item)
            }
        }
        combined
    }

    private fun fetchGoogleBooks(encodedQuery: String): List<BookSearchResult> {
        val url = "https://www.googleapis.com/books/v1/volumes?q=$encodedQuery&maxResults=12"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return emptyList()
                val root = JSONObject(body)
                val items = root.optJSONArray("items") ?: return emptyList()
                val results = mutableListOf<BookSearchResult>()
                for (i in 0 until items.length()) {
                    val volumeInfo = items.optJSONObject(i)?.optJSONObject("volumeInfo") ?: continue
                    val title = volumeInfo.optString("title").trim()
                    if (title.isEmpty()) continue

                    val authorsArr = volumeInfo.optJSONArray("authors")
                    val author = if (authorsArr != null && authorsArr.length() > 0) {
                        authorsArr.optString(0).trim().ifBlank { "Unknown Author" }
                    } else {
                        "Unknown Author"
                    }

                    val publishedDate = volumeInfo.optString("publishedDate")
                    val year = publishedDate.take(4).toIntOrNull() ?: 0

                    val categoriesArr = volumeInfo.optJSONArray("categories")
                    val genre = if (categoriesArr != null && categoriesArr.length() > 0) {
                        categoriesArr.optString(0).trim().ifBlank { "General" }
                    } else {
                        "General"
                    }

                    val imageLinks = volumeInfo.optJSONObject("imageLinks")
                    val rawThumb = imageLinks?.optString("thumbnail")
                        ?.ifBlank { imageLinks.optString("smallThumbnail") }
                        .orEmpty()
                    val coverUrl = normalizeHttpsCover(rawThumb)

                    val synopsis = volumeInfo.optString("description").trim()
                    val pageCount = volumeInfo.optInt("pageCount", 0)

                    results.add(
                        BookSearchResult(
                            title = title,
                            author = author,
                            year = year,
                            genre = genre,
                            coverUrl = coverUrl,
                            synopsis = synopsis,
                            pageCount = pageCount,
                            source = "Google Books"
                        )
                    )
                }
                results
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchOpenLibrary(encodedQuery: String): List<BookSearchResult> {
        val url = "https://openlibrary.org/search.json?q=$encodedQuery&limit=10"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return emptyList()
                val root = JSONObject(body)
                val docs = root.optJSONArray("docs") ?: return emptyList()
                val results = mutableListOf<BookSearchResult>()
                for (i in 0 until docs.length()) {
                    val doc = docs.optJSONObject(i) ?: continue
                    val title = doc.optString("title").trim()
                    if (title.isEmpty()) continue

                    val authorsArr = doc.optJSONArray("author_name")
                    val author = if (authorsArr != null && authorsArr.length() > 0) {
                        authorsArr.optString(0).trim().ifBlank { "Unknown Author" }
                    } else {
                        "Unknown Author"
                    }

                    val year = doc.optInt("first_publish_year", 0)
                    val subjectArr = doc.optJSONArray("subject")
                    val genre = if (subjectArr != null && subjectArr.length() > 0) {
                        subjectArr.optString(0).trim().ifBlank { "General" }
                    } else {
                        "General"
                    }

                    val coverId = doc.optInt("cover_i", 0)
                    val coverUrl = if (coverId > 0) {
                        "https://covers.openlibrary.org/b/id/$coverId-L.jpg"
                    } else {
                        ""
                    }
                    val pageCount = doc.optInt("number_of_pages_median", 0)

                    results.add(
                        BookSearchResult(
                            title = title,
                            author = author,
                            year = year,
                            genre = genre,
                            coverUrl = coverUrl,
                            synopsis = "",
                            pageCount = pageCount,
                            source = "Open Library"
                        )
                    )
                }
                results
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeHttpsCover(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val upgraded = when {
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            else -> ""
        }
        return if (UrlValidator.isValidHttpsCoverUrl(upgraded)) upgraded else ""
    }
}
