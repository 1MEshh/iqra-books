package com.iqra.books.ui.screens.bookdetail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.iqra.books.data.model.Book
import com.iqra.books.data.model.BookQuote
import com.iqra.books.data.model.QuoteValidator
import com.iqra.books.data.model.RatingAnalytics
import com.iqra.books.data.model.ReadingShelf
import com.iqra.books.data.model.Review
import com.iqra.books.data.model.ReviewValidator
import com.iqra.books.data.model.UserBookState
import com.iqra.books.ui.components.ConfirmDeleteDialog
import com.iqra.books.ui.components.EmptyStateCard
import com.iqra.books.ui.components.IqraTextField
import com.iqra.books.ui.components.RatingSelectorBar
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.i18n.localizeGenre
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    book: Book,
    currentUserId: String,
    userBookState: UserBookState?,
    bookReviews: List<Review>,
    bookQuotes: List<BookQuote>,
    bookRatings: List<Int>,
    onBack: () -> Unit,
    onEditBook: (String) -> Unit,
    onDeleteBook: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectShelf: (String, ReadingShelf) -> Unit,
    onRateBook: (String, Int) -> Unit,
    onSubmitReview: (Book, Int?, String, String?) -> Unit,
    onDeleteReview: (String, String) -> Unit,
    onToggleReviewLike: (String) -> Unit,
    onAddQuote: (Book, String, String) -> Unit,
    onDeleteQuote: (String) -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    val isFavorite = userBookState?.isFavorite == true
    val currentShelf = userBookState?.shelf ?: ReadingShelf.NONE
    val userRating = userBookState?.userRating
    val myReview = remember(bookReviews, currentUserId) {
        bookReviews.firstOrNull { it.userId == currentUserId }
    }
    val histogram = remember(bookRatings) { RatingAnalytics.computeHistogram(bookRatings) }

    var showDeleteBookDialog by remember { mutableStateOf(false) }
    var quoteToDelete by remember { mutableStateOf<BookQuote?>(null) }
    var reviewToDelete by remember { mutableStateOf<Review?>(null) }
    var showAddQuoteDialog by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var editingReview by remember { mutableStateOf<Review?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp),
        ) {
            // Hero Header with Blurred Cover + Crisp 2:3 Poster
            item(key = "hero") {
                BookDetailHero(
                    book = book,
                    onBack = onBack,
                    onEdit = { onEditBook(book.id) },
                    onDelete = { showDeleteBookDialog = true },
                )
            }

            // Metadata & Stats
            item(key = "metadata") {
                BookMetadataSection(
                    book = book,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }

            // Favorite Heart + Reading Shelf Segmented Chips
            item(key = "actions") {
                BookShelfAndFavoriteSection(
                    isFavorite = isFavorite,
                    currentShelf = currentShelf,
                    onToggleFavorite = { onToggleFavorite(book.id) },
                    onSelectShelf = { shelf ->
                        val next = if (currentShelf == shelf) ReadingShelf.NONE else shelf
                        onSelectShelf(book.id, next)
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }

            // 1–10 Interactive Rating Selector
            item(key = "rating_selector") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.yourRatingOutOf10,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        if (userRating != null) {
                            Text(
                                text = "$userRating/10",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.accent,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    RatingSelectorBar(
                        selectedRating = userRating,
                        onSelectRating = { score -> onRateBook(book.id, score) },
                    )
                }
            }

            // Compact 1–10 Community Rating Distribution Chart
            item(key = "histogram") {
                CompactRatingHistogramCard(
                    histogram = histogram,
                    totalRatings = bookRatings.size,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }

            // Synopsis
            if (book.synopsis.isNotBlank()) {
                item(key = "synopsis") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = strings.synopsisHeading,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = book.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            // Favorite Quotes Section Header
            item(key = "quotes_header") {
                SectionHeaderRow(
                    title = strings.quotesSectionTitle,
                    actionLabel = "+ ${strings.addQuote}",
                    onAction = { showAddQuoteDialog = true },
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                )
            }

            if (bookQuotes.isEmpty()) {
                item(key = "quotes_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.FormatQuote,
                        title = strings.noQuotesYetTitle,
                        subtitle = strings.noQuotesYetSubtitle,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            } else {
                items(bookQuotes, key = { "quote_${it.id}" }) { quote ->
                    QuoteCard(
                        quote = quote,
                        canDelete = quote.userId == currentUserId,
                        onDelete = { quoteToDelete = quote },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                    )
                }
            }

            // Community Reviews Section Header
            item(key = "reviews_header") {
                SectionHeaderRow(
                    title = "${strings.reviewsSectionTitle} (${bookReviews.size})",
                    actionLabel = if (myReview != null) strings.editYourReview else "+ ${strings.writeReview}",
                    onAction = {
                        editingReview = myReview
                        showReviewSheet = true
                    },
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
                )
            }

            if (bookReviews.isEmpty()) {
                item(key = "reviews_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.RateReview,
                        title = strings.noReviewsYetTitle,
                        subtitle = strings.noReviewsYetSubtitle,
                        actionLabel = strings.writeReview,
                        onAction = {
                            editingReview = null
                            showReviewSheet = true
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            } else {
                items(bookReviews, key = { "review_${it.id}" }) { review ->
                    val isMine = review.userId == currentUserId
                    val isLiked = currentUserId in review.likedBy
                    BookReviewCard(
                        review = review,
                        isMine = isMine,
                        isLiked = isLiked,
                        onToggleLike = { onToggleReviewLike(review.id) },
                        onEdit = {
                            editingReview = review
                            showReviewSheet = true
                        },
                        onDelete = { reviewToDelete = review },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    // Delete Book Confirmation
    if (showDeleteBookDialog) {
        ConfirmDeleteDialog(
            title = strings.deleteBookConfirmTitle,
            message = strings.deleteBookConfirmMessage,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                showDeleteBookDialog = false
                onDeleteBook(book.id)
            },
            onDismiss = { showDeleteBookDialog = false },
        )
    }

    // Delete Quote Confirmation
    quoteToDelete?.let { quote ->
        ConfirmDeleteDialog(
            title = strings.deleteQuoteConfirmTitle,
            message = strings.deleteQuoteConfirmMessage,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteQuote(quote.id)
                quoteToDelete = null
            },
            onDismiss = { quoteToDelete = null },
        )
    }

    // Delete Review Confirmation
    reviewToDelete?.let { review ->
        ConfirmDeleteDialog(
            title = strings.deleteReviewConfirmTitle,
            message = strings.deleteReviewConfirmMessage,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteReview(review.id, book.id)
                reviewToDelete = null
            },
            onDismiss = { reviewToDelete = null },
        )
    }

    // Add Quote Modal Dialog
    if (showAddQuoteDialog) {
        AddQuoteDialog(
            onDismiss = { showAddQuoteDialog = false },
            onSave = { text, pageText ->
                onAddQuote(book, text, pageText)
                showAddQuoteDialog = false
            },
        )
    }

    // Write / Edit Review ModalBottomSheet
    if (showReviewSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftRating by remember(editingReview, userRating) {
            mutableStateOf(editingReview?.rating?.takeIf { it in 1..10 } ?: userRating)
        }
        var draftBody by remember(editingReview) {
            mutableStateOf(editingReview?.body.orEmpty())
        }
        var validationError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showReviewSheet = false },
            sheetState = sheetState,
            containerColor = colors.surfaceElevated,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = if (editingReview != null) strings.editYourReview else strings.reviewEditorTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.yourRatingOutOf10,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                RatingSelectorBar(
                    selectedRating = draftRating,
                    onSelectRating = {
                        draftRating = it
                        validationError = null
                    },
                )

                Spacer(modifier = Modifier.height(16.dp))

                IqraTextField(
                    value = draftBody,
                    onValueChange = {
                        draftBody = it
                        validationError = null
                    },
                    label = strings.reviewBodyLabel,
                    singleLine = false,
                    maxLines = 6,
                    error = validationError,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { showReviewSheet = false },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = strings.cancel, color = colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            val err = ReviewValidator.validate(draftRating, draftBody)
                            if (err != null) {
                                validationError = err
                            } else {
                                onSubmitReview(book, draftRating, draftBody.trim(), editingReview?.id)
                                showReviewSheet = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (editingReview != null) strings.updateReview else strings.publishReview,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BookDetailHero(
    book: Book,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp),
    ) {
        // Full-bleed blurred background cover
        if (book.coverUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(book.coverUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surfaceElevated),
            )
        }

        // Gradient scrim into canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.canvas.copy(alpha = 0.45f),
                            colors.canvas.copy(alpha = 0.78f),
                            colors.canvas,
                        ),
                    ),
                ),
        )

        // Top action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface.copy(alpha = 0.85f)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = colors.textPrimary,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface.copy(alpha = 0.85f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editBook,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface.copy(alpha = 0.85f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = strings.deleteBook,
                        tint = colors.danger,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Crisp 2:3 Cover Poster centered near bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .width(142.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceElevated)
                .border(1.5.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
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
            } else {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun BookMetadataSection(
    book: Book,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val isArabic = LocalLayoutDirection.current == LayoutDirection.Rtl

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = book.title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = book.author,
            style = MaterialTheme.typography.titleSmall,
            color = colors.accent,
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Metadata pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (book.year > 0) {
                MetaChip(text = book.year.toString())
            }
            if (book.genre.isNotBlank()) {
                MetaChip(text = localizeGenre(book.genre, isArabic))
            }
            if (book.pageCount > 0) {
                MetaChip(text = "${book.pageCount} ${strings.pagesUnit}")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Average rating & counts
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (book.avgRating > 0.0) {
                        "${String.format(Locale.US, "%.1f", book.avgRating)}/10"
                    } else {
                        "—/10"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.textPrimary,
                )
            }
            Text(text = "•", color = colors.textTertiary)
            Text(
                text = "${book.ratingCount} ${strings.communityRating}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
            )
            Text(text = "•", color = colors.textTertiary)
            Text(
                text = "${book.reviewCount} ${strings.navReviews}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    val colors = LocalIqraColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun BookShelfAndFavoriteSection(
    isFavorite: Boolean,
    currentShelf: ReadingShelf,
    onToggleFavorite: () -> Unit,
    onSelectShelf: (ReadingShelf) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Favorite button
        val favBg by animateColorAsState(
            targetValue = if (isFavorite) colors.danger.copy(alpha = 0.16f) else colors.surface,
            animationSpec = tween(MotionTokens.FastDurationMs),
            label = "favBg",
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(favBg)
                .border(
                    1.dp,
                    if (isFavorite) colors.danger.copy(alpha = 0.55f) else colors.border,
                    RoundedCornerShape(14.dp),
                )
                .clickable(onClick = onToggleFavorite)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = null,
                tint = if (isFavorite) colors.danger else colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
                style = MaterialTheme.typography.labelLarge,
                color = if (isFavorite) colors.danger else colors.textPrimary,
            )
        }

        // Reading Shelf Segmented Chips
        val shelves = listOf(
            ReadingShelf.WANT_TO_READ to strings.shelfTabWantToRead,
            ReadingShelf.READING to strings.shelfTabReading,
            ReadingShelf.COMPLETED to strings.shelfTabFinished,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            shelves.forEach { (shelf, label) ->
                val selected = currentShelf == shelf
                val chipBg by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.surface,
                    animationSpec = tween(MotionTokens.FastDurationMs),
                    label = "shelfBg_${shelf.name}",
                )
                val chipText by animateColorAsState(
                    targetValue = if (selected) colors.onAccent else colors.textSecondary,
                    animationSpec = tween(MotionTokens.FastDurationMs),
                    label = "shelfText_${shelf.name}",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(chipBg)
                        .border(1.dp, if (selected) colors.accent else colors.border, RoundedCornerShape(12.dp))
                        .clickable { onSelectShelf(shelf) }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = chipText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactRatingHistogramCard(
    histogram: List<Int>,
    totalRatings: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val maxCount = (histogram.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.ratingDistributionTitle,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            Text(
                text = "$totalRatings",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
        ) {
            val barCount = 10
            val spacing = 6.dp.toPx()
            val barWidth = (size.width - spacing * (barCount - 1)) / barCount
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            for (i in 0 until barCount) {
                val count = histogram.getOrElse(i) { 0 }
                val ratio = count.toFloat() / maxCount.toFloat()
                val minHeight = 4.dp.toPx()
                val barHeight = (size.height * ratio).coerceAtLeast(minHeight)
                val left = i * (barWidth + spacing)
                val top = size.height - barHeight
                drawRoundRect(
                    color = if (count > 0) colors.accent else colors.surfaceElevated,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            (1..10).forEach { score ->
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
            )
        }
    }
}

@Composable
private fun QuoteCard(
    quote: BookQuote,
    canDelete: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = "“${quote.text}”",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = strings.delete,
                        tint = colors.danger,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = quote.userName,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            quote.pageNumber?.let { page ->
                Text(
                    text = "• ${strings.pagePrefix} $page",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.accent,
                )
            }
        }
    }
}

@Composable
private fun BookReviewCard(
    review: Review,
    isMine: Boolean,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = review.userName.ifBlank { strings.guestReaderName },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                if (review.isGuestAuthor) {
                    MetaChip(text = strings.guestBadge)
                }
            }

            if (review.rating in 1..10) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accentMuted)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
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
                        text = "${review.rating}/10",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.accent,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = review.body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleLike)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isLiked) colors.danger else colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${review.likedBy.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (isLiked) colors.danger else colors.textSecondary,
                )
            }

            if (isMine) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.edit,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = strings.delete,
                            tint = colors.danger,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddQuoteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    var quoteText by remember { mutableStateOf("") }
    var pageText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(text = strings.addQuote, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IqraTextField(
                    value = quoteText,
                    onValueChange = {
                        quoteText = it
                        error = null
                    },
                    label = strings.quoteTextLabel,
                    singleLine = false,
                    maxLines = 4,
                    error = error,
                )
                IqraTextField(
                    value = pageText,
                    onValueChange = {
                        pageText = it
                        error = null
                    },
                    label = strings.quotePageLabel,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validationError = QuoteValidator.validate(quoteText, pageText)
                    if (validationError != null) {
                        error = validationError
                    } else {
                        onSave(quoteText.trim(), pageText.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = strings.saveQuote, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = strings.cancel, color = colors.textSecondary)
            }
        },
    )
}
