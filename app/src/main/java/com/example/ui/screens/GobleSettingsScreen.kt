package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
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
import com.example.extra.GoogleAccountCard
import com.example.extra.GoogleSync
import com.example.extra.OfflineModelCard
import com.example.ui.components.GobleLogoMark
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.gobleEnter
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import java.util.Locale

private enum class SettingsCategory(
    val titleAr: String,
    val icon: ImageVector,
) {
    ACCOUNT("الحساب والمزامنة", Icons.Rounded.Person),
    APPEARANCE("المظهر والخلفيات", Icons.Rounded.Palette),
    AI_MODELS("الذكاء والنماذج", Icons.Rounded.AutoAwesome),
    MOTION_SOUND("الحركة والصوت", Icons.Rounded.Animation),
    PRIVACY("الخصوصية والأمان", Icons.Rounded.Security),
    SERVER_DATA("الخادم والبيانات", Icons.Rounded.Cloud),
    ABOUT("حول التطبيق والتحديثات", Icons.Rounded.Info),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GobleSettingsScreen(
    preferences: GoblePreferences,
    onSetBackgrounds: (String, String, Boolean) -> Unit = { _, _, _ -> },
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
    onSetLiquidGlassEnabled: (Boolean) -> Unit = {},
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val biometricAvailable = remember { BiometricLockHelper.isBiometricAvailable(context) }
    val googleAccount by GoogleSync.account.collectAsState()

    LaunchedEffect(Unit) { GoogleSync.restore(context) }

    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var nameDraft by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var customHexDraft by remember(preferences.customAccentHex) { mutableStateOf(preferences.customAccentHex) }
    var confirmClear by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    val slideDir = if (isRtl) -1 else 1
    val animMs = motion.scaleDuration(GobleMotion.SCREEN_MS)

    AnimatedContent(
        targetState = selectedCategory,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(animMs, easing = FastOutSlowInEasing)) { (it * 0.16f * slideDir).toInt() } + fadeIn(tween(animMs))) togetherWith
                    (slideOutHorizontally(tween(animMs, easing = FastOutSlowInEasing)) { (-it * 0.08f * slideDir).toInt() } + fadeOut(tween(animMs / 2)))
            } else {
                (slideInHorizontally(tween(animMs, easing = FastOutSlowInEasing)) { (-it * 0.08f * slideDir).toInt() } + fadeIn(tween(animMs))) togetherWith
                    (slideOutHorizontally(tween(animMs, easing = FastOutSlowInEasing)) { (it * 0.16f * slideDir).toInt() } + fadeOut(tween(animMs / 2)))
            }
        },
        label = "settings_category_nav",
        modifier = modifier.fillMaxSize(),
    ) { category ->
        if (category == null) {
            // ======================== SETTINGS HUB (CLEANLY SORTED) ========================
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .gobleEnter(key = "settings_hub_header"),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                        )
                        Text(
                            text = "كل قسم من الإعدادات منظم لوحده لسهولة الوصول",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                }

                // Compact Profile Header Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .gobleEnter(key = "settings_profile_card")
                            .goblePressScale()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.ACCOUNT
                            }
                            .testTag("settings_hub_profile"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tokens.accentSoft,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = preferences.userName.trim().firstOrNull()?.uppercase() ?: "G",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accent,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preferences.userName.ifBlank { "أضف اسمك الشخصي" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = googleAccount.ifBlank { "اضغط لتسجيل الدخول ومزامنة محادثاتك" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Group 1: الحساب والتخصيص
                item {
                    SettingsGroupCard(
                        title = "التخصيص والحساب",
                        modifier = Modifier.gobleEnter(key = "settings_grp_1", delayMs = motion.staggerDelay(1)),
                    ) {
                        SettingsHubRow(
                            category = SettingsCategory.ACCOUNT,
                            subtitle = if (googleAccount.isNotBlank()) "متصل: $googleAccount" else "الاسم المعروض وحساب Google",
                            tag = "settings_cat_account",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.ACCOUNT
                            },
                        )
                        HorizontalDivider(color = tokens.border)
                        SettingsHubRow(
                            category = SettingsCategory.APPEARANCE,
                            subtitle = "${preferences.themeMode.labelAr} • ${preferences.accentPreset.labelAr} • ${(preferences.fontScale * 100).toInt()}%",
                            tag = "settings_cat_appearance",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.APPEARANCE
                            },
                        )
                    }
                }

                // Group 2: الذكاء والتفاعل
                item {
                    SettingsGroupCard(
                        title = "الذكاء والتفاعل",
                        modifier = Modifier.gobleEnter(key = "settings_grp_2", delayMs = motion.staggerDelay(2)),
                    ) {
                        SettingsHubRow(
                            category = SettingsCategory.AI_MODELS,
                            subtitle = "أسلوب ${preferences.responseStyle.labelAr} • النموذج دون إنترنت",
                            tag = "settings_cat_ai",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.AI_MODELS
                            },
                        )
                        HorizontalDivider(color = tokens.border)
                        SettingsHubRow(
                            category = SettingsCategory.MOTION_SOUND,
                            subtitle = "${preferences.motionMode.labelAr} • ${if (preferences.soundEffectsEnabled) "الأصوات مفعلة" else "وضع هادئ"}",
                            tag = "settings_cat_motion",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.MOTION_SOUND
                            },
                        )
                    }
                }

                // Group 3: الأمان والنظام
                item {
                    val hasUpdate = updateCheckState is UpdateCheckState.UpdateAvailable
                    SettingsGroupCard(
                        title = "الأمان والنظام",
                        modifier = Modifier.gobleEnter(key = "settings_grp_3", delayMs = motion.staggerDelay(3)),
                    ) {
                        SettingsHubRow(
                            category = SettingsCategory.PRIVACY,
                            subtitle = buildString {
                                append(if (preferences.memoryEnabled) "الذاكرة مفعلة" else "الذاكرة متوقفة")
                                if (preferences.biometricEnabled) append(" • قفل بالبصمة")
                            },
                            tag = "settings_cat_privacy",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.PRIVACY
                            },
                        )
                        HorizontalDivider(color = tokens.border)
                        SettingsHubRow(
                            category = SettingsCategory.SERVER_DATA,
                            subtitle = "حالة الخادم، التصدير، وإدارة البيانات",
                            tag = "settings_cat_server",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.SERVER_DATA
                            },
                        )
                        HorizontalDivider(color = tokens.border)
                        SettingsHubRow(
                            category = SettingsCategory.ABOUT,
                            subtitle = "الإصدار v${BuildConfig.VERSION_NAME}",
                            badge = if (hasUpdate) "تحديث" else null,
                            tag = "settings_cat_about",
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = SettingsCategory.ABOUT
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        } else {
            // ======================== DEDICATED CATEGORY PAGE ========================
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                feedback.perform(GobleFeedbackEvent.TAP)
                                selectedCategory = null
                            },
                            modifier = Modifier
                                .goblePressScale()
                                .testTag("settings_back_to_hub"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = tokens.textPrimary,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.accentSoft,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = category.titleAr,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                        )
                    }
                }

                when (category) {
                    SettingsCategory.ACCOUNT -> {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                                GoogleAccountCard()
                            }
                        }
                        item {
                            SettingsCard(title = "الملف الشخصي") {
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
                            }
                        }
                    }

                    SettingsCategory.APPEARANCE -> {
                        item { LiveMiniChatPreview(preferences = preferences) }
                        item {
                            SettingsCard(title = "الوضع والألوان") {
                                Text("وضع الإضاءة", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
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
                                SwitchRow(
                                    title = "مظهر الزجاج السائل",
                                    subtitle = "أسطح شفافة متألقة بحدود ضوئية ناعمة فوق الخلفية",
                                    checked = preferences.liquidGlassEnabled,
                                    onCheckedChange = {
                                        feedback.perform(GobleFeedbackEvent.TAP)
                                        onSetLiquidGlassEnabled(it)
                                    },
                                )

                                HorizontalDivider(color = tokens.border)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("لون التمييز (${AccentPreset.entries.size - 1} لوناً)", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = tokens.accentSoft,
                                    ) {
                                        Text(
                                            text = preferences.accentPreset.labelAr,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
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
                            }
                        }
                        item {
                            SettingsCard(title = "حجم الخط") {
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
                        item {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                                GobleBackgroundSettingsCard(
                                    preferences = preferences,
                                    onSetBackgrounds = onSetBackgrounds,
                                )
                            }
                        }
                    }

                    SettingsCategory.AI_MODELS -> {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                                OfflineModelCard()
                            }
                        }
                        item {
                            SettingsCard(title = "تفضيلات الرد") {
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
                                SwitchRow(
                                    title = stringResource(R.string.tool_web_search),
                                    subtitle = stringResource(R.string.tool_web_search_desc),
                                    checked = preferences.webSearchEnabled,
                                    onCheckedChange = onSetWebSearchEnabled,
                                )
                                HorizontalDivider(color = tokens.border)
                                SwitchRow(
                                    title = "الردود التجريبية (بلا اتصال)",
                                    subtitle = "استعمال ردود محلية تجريبية سريعة دون الاتصال بالخادم",
                                    checked = preferences.demoModeEnabled,
                                    onCheckedChange = {
                                        feedback.perform(GobleFeedbackEvent.TAP)
                                        onSetDemoModeEnabled(it)
                                    },
                                )
                            }
                        }
                    }

                    SettingsCategory.MOTION_SOUND -> {
                        item {
                            SettingsCard(title = "الحركة والتأثيرات") {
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
                            }
                        }
                    }

                    SettingsCategory.PRIVACY -> {
                        item {
                            SettingsCard(title = stringResource(R.string.settings_section_security)) {
                                SwitchRow(
                                    title = stringResource(R.string.settings_memory_enabled),
                                    subtitle = "السماح لـ GOBLE بتذكر تفضيلاتك لتحسين الإجابات",
                                    checked = preferences.memoryEnabled,
                                    onCheckedChange = onSetMemoryEnabled,
                                )
                                HorizontalDivider(color = tokens.border)
                                SwitchRow(
                                    title = stringResource(R.string.settings_biometric_lock),
                                    subtitle = if (!biometricAvailable) stringResource(R.string.settings_biometric_unavailable) else "حماية المحادثات بالبصمة عند فتح التطبيق",
                                    checked = preferences.biometricEnabled,
                                    enabled = biometricAvailable,
                                    onCheckedChange = onSetBiometricEnabled,
                                )
                            }
                        }
                    }

                    SettingsCategory.SERVER_DATA -> {
                        item {
                            SettingsCard(
                                title = "الخادم السحابي",
                                modifier = Modifier.testTag("settings_embedded_server_card"),
                            ) {
                                Text(
                                    text = "تُعالج المهام على خادم GOBLE وتستمر حتى عند الخروج من التطبيق لتجد النتيجة عند عودتك.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.surfaceAlt,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "الحالة: ${serverStatusMessage ?: serverStatus.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                                OutlinedButton(
                                    onClick = onTestServer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().goblePressScale().testTag("settings_test_server_button"),
                                ) {
                                    Text("اختبار الاتصال بالخادم")
                                }
                            }
                        }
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
                    }

                    SettingsCategory.ABOUT -> {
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
                                            text = "أضف رابط الخادم لتفعيل التحقق التلقائي من التحديثات.",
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
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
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
private fun SettingsGroupCard(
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
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = tokens.accent,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SettingsHubRow(
    category: SettingsCategory,
    subtitle: String,
    badge: String? = null,
    tag: String,
    onClick: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tokens.surfaceAlt,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = category.titleAr,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = tokens.accentSoft) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tokens.textSecondary.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("معاينة مباشرة للأيقونة والثيم", style = MaterialTheme.typography.labelLarge, color = tokens.accent)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    GobleLogoMark(
                        size = 30.dp,
                        withDarkBadge = false,
                        accentColor = previewAccent,
                    )
                }
            }
        }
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
            shape = RoundedCornerShape(if (tokens.liquidGlass) 20.dp else 16.dp),
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.glassBorderBrush()),
            shadowElevation = if (tokens.liquidGlass) 6.dp else 0.dp,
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
