package com.iqra.books.ui.screens.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Scale
import com.iqra.books.data.model.AppLanguage
import com.iqra.books.data.model.Book
import com.iqra.books.data.model.BookSortOrder
import com.iqra.books.data.model.GridDensity
import com.iqra.books.ui.components.BookPosterCard
import com.iqra.books.ui.components.EmptyStateCard
import com.iqra.books.ui.components.FirebaseSetupBanner
import com.iqra.books.ui.components.IqraLogoMark
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.i18n.localizeGenre
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.viewmodel.IqraUiState
import java.util.Locale

@Composable
fun DiscoverScreen(
    uiState: IqraUiState,
    onSearchQueryChange: (String) -> Unit,
    onGenreSelected: (String) -> Unit,
    onToggleGridDensity: () -> Unit,
    onBookClick: (String) -> Unit,
    onAddBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val isArabic = uiState.preferences.language == AppLanguage.AR

    val favoriteBookIds = remember(uiState.userBookStates) {
        uiState.userBookStates.filter { it.isFavorite }.mapTo(HashSet()) { it.bookId }
    }

    val genres = remember(uiState.books) {
        val dynamic = uiState.books
            .map { it.genre.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        listOf("All") + dynamic
    }

    val filteredBooks = remember(
        uiState.books,
        uiState.searchQuery,
        uiState.selectedGenre,
        uiState.preferences.defaultSort,
    ) {
        val query = uiState.searchQuery.trim()
        val filtered = uiState.books.filter { book ->
            val matchesGenre = uiState.selectedGenre == "All" ||
                book.genre.equals(uiState.selectedGenre, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                book.title.contains(query, ignoreCase = true) ||
                book.author.contains(query, ignoreCase = true) ||
                book.genre.contains(query, ignoreCase = true)
            matchesGenre && matchesQuery
        }
        when (uiState.preferences.defaultSort) {
            BookSortOrder.HIGHEST_RATED -> filtered.sortedByDescending { it.avgRating }
            BookSortOrder.NEWEST -> filtered.sortedByDescending { it.createdAt }
            BookSortOrder.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
            BookSortOrder.MOST_REVIEWED -> filtered.sortedByDescending { it.reviewCount }
        }
    }

    val featuredBook = remember(uiState.books) {
        uiState.books.maxByOrNull { it.avgRating }
    }

    val isPosterGrid = uiState.preferences.gridDensity == GridDensity.POSTER
    val showSpotlight = featuredBook != null &&
        uiState.searchQuery.isBlank() &&
        uiState.selectedGenre == "All"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        if (isPosterGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 112.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                    DiscoverHeaderSection(
                        uiState = uiState,
                        isArabic = isArabic,
                        isPosterGrid = true,
                        genres = genres,
                        featuredBook = if (showSpotlight) featuredBook else null,
                        catalogCount = filteredBooks.size,
                        onSearchQueryChange = onSearchQueryChange,
                        onGenreSelected = onGenreSelected,
                        onToggleGridDensity = onToggleGridDensity,
                        onBookClick = onBookClick,
                        onAddBook = onAddBook,
                    )
                }

                if (filteredBooks.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.MenuBook,
                            title = strings.noBooksFoundTitle,
                            subtitle = strings.noBooksFoundSubtitle,
                            actionLabel = strings.addBook,
                            onAction = onAddBook,
                        )
                    }
                } else {
                    items(
                        items = filteredBooks,
                        key = { it.id },
                        contentType = { "poster" },
                    ) { book ->
                        BookPosterCard(
                            title = book.title,
                            author = book.author,
                            coverUrl = book.coverUrl,
                            avgRating = if (book.avgRating > 0.0) book.avgRating else null,
                            isFavorite = favoriteBookIds.contains(book.id),
                            onClick = { onBookClick(book.id) },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                item(key = "header") {
                    DiscoverHeaderSection(
                        uiState = uiState,
                        isArabic = isArabic,
                        isPosterGrid = false,
                        genres = genres,
                        featuredBook = if (showSpotlight) featuredBook else null,
                        catalogCount = filteredBooks.size,
                        onSearchQueryChange = onSearchQueryChange,
                        onGenreSelected = onGenreSelected,
                        onToggleGridDensity = onToggleGridDensity,
                        onBookClick = onBookClick,
                        onAddBook = onAddBook,
                    )
                }

                if (filteredBooks.isEmpty()) {
                    item(key = "empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.MenuBook,
                            title = strings.noBooksFoundTitle,
                            subtitle = strings.noBooksFoundSubtitle,
                            actionLabel = strings.addBook,
                            onAction = onAddBook,
                        )
                    }
                } else {
                    items(
                        items = filteredBooks,
                        key = { it.id },
                        contentType = { "compact_row" },
                    ) { book ->
                        CompactEditorialBookRow(
                            book = book,
                            isArabic = isArabic,
                            isFavorite = favoriteBookIds.contains(book.id),
                            onClick = { onBookClick(book.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverHeaderSection(
    uiState: IqraUiState,
    isArabic: Boolean,
    isPosterGrid: Boolean,
    genres: List<String>,
    featuredBook: Book?,
    catalogCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onGenreSelected: (String) -> Unit,
    onToggleGridDensity: () -> Unit,
    onBookClick: (String) -> Unit,
    onAddBook: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Editorial Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IqraLogoMark(size = 38.dp)
                Column {
                    Text(
                        text = strings.brandDisplayTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.navDiscover,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        maxLines = 1,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Layout density toggle (Poster Grid vs Compact List)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onToggleGridDensity),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPosterGrid) {
                            Icons.Rounded.ViewAgenda
                        } else {
                            Icons.Rounded.GridView
                        },
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Liquid Glass + Add Book button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.glassTint)
                        .border(1.dp, colors.accent.copy(alpha = 0.65f), CircleShape)
                        .clickable(onClick = onAddBook),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.addBook,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Local preview banner when Firebase is not yet configured
        if (!uiState.isFirebaseConfigured) {
            FirebaseSetupBanner(isArabic = isArabic)
        }

        // Featured Spotlight Hero Card
        if (featuredBook != null) {
            FeaturedSpotlightCard(
                book = featuredBook,
                badgeLabel = strings.trendingNow,
                onClick = { onBookClick(featuredBook.id) },
            )
        }

        // Live Search Bar
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = strings.searchBooksHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.border,
                cursorColor = colors.accent,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        // Horizontal Scrollable Genre Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items = genres, key = { it }) { genre ->
                val selected = uiState.selectedGenre.equals(genre, ignoreCase = true)
                val label = localizeGenre(genre, isArabic)
                val chipShape = RoundedCornerShape(999.dp)

                Box(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(if (selected) colors.accent else colors.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (selected) colors.accent else colors.border,
                            shape = chipShape,
                        )
                        .clickable { onGenreSelected(genre) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) colors.onAccent else colors.textSecondary,
                    )
                }
            }
        }

        // Catalog section header with count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.recentlyAdded,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Text(
                text = "$catalogCount ${strings.catalogCountLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun FeaturedSpotlightCard(
    book: Book,
    badgeLabel: String,
    onClick: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.accent.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick),
    ) {
        // Blurred editorial backdrop
        if (book.coverUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(book.coverUrl)
                    .size(180, 270)
                    .scale(Scale.FILL)
                    .crossfade(180)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(18.dp),
            )
        }

        // Rich atmospheric gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xE80B0D11),
                            Color(0xCC13161D),
                            Color(0x9913161D),
                        ),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Crisp 2:3 cover
            Box(
                modifier = Modifier
                    .height(142.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            ) {
                if (book.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(book.coverUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = book.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = badgeLabel.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = colors.accent,
                    maxLines = 1,
                )

                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF5F4F0),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA9B0BE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Gold /10 rating pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC14110B))
                        .border(1.dp, colors.accent.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", book.avgRating)} / 10",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFF5F4F0),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactEditorialBookRow(
    book: Book,
    isArabic: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 2:3 mini cover
        Box(
            modifier = Modifier
                .width(56.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
        ) {
            if (book.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(book.coverUrl)
                        .size(300, 450)
                        .scale(Scale.FILL)
                        .crossfade(180)
                        .build(),
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.Center),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Text(
                text = book.author,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (book.year > 0) {
                    Text(
                        text = book.year.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                    )
                }
                if (book.genre.isNotBlank()) {
                    Text(
                        text = "• ${localizeGenre(book.genre, isArabic)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (book.avgRating > 0.0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accentMuted)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", book.avgRating),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = book.reviewCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
