package com.iqra.books.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Scale
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens
import java.util.Locale

@Composable
fun IqraLogoMark(
    size: Dp = 44.dp,
    drawProgress: Float = 1f,
    sweepProgress: Float = 0f,
    showContainer: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val containerShape = RoundedCornerShape(size * 0.27f)
    val containerBg = Color(0xFF242F49)
    val containerBorder = Color(0xFF384358)
    val sunsetPeach = Color(0xFFFFA586)
    val editorialCrimson = Color(0xFFB51A2B)
    val warmIvory = Color(0xFFF7F5F2)

    val containerModifier = if (showContainer) {
        modifier
            .size(size)
            .clip(containerShape)
            .background(containerBg)
            .border(1.dp, containerBorder, containerShape)
    } else {
        modifier.size(size)
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val progress = drawProgress.coerceIn(0f, 1f)
            val sweep = sweepProgress.coerceIn(0f, 1f)
            val strokePx = w * 0.088f

            // Two symmetric fluid bezier open-page arcs meeting at a graceful center spine
            val leftArc = android.graphics.Path().apply {
                moveTo(w * 0.17f, h * 0.56f)
                cubicTo(
                    w * 0.22f, h * 0.30f,
                    w * 0.44f, h * 0.30f,
                    w * 0.50f, h * 0.58f,
                )
            }
            val rightArc = android.graphics.Path().apply {
                moveTo(w * 0.50f, h * 0.58f)
                cubicTo(
                    w * 0.56f, h * 0.30f,
                    w * 0.78f, h * 0.30f,
                    w * 0.83f, h * 0.56f,
                )
            }

            fun extractPartial(src: android.graphics.Path, fraction: Float): Path {
                if (fraction >= 0.999f) return src.asComposePath()
                val out = android.graphics.Path()
                val pm = android.graphics.PathMeasure(src, false)
                pm.getSegment(0f, pm.length * fraction, out, true)
                return out.asComposePath()
            }

            // Left arc draws 0.0 -> 0.52, Right arc draws 0.42 -> 1.0 for fluid continuous sweep
            val leftFrac = (progress / 0.55f).coerceIn(0f, 1f)
            val rightFrac = ((progress - 0.40f) / 0.60f).coerceIn(0f, 1f)

            val arcBrush = if (sweep > 0f && sweep < 1f) {
                val center = w * sweep
                Brush.linearGradient(
                    colors = listOf(sunsetPeach, warmIvory, sunsetPeach),
                    start = Offset(center - w * 0.25f, 0f),
                    end = Offset(center + w * 0.25f, h),
                )
            } else {
                Brush.linearGradient(listOf(sunsetPeach, sunsetPeach))
            }

            if (leftFrac > 0f) {
                drawPath(
                    path = extractPartial(leftArc, leftFrac),
                    brush = arcBrush,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            if (rightFrac > 0f) {
                drawPath(
                    path = extractPartial(rightArc, rightFrac),
                    brush = arcBrush,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            // Minimal crisp Editorial Crimson bookmark accent anchored at the center spine
            val bookmarkProgress = ((progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
            if (bookmarkProgress > 0f) {
                val stemTop = h * 0.58f
                val stemBottom = stemTop + (h * 0.17f * bookmarkProgress)
                drawLine(
                    color = editorialCrimson,
                    start = Offset(w * 0.50f, stemTop),
                    end = Offset(w * 0.50f, stemBottom),
                    strokeWidth = strokePx * 0.95f,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = editorialCrimson,
                    radius = (strokePx * 0.52f) * bookmarkProgress,
                    center = Offset(w * 0.50f, h * 0.29f),
                )
            }
        }
    }
}

@Composable
fun BookPosterCard(
    title: String,
    author: String,
    coverUrl: String,
    avgRating: Double?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = MotionTokens.SnappySpring,
        label = "posterPressScale",
    )
    var imageFailed by remember(coverUrl) { mutableStateOf(false) }
    val posterShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(posterShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, posterShape),
        ) {
            if (coverUrl.isNotBlank() && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(coverUrl)
                        .size(360, 540)
                        .scale(Scale.FILL)
                        .crossfade(180)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                TypographicBookSpineFallback(
                    title = title,
                    author = author,
                )
            }

            // Bottom subtle vignette for readability of badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        ),
                    ),
            )

            // Gold rating pill
            if (avgRating != null && avgRating > 0.0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC14110B))
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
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
                        text = String.format(Locale.US, "%.1f", avgRating),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFF5F4F0),
                    )
                }
            }

            // Favorite heart badge
            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC14110B)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = author,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TypographicBookSpineFallback(
    title: String,
    author: String,
) {
    val colors = LocalIqraColors.current
    val gradient = remember(title, colors.isDark) {
        val hash = title.hashCode()
        val palette = if (colors.isDark) {
            listOf(
                listOf(Color(0xFF1F2433), Color(0xFF10131C)),
                listOf(Color(0xFF282019), Color(0xFF14110D)),
                listOf(Color(0xFF1B2926), Color(0xFF0E1615)),
                listOf(Color(0xFF261D29), Color(0xFF130E15)),
            )
        } else {
            listOf(
                listOf(Color(0xFFE7E2D8), Color(0xFFD6CFC2)),
                listOf(Color(0xFFEAE1D0), Color(0xFFD8CCB4)),
                listOf(Color(0xFFDBE4E0), Color(0xFFC7D4CE)),
                listOf(Color(0xFFE4DCE6), Color(0xFFD2C6D6)),
            )
        }
        val pair = palette[(hash and 0x7FFFFFFF) % palette.size]
        Brush.linearGradient(colors = pair)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient),
    ) {
        // Vertical book spine accent line
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .width(2.dp)
                .fillMaxSize()
                .background(colors.accent.copy(alpha = 0.45f)),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = author,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RatingSelectorBar(
    selectedRating: Int?,
    onSelectRating: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val haptic = LocalHapticFeedback.current

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (1..10).forEach { score ->
            val isSelected = selectedRating == score
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.surfaceElevated,
                animationSpec = tween(MotionTokens.FastDurationMs),
                label = "ratingBg_$score",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.textPrimary,
                animationSpec = tween(MotionTokens.FastDurationMs),
                label = "ratingText_$score",
            )
            val borderColor = if (isSelected) colors.accent else colors.border
            val shape = RoundedCornerShape(12.dp)

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                    .clip(shape)
                    .background(bgColor)
                    .border(1.dp, borderColor, shape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectRating(score)
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                )
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalIqraColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
            }
        },
    )
}

@Composable
fun IqraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = LocalIqraColors.current
    val hasError = !error.isNullOrBlank()

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            isError = hasError,
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                errorContainerColor = colors.surface,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.danger,
                focusedLabelColor = colors.accent,
                unfocusedLabelColor = colors.textSecondary,
                errorLabelColor = colors.danger,
                cursorColor = colors.accent,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                errorTextColor = colors.textPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        if (hasError) {
            Text(
                text = error.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalIqraColors.current
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.accentMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )

        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun FirebaseSetupBanner(
    isArabic: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    var visible by remember { mutableStateOf(true) }
    val shape = RoundedCornerShape(14.dp)

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.accentMuted)
                .border(1.dp, colors.accent.copy(alpha = 0.4f), shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = if (isArabic) {
                    "وضع المعاينة المحلية: أضف ملف google-services.json لتفعيل المزامنة السحابية."
                } else {
                    "Local preview mode: replace google-services.json to enable Firebase cloud sync."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { visible = false },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = if (isArabic) "إغلاق" else "Dismiss",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
