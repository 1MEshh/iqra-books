package com.iqra.books.ui.screens.bookform

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.iqra.books.data.model.Book
import com.iqra.books.data.model.BookSearchResult
import com.iqra.books.data.model.BookValidator
import com.iqra.books.ui.components.IqraTextField
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.i18n.localizeGenre
import com.iqra.books.ui.theme.LocalIqraColors

private val QuickGenres = listOf(
    "Literary Fiction",
    "Classic",
    "Philosophy",
    "History",
    "Science",
    "Poetry",
    "Biography",
    "أدب عربي",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookFormScreen(
    existingBook: Book?,
    searchResults: List<BookSearchResult>,
    isSearchingApi: Boolean,
    onSearchExternalBooks: (String) -> Unit,
    onClearExternalSearch: () -> Unit,
    onSaveBook: (
        existingBookId: String?,
        title: String,
        author: String,
        yearText: String,
        genre: String,
        coverUrl: String,
        synopsis: String,
        pageCountText: String,
        languageTag: String,
    ) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val isArabic = LocalLayoutDirection.current == LayoutDirection.Rtl
    val isEditing = existingBook != null

    var title by rememberSaveable(existingBook?.id) { mutableStateOf(existingBook?.title.orEmpty()) }
    var author by rememberSaveable(existingBook?.id) { mutableStateOf(existingBook?.author.orEmpty()) }
    var yearText by rememberSaveable(existingBook?.id) {
        mutableStateOf(existingBook?.year?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var genre by rememberSaveable(existingBook?.id) { mutableStateOf(existingBook?.genre.orEmpty()) }
    var pageCountText by rememberSaveable(existingBook?.id) {
        mutableStateOf(existingBook?.pageCount?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var coverUrl by rememberSaveable(existingBook?.id) { mutableStateOf(existingBook?.coverUrl.orEmpty()) }
    var synopsis by rememberSaveable(existingBook?.id) { mutableStateOf(existingBook?.synopsis.orEmpty()) }
    var languageTag by rememberSaveable(existingBook?.id) {
        mutableStateOf(existingBook?.languageTag?.ifBlank { "EN" } ?: "EN")
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showOnlineSearchSheet by rememberSaveable { mutableStateOf(false) }
    var apiQuery by rememberSaveable { mutableStateOf("") }

    fun handleSave() {
        val result = BookValidator.validate(
            title = title,
            author = author,
            yearText = yearText,
            pageCountText = pageCountText,
            coverUrl = coverUrl,
        )
        if (!result.isValid) {
            validationError = result.errorMessage
            return
        }
        validationError = null
        onSaveBook(
            existingBook?.id,
            title.trim(),
            author.trim(),
            yearText.trim(),
            genre.trim(),
            coverUrl.trim(),
            synopsis.trim(),
            pageCountText.trim(),
            languageTag,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = if (isEditing) strings.editBook else strings.addBook,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { handleSave() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text(
                    text = strings.save,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Prominent 1-Tap Online Book Search Auto-Fill Card
            val lookupShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookupShape)
                    .background(colors.accentMuted)
                    .border(1.dp, colors.accent.copy(alpha = 0.5f), lookupShape)
                    .clickable { showOnlineSearchSheet = true }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.lookupOnlineTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = strings.lookupOnlineHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
            }

            // Inline Validation Error Banner
            if (!validationError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.danger.copy(alpha = 0.14f))
                        .border(1.dp, colors.danger.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.danger,
                    )
                }
            }

            // Live Cover Thumbnail Preview + Core Fields
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(coverUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IqraTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            validationError = null
                        },
                        label = strings.bookTitleLabel,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                    IqraTextField(
                        value = author,
                        onValueChange = {
                            author = it
                            validationError = null
                        },
                        label = strings.bookAuthorLabel,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                }
            }

            // Year & Page Count side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IqraTextField(
                    value = yearText,
                    onValueChange = {
                        yearText = it.filter { ch -> ch.isDigit() }.take(4)
                        validationError = null
                    },
                    label = strings.bookYearLabel,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.weight(1f),
                )
                IqraTextField(
                    value = pageCountText,
                    onValueChange = {
                        pageCountText = it.filter { ch -> ch.isDigit() }.take(5)
                        validationError = null
                    },
                    label = strings.bookPagesLabel,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            // Genre Input + Quick Genre Chips
            IqraTextField(
                value = genre,
                onValueChange = { genre = it },
                label = strings.bookCategoryLabel,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickGenres.forEach { preset ->
                    val selected = genre.equals(preset, ignoreCase = true)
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
                            .clickable { genre = preset }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = localizeGenre(preset, isArabic),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) colors.onAccent else colors.textSecondary,
                        )
                    }
                }
            }

            // Language Tag Selector (EN / AR)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                listOf("EN" to strings.languageEnglish, "AR" to strings.languageArabic).forEach { (code, label) ->
                    val selected = languageTag.equals(code, ignoreCase = true)
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) colors.accent else colors.surfaceElevated)
                            .border(1.dp, if (selected) colors.accent else colors.border, shape)
                            .clickable { languageTag = code }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) colors.onAccent else colors.textPrimary,
                        )
                    }
                }
            }

            // Cover URL (HTTPS)
            IqraTextField(
                value = coverUrl,
                onValueChange = {
                    coverUrl = it
                    validationError = null
                },
                label = strings.bookCoverUrlLabel,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
            )

            // Synopsis
            IqraTextField(
                value = synopsis,
                onValueChange = { synopsis = it },
                label = strings.bookSynopsisLabel,
                singleLine = false,
                maxLines = 6,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { handleSave() },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = if (isEditing) strings.save else strings.addBook,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Online Book Search Auto-Fill ModalBottomSheet
    if (showOnlineSearchSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showOnlineSearchSheet = false
                onClearExternalSearch()
            },
            sheetState = sheetState,
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.lookupOnlineTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = apiQuery,
                        onValueChange = { apiQuery = it },
                        placeholder = {
                            Text(
                                text = strings.lookupOnlineHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textTertiary,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                        ),
                        trailingIcon = {
                            if (apiQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        apiQuery = ""
                                        onClearExternalSearch()
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        tint = colors.textSecondary,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )

                    Button(
                        onClick = {
                            if (apiQuery.isNotBlank()) {
                                onSearchExternalBooks(apiQuery.trim())
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                        ),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Text(
                            text = strings.lookupOnlineAction,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                if (isSearchingApi) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                } else if (searchResults.isEmpty() && apiQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.lookupNoResults,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                    ) {
                        items(
                            items = searchResults,
                            key = { "${it.source}_${it.title}_${it.author}_${it.year}" },
                        ) { result ->
                            ExternalSearchResultRow(
                                result = result,
                                onClick = {
                                    title = result.title
                                    author = result.author
                                    if (result.year > 0) yearText = result.year.toString()
                                    if (result.genre.isNotBlank()) genre = result.genre
                                    if (result.pageCount > 0) pageCountText = result.pageCount.toString()
                                    if (result.coverUrl.isNotBlank()) coverUrl = result.coverUrl
                                    if (result.synopsis.isNotBlank()) synopsis = result.synopsis
                                    validationError = null
                                    showOnlineSearchSheet = false
                                    onClearExternalSearch()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalSearchResultRow(
    result: BookSearchResult,
    onClick: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (result.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(result.coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = result.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = result.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = result.author,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildList {
                if (result.year > 0) add(result.year.toString())
                if (result.pageCount > 0) add("${result.pageCount} ${strings.pagesUnit}")
                if (result.source.isNotBlank()) add(result.source)
            }.joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent,
                    maxLines = 1,
                )
            }
        }
    }
}
