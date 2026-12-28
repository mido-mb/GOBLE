package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppUpdateInfo
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.gobleFloating
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback

/**
 * Calm, tokenized In-App Update sheet matching GOBLE's 28dp bottom sheet design language.
 * Shown only when the server's /version endpoint reports a newer valid HTTPS release.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateAvailableBottomSheet(
    updateInfo: AppUpdateInfo,
    onInstallUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    val feedback = rememberGobleFeedback()
    val isForced = updateInfo.isForceUpdate

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (isForced && target == SheetValue.Hidden) false else true
        },
    )

    ModalBottomSheet(
        onDismissRequest = {
            if (!isForced) onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = tokens.surface,
        dragHandle = {
            if (!isForced) {
                BottomSheetDefaults.DragHandle(color = tokens.border)
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("in_app_update_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = tokens.accentSoft,
                modifier = Modifier
                    .size(64.dp)
                    .gobleFloating(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isForced) Icons.Rounded.NewReleases else Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (isForced) "تحديث مهم مطلوب" else "تحديث جديد متاح",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (isForced) {
                        "يرجى تحديث GOBLE لمتابعة استخدام التطبيق بأمان وأفضل أداء."
                    } else {
                        "يتوفر إصدار أحدث من GOBLE بتحسينات جديدة."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            // Version comparison badge row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceAlt,
                border = BorderStroke(1.dp, tokens.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "v${updateInfo.currentVersionName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textSecondary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.accentSoft,
                    ) {
                        Text(
                            text = "v${updateInfo.latestVersionName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Release notes card (when provided by server)
            if (updateInfo.releaseNotes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surfaceAlt,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "ما الجديد",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accent,
                        )
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    feedback.perform(GobleFeedbackEvent.SEND)
                    onInstallUpdate()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .goblePressScale()
                    .testTag("update_install_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تحديث الآن",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (!isForced) {
                OutlinedButton(
                    onClick = {
                        feedback.perform(GobleFeedbackEvent.TAP)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .goblePressScale()
                        .testTag("update_later_button"),
                ) {
                    Text(
                        text = "لاحقاً",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textSecondary,
                    )
                }
            }
        }
    }
}
