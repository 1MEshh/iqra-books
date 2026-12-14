package com.iqra.books.ui.screens.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iqra.books.data.model.ReadingShelf
import com.iqra.books.ui.components.BookPosterCard
import com.iqra.books.ui.components.EmptyStateCard
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens
import com.iqra.books.viewmodel.IqraUiState

private enum class LibraryTab {
    FAVORITES,
    READING,
    WANT_TO_READ,
    COMPLETED,
}

@Composable
fun LibraryScreen(
    uiState: IqraUiState,
    onBookClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.FAVORITES) }

    val stateByBookId = remember(uiState.userBookStates) {
        uiState.userBookStates.associateBy { it.bookId }
    }

    val favoritesBooks = remember(uiState.books, stateByBookId) {
        uiState.books.filter { stateByBookId[it.id]?.isFavorite == true }
    }
    val readingBooks = remember(uiState.books, stateByBookId) {
        uiState.books.filter { stateByBookId[it.id]?.shelf == ReadingShelf.READING }
    }
    val wantToReadBooks = remember(uiState.books, stateByBookId) {
        uiState.books.filter { stateByBookId[it.id]?.shelf == ReadingShelf.WANT_TO_READ }
    }
    val completedBooks = remember(uiState.books, stateByBookId) {
        uiState.books.filter { stateByBookId[it.id]?.shelf == ReadingShelf.COMPLETED }
    }

    val activeBooks = when (selectedTab) {
        LibraryTab.FAVORITES -> favoritesBooks
        LibraryTab.READING -> readingBooks
        LibraryTab.WANT_TO_READ -> wantToReadBooks
        LibraryTab.COMPLETED -> completedBooks
    }

    val tabs = listOf(
        Triple(LibraryTab.FAVORITES, strings.shelfTabFavorites, favoritesBooks.size),
        Triple(LibraryTab.READING, strings.shelfTabReading, readingBooks.size),
        Triple(LibraryTab.WANT_TO_READ, strings.shelfTabWantToRead, wantToReadBooks.size),
        Triple(LibraryTab.COMPLETED, strings.shelfTabFinished, completedBooks.size),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Text(
            text = strings.myLibraryTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        // Shelf Tabs with live badge counts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEach { (tab, label, count) ->
                val isSelected = selectedTab == tab
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.surface,
                    animationSpec = tween(MotionTokens.FastDurationMs),
                    label = "libTabBg_${tab.name}",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                    animationSpec = tween(MotionTokens.FastDurationMs),
                    label = "libTabText_${tab.name}",
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .border(
                            1.dp,
                            if (isSelected) colors.accent else colors.border,
                            RoundedCornerShape(999.dp),
                        )
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isSelected) colors.onAccent.copy(alpha = 0.18f)
                                else colors.surfaceElevated,
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = textColor,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activeBooks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.AutoStories,
                    title = strings.emptyLibraryTitle,
                    subtitle = strings.emptyLibrarySubtitle,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = 112.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(activeBooks, key = { it.id }) { book ->
                    val isFav = stateByBookId[book.id]?.isFavorite == true
                    BookPosterCard(
                        title = book.title,
                        author = book.author,
                        coverUrl = book.coverUrl,
                        avgRating = book.avgRating.takeIf { it > 0.0 },
                        isFavorite = isFav,
                        onClick = { onBookClick(book.id) },
                    )
                }
            }
        }
    }
}
