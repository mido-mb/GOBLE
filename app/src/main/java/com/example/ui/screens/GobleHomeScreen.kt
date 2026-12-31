package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.AssistantEntity
import com.example.domain.model.GoblePreferences
import com.example.domain.model.PendingAttachment
import com.example.ui.components.GobleComposerBar
import com.example.ui.components.GobleLogoMark
import com.example.ui.components.ServerNotConfiguredBanner
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.gobleEnter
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
    onSelectStyle: (com.example.domain.model.ResponseStyle) -> Unit = { onCycleStyle() },
    onOpenSettings: () -> Unit,
    onPickCamera: () -> Unit = {},
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onPickPdf: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveAttachment: () -> Unit,
    onToggleVoice: () -> Unit,
    onOpenLiveVoice: () -> Unit = {},
    onSend: () -> Unit,
    assistants: List<AssistantEntity> = emptyList(),
    activeAssistantId: Long? = null,
    onSendToAssistant: (Long) -> Unit = { onSend() },
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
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
        Column(modifier = Modifier.fillMaxSize().zIndex(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .gobleEnter(key = "home_greeting"),
                    ) {
                        val cardShape = RoundedCornerShape(30.dp)
                        val cardBgColor = if (tokens.isDark) {
                            Color.Black.copy(alpha = 0.58f)
                        } else {
                            Color.White.copy(alpha = 0.70f)
                        }
                        val cardBorderColor = if (tokens.isDark) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color.Black.copy(alpha = 0.10f)
                        }
                        val cardFgColor = if (tokens.isDark) Color.White else Color(0xFF141519)
                        val cardSubtitleColor = if (tokens.isDark) {
                            Color.White.copy(alpha = 0.78f)
                        } else {
                            Color(0xFF141519).copy(alpha = 0.74f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(cardBgColor)
                                .border(
                                    width = 1.dp,
                                    color = cardBorderColor,
                                    shape = cardShape,
                                ),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 30.dp),
                            ) {
                                GobleLogoMark(size = 48.dp, bodyColor = cardFgColor)
                                Text(
                                    text = greetingText,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = cardFgColor,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = stringResource(R.string.home_subtitle),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = cardSubtitleColor,
                                    textAlign = TextAlign.Center,
                                )
                            }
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

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            GobleComposerBar(
                text = draftText,
                hint = stringResource(R.string.home_prompt_hint),
                responseStyle = preferences.responseStyle,
                onCycleStyle = onCycleStyle,
                onSelectStyle = onSelectStyle,
                showResponseStyleChip = preferences.responseStyleBarEnabled,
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
                onOpenLiveVoice = onOpenLiveVoice,
                onSend = onSend,
                onStop = {},
                assistants = assistants,
                activeAssistantId = activeAssistantId,
                onSendToAssistant = onSendToAssistant,
            )
        }
    }
}
