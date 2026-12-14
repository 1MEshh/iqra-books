package com.iqra.books.ui.screens.auth

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iqra.books.ui.components.IqraLogoMark
import com.iqra.books.ui.components.IqraTextField
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

@Composable
fun AuthScreen(
    isAuthLoading: Boolean,
    isArabic: Boolean,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (name: String, email: String, password: String) -> Unit,
    onGuestSignIn: () -> Unit,
    onToggleLanguage: () -> Unit,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val slideDistancePx = with(LocalDensity.current) { 16.dp.toPx() }
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    var isSignUpMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var hasPlayedIntro by rememberSaveable { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    // Netflix-style cinematic logo reveal (plays once per launch, respects reduced motion)
    val logoDrawProgress = remember { Animatable(if (hasPlayedIntro || reducedMotion) 1f else 0f) }
    val logoScale = remember { Animatable(if (hasPlayedIntro || reducedMotion) 1f else 0.72f) }
    val logoSweep = remember { Animatable(0f) }

    var mastheadVisible by remember { mutableStateOf(hasPlayedIntro || reducedMotion) }
    var cardVisible by remember { mutableStateOf(hasPlayedIntro || reducedMotion) }
    var guestVisible by remember { mutableStateOf(hasPlayedIntro || reducedMotion) }

    LaunchedEffect(Unit) {
        if (!hasPlayedIntro && !reducedMotion) {
            // Phase 1: Logo draws in while zooming smoothly
            launch {
                logoDrawProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                )
            }
            logoScale.animateTo(
                targetValue = 1.14f,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
            )
            // Phase 2: Diagonal peach-to-ivory sheen sweep & settle into masthead
            launch {
                logoSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                )
            }
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = MotionTokens.GentleSpring,
            )
            mastheadVisible = true
            delay(65L)
            cardVisible = true
            delay(65L)
            guestVisible = true
            hasPlayedIntro = true
        }
    }

    val mastheadProgress by animateFloatAsState(
        targetValue = if (mastheadVisible) 1f else 0f,
        animationSpec = MotionTokens.GentleSpring,
        label = "mastheadEntrance",
    )
    val cardProgress by animateFloatAsState(
        targetValue = if (cardVisible) 1f else 0f,
        animationSpec = MotionTokens.GentleSpring,
        label = "cardEntrance",
    )
    val guestProgress by animateFloatAsState(
        targetValue = if (guestVisible) 1f else 0f,
        animationSpec = MotionTokens.GentleSpring,
        label = "guestEntrance",
    )

    // Subtle horizontal shake on validation error
    val shakeOffset = remember { Animatable(0f) }
    fun triggerShake() {
        scope.launch {
            shakeOffset.snapTo(0f)
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessHigh,
                    ),
                )
            }
        }
    }

    fun handleSubmit() {
        if (isAuthLoading) return
        val cleanName = displayName.trim()
        val cleanEmail = email.trim()

        var valid = true
        if (isSignUpMode && cleanName.length < 2) {
            nameError = strings.authEmptyName
            valid = false
        } else {
            nameError = null
        }

        if (!EMAIL_REGEX.matches(cleanEmail)) {
            emailError = strings.authInvalidEmail
            valid = false
        } else {
            emailError = null
        }

        if (password.length < 6) {
            passwordError = strings.authWeakPassword
            valid = false
        } else {
            passwordError = null
        }

        if (!valid) {
            triggerShake()
            return
        }

        if (isSignUpMode) {
            onSignUp(cleanName, cleanEmail, password)
        } else {
            onSignIn(cleanEmail, password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        // Razor-thin editorial top accent hairline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(2.dp)
                .align(Alignment.TopCenter),
        ) {
            Box(
                modifier = Modifier
                    .weight(0.35f)
                    .height(2.dp)
                    .background(colors.danger),
            )
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .height(2.dp)
                    .background(colors.accent.copy(alpha = 0.75f)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top-end clean language pill toggle (EN / العربية)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                val pillShape = RoundedCornerShape(999.dp)
                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, pillShape)
                        .clickable(onClick = onToggleLanguage)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isArabic) "EN" else "العربية",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Centered Brand Masthead with Netflix-style Cinematic Logo Reveal
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IqraLogoMark(
                    size = 72.dp,
                    drawProgress = logoDrawProgress.value,
                    sweepProgress = logoSweep.value,
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = mastheadProgress
                        translationY = (1f - mastheadProgress) * slideDistancePx
                    },
                ) {
                    Text(
                        text = strings.brandDisplayTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = strings.appTagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Architectural Elevated Surface Auth Card
            val cardShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = cardProgress
                        translationY = (1f - cardProgress) * slideDistancePx
                        translationX = shakeOffset.value
                    }
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, cardShape)
                    .animateContentSize(animationSpec = MotionTokens.snappySpring())
                    .padding(20.dp),
            ) {
                // Segmented Mode Switch (Sign In / Create Account)
                AuthModeSwitcher(
                    isSignUpMode = isSignUpMode,
                    signInLabel = strings.signIn,
                    signUpLabel = strings.signUp,
                    onSelectMode = { signUp ->
                        isSignUpMode = signUp
                        nameError = null
                        emailError = null
                        passwordError = null
                    },
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Smoothly add/remove Display Name field
                AnimatedContent(
                    targetState = isSignUpMode,
                    transitionSpec = {
                        fadeIn(tween(MotionTokens.StandardDurationMs)) togetherWith
                            fadeOut(tween(MotionTokens.FastDurationMs))
                    },
                    label = "signUpNameField",
                ) { showName ->
                    if (showName) {
                        Column {
                            IqraTextField(
                                value = displayName,
                                onValueChange = {
                                    displayName = it
                                    if (nameError != null) nameError = null
                                },
                                label = strings.displayNameLabel,
                                error = nameError,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next,
                                ),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.height(0.dp))
                    }
                }

                IqraTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (emailError != null) emailError = null
                    },
                    label = strings.emailLabel,
                    error = emailError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )

                Spacer(modifier = Modifier.height(14.dp))

                IqraTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (passwordError != null) passwordError = null
                    },
                    label = strings.passwordLabel,
                    error = passwordError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = null,
                                tint = colors.textSecondary,
                            )
                        }
                    },
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Primary CTA Button morphing smoothly to compact spinner when loading
                Button(
                    onClick = { handleSubmit() },
                    enabled = !isAuthLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                        disabledContainerColor = colors.accent.copy(alpha = 0.65f),
                        disabledContentColor = colors.onAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    AnimatedContent(
                        targetState = isAuthLoading,
                        transitionSpec = {
                            fadeIn(tween(MotionTokens.FastDurationMs)) togetherWith
                                fadeOut(tween(MotionTokens.FastDurationMs))
                        },
                        label = "authButtonLoading",
                    ) { loading ->
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = colors.onAccent,
                                strokeWidth = 2.4.dp,
                            )
                        } else {
                            Text(
                                text = if (isSignUpMode) strings.signUp else strings.signIn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Outlined Continue as Guest Button + Caption
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = guestProgress
                        translationY = (1f - guestProgress) * slideDistancePx
                    },
            ) {
                val guestShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(guestShape)
                        .background(Color.Transparent)
                        .border(1.dp, colors.border, guestShape)
                        .clickable(enabled = !isAuthLoading, onClick = onGuestSignIn)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.continueAsGuest,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = strings.guestModeNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthModeSwitcher(
    isSignUpMode: Boolean,
    signInLabel: String,
    signUpLabel: String,
    onSelectMode: (Boolean) -> Unit,
) {
    val colors = LocalIqraColors.current
    val containerShape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, containerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ModeSegmentTab(
            label = signInLabel,
            selected = !isSignUpMode,
            onClick = { onSelectMode(false) },
            modifier = Modifier.weight(1f),
        )
        ModeSegmentTab(
            label = signUpLabel,
            selected = isSignUpMode,
            onClick = { onSelectMode(true) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModeSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        animationSpec = tween(MotionTokens.StandardDurationMs),
        label = "segmentBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textSecondary,
        animationSpec = tween(MotionTokens.StandardDurationMs),
        label = "segmentText",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
