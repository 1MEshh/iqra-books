package com.iqra.books.data.model

import androidx.compose.runtime.Immutable
import java.net.URI
import kotlin.math.roundToInt

@Immutable
data class Book(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val year: Int = 0,
    val genre: String = "",
    val coverUrl: String = "",
    val synopsis: String = "",
    val pageCount: Int = 0,
    val avgRating: Double = 0.0,
    val ratingCount: Int = 0,
    val reviewCount: Int = 0,
    val languageTag: String = "EN",
    val createdByUid: String = "",
    val createdByName: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Immutable
data class Review(
    val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookCoverUrl: String = "",
    val userId: String = "",
    val userName: String = "",
    val isGuestAuthor: Boolean = false,
    val rating: Int = 0,
    val body: String = "",
    val likedBy: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

enum class ReadingShelf {
    NONE,
    WANT_TO_READ,
    READING,
    COMPLETED;

    companion object {
        fun fromString(value: String?): ReadingShelf =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

@Immutable
data class UserBookState(
    val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val isFavorite: Boolean = false,
    val shelf: ReadingShelf = ReadingShelf.NONE,
    val userRating: Int? = null,
    val updatedAt: Long = 0L
)

@Immutable
data class BookQuote(
    val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val userId: String = "",
    val userName: String = "",
    val text: String = "",
    val pageNumber: Int? = null,
    val createdAt: Long = 0L
)

@Immutable
data class BookSearchResult(
    val title: String,
    val author: String,
    val year: Int,
    val genre: String,
    val coverUrl: String,
    val synopsis: String,
    val pageCount: Int,
    val source: String
)

enum class ThemeMode {
    CRIMSON_MIDNIGHT,
    DARK,
    LIGHT,
    SYSTEM;

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CRIMSON_MIDNIGHT
    }
}

enum class AppLanguage {
    EN,
    AR;

    companion object {
        fun fromString(value: String?): AppLanguage =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EN
    }
}

enum class BookSortOrder {
    HIGHEST_RATED,
    NEWEST,
    TITLE_AZ,
    MOST_REVIEWED;

    companion object {
        fun fromString(value: String?): BookSortOrder =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HIGHEST_RATED
    }
}

enum class GridDensity {
    POSTER,
    COMPACT;

    companion object {
        fun fromString(value: String?): GridDensity =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: POSTER
    }
}

@Immutable
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.CRIMSON_MIDNIGHT,
    val language: AppLanguage = AppLanguage.EN,
    val defaultSort: BookSortOrder = BookSortOrder.HIGHEST_RATED,
    val gridDensity: GridDensity = GridDensity.POSTER,
    val annualReadingGoal: Int = 24
)

@Immutable
data class AuthUser(
    val uid: String,
    val displayName: String,
    val email: String?,
    val isGuest: Boolean
)

@Immutable
data class BookValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val parsedYear: Int = 0,
    val parsedPageCount: Int = 0
)

object UrlValidator {
    fun isValidHttpsCoverUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return true
        val lower = trimmed.lowercase()
        if (lower.startsWith("file:") || lower.startsWith("javascript:") || lower.startsWith("data:")) {
            return false
        }
        if (!lower.startsWith("https://")) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (scheme != "https") return false
            if (host == "localhost" ||
                host.startsWith("127.") ||
                host.startsWith("10.") ||
                host.startsWith("192.168.") ||
                host == "0.0.0.0" ||
                host == "::1" ||
                host == "[::1]"
            ) {
                return false
            }
            host.contains(".")
        } catch (_: Exception) {
            false
        }
    }
}

object BookValidator {
    fun validate(
        title: String,
        author: String,
        yearText: String,
        pageCountText: String,
        coverUrl: String
    ): BookValidationResult {
        val cleanTitle = title.trim()
        val cleanAuthor = author.trim()
        if (cleanTitle.isEmpty()) {
            return BookValidationResult(false, "Book title is required.")
        }
        if (cleanTitle.length > 200) {
            return BookValidationResult(false, "Book title must be 200 characters or fewer.")
        }
        if (cleanAuthor.isEmpty()) {
            return BookValidationResult(false, "Author name is required.")
        }
        if (cleanAuthor.length > 150) {
            return BookValidationResult(false, "Author name must be 150 characters or fewer.")
        }

        val parsedYear = if (yearText.isBlank()) {
            0
        } else {
            val y = yearText.trim().toIntOrNull()
                ?: return BookValidationResult(false, "Publication year must be a valid number.")
            if (y !in 1000..2100) {
                return BookValidationResult(false, "Publication year must be between 1000 and 2100.")
            }
            y
        }

        val parsedPages = if (pageCountText.isBlank()) {
            0
        } else {
            val p = pageCountText.trim().toIntOrNull()
                ?: return BookValidationResult(false, "Page count must be a valid number.")
            if (p !in 1..15000) {
                return BookValidationResult(false, "Page count must be between 1 and 15,000.")
            }
            p
        }

        if (!UrlValidator.isValidHttpsCoverUrl(coverUrl)) {
            return BookValidationResult(false, "Cover URL must be a valid public HTTPS link.")
        }

        return BookValidationResult(
            isValid = true,
            errorMessage = null,
            parsedYear = parsedYear,
            parsedPageCount = parsedPages
        )
    }
}

object ReviewValidator {
    fun validate(rating: Int?, body: String): String? {
        if (rating == null || rating !in 1..10) {
            return "Please select a rating from 1 to 10."
        }
        val trimmed = body.trim()
        if (trimmed.length < 3) {
            return "Review must be at least 3 characters."
        }
        if (trimmed.length > 4000) {
            return "Review must be 4,000 characters or fewer."
        }
        return null
    }
}

object QuoteValidator {
    fun validate(text: String, pageText: String): String? {
        val trimmed = text.trim()
        if (trimmed.length < 3) {
            return "Quote must be at least 3 characters."
        }
        if (trimmed.length > 1200) {
            return "Quote must be 1,200 characters or fewer."
        }
        if (pageText.isNotBlank()) {
            val page = pageText.trim().toIntOrNull()
                ?: return "Page number must be a valid number."
            if (page !in 1..15000) {
                return "Page number must be between 1 and 15,000."
            }
        }
        return null
    }
}

object RatingAnalytics {
    fun computeHistogram(ratings: List<Int>): List<Int> {
        val buckets = MutableList(10) { 0 }
        for (rating in ratings) {
            if (rating in 1..10) {
                buckets[rating - 1] = buckets[rating - 1] + 1
            }
        }
        return buckets.toList()
    }

    fun computeAverage(ratings: List<Int>): Double {
        val valid = ratings.filter { it in 1..10 }
        if (valid.isEmpty()) return 0.0
        val raw = valid.sum().toDouble() / valid.size.toDouble()
        return (raw * 10.0).roundToInt() / 10.0
    }
}
