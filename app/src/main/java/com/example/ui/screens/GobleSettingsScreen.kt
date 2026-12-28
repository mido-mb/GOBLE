package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.util.BiometricLockHelper
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.GoblePreferences
import com.example.domain.model.MotionMode
import com.example.domain.model.ResponseStyle
import com.example.domain.model.ServerStatus
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateCheckState
import com.example.domain.model.bestOnColor
import com.example.domain.model.contrastRatio
import com.example.domain.model.parseHexColorOrNull
import com.example.ui.components.GobleLogoMark
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.gobleEnter
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GobleSettingsScreen(
    preferences: GoblePreferences,
    serverStatus: ServerStatus,
    serverStatusMessage: String?,
    onSaveServerConfig: (url: String, tokenInput: String?, modelName: String) -> Unit,
    onClearToken: () -> Unit,
    onTestServer: () -> Unit,
    onSetUserName: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetCustomAccentHex: (String) -> Unit,
    onSetResponseStyle: (ResponseStyle) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetMotionMode: (MotionMode) -> Unit,
    onSetAmbientEffectsEnabled: (Boolean) -> Unit,
    onSetSoundEffectsEnabled: (Boolean) -> Unit,
    onSetDemoModeEnabled: (Boolean) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onSetWebSearchEnabled: (Boolean) -> Unit,
    onExportAllJson: () -> Unit,
    onClearAllData: () -> Unit,
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateSheet: (AppUpdateInfo) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()
    val context = LocalContext.current
    val biometricAvailable = remember { BiometricLockHelper.isBiometricAvailable(context) }

    var nameDraft by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var customHexDraft by remember(preferences.customAccentHex) { mutableStateOf(preferences.customAccentHex) }
    var serverUrlDraft by remember { mutableStateOf(preferences.serverUrl) }
    var modelDraft by remember { mutableStateOf(preferences.modelName) }
    var tokenDraft by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(preferences.serverUrl, preferences.modelName) {
        if (serverUrlDraft.isBlank() && preferences.serverUrl.isNotBlank()) serverUrlDraft = preferences.serverUrl
        if (modelDraft.isBlank()) modelDraft = preferences.modelName
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Section 0: Live Mini-Chat Preview updating instantaneously
        item {
            LiveMiniChatPreview(
                preferences = preferences,
                modifier = Modifier.gobleEnter(key = "settings_preview"),
            )
        }

        // Section 1: Customization & Appearance (Theme Mode incl. AMOLED, 6 Accents + Custom Hex + WCAG)
        item {
            SettingsCard(
                title = "المظهر والتخصيص",
                modifier = Modifier.gobleEnter(key = "settings_appearance", delayMs = motion.staggerDelay(1)),
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        onSetUserName(it)
                    },
                    label = { Text("الاسم المعروض في التحية") },
                    placeholder = { Text("مثال: محمد") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("الوضع", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                onSetThemeMode(mode)
                            },
                            label = { Text(mode.labelAr, maxLines = 1) },
                            modifier = Modifier.goblePressScale(),
                        )
                    }
                }

                HorizontalDivider(color = tokens.border)
                Text("لون التمييز", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccentPreset.entries.filter { it != AccentPreset.CUSTOM }.forEach { preset ->
                        val hex = if (tokens.isDark) preset.darkHex else preset.lightHex
                        val swatch = parseHexColorOrNull(hex) ?: tokens.accent
                        val selected = preferences.accentPreset == preset
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .goblePressScale()
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) tokens.textPrimary else tokens.border,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    onSetAccentPreset(preset)
                                }
                                .padding(5.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(swatch),
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, preset.labelAr, tint = bestOnColor(swatch), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    FilterChip(
                        selected = preferences.accentPreset == AccentPreset.CUSTOM,
                        onClick = {
                            feedback.perform(GobleFeedbackEvent.TAP)
                            onSetAccentPreset(AccentPreset.CUSTOM)
                        },
                        label = { Text("مخصص") },
                        modifier = Modifier.goblePressScale(),
                    )
                }

                if (preferences.accentPreset == AccentPreset.CUSTOM) {
                    val parsedCustom = parseHexColorOrNull(customHexDraft)
                    val ratio = parsedCustom?.let { contrastRatio(it, bestOnColor(it)) }
                    OutlinedTextField(
                        value = customHexDraft,
                        onValueChange = {
                            customHexDraft = it
                            if (parseHexColorOrNull(it) != null) onSetCustomAccentHex(it)
                        },
                        label = { Text("كود اللون (HEX)") },
                        placeholder = { Text("#5B5BD6") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        supportingText = {
                            if (parsedCustom == null) {
                                Text("أدخل كوداً صالحاً مثل #5B5BD6", color = tokens.error)
                            } else if (ratio != null) {
                                val pass = ratio >= 4.5
                                val formatted = String.format(Locale.US, "%.2f:1", ratio)
                                Text(
                                    text = if (pass) "تباين WCAG ممتاز ($formatted)" else "تحذير: التباين أقل من 4.5:1 ($formatted)",
                                    color = if (pass) tokens.success else tokens.warning,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                HorizontalDivider(color = tokens.border)
                Text(stringResource(R.string.settings_response_style), style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ResponseStyle.CONCISE to R.string.style_concise,
                        ResponseStyle.BALANCED to R.string.style_balanced,
                        ResponseStyle.DETAILED to R.string.style_detailed,
                    ).forEach { (style, labelRes) ->
                        FilterChip(
                            selected = preferences.responseStyle == style,
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                onSetResponseStyle(style)
                            },
                            label = { Text(stringResource(labelRes), maxLines = 1) },
                            modifier = Modifier.weight(1f).goblePressScale(),
                        )
                    }
                }

                HorizontalDivider(color = tokens.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.settings_font_scale), style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                    Text(
                        text = String.format(Locale.US, "%d%%", (preferences.fontScale * 100).toInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accent,
                    )
                }
                Slider(
                    value = preferences.fontScale,
                    onValueChange = onSetFontScale,
                    valueRange = 0.85f..1.35f,
                )
            }
        }

        // Section 2: Motion & Sounds Control
        item {
            SettingsCard(
                title = "الحركة والتفاعل",
                modifier = Modifier.gobleEnter(key = "settings_motion", delayMs = motion.staggerDelay(2)),
            ) {
                Text("مستوى الحركة", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MotionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.motionMode == mode,
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                onSetMotionMode(mode)
                            },
                            label = { Text(mode.labelAr, maxLines = 1) },
                            modifier = Modifier.weight(1f).goblePressScale(),
                        )
                    }
                }
                if (motion.systemReduceMotion) {
                    Text(
                        text = "تم اكتشاف تفعيل خيار «إزالة الحركة» في النظام — يتم احترامه تلقائياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.warning,
                    )
                } else if (motion.powerSaveMode) {
                    Text(
                        text = "وضع توفير الطاقة مفعّل — تم تخفيف الحركات المستمرة للحفاظ على البطارية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.warning,
                    )
                }
                HorizontalDivider(color = tokens.border)
                SwitchRow(
                    title = "تأثيرات الخلفية الهادئة",
                    subtitle = "تدرج خافت يتحرك ببطء خلف الشاشة",
                    checked = preferences.ambientEffectsEnabled,
                    onCheckedChange = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        onSetAmbientEffectsEnabled(it)
                    },
                )
                HorizontalDivider(color = tokens.border)
                SwitchRow(
                    title = "أصوات تفاعل قصيرة",
                    subtitle = "مطفأة افتراضياً",
                    checked = preferences.soundEffectsEnabled,
                    onCheckedChange = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        onSetSoundEffectsEnabled(it)
                    },
                )
                HorizontalDivider(color = tokens.border)
                SwitchRow(
                    title = "الردود التجريبية (بلا اتصال)",
                    subtitle = "واجهة كاملة بردود محلية تجريبية دون استهلاك الخادم",
                    checked = preferences.demoModeEnabled,
                    onCheckedChange = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        onSetDemoModeEnabled(it)
                    },
                )
            }
        }

        // Section 3: Server & Encrypted Activation Token
        item {
            SettingsCard(
                title = stringResource(R.string.settings_section_server),
                modifier = Modifier.gobleEnter(key = "settings_server", delayMs = motion.staggerDelay(3)),
            ) {
                val (statusText, statusColor) = when (serverStatus) {
                    ServerStatus.ONLINE -> stringResource(R.string.server_online) to tokens.success
                    ServerStatus.CHECKING -> stringResource(R.string.server_checking) to tokens.accent
                    ServerStatus.KEY_MISSING -> stringResource(R.string.server_key_missing) to tokens.warning
                    ServerStatus.UNAUTHORIZED -> stringResource(R.string.server_unauthorized) to tokens.error
                    ServerStatus.UNREACHABLE -> (serverStatusMessage ?: stringResource(R.string.server_unreachable)) to tokens.error
                    ServerStatus.CONFIGURED_IDLE -> stringResource(R.string.server_configured_idle) to tokens.accent
                    ServerStatus.NOT_CONFIGURED -> stringResource(R.string.server_not_configured) to tokens.warning
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (serverStatus == ServerStatus.CHECKING) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = if (serverStatus == ServerStatus.ONLINE) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(statusText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = statusColor)
                }

                OutlinedTextField(
                    value = serverUrlDraft,
                    onValueChange = { serverUrlDraft = it },
                    label = { Text(stringResource(R.string.settings_server_url)) },
                    placeholder = { Text(stringResource(R.string.settings_server_url_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_server_url_input"),
                )

                OutlinedTextField(
                    value = tokenDraft,
                    onValueChange = { tokenDraft = it },
                    label = { Text(stringResource(R.string.settings_activation_token)) },
                    placeholder = {
                        Text(if (preferences.hasActivationToken) "•••••••• (محفوظ ومشفّر)" else stringResource(R.string.settings_activation_token_hint))
                    },
                    singleLine = true,
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_activation_token_input"),
                )

                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    label = { Text(stringResource(R.string.settings_model_name)) },
                    placeholder = { Text(stringResource(R.string.settings_model_name_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = tokens.textSecondary, modifier = Modifier.size(15.dp))
                    Text(stringResource(R.string.settings_encrypted_note), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            feedback.perform(GobleFeedbackEvent.SEND)
                            onSaveServerConfig(serverUrlDraft, if (tokenDraft.isNotEmpty()) tokenDraft else null, modelDraft)
                            tokenDraft = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).goblePressScale().testTag("settings_save_server"),
                    ) {
                        Text(stringResource(R.string.settings_save_server))
                    }
                    OutlinedButton(
                        onClick = {
                            feedback.perform(GobleFeedbackEvent.TAP)
                            onTestServer()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.goblePressScale().testTag("settings_test_server"),
                    ) {
                        Text(stringResource(R.string.action_test_server))
                    }
                }

                if (preferences.hasActivationToken) {
                    TextButton(onClick = onClearToken) {
                        Text("إزالة رمز التفعيل المحفوظ", color = tokens.error)
                    }
                }
            }
        }

        // Section 4: Privacy & Security
        item {
            SettingsCard(title = stringResource(R.string.settings_section_security)) {
                SwitchRow(
                    title = stringResource(R.string.settings_memory_enabled),
                    checked = preferences.memoryEnabled,
                    onCheckedChange = onSetMemoryEnabled,
                )
                HorizontalDivider(color = tokens.border)
                SwitchRow(
                    title = stringResource(R.string.tool_web_search),
                    subtitle = stringResource(R.string.tool_web_search_desc),
                    checked = preferences.webSearchEnabled,
                    onCheckedChange = onSetWebSearchEnabled,
                )
                HorizontalDivider(color = tokens.border)
                SwitchRow(
                    title = stringResource(R.string.settings_biometric_lock),
                    subtitle = if (!biometricAvailable) stringResource(R.string.settings_biometric_unavailable) else null,
                    checked = preferences.biometricEnabled,
                    enabled = biometricAvailable,
                    onCheckedChange = onSetBiometricEnabled,
                )
            }
        }

        // Section 5: Data Management
        item {
            SettingsCard(title = stringResource(R.string.settings_section_data)) {
                OutlinedButton(
                    onClick = onExportAllJson,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().goblePressScale(),
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.settings_export_all))
                }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.error),
                    border = BorderStroke(1.dp, tokens.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().goblePressScale(),
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.settings_clear_all))
                }
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.settings_section_about)) {
                Text(stringResource(R.string.settings_about_desc), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                HorizontalDivider(color = tokens.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الإصدار الحالي",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                    when (updateCheckState) {
                        UpdateCheckState.Checking -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = tokens.accent,
                            )
                        }
                        is UpdateCheckState.UpdateAvailable -> {
                            Button(
                                onClick = {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    onOpenUpdateSheet(updateCheckState.info)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .goblePressScale()
                                    .testTag("settings_open_update_sheet"),
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("تحديث v${updateCheckState.info.latestVersionName}")
                            }
                        }
                        else -> {
                            OutlinedButton(
                                onClick = {
                                    feedback.perform(GobleFeedbackEvent.TAP)
                                    onCheckForUpdate()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .goblePressScale()
                                    .testTag("settings_check_update_button"),
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("التحقق من التحديثات")
                            }
                        }
                    }
                }
                when (updateCheckState) {
                    is UpdateCheckState.UpToDate -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = tokens.success, modifier = Modifier.size(16.dp))
                            Text(
                                text = "أنت تستخدم أحدث إصدار",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.success,
                            )
                        }
                    }
                    UpdateCheckState.NotConfigured -> {
                        Text(
                            text = "أضف رابط الخادم أعلاه لتفعيل التحقق التلقائي من التحديثات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                    is UpdateCheckState.Error -> {
                        Text(
                            text = updateCheckState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.error,
                        )
                    }
                    else -> {}
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
            text = { Text(stringResource(R.string.settings_clear_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    feedback.perform(GobleFeedbackEvent.DELETE)
                    confirmClear = false
                    onClearAllData()
                }) { Text(stringResource(R.string.action_delete), color = tokens.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun LiveMiniChatPreview(
    preferences: GoblePreferences,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val previewAccent by animateColorAsState(
        targetValue = tokens.accent,
        animationSpec = tween(motion.scaleDuration(GobleMotion.ENTER_MS)),
        label = "preview_accent",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("معاينة مباشرة", style = MaterialTheme.typography.labelLarge, color = tokens.accent, modifier = Modifier.padding(horizontal = 4.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.background,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.surfaceAlt,
                    ) {
                        Text(
                            text = if (preferences.userName.isNotBlank()) "مرحباً، أنا ${preferences.userName}" else "رتّب لي خطة هادئة ليومي",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 14.5.sp * preferences.fontScale,
                                lineHeight = 22.sp * preferences.fontScale,
                            ),
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GobleLogoMark(size = 16.dp)
                        Text("GOBLE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                    }
                    Text(
                        text = "هكذا سيظهر الرد بأسلوب «${preferences.responseStyle.labelAr}» وباللون المختار فوراً.",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 14.5.sp * preferences.fontScale,
                            lineHeight = 23.sp * preferences.fontScale,
                        ),
                        color = tokens.textPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = previewAccent,
                    ) {
                        Text(
                            text = "زر تجريبي",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.onAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tokens = LocalGobleColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = tokens.accent, modifier = Modifier.padding(horizontal = 4.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalGobleColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
