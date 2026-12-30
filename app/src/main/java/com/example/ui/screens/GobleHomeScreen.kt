package com.example.ui.screens
import com.example.extra.OfflineModelManager

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.model.DEFAULT_HOME_SUGGESTIONS
import com.example.domain.model.GoblePreferences
import com.example.domain.model.PendingAttachment
import com.example.domain.model.PromptSuggestion
import com.example.ui.components.GobleComposerBar
import com.example.ui.components.GobleLogoMark
import com.example.ui.components.ServerNotConfiguredBanner
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.gobleEnter
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import java.util.Calendar

@Composable
fun GobleHomeScreen(
    preferences: GoblePreferences,
    draftText: String,
    pendingAttachment: PendingAttachment?,
    isListening: Boolean,
    activeContextLabel: String?,
    onScrolledChange: (Boolean) -> Unit,
    onDraftChange: (String) -> Unit,
    onCycleStyle: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onPickCamera: () -> Unit = {},
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onPickPdf: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveAttachment: () -> Unit,
    onToggleVoice: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    LaunchedEffect(isScrolled) { onScrolledChange(isScrolled) }

    val baseGreeting = stringResource(
        remember {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            when (hour) {
                in 5..11 -> R.string.greeting_morning
                in 12..16 -> R.string.greeting_afternoon
                in 17..21 -> R.string.greeting_evening
                else -> R.string.greeting_night
            }
        }
    )
    val greetingText = if (preferences.userName.isNotBlank()) {
        "$baseGreeting، ${preferences.userName.trim()}"
    } else {
        baseGreeting
    }

    val hasCustomBg = preferences.homeBackgroundUri.isNotBlank()
    Box(modifier = modifier.fillMaxSize()) {
        if (hasCustomBg) {
            GobleMediaBackground(
                uriString = preferences.homeBackgroundUri,
                isVideo = true,
                modifier = Modifier.matchParentSize().zIndex(-1f),
            )
        }
        Column(modifier = Modifier.fillMaxSize().zIndex(1f)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            item {
                val greetingContent: @Composable () -> Unit = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .then(if (hasCustomBg) Modifier.padding(horizontal = 20.dp, vertical = 18.dp) else Modifier),
                    ) {
                        GobleLogoMark(size = 44.dp)
                        Text(
                            text = greetingText,
                            style = MaterialTheme.typography.displaySmall,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .gobleEnter(key = "home_greeting"),
                ) {
                    if (hasCustomBg) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = tokens.surface.copy(alpha = if (tokens.isDark) 0.62f else 0.78f),
                            border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.45f)),
                        ) {
                            greetingContent()
                        }
                    } else {
                        greetingContent()
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (preferences.demoModeEnabled) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.surfaceAlt,
                                border = BorderStroke(1.dp, tokens.border),
                            ) {
                                Text(
                                    text = "وضع العرض التجريبي",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (!activeContextLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.accentSoft,
                            ) {
                                Text(
                                    text = activeContextLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                }
            }

            if (!preferences.demoModeEnabled && !preferences.isServerConfigured) {
                item {
                    Box(modifier = Modifier.widthIn(max = 720.dp)) {
                        ServerNotConfiguredBanner(onOpenSettings = onOpenSettings)
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DEFAULT_HOME_SUGGESTIONS.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEachIndexed { colIdx, item ->
                                val cardIndex = rowIdx * 2 + colIdx
                                HomeSuggestionCard(
                                    suggestion = item,
                                    hasCustomBg = hasCustomBg,
                                    onClick = {
                                        feedback.perform(GobleFeedbackEvent.SEND)
                                        onSuggestionClick(item.prompt)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .gobleEnter(
                                            key = "sug_$cardIndex",
                                            delayMs = motion.staggerDelay(cardIndex + 1),
                                        ),
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        GobleComposerBar(
            text = draftText,
            hint = stringResource(R.string.home_prompt_hint),
            responseStyle = preferences.responseStyle,
            onCycleStyle = onCycleStyle,
            onTextChange = onDraftChange,
            attachment = pendingAttachment,
            isGenerating = false,
            isListening = isListening,
            onPickCamera = onPickCamera,
            onPickPhoto = onPickPhoto,
            onPickVideo = onPickVideo,
            onPickPdf = onPickPdf,
            onPickFile = onPickFile,
            onRemoveAttachment = onRemoveAttachment,
            onToggleVoice = onToggleVoice,
            onSend = onSend,
            onStop = {},
        )
    }
    }
}

@Composable
private fun HomeSuggestionCard(
    suggestion: PromptSuggestion,
    hasCustomBg: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (hasCustomBg) tokens.surface.copy(alpha = 0.90f) else tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        shadowElevation = if (hasCustomBg) 2.dp else 0.dp,
        modifier = modifier
            .goblePressScale()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_suggestion_${suggestion.title}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = suggestion.prompt.trim(),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
