package com.iqra.books.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iqra.books.data.model.AppLanguage
import com.iqra.books.data.model.BookSortOrder
import com.iqra.books.data.model.GridDensity
import com.iqra.books.data.model.ThemeMode
import com.iqra.books.data.model.UserPreferences
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens

@Suppress("UNUSED_PARAMETER")
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    isGuest: Boolean,
    isDeletingAccount: Boolean = false,
    requiresReauthForDelete: Boolean = false,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDefaultSort: (BookSortOrder) -> Unit,
    onSetGridDensity: (GridDensity) -> Unit,
    onSeedStarterBooks: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: (String?) -> Unit = {},
    onDismissReauthPrompt: () -> Unit = {},
    onBack: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Jetpack DataStore On-Device Persistence Badge
            item(key = "datastore_badge") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accentMuted)
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsDataStoreTitle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = strings.settingsDataStoreSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            // Appearance / Theme (2x2 grid of 4 clean segmented chips)
            item(key = "theme") {
                SettingsCard(title = strings.appearanceSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SegmentedSelector(
                            options = listOf(
                                ThemeMode.CRIMSON_MIDNIGHT to strings.themeCrimson,
                                ThemeMode.DARK to strings.themeDark,
                            ),
                            selected = preferences.themeMode,
                            onSelect = onSetThemeMode,
                        )
                        SegmentedSelector(
                            options = listOf(
                                ThemeMode.LIGHT to strings.themeLight,
                                ThemeMode.SYSTEM to strings.themeSystem,
                            ),
                            selected = preferences.themeMode,
                            onSelect = onSetThemeMode,
                        )
                    }
                }
            }

            // Language (Live RTL/LTR + Thmanyah Font Switch)
            item(key = "language") {
                SettingsCard(title = strings.languageSection) {
                    SegmentedSelector(
                        options = listOf(
                            AppLanguage.EN to strings.languageEnglish,
                            AppLanguage.AR to strings.languageArabic,
                        ),
                        selected = preferences.language,
                        onSelect = onSetLanguage,
                    )
                }
            }

            // Default Sort Order
            item(key = "sort") {
                SettingsCard(title = strings.settingsDefaultSort) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SegmentedSelector(
                            options = listOf(
                                BookSortOrder.HIGHEST_RATED to strings.sortHighestRated,
                                BookSortOrder.NEWEST to strings.sortNewest,
                            ),
                            selected = preferences.defaultSort,
                            onSelect = onSetDefaultSort,
                        )
                        SegmentedSelector(
                            options = listOf(
                                BookSortOrder.TITLE_AZ to strings.sortTitleAz,
                                BookSortOrder.MOST_REVIEWED to strings.sortMostReviewed,
                            ),
                            selected = preferences.defaultSort,
                            onSelect = onSetDefaultSort,
                        )
                    }
                }
            }

            // Catalog Layout
            item(key = "layout") {
                SettingsCard(title = strings.settingsCatalogLayout) {
                    SegmentedSelector(
                        options = listOf(
                            GridDensity.POSTER to strings.layoutPosterGrid,
                            GridDensity.COMPACT to strings.layoutCompactList,
                        ),
                        selected = preferences.gridDensity,
                        onSelect = onSetGridDensity,
                    )
                }
            }

            // Account
            item(key = "account") {
                SettingsCard(title = strings.accountSection) {
                    if (isGuest) {
                        Text(
                            text = strings.guestModeNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.signOut,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.danger,
                        )
                    }
                }
            }

            // Privacy & Permanent Account Deletion (Danger Zone)
            item(key = "danger_zone") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.danger.copy(alpha = 0.08f))
                        .border(1.dp, colors.danger.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.danger.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = strings.settingsDangerZone,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.danger,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.deleteAccountSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showDeleteDialog = true },
                        enabled = !isDeletingAccount,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = colors.onAccent,
                            disabledContainerColor = colors.danger.copy(alpha = 0.4f),
                            disabledContentColor = colors.onAccent.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.deleteAccountButton,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            item(key = "version") {
                Text(
                    text = strings.versionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                )
            }
        }
    }

    if (showDeleteDialog || isDeletingAccount || requiresReauthForDelete) {
        DeleteAccountPrivacyDialog(
            isGuest = isGuest,
            isDeletingAccount = isDeletingAccount,
            requiresReauthForDelete = requiresReauthForDelete,
            onDismiss = {
                if (!isDeletingAccount) {
                    showDeleteDialog = false
                    onDismissReauthPrompt()
                }
            },
            onConfirmDelete = { password ->
                onDeleteAccount(password)
            },
        )
    }
}

@Composable
private fun DeleteAccountPrivacyDialog(
    isGuest: Boolean,
    isDeletingAccount: Boolean,
    requiresReauthForDelete: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: (String?) -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    var hasConsented by remember { mutableStateOf(false) }
    var reauthPassword by remember { mutableStateOf("") }
    val needsPasswordInput = requiresReauthForDelete && !isGuest
    val canConfirm = hasConsented && !isDeletingAccount && (!needsPasswordInput || reauthPassword.isNotBlank())

    Dialog(
        onDismissRequest = { if (!isDeletingAccount) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isDeletingAccount,
            dismissOnClickOutside = !isDeletingAccount,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .border(1.dp, colors.danger.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header with Shield Icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.danger.copy(alpha = 0.16f))
                            .border(1.dp, colors.danger.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = strings.privacyDeletionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Lead Privacy Statement
                Text(
                    text = strings.privacyDeletionLead,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                HorizontalDivider(color = colors.border)

                // Itemized Permanent Deletion Scope
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DeletionScopeRow(
                        icon = Icons.Rounded.PersonRemove,
                        text = strings.privacyScopeAuth,
                    )
                    DeletionScopeRow(
                        icon = Icons.Rounded.CloudOff,
                        text = strings.privacyScopeFirestore,
                    )
                    DeletionScopeRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        text = strings.privacyScopeDataStore,
                    )
                }

                // Optional Password Re-authentication Prompt (when Firebase requires recent login)
                if (needsPasswordInput) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.danger.copy(alpha = 0.08f))
                            .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.privacyReauthPrompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                            )
                        }
                        OutlinedTextField(
                            value = reauthPassword,
                            onValueChange = { reauthPassword = it },
                            label = { Text(strings.passwordLabel) },
                            singleLine = true,
                            enabled = !isDeletingAccount,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.danger,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedLabelColor = colors.danger,
                                unfocusedLabelColor = colors.textSecondary,
                                cursorColor = colors.danger,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Mandatory Consent Checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isDeletingAccount) { hasConsented = !hasConsented }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = hasConsented,
                        onCheckedChange = { if (!isDeletingAccount) hasConsented = it },
                        enabled = !isDeletingAccount,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.danger,
                            uncheckedColor = colors.textSecondary,
                            checkmarkColor = colors.onAccent,
                        ),
                    )
                    Text(
                        text = strings.privacyConsentLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 10.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isDeletingAccount,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = strings.cancel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        onConfirmDelete(if (needsPasswordInput) reauthPassword else null)
                    },
                    enabled = canConfirm,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = colors.onAccent,
                        disabledContainerColor = colors.danger.copy(alpha = 0.35f),
                        disabledContentColor = colors.onAccent.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier.weight(1.35f),
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.onAccent,
                        )
                    } else {
                        Text(
                            text = strings.privacyConfirmDelete,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletionScopeRow(
    icon: ImageVector,
    text: String,
) {
    val colors = LocalIqraColors.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.danger,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalIqraColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val colors = LocalIqraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.surfaceElevated,
                animationSpec = tween(MotionTokens.FastDurationMs),
                label = "segBg_$label",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                animationSpec = tween(MotionTokens.FastDurationMs),
                label = "segText_$label",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        1.dp,
                        if (isSelected) colors.accent else colors.border,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
