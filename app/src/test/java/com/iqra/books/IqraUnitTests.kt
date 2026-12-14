package com.iqra.books

import com.iqra.books.data.model.BookValidator
import com.iqra.books.data.model.QuoteValidator
import com.iqra.books.data.model.RatingAnalytics
import com.iqra.books.data.model.ReviewValidator
import com.iqra.books.data.model.UrlValidator
import com.iqra.books.data.remote.StarterLibrarySeeder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IqraUnitTests {

    @Test
    fun urlValidator_acceptsBlankAndHttps_rejectsInsecureOrLocal() {
        assertTrue(UrlValidator.isValidHttpsCoverUrl(""))
        assertTrue(UrlValidator.isValidHttpsCoverUrl("https://covers.openlibrary.org/b/id/123-L.jpg"))
        assertFalse(UrlValidator.isValidHttpsCoverUrl("http://example.com/cover.jpg"))
        assertFalse(UrlValidator.isValidHttpsCoverUrl("file:///etc/passwd"))
        assertFalse(UrlValidator.isValidHttpsCoverUrl("javascript:alert(1)"))
        assertFalse(UrlValidator.isValidHttpsCoverUrl("https://localhost/cover.jpg"))
        assertFalse(UrlValidator.isValidHttpsCoverUrl("https://127.0.0.1/cover.jpg"))
    }

    @Test
    fun bookValidator_rejectsEmptyFieldsAndInvalidYear() {
        val invalid = BookValidator.validate(
            title = "",
            author = "",
            yearText = "999",
            pageCountText = "-5",
            coverUrl = "http://insecure.test/a.jpg"
        )
        assertFalse(invalid.isValid)
        assertNotNull(invalid.errorMessage)

        val valid = BookValidator.validate(
            title = "ثلاثية غرناطة",
            author = "رضوى عاشور",
            yearText = "1994",
            pageCountText = "504",
            coverUrl = "https://covers.openlibrary.org/b/id/8231990-L.jpg"
        )
        assertTrue(valid.isValid)
        assertNull(valid.errorMessage)
        assertEquals(1994, valid.parsedYear)
        assertEquals(504, valid.parsedPageCount)
    }

    @Test
    fun reviewValidator_checksRatingBoundsAndBody() {
        assertNotNull(ReviewValidator.validate(null, "Great book"))
        assertNotNull(ReviewValidator.validate(0, "Great book"))
        assertNotNull(ReviewValidator.validate(11, "Great book"))
        assertNotNull(ReviewValidator.validate(9, "   "))
        assertNull(ReviewValidator.validate(9, "An unforgettable masterpiece."))
    }

    @Test
    fun quoteValidator_checksTextAndPage() {
        assertNotNull(QuoteValidator.validate("", "42"))
        assertNotNull(QuoteValidator.validate("Valid quote", "-3"))
        assertNull(QuoteValidator.validate("لا وحشة في قبر من يقرأ.", "128"))
    }

    @Test
    fun ratingAnalytics_computesAccurateHistogramAndAverage() {
        val ratings = listOf(10, 10, 8, 5, 1)
        val hist = RatingAnalytics.computeHistogram(ratings)
        assertEquals(10, hist.size)
        assertEquals(1, hist[0]) // rating 1
        assertEquals(1, hist[4]) // rating 5
        assertEquals(1, hist[7]) // rating 8
        assertEquals(2, hist[9]) // rating 10
        assertEquals(6.8, RatingAnalytics.computeAverage(ratings), 0.01)
    }

    @Test
    fun starterLibrary_contains100BilingualBooksWithHttpsCovers() {
        val books = StarterLibrarySeeder.starterBooks()
        assertEquals(100, books.size)
        assertEquals(100, books.map { it.id }.toSet().size)
        val arabicCount = books.count { it.languageTag.equals("AR", ignoreCase = false) }
        val englishCount = books.count { it.languageTag.equals("EN", ignoreCase = false) }
        assertEquals(50, arabicCount)
        assertEquals(50, englishCount)
        assertTrue(books.all { it.year in 1400..2030 })
        assertTrue(books.all { it.pageCount in 50..1500 })
        assertTrue(books.all { it.synopsis.isNotBlank() && it.synopsis.length <= 500 })
        assertTrue(books.all { UrlValidator.isValidHttpsCoverUrl(it.coverUrl) })
        assertTrue(books.count { it.coverUrl.startsWith("https://") } >= 94)
    }
}
