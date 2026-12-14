package com.iqra.books.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.iqra.books.data.model.AppLanguage
import com.iqra.books.data.model.GridDensity
import com.iqra.books.ui.components.IqraTab
import com.iqra.books.ui.components.LiquidGlassNavBar
import com.iqra.books.ui.screens.auth.AuthScreen
import com.iqra.books.ui.screens.bookdetail.BookDetailScreen
import com.iqra.books.ui.screens.bookform.BookFormScreen
import com.iqra.books.ui.screens.discover.DiscoverScreen
import com.iqra.books.ui.screens.library.LibraryScreen
import com.iqra.books.ui.screens.profile.ProfileScreen
import com.iqra.books.ui.screens.reviews.ReviewsFeedScreen
import com.iqra.books.ui.screens.settings.SettingsScreen
import com.iqra.books.ui.theme.IqraTheme
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.viewmodel.IqraEvent
import com.iqra.books.viewmodel.IqraViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val AUTH = "auth"
    const val DISCOVER = "discover"
    const val LIBRARY = "library"
    const val REVIEWS = "reviews"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val BOOK_DETAIL = "book_detail/{bookId}"
    const val BOOK_FORM_NEW = "book_form"
    const val BOOK_FORM_EDIT = "book_form/{bookId}"

    fun bookDetail(bookId: String) = "book_detail/$bookId"
    fun bookFormEdit(bookId: String) = "book_form/$bookId"
}

@Composable
fun IqraApp(viewModel: IqraViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isArabic = uiState.preferences.language == AppLanguage.AR

    IqraTheme(themeMode = uiState.preferences.themeMode, isArabic = isArabic) {
        val colors = LocalIqraColors.current
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val hazeState = remember { HazeState() }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val selectedTab = when (currentRoute) {
            Routes.DISCOVER -> IqraTab.DISCOVER
            Routes.LIBRARY -> IqraTab.LIBRARY
            Routes.REVIEWS -> IqraTab.REVIEWS
            Routes.PROFILE -> IqraTab.PROFILE
            else -> null
        }

        // Collect one-shot UI events on Main.immediate
        LaunchedEffect(viewModel) {
            withContext(Dispatchers.Main.immediate) {
                viewModel.events.collect { event ->
                    when (event) {
                        is IqraEvent.ShowSnackbar -> {
                            snackbarHostState.showSnackbar(event.message)
                        }
                        IqraEvent.AuthSuccess, IqraEvent.NavigateToDiscover -> {
                            navController.navigate(Routes.DISCOVER) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                        IqraEvent.NavigateBack -> {
                            navController.popBackStack()
                        }
                    }
                }
            }
        }

        // Redirect cleanly to Auth if signed out
        LaunchedEffect(uiState.authUser) {
            if (uiState.authUser == null && currentRoute != null && currentRoute != Routes.AUTH) {
                navController.navigate(Routes.AUTH) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        val startDestination = if (uiState.authUser != null) Routes.DISCOVER else Routes.AUTH

        Scaffold(
            containerColor = colors.canvas,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = if (selectedTab != null) 88.dp else 16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.textPrimary,
                        actionColor = colors.accent
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = hazeState)
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    composable(Routes.AUTH) {
                        AuthScreen(
                            isAuthLoading = uiState.isAuthLoading,
                            isArabic = isArabic,
                            onSignIn = viewModel::signInWithEmail,
                            onSignUp = viewModel::signUpWithEmail,
                            onGuestSignIn = viewModel::signInAsGuest,
                            onToggleLanguage = {
                                val next = if (isArabic) AppLanguage.EN else AppLanguage.AR
                                viewModel.setLanguage(next)
                            }
                        )
                    }

                    composable(Routes.DISCOVER) {
                        DiscoverScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onGenreSelected = viewModel::selectGenre,
                            onToggleGridDensity = {
                                val next = if (uiState.preferences.gridDensity == GridDensity.POSTER) {
                                    GridDensity.COMPACT
                                } else {
                                    GridDensity.POSTER
                                }
                                viewModel.setGridDensity(next)
                            },
                            onBookClick = { bookId ->
                                navController.navigate(Routes.bookDetail(bookId))
                            },
                            onAddBook = {
                                navController.navigate(Routes.BOOK_FORM_NEW)
                            }
                        )
                    }

                    composable(Routes.LIBRARY) {
                        LibraryScreen(
                            uiState = uiState,
                            onBookClick = { bookId ->
                                navController.navigate(Routes.bookDetail(bookId))
                            }
                        )
                    }

                    composable(Routes.REVIEWS) {
                        ReviewsFeedScreen(
                            uiState = uiState,
                            onBookClick = { bookId ->
                                navController.navigate(Routes.bookDetail(bookId))
                            },
                            onToggleReviewLike = viewModel::toggleReviewLike
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            uiState = uiState,
                            onBookClick = { bookId ->
                                navController.navigate(Routes.bookDetail(bookId))
                            },
                            onUpdateReadingGoal = viewModel::setAnnualReadingGoal,
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS)
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            preferences = uiState.preferences,
                            isGuest = uiState.authUser?.isGuest == true,
                            isDeletingAccount = uiState.isDeletingAccount,
                            requiresReauthForDelete = uiState.requiresReauthForDelete,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetLanguage = viewModel::setLanguage,
                            onSetDefaultSort = viewModel::setDefaultSort,
                            onSetGridDensity = viewModel::setGridDensity,
                            onSeedStarterBooks = viewModel::seedStarterBooks,
                            onSignOut = viewModel::signOut,
                            onDeleteAccount = viewModel::deleteAccountAndAllData,
                            onDismissReauthPrompt = viewModel::dismissReauthPrompt,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.BOOK_DETAIL,
                        arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                    ) { entry ->
                        val bookId = entry.arguments?.getString("bookId").orEmpty()
                        val book = uiState.books.find { it.id == bookId }
                        if (book != null) {
                            val uid = uiState.authUser?.uid.orEmpty()
                            val userState = uiState.userBookStates.find {
                                it.bookId == bookId && it.userId == uid
                            }
                            val bookReviews = uiState.reviews.filter { it.bookId == bookId }
                            val bookQuotes = uiState.quotes.filter { it.bookId == bookId }
                            val bookRatings = uiState.userBookStates
                                .filter { it.bookId == bookId }
                                .mapNotNull { it.userRating }

                            BookDetailScreen(
                                book = book,
                                currentUserId = uid,
                                userBookState = userState,
                                bookReviews = bookReviews,
                                bookQuotes = bookQuotes,
                                bookRatings = bookRatings,
                                onBack = { navController.popBackStack() },
                                onEditBook = { id ->
                                    navController.navigate(Routes.bookFormEdit(id))
                                },
                                onDeleteBook = viewModel::deleteBook,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSelectShelf = viewModel::setReadingShelf,
                                onRateBook = viewModel::rateBook,
                                onSubmitReview = { reviewedBook, rating, body, _ ->
                                    viewModel.submitReview(reviewedBook, rating, body)
                                },
                                onDeleteReview = viewModel::deleteReview,
                                onToggleReviewLike = viewModel::toggleReviewLike,
                                onAddQuote = viewModel::addQuote,
                                onDeleteQuote = viewModel::deleteQuote
                            )
                        }
                    }

                    composable(Routes.BOOK_FORM_NEW) {
                        BookFormScreen(
                            existingBook = null,
                            searchResults = uiState.searchResults,
                            isSearchingApi = uiState.isSearchingApi,
                            onSearchExternalBooks = viewModel::searchExternalBooks,
                            onClearExternalSearch = viewModel::clearExternalSearch,
                            onSaveBook = { _, title, author, yearText, genre, coverUrl, synopsis, pageCountText, languageTag ->
                                viewModel.addBook(title, author, yearText, genre, coverUrl, synopsis, pageCountText, languageTag)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.BOOK_FORM_EDIT,
                        arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                    ) { entry ->
                        val bookId = entry.arguments?.getString("bookId").orEmpty()
                        val existing = uiState.books.find { it.id == bookId }
                        BookFormScreen(
                            existingBook = existing,
                            searchResults = uiState.searchResults,
                            isSearchingApi = uiState.isSearchingApi,
                            onSearchExternalBooks = viewModel::searchExternalBooks,
                            onClearExternalSearch = viewModel::clearExternalSearch,
                            onSaveBook = { _, title, author, yearText, genre, coverUrl, synopsis, pageCountText, languageTag ->
                                if (existing != null) {
                                    viewModel.updateBook(existing, title, author, yearText, genre, coverUrl, synopsis, pageCountText, languageTag)
                                } else {
                                    viewModel.addBook(title, author, yearText, genre, coverUrl, synopsis, pageCountText, languageTag)
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                // Floating Apple Liquid Glass Navigation Bar on top-level tabs
                AnimatedVisibility(
                    visible = selectedTab != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    if (selectedTab != null) {
                        LiquidGlassNavBar(
                            selectedTab = selectedTab,
                            hazeState = hazeState,
                            onSelectTab = { tab ->
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
