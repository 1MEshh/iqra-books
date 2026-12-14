package com.iqra.books.viewmodel

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iqra.books.data.local.UserPreferencesRepository
import com.iqra.books.data.model.AppLanguage
import com.iqra.books.data.model.AuthUser
import com.iqra.books.data.model.Book
import com.iqra.books.data.model.BookQuote
import com.iqra.books.data.model.BookSearchResult
import com.iqra.books.data.model.BookSortOrder
import com.iqra.books.data.model.BookValidator
import com.iqra.books.data.model.GridDensity
import com.iqra.books.data.model.QuoteValidator
import com.iqra.books.data.model.ReadingShelf
import com.iqra.books.data.model.Review
import com.iqra.books.data.model.ReviewValidator
import com.iqra.books.data.model.ThemeMode
import com.iqra.books.data.model.UserBookState
import com.iqra.books.data.model.UserPreferences
import com.iqra.books.data.remote.AuthRepository
import com.iqra.books.data.remote.BookSearchService
import com.iqra.books.data.remote.FirestoreBookRepository
import com.iqra.books.data.remote.RecentLoginRequiredException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class IqraUiState(
    val authUser: AuthUser? = null,
    val isFirebaseConfigured: Boolean = false,
    val books: List<Book> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val userBookStates: List<UserBookState> = emptyList(),
    val quotes: List<BookQuote> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val searchQuery: String = "",
    val selectedGenre: String = "All",
    val searchResults: List<BookSearchResult> = emptyList(),
    val isSearchingApi: Boolean = false,
    val isLoading: Boolean = true,
    val isAuthLoading: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val requiresReauthForDelete: Boolean = false
)

sealed interface IqraEvent {
    data class ShowSnackbar(val message: String) : IqraEvent
    data object NavigateToDiscover : IqraEvent
    data object NavigateBack : IqraEvent
    data object AuthSuccess : IqraEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class IqraViewModel(
    private val authRepository: AuthRepository,
    private val bookRepository: FirestoreBookRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedGenre = MutableStateFlow("All")
    private val _searchResults = MutableStateFlow<List<BookSearchResult>>(emptyList())
    private val _isSearchingApi = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _isAuthLoading = MutableStateFlow(false)
    private val _isDeletingAccount = MutableStateFlow(false)
    private val _requiresReauthForDelete = MutableStateFlow(false)

    private val _events = Channel<IqraEvent>(Channel.BUFFERED)
    val events: Flow<IqraEvent> = _events.receiveAsFlow()

    private var apiSearchJob: Job? = null

    private val userBookStatesFlow: Flow<List<UserBookState>> =
        authRepository.currentUserFlow.flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else bookRepository.observeUserBookStates(user.uid)
        }

    private data class CoreDataBundle(
        val authUser: AuthUser?,
        val books: List<Book>,
        val reviews: List<Review>,
        val userStates: List<UserBookState>,
        val quotes: List<BookQuote>
    )

    private data class UiControlBundle(
        val preferences: UserPreferences,
        val searchQuery: String,
        val selectedGenre: String,
        val searchResults: List<BookSearchResult>,
        val isSearchingApi: Boolean
    )

    private data class StatusBundle(
        val isLoading: Boolean,
        val isAuthLoading: Boolean,
        val isDeletingAccount: Boolean,
        val requiresReauthForDelete: Boolean
    )

    private val coreDataFlow: Flow<CoreDataBundle> =
        authRepository.currentUserFlow.flatMapLatest { authUser ->
            if (authUser == null) {
                flowOf(
                    CoreDataBundle(
                        authUser = null,
                        books = emptyList(),
                        reviews = emptyList(),
                        userStates = emptyList(),
                        quotes = emptyList()
                    )
                )
            } else {
                combine(
                    bookRepository.observeBooks(),
                    bookRepository.observeReviews(),
                    bookRepository.observeUserBookStates(authUser.uid),
                    bookRepository.observeQuotes()
                ) { books, reviews, userStates, quotes ->
                    CoreDataBundle(authUser, books, reviews, userStates, quotes)
                }
            }
        }

    private val uiControlFlow = combine(
        preferencesRepository.preferencesFlow,
        _searchQuery,
        _selectedGenre,
        _searchResults,
        _isSearchingApi
    ) { prefs, query, genre, results, searching ->
        UiControlBundle(prefs, query, genre, results, searching)
    }

    private val statusFlow = combine(
        _isLoading,
        _isAuthLoading,
        _isDeletingAccount,
        _requiresReauthForDelete
    ) { isLoading, isAuthLoading, isDeletingAccount, requiresReauthForDelete ->
        StatusBundle(isLoading, isAuthLoading, isDeletingAccount, requiresReauthForDelete)
    }

    val uiState: StateFlow<IqraUiState> = combine(
        coreDataFlow,
        uiControlFlow,
        statusFlow
    ) { core, controls, status ->
        IqraUiState(
            authUser = core.authUser,
            isFirebaseConfigured = authRepository.isFirebaseConfigured,
            books = core.books,
            reviews = core.reviews,
            userBookStates = core.userStates,
            quotes = core.quotes,
            preferences = controls.preferences,
            searchQuery = controls.searchQuery,
            selectedGenre = controls.selectedGenre,
            searchResults = controls.searchResults,
            isSearchingApi = controls.isSearchingApi,
            isLoading = status.isLoading,
            isAuthLoading = status.isAuthLoading,
            isDeletingAccount = status.isDeletingAccount,
            requiresReauthForDelete = status.requiresReauthForDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = IqraUiState(isFirebaseConfigured = authRepository.isFirebaseConfigured)
    )

    init {
        viewModelScope.launch {
            authRepository.currentUserFlow.collect { user ->
                if (user != null) {
                    val ver = preferencesRepository.getCatalogVersion()
                    if (ver < 2) {
                        bookRepository.syncStarterCatalogV2(user.uid)
                            .onSuccess {
                                preferencesRepository.setCatalogVersion(2)
                            }
                    } else {
                        bookRepository.seedStarterLibraryIfEmpty(user.uid)
                    }
                }
            }
        }
    }

    // --- Authentication ---

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            authRepository.signInWithEmail(email, password)
                .onSuccess {
                    _events.send(IqraEvent.AuthSuccess)
                    _events.send(IqraEvent.NavigateToDiscover)
                }
                .onFailure { error ->
                    _events.send(IqraEvent.ShowSnackbar(error.message ?: "Sign-in failed."))
                }
            _isAuthLoading.value = false
        }
    }

    fun signUpWithEmail(name: String, email: String, password: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            authRepository.signUpWithEmail(name, email, password)
                .onSuccess {
                    _events.send(IqraEvent.AuthSuccess)
                    _events.send(IqraEvent.NavigateToDiscover)
                }
                .onFailure { error ->
                    _events.send(IqraEvent.ShowSnackbar(error.message ?: "Sign-up failed."))
                }
            _isAuthLoading.value = false
        }
    }

    fun signInAsGuest() {
        viewModelScope.launch {
            _isAuthLoading.value = true
            authRepository.signInAsGuest()
                .onSuccess {
                    _events.send(IqraEvent.AuthSuccess)
                    _events.send(IqraEvent.NavigateToDiscover)
                }
                .onFailure { error ->
                    _events.send(IqraEvent.ShowSnackbar(error.message ?: "Guest sign-in failed."))
                }
            _isAuthLoading.value = false
        }
    }

    fun signOut() {
        authRepository.signOut()
        viewModelScope.launch {
            _events.send(IqraEvent.ShowSnackbar("Signed out."))
        }
    }

    fun deleteAccountAndAllData(reauthPassword: String? = null) {
        val user = authRepository.currentUserFlow.value ?: return
        val isArabic = uiState.value.preferences.language == AppLanguage.AR
        viewModelScope.launch {
            _isDeletingAccount.value = true
            try {
                // 1. Delete all user-owned Firestore documents while still authenticated
                val firestoreDeleteResult = bookRepository.deleteAllUserData(user.uid)
                if (firestoreDeleteResult.isFailure) {
                    val error = firestoreDeleteResult.exceptionOrNull()
                    _events.send(
                        IqraEvent.ShowSnackbar(
                            error?.message ?: if (isArabic) {
                                "تعذّر حذف بياناتك السحابية. يرجى المحاولة مرة أخرى."
                            } else {
                                "Failed to erase cloud data. Please try again."
                            }
                        )
                    )
                    return@launch
                }

                // 2. Delete Firebase Authentication account (with optional password re-auth)
                authRepository.deleteAccount(reauthPassword)
                    .onSuccess {
                        // 3. Wipe all local Jetpack DataStore preferences
                        preferencesRepository.clearAllPreferences()
                        _requiresReauthForDelete.value = false
                        _events.send(
                            IqraEvent.ShowSnackbar(
                                if (isArabic) {
                                    "تم حذف حسابك وجميع بياناتك نهائياً."
                                } else {
                                    "Account and all data permanently deleted."
                                }
                            )
                        )
                    }
                    .onFailure { error ->
                        if (error is RecentLoginRequiredException) {
                            _requiresReauthForDelete.value = true
                            _events.send(
                                IqraEvent.ShowSnackbar(
                                    if (isArabic) {
                                        "لأمان حسابك، يرجى إدخال كلمة المرور لتأكيد الحذف."
                                    } else {
                                        "For security, please enter your password to confirm account deletion."
                                    }
                                )
                            )
                        } else {
                            _events.send(
                                IqraEvent.ShowSnackbar(
                                    error.message ?: if (isArabic) {
                                        "تعذّر حذف الحساب. يرجى المحاولة مرة أخرى."
                                    } else {
                                        "Failed to delete account. Please try again."
                                    }
                                )
                            )
                        }
                    }
            } finally {
                _isDeletingAccount.value = false
            }
        }
    }

    fun dismissReauthPrompt() {
        _requiresReauthForDelete.value = false
    }

    // --- Search & Filtering ---

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun searchExternalBooks(query: String) {
        apiSearchJob?.cancel()
        val clean = query.trim()
        if (clean.length < 2) {
            _searchResults.value = emptyList()
            _isSearchingApi.value = false
            return
        }
        apiSearchJob = viewModelScope.launch {
            delay(250)
            _isSearchingApi.value = true
            val results = BookSearchService.searchBooks(clean)
            _searchResults.value = results
            _isSearchingApi.value = false
        }
    }

    fun clearExternalSearch() {
        apiSearchJob?.cancel()
        _searchResults.value = emptyList()
        _isSearchingApi.value = false
    }

    // --- Book CRUD ---

    fun addBook(
        title: String,
        author: String,
        yearText: String,
        genre: String,
        coverUrl: String,
        synopsis: String,
        pageCountText: String,
        languageTag: String = "EN"
    ) {
        val user = uiState.value.authUser ?: return
        val validation = BookValidator.validate(title, author, yearText, pageCountText, coverUrl)
        if (!validation.isValid) {
            viewModelScope.launch {
                _events.send(IqraEvent.ShowSnackbar(validation.errorMessage ?: "Invalid book data."))
            }
            return
        }
        viewModelScope.launch {
            val book = Book(
                title = title.trim(),
                author = author.trim(),
                year = validation.parsedYear,
                genre = genre.trim().ifBlank { "General" },
                coverUrl = coverUrl.trim(),
                synopsis = synopsis.trim(),
                pageCount = validation.parsedPageCount,
                languageTag = languageTag
            )
            bookRepository.addBook(book, user)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Book added to Iqra library."))
                    _events.send(IqraEvent.NavigateBack)
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to add book."))
                }
        }
    }

    fun updateBook(
        existing: Book,
        title: String,
        author: String,
        yearText: String,
        genre: String,
        coverUrl: String,
        synopsis: String,
        pageCountText: String,
        languageTag: String = existing.languageTag
    ) {
        val validation = BookValidator.validate(title, author, yearText, pageCountText, coverUrl)
        if (!validation.isValid) {
            viewModelScope.launch {
                _events.send(IqraEvent.ShowSnackbar(validation.errorMessage ?: "Invalid book data."))
            }
            return
        }
        viewModelScope.launch {
            val updated = existing.copy(
                title = title.trim(),
                author = author.trim(),
                year = validation.parsedYear,
                genre = genre.trim().ifBlank { "General" },
                coverUrl = coverUrl.trim(),
                synopsis = synopsis.trim(),
                pageCount = validation.parsedPageCount,
                languageTag = languageTag
            )
            bookRepository.updateBook(updated)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Book updated."))
                    _events.send(IqraEvent.NavigateBack)
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to update book."))
                }
        }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            bookRepository.deleteBook(bookId)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Book deleted."))
                    _events.send(IqraEvent.NavigateBack)
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to delete book."))
                }
        }
    }

    // --- User Book State (Rating 1..10, Favorite, Shelf) ---

    fun rateBook(bookId: String, rating: Int) {
        val user = uiState.value.authUser ?: return
        viewModelScope.launch {
            bookRepository.upsertUserBookState(
                userId = user.uid,
                bookId = bookId,
                userRating = rating.coerceIn(1, 10)
            ).onFailure {
                _events.send(IqraEvent.ShowSnackbar(it.message ?: "Could not save rating."))
            }
        }
    }

    fun toggleFavorite(bookId: String) {
        val user = uiState.value.authUser ?: return
        val current = uiState.value.userBookStates.firstOrNull { it.bookId == bookId }?.isFavorite ?: false
        viewModelScope.launch {
            bookRepository.upsertUserBookState(
                userId = user.uid,
                bookId = bookId,
                isFavorite = !current
            ).onFailure {
                _events.send(IqraEvent.ShowSnackbar(it.message ?: "Could not update favorite."))
            }
        }
    }

    fun setReadingShelf(bookId: String, shelf: ReadingShelf) {
        val user = uiState.value.authUser ?: return
        viewModelScope.launch {
            bookRepository.upsertUserBookState(
                userId = user.uid,
                bookId = bookId,
                shelf = shelf
            ).onFailure {
                _events.send(IqraEvent.ShowSnackbar(it.message ?: "Could not update shelf."))
            }
        }
    }

    // --- Reviews ---

    fun submitReview(book: Book, rating: Int?, body: String) {
        val user = uiState.value.authUser ?: return
        val error = ReviewValidator.validate(rating, body)
        if (error != null) {
            viewModelScope.launch { _events.send(IqraEvent.ShowSnackbar(error)) }
            return
        }
        viewModelScope.launch {
            bookRepository.upsertReview(book, user, rating!!, body)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Review published."))
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to publish review."))
                }
        }
    }

    fun deleteReview(reviewId: String, bookId: String) {
        viewModelScope.launch {
            bookRepository.deleteReview(reviewId, bookId)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Review deleted."))
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to delete review."))
                }
        }
    }

    fun toggleReviewLike(reviewId: String) {
        val user = uiState.value.authUser ?: return
        viewModelScope.launch {
            bookRepository.toggleReviewLike(reviewId, user.uid)
        }
    }

    // --- Quotes ---

    fun addQuote(book: Book, text: String, pageText: String) {
        val user = uiState.value.authUser ?: return
        val error = QuoteValidator.validate(text, pageText)
        if (error != null) {
            viewModelScope.launch { _events.send(IqraEvent.ShowSnackbar(error)) }
            return
        }
        viewModelScope.launch {
            val page = pageText.trim().toIntOrNull()
            bookRepository.addQuote(book, user, text, page)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Quote saved."))
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to save quote."))
                }
        }
    }

    fun deleteQuote(quoteId: String) {
        viewModelScope.launch {
            bookRepository.deleteQuote(quoteId)
                .onSuccess {
                    _events.send(IqraEvent.ShowSnackbar("Quote removed."))
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Failed to remove quote."))
                }
        }
    }

    // --- Preferences (Jetpack DataStore) ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setDefaultSort(sortOrder: BookSortOrder) {
        viewModelScope.launch { preferencesRepository.setDefaultSort(sortOrder) }
    }

    fun setGridDensity(density: GridDensity) {
        viewModelScope.launch { preferencesRepository.setGridDensity(density) }
    }

    fun setAnnualReadingGoal(goal: Int) {
        viewModelScope.launch { preferencesRepository.setAnnualReadingGoal(goal) }
    }

    // --- Starter Library ---

    fun seedStarterBooks() {
        viewModelScope.launch {
            val ownerUid = authRepository.currentUserFlow.value?.uid ?: "iqra-curated-library"
            bookRepository.forceSeedStarterLibrary(ownerUid)
                .onSuccess { count ->
                    _events.send(IqraEvent.ShowSnackbar("Synced $count curated books."))
                }
                .onFailure {
                    _events.send(IqraEvent.ShowSnackbar(it.message ?: "Could not seed starter books."))
                }
        }
    }
}

class IqraViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(IqraViewModel::class.java)) {
            return IqraViewModel(
                authRepository = AuthRepository(),
                bookRepository = FirestoreBookRepository(),
                preferencesRepository = UserPreferencesRepository(context.applicationContext)
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
