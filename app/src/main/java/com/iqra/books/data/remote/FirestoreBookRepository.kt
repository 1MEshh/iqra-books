package com.iqra.books.data.remote

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.iqra.books.data.model.AuthUser
import com.iqra.books.data.model.Book
import com.iqra.books.data.model.BookQuote
import com.iqra.books.data.model.RatingAnalytics
import com.iqra.books.data.model.ReadingShelf
import com.iqra.books.data.model.Review
import com.iqra.books.data.model.UserBookState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

class FirestoreBookRepository {

    val isFirebaseConfigured: Boolean = FirebaseConfigGuard.isConfigured()

    private val db: FirebaseFirestore? = if (isFirebaseConfigured) Firebase.firestore else null

    // Local preview fallback state when google-services.json is still placeholder
    private val localBooks = MutableStateFlow(StarterLibrarySeeder.starterBooks())
    private val localReviews = MutableStateFlow<List<Review>>(emptyList())
    private val localUserStates = MutableStateFlow<List<UserBookState>>(emptyList())
    private val localQuotes = MutableStateFlow<List<BookQuote>>(emptyList())

    companion object {
        private const val COL_BOOKS = "books"
        private const val COL_REVIEWS = "reviews"
        private const val COL_USER_STATES = "userBookStates"
        private const val COL_QUOTES = "quotes"
    }

    fun observeBooks(): Flow<List<Book>> {
        val firestore = db ?: return localBooks.asStateFlow()
        return callbackFlow {
            val registration = firestore.collection(COL_BOOKS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(250)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { it.toBook() }.orEmpty()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeReviews(): Flow<List<Review>> {
        val firestore = db ?: return localReviews.asStateFlow()
        return callbackFlow {
            val registration = firestore.collection(COL_REVIEWS)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(200)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { it.toReview() }.orEmpty()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeUserBookStates(userId: String): Flow<List<UserBookState>> {
        if (userId.isBlank()) {
            return MutableStateFlow<List<UserBookState>>(emptyList()).asStateFlow()
        }
        val firestore = db ?: return localUserStates.map { list -> list.filter { it.userId == userId } }
        return callbackFlow {
            val registration = firestore.collection(COL_USER_STATES)
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { it.toUserBookState() }.orEmpty()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeQuotes(): Flow<List<BookQuote>> {
        val firestore = db ?: return localQuotes.asStateFlow()
        return callbackFlow {
            val registration = firestore.collection(COL_QUOTES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { it.toBookQuote() }.orEmpty()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun addBook(book: Book, user: AuthUser): Result<Book> = runCatching {
        val now = System.currentTimeMillis()
        val id = book.id.ifBlank { UUID.randomUUID().toString() }
        val newBook = book.copy(
            id = id,
            createdByUid = user.uid,
            createdByName = user.displayName,
            createdAt = now,
            updatedAt = now
        )
        val firestore = db
        if (firestore == null) {
            localBooks.update { listOf(newBook) + it }
        } else {
            firestore.collection(COL_BOOKS).document(id).set(newBook.toMap()).await()
        }
        newBook
    }

    suspend fun updateBook(book: Book): Result<Unit> = runCatching {
        val updated = book.copy(updatedAt = System.currentTimeMillis())
        val firestore = db
        if (firestore == null) {
            localBooks.update { list -> list.map { if (it.id == updated.id) updated else it } }
        } else {
            firestore.collection(COL_BOOKS).document(updated.id)
                .set(updated.toMap(), SetOptions.merge()).await()
        }
    }

    suspend fun deleteBook(bookId: String): Result<Unit> = runCatching {
        val firestore = db
        if (firestore == null) {
            localBooks.update { list -> list.filterNot { it.id == bookId } }
            localReviews.update { list -> list.filterNot { it.bookId == bookId } }
            localUserStates.update { list -> list.filterNot { it.bookId == bookId } }
            localQuotes.update { list -> list.filterNot { it.bookId == bookId } }
        } else {
            firestore.collection(COL_BOOKS).document(bookId).delete().await()
        }
    }

    suspend fun upsertUserBookState(
        userId: String,
        bookId: String,
        isFavorite: Boolean? = null,
        shelf: ReadingShelf? = null,
        userRating: Int? = null,
        clearRating: Boolean = false
    ): Result<UserBookState> = runCatching {
        val docId = "${userId}_${bookId}"
        val now = System.currentTimeMillis()
        val firestore = db

        if (firestore == null) {
            val existing = localUserStates.value.firstOrNull { it.id == docId }
            val next = UserBookState(
                id = docId,
                userId = userId,
                bookId = bookId,
                isFavorite = isFavorite ?: existing?.isFavorite ?: false,
                shelf = shelf ?: existing?.shelf ?: ReadingShelf.NONE,
                userRating = when {
                    clearRating -> null
                    userRating != null -> userRating.coerceIn(1, 10)
                    else -> existing?.userRating
                },
                updatedAt = now
            )
            localUserStates.update { list ->
                val filtered = list.filterNot { it.id == docId }
                filtered + next
            }
            if (userRating != null || clearRating) {
                recalculateLocalBookStats(bookId)
            }
            return@runCatching next
        }

        val docRef = firestore.collection(COL_USER_STATES).document(docId)
        val existingSnap = docRef.get().await()
        val existing = existingSnap.toUserBookState()
        val next = UserBookState(
            id = docId,
            userId = userId,
            bookId = bookId,
            isFavorite = isFavorite ?: existing?.isFavorite ?: false,
            shelf = shelf ?: existing?.shelf ?: ReadingShelf.NONE,
            userRating = when {
                clearRating -> null
                userRating != null -> userRating.coerceIn(1, 10)
                else -> existing?.userRating
            },
            updatedAt = now
        )
        docRef.set(next.toMap()).await()
        if (userRating != null || clearRating) {
            recalculateFirestoreBookStats(firestore, bookId)
        }
        next
    }

    suspend fun upsertReview(
        book: Book,
        user: AuthUser,
        rating: Int,
        body: String
    ): Result<Review> = runCatching {
        val docId = "${book.id}_${user.uid}"
        val now = System.currentTimeMillis()
        val clampedRating = rating.coerceIn(1, 10)
        val cleanBody = body.trim()
        val firestore = db

        if (firestore == null) {
            val existing = localReviews.value.firstOrNull { it.id == docId }
            val review = Review(
                id = docId,
                bookId = book.id,
                bookTitle = book.title,
                bookCoverUrl = book.coverUrl,
                userId = user.uid,
                userName = user.displayName,
                isGuestAuthor = user.isGuest,
                rating = clampedRating,
                body = cleanBody,
                likedBy = existing?.likedBy ?: emptyList(),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            localReviews.update { list ->
                listOf(review) + list.filterNot { it.id == docId }
            }
            upsertUserBookState(userId = user.uid, bookId = book.id, userRating = clampedRating)
            recalculateLocalBookStats(book.id)
            return@runCatching review
        }

        val docRef = firestore.collection(COL_REVIEWS).document(docId)
        val existing = docRef.get().await().toReview()
        val review = Review(
            id = docId,
            bookId = book.id,
            bookTitle = book.title,
            bookCoverUrl = book.coverUrl,
            userId = user.uid,
            userName = user.displayName,
            isGuestAuthor = user.isGuest,
            rating = clampedRating,
            body = cleanBody,
            likedBy = existing?.likedBy ?: emptyList(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        if (existing != null) {
            docRef.update(
                mapOf(
                    "rating" to clampedRating,
                    "body" to cleanBody,
                    "updatedAt" to now
                )
            ).await()
        } else {
            docRef.set(review.toMap()).await()
        }
        upsertUserBookState(userId = user.uid, bookId = book.id, userRating = clampedRating)
        recalculateFirestoreBookStats(firestore, book.id)
        review
    }

    suspend fun deleteReview(reviewId: String, bookId: String): Result<Unit> = runCatching {
        val firestore = db
        if (firestore == null) {
            localReviews.update { list -> list.filterNot { it.id == reviewId } }
            recalculateLocalBookStats(bookId)
        } else {
            firestore.collection(COL_REVIEWS).document(reviewId).delete().await()
            recalculateFirestoreBookStats(firestore, bookId)
        }
    }

    suspend fun toggleReviewLike(reviewId: String, userId: String): Result<Unit> = runCatching {
        val firestore = db
        if (firestore == null) {
            localReviews.update { list ->
                list.map { review ->
                    if (review.id != reviewId) review
                    else {
                        val updatedLikes = if (userId in review.likedBy) {
                            review.likedBy - userId
                        } else {
                            review.likedBy + userId
                        }
                        review.copy(likedBy = updatedLikes)
                    }
                }
            }
            return@runCatching
        }

        val docRef = firestore.collection(COL_REVIEWS).document(reviewId)
        val review = docRef.get().await().toReview() ?: return@runCatching
        val updatedLikes = if (userId in review.likedBy) {
            review.likedBy - userId
        } else {
            review.likedBy + userId
        }
        docRef.update("likedBy", updatedLikes).await()
    }

    suspend fun addQuote(
        book: Book,
        user: AuthUser,
        text: String,
        pageNumber: Int?
    ): Result<BookQuote> = runCatching {
        val id = UUID.randomUUID().toString()
        val quote = BookQuote(
            id = id,
            bookId = book.id,
            bookTitle = book.title,
            userId = user.uid,
            userName = user.displayName,
            text = text.trim(),
            pageNumber = pageNumber,
            createdAt = System.currentTimeMillis()
        )
        val firestore = db
        if (firestore == null) {
            localQuotes.update { listOf(quote) + it }
        } else {
            firestore.collection(COL_QUOTES).document(id).set(quote.toMap()).await()
        }
        quote
    }

    suspend fun deleteQuote(quoteId: String): Result<Unit> = runCatching {
        val firestore = db
        if (firestore == null) {
            localQuotes.update { list -> list.filterNot { it.id == quoteId } }
        } else {
            firestore.collection(COL_QUOTES).document(quoteId).delete().await()
        }
    }

    suspend fun seedStarterLibraryIfEmpty(ownerUid: String = "iqra-curated-library"): Result<Int> = runCatching {
        val firestore = db
        if (firestore == null) {
            if (localBooks.value.isEmpty()) {
                val starter = StarterLibrarySeeder.starterBooks().map {
                    it.copy(createdByUid = ownerUid, createdByName = "Iqra Library")
                }
                localBooks.value = starter
                return@runCatching starter.size
            }
            return@runCatching 0
        }

        val existing = firestore.collection(COL_BOOKS).limit(1).get().await()
        if (!existing.isEmpty) return@runCatching 0
        forceSeedStarterLibrary(ownerUid).getOrThrow()
    }

    suspend fun forceSeedStarterLibrary(ownerUid: String = "iqra-curated-library"): Result<Int> = runCatching {
        val starter = StarterLibrarySeeder.starterBooks().map {
            it.copy(createdByUid = ownerUid, createdByName = "Iqra Library")
        }
        val firestore = db
        if (firestore == null) {
            val existingIds = localBooks.value.map { it.id }.toSet()
            val toAdd = starter.filterNot { it.id in existingIds }
            localBooks.update { toAdd + it }
            return@runCatching toAdd.size
        }

        for (chunk in starter.chunked(50)) {
            val batch = firestore.batch()
            for (book in chunk) {
                val ref = firestore.collection(COL_BOOKS).document(book.id)
                batch.set(ref, book.toMap(), SetOptions.merge())
            }
            batch.commit().await()
        }
        starter.size
    }

    suspend fun syncStarterCatalogV2(ownerUid: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
        val starter = StarterLibrarySeeder.starterBooks()
        val firestore = db
        if (firestore == null) {
            val synced = starter.map {
                it.copy(createdByUid = ownerUid, createdByName = "Iqra Library")
            }
            localBooks.update { current ->
                val nonStarter = current.filterNot { it.id.startsWith("starter_") }
                synced + nonStarter
            }
            return@runCatching synced.size
        }

        val existingIds = firestore.collection(COL_BOOKS).get().await()
            .documents
            .map { it.id }
            .toSet()
        val now = System.currentTimeMillis()

        for (chunk in starter.chunked(50)) {
            val batch = firestore.batch()
            for (book in chunk) {
                val ref = firestore.collection(COL_BOOKS).document(book.id)
                if (book.id in existingIds) {
                    batch.update(
                        ref,
                        mapOf(
                            "title" to book.title,
                            "author" to book.author,
                            "year" to book.year,
                            "genre" to book.genre,
                            "coverUrl" to book.coverUrl,
                            "synopsis" to book.synopsis,
                            "pageCount" to book.pageCount,
                            "avgRating" to book.avgRating,
                            "languageTag" to book.languageTag,
                            "updatedAt" to now
                        )
                    )
                } else {
                    batch.set(
                        ref,
                        book.copy(
                            createdByUid = ownerUid,
                            createdByName = "Iqra Library"
                        ).toMap()
                    )
                }
            }
            batch.commit().await()
        }
        starter.size
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
        if (userId.isBlank()) return@runCatching
        val firestore = db
        if (firestore == null) {
            val affectedBookIds = buildSet {
                localReviews.value.filter { it.userId == userId }.forEach { add(it.bookId) }
                localUserStates.value.filter { it.userId == userId }.forEach { add(it.bookId) }
            }
            localReviews.update { list -> list.filterNot { it.userId == userId } }
            localUserStates.update { list -> list.filterNot { it.userId == userId } }
            localQuotes.update { list -> list.filterNot { it.userId == userId } }
            affectedBookIds.forEach { recalculateLocalBookStats(it) }
            return@runCatching
        }

        val reviewsSnap = firestore.collection(COL_REVIEWS)
            .whereEqualTo("userId", userId)
            .get()
            .await()
        val statesSnap = firestore.collection(COL_USER_STATES)
            .whereEqualTo("userId", userId)
            .get()
            .await()
        val quotesSnap = firestore.collection(COL_QUOTES)
            .whereEqualTo("userId", userId)
            .get()
            .await()

        val affectedBookIds = buildSet {
            reviewsSnap.documents.mapNotNull { it.getString("bookId") }
                .filter { it.isNotBlank() }
                .forEach { add(it) }
            statesSnap.documents.mapNotNull { it.getString("bookId") }
                .filter { it.isNotBlank() }
                .forEach { add(it) }
        }

        val docRefsToDelete = (reviewsSnap.documents + statesSnap.documents + quotesSnap.documents)
            .map { it.reference }

        for (chunk in docRefsToDelete.chunked(400)) {
            val batch = firestore.batch()
            for (ref in chunk) {
                batch.delete(ref)
            }
            batch.commit().await()
        }

        for (bookId in affectedBookIds) {
            runCatching { recalculateFirestoreBookStats(firestore, bookId) }
        }
        }
    }

    private fun recalculateLocalBookStats(bookId: String) {
        val stateRatings = localUserStates.value
            .filter { it.bookId == bookId && it.userRating != null }
            .associate { it.userId to it.userRating!! }
        val reviewRatings = localReviews.value
            .filter { it.bookId == bookId && it.rating in 1..10 }
            .associate { it.userId to it.rating }

        val mergedRatings = (reviewRatings + stateRatings).values.toList()
        val reviewCount = localReviews.value.count { it.bookId == bookId }
        val avg = RatingAnalytics.computeAverage(mergedRatings)

        localBooks.update { list ->
            list.map { book ->
                if (book.id == bookId) {
                    book.copy(
                        avgRating = if (mergedRatings.isNotEmpty()) avg else book.avgRating,
                        ratingCount = mergedRatings.size,
                        reviewCount = reviewCount,
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    book
                }
            }
        }
    }

    private suspend fun recalculateFirestoreBookStats(firestore: FirebaseFirestore, bookId: String) =
        withContext(Dispatchers.IO) {
        val statesSnap = firestore.collection(COL_USER_STATES)
            .whereEqualTo("bookId", bookId)
            .get()
            .await()
        val reviewsSnap = firestore.collection(COL_REVIEWS)
            .whereEqualTo("bookId", bookId)
            .get()
            .await()

        val stateRatings = statesSnap.documents
            .mapNotNull { it.toUserBookState() }
            .filter { it.userRating != null }
            .associate { it.userId to it.userRating!! }

        val reviews = reviewsSnap.documents.mapNotNull { it.toReview() }
        val reviewRatings = reviews
            .filter { it.rating in 1..10 }
            .associate { it.userId to it.rating }

        val mergedRatings = (reviewRatings + stateRatings).values.toList()
        val avg = RatingAnalytics.computeAverage(mergedRatings)

        firestore.collection(COL_BOOKS).document(bookId).update(
            mapOf(
                "avgRating" to avg,
                "ratingCount" to mergedRatings.size,
                "reviewCount" to reviews.size,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    // Serialization helpers
    private fun Book.toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "author" to author,
        "year" to year,
        "genre" to genre,
        "coverUrl" to coverUrl,
        "synopsis" to synopsis,
        "pageCount" to pageCount,
        "avgRating" to avgRating,
        "ratingCount" to ratingCount,
        "reviewCount" to reviewCount,
        "languageTag" to languageTag,
        "createdByUid" to createdByUid,
        "createdByName" to createdByName,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    )

    private fun DocumentSnapshot.toBook(): Book? {
        if (!exists()) return null
        return Book(
            id = getString("id") ?: id,
            title = getString("title").orEmpty(),
            author = getString("author").orEmpty(),
            year = (getLong("year") ?: 0L).toInt(),
            genre = getString("genre").orEmpty(),
            coverUrl = getString("coverUrl").orEmpty(),
            synopsis = getString("synopsis").orEmpty(),
            pageCount = (getLong("pageCount") ?: 0L).toInt(),
            avgRating = getDouble("avgRating") ?: 0.0,
            ratingCount = (getLong("ratingCount") ?: 0L).toInt(),
            reviewCount = (getLong("reviewCount") ?: 0L).toInt(),
            languageTag = getString("languageTag") ?: "EN",
            createdByUid = getString("createdByUid").orEmpty(),
            createdByName = getString("createdByName").orEmpty(),
            createdAt = getLong("createdAt") ?: 0L,
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    private fun Review.toMap(): Map<String, Any> = mapOf(
        "bookId" to bookId,
        "bookTitle" to bookTitle,
        "bookCoverUrl" to bookCoverUrl,
        "userId" to userId,
        "userName" to userName,
        "isGuestAuthor" to isGuestAuthor,
        "rating" to rating,
        "body" to body,
        "likedBy" to likedBy,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    )

    private fun DocumentSnapshot.toReview(): Review? {
        if (!exists()) return null
        @Suppress("UNCHECKED_CAST")
        val likes = (get("likedBy") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return Review(
            id = getString("id") ?: id,
            bookId = getString("bookId").orEmpty(),
            bookTitle = getString("bookTitle").orEmpty(),
            bookCoverUrl = getString("bookCoverUrl").orEmpty(),
            userId = getString("userId").orEmpty(),
            userName = getString("userName").orEmpty(),
            isGuestAuthor = getBoolean("isGuestAuthor") ?: false,
            rating = (getLong("rating") ?: 0L).toInt(),
            body = getString("body").orEmpty(),
            likedBy = likes,
            createdAt = getLong("createdAt") ?: 0L,
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    private fun UserBookState.toMap(): Map<String, Any?> = mapOf(
        "userId" to userId,
        "bookId" to bookId,
        "isFavorite" to isFavorite,
        "shelf" to shelf.name,
        "userRating" to userRating,
        "updatedAt" to updatedAt
    )

    private fun DocumentSnapshot.toUserBookState(): UserBookState? {
        if (!exists()) return null
        return UserBookState(
            id = getString("id") ?: id,
            userId = getString("userId").orEmpty(),
            bookId = getString("bookId").orEmpty(),
            isFavorite = getBoolean("isFavorite") ?: false,
            shelf = ReadingShelf.fromString(getString("shelf")),
            userRating = getLong("userRating")?.toInt(),
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    private fun BookQuote.toMap(): Map<String, Any> = mapOf(
        "bookId" to bookId,
        "bookTitle" to bookTitle,
        "userId" to userId,
        "userName" to userName,
        "text" to text,
        "pageNumber" to (pageNumber ?: 0),
        "createdAt" to createdAt
    )

    private fun DocumentSnapshot.toBookQuote(): BookQuote? {
        if (!exists()) return null
        return BookQuote(
            id = getString("id") ?: id,
            bookId = getString("bookId").orEmpty(),
            bookTitle = getString("bookTitle").orEmpty(),
            userId = getString("userId").orEmpty(),
            userName = getString("userName").orEmpty(),
            text = getString("text").orEmpty(),
            pageNumber = getLong("pageNumber")?.toInt(),
            createdAt = getLong("createdAt") ?: 0L
        )
    }
}
