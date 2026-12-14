package com.iqra.books.ui.screens.profile

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.iqra.books.data.model.Book
import com.iqra.books.data.model.RatingAnalytics
import com.iqra.books.data.model.ReadingShelf
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens
import com.iqra.books.viewmodel.IqraUiState
import java.util.Locale

@Composable
fun ProfileScreen(
    uiState: IqraUiState,
    onBookClick: (String) -> Unit,
    onUpdateReadingGoal: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val user = uiState.authUser
    val currentUserId = user?.uid.orEmpty()

    val stateByBookId = remember(uiState.userBookStates) {
        uiState.userBookStates.associateBy { it.bookId }
    }
    val favoriteBooks = remember(uiState.books, stateByBookId) {
        uiState.books.filter { stateByBookId[it.id]?.isFavorite == true }
    }
    val completedCount = remember(uiState.userBookStates) {
        uiState.userBookStates.count { it.shelf == ReadingShelf.COMPLETED }
    }
    val myReviewsCount = remember(uiState.reviews, currentUserId) {
        uiState.reviews.count { it.userId == currentUserId }
    }
    val myRatings = remember(uiState.userBookStates) {
        uiState.userBookStates.mapNotNull { it.userRating }
    }
    val avgRating = remember(myRatings) { RatingAnalytics.computeAverage(myRatings) }
    val histogram = remember(myRatings) { RatingAnalytics.computeHistogram(myRatings) }

    val displayName = user?.displayName?.ifBlank { strings.guestReaderName } ?: strings.guestReaderName
    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "IQ" }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Profile Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.accentMuted)
                            .border(1.5.dp, colors.accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (user?.isGuest == true || user?.email.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = strings.guestBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent,
                                )
                            }
                        } else {
                            Text(
                                text = user?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settingsTitle,
                        tint = colors.textPrimary,
                    )
                }
            }
        }

        // Top 4 Favorites Showcase
        item(key = "top4") {
            TopFourFavoritesSection(
                favorites = favoriteBooks.take(4),
                onBookClick = onBookClick,
            )
        }

        // 4 Reading Stat Tiles
        item(key = "stats") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        value = completedCount.toString(),
                        label = strings.statsBooksFinished,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        value = favoriteBooks.size.toString(),
                        label = strings.favorites,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        value = myReviewsCount.toString(),
                        label = strings.statsReviewsWritten,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        value = if (avgRating > 0.0) String.format(Locale.US, "%.1f", avgRating) else "—",
                        label = strings.statsAverageRating,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Annual Reading Goal Card
        item(key = "goal") {
            AnnualReadingGoalCard(
                completed = completedCount,
                goal = uiState.preferences.annualReadingGoal,
                onUpdateGoal = onUpdateReadingGoal,
            )
        }

        // 1–10 Rating Distribution Histogram
        item(key = "histogram") {
            RatingDistributionHistogramCard(
                histogram = histogram,
                totalRatings = myRatings.size,
            )
        }
    }
}

@Composable
private fun TopFourFavoritesSection(
    favorites: List<Book>,
    onBookClick: (String) -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = strings.topFourFavoritesTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (slot in 0 until 4) {
                val book = favorites.getOrNull(slot)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(
                            1.dp,
                            if (book != null) colors.accent.copy(alpha = 0.45f) else colors.border,
                            RoundedCornerShape(12.dp),
                        )
                        .then(
                            if (book != null) Modifier.clickable { onBookClick(book.id) }
                            else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (book != null) {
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
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(6.dp),
                            )
                        }
                    } else {
                        Text(
                            text = "${slot + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textTertiary.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }

        if (favorites.isEmpty()) {
            Text(
                text = strings.topFourEmptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = colors.accent,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun AnnualReadingGoalCard(
    completed: Int,
    goal: Int,
    onUpdateGoal: (Int) -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val safeGoal = goal.coerceAtLeast(1)
    val rawProgress = (completed.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(MotionTokens.StandardDurationMs),
        label = "readingGoalProgress",
    )

    Column(
        modifier = Modifier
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
            Column {
                Text(
                    text = strings.profileAnnualGoal,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = "$completed / $safeGoal",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.accent,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { onUpdateGoal((safeGoal - 1).coerceAtLeast(1)) },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = strings.decreaseGoal,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(
                    onClick = { onUpdateGoal((safeGoal + 1).coerceAtMost(365)) },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.increaseGoal,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surfaceElevated),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.accent),
            )
        }
    }
}

@Composable
private fun RatingDistributionHistogramCard(
    histogram: List<Int>,
    totalRatings: Int,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val maxCount = (histogram.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(
        modifier = Modifier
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

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
        ) {
            val barCount = 10
            val spacing = 8.dp.toPx()
            val barWidth = (size.width - spacing * (barCount - 1)) / barCount
            val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            for (i in 0 until barCount) {
                val count = histogram.getOrElse(i) { 0 }
                val ratio = count.toFloat() / maxCount.toFloat()
                val minHeight = 5.dp.toPx()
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

        Spacer(modifier = Modifier.height(8.dp))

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
