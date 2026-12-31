package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.AssistantEntity
import com.example.ui.theme.LocalGobleColors
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

const val MAX_CUSTOM_ASSISTANTS = 3

fun assistantIconFor(key: String): ImageVector = when (key) {
    "code" -> Icons.Rounded.Code
    "write" -> Icons.Rounded.Edit
    "art" -> Icons.Rounded.Brush
    "data" -> Icons.Rounded.Insights
    "spark" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.SmartToy
}

object AssistantAvatarStorage {
    fun dir(context: Context): File = File(context.filesDir, "assistant_avatars").apply { mkdirs() }

    fun saveFromUri(context: Context, uri: Uri): String? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            val side = minOf(raw.width, raw.height).coerceAtLeast(1)
            val x = ((raw.width - side) / 2).coerceAtLeast(0)
            val y = ((raw.height - side) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(raw, x, y, side, side)
            val scaled = if (side != 256) Bitmap.createScaledBitmap(cropped, 256, 256, true) else cropped
            val outFile = File(dir(context), "asst_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== raw) cropped.recycle()
            raw.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteIfOwned(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            val root = dir(context).canonicalPath
            if (f.exists() && f.canonicalPath.startsWith(root)) {
                f.delete()
            }
        }
    }
}

@Composable
fun AssistantAvatar(
    assistant: AssistantEntity,
    size: Dp = 48.dp,
    borderWidth: Dp = 1.5.dp,
    borderColor: Color? = null,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    AssistantAvatarContent(
        name = assistant.name,
        iconKey = assistant.iconKey,
        avatarPath = assistant.avatarPath,
        size = size,
        borderWidth = borderWidth,
        borderColor = borderColor,
        isActive = isActive,
        modifier = modifier,
    )
}

@Composable
fun AssistantAvatarContent(
    name: String,
    iconKey: String,
    avatarPath: String?,
    size: Dp = 48.dp,
    borderWidth: Dp = 1.5.dp,
    borderColor: Color? = null,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGobleColors.current
    val resolvedBorder = borderColor ?: if (isActive) tokens.accent else tokens.border
    val bitmap = remember(avatarPath) {
        if (avatarPath.isNullOrBlank()) null
        else runCatching {
            val f = File(avatarPath)
            if (f.exists() && f.length() > 0L) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
            else null
        }.getOrNull()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(width = borderWidth, color = resolvedBorder, shape = CircleShape)
            .background(if (isActive) tokens.accent else tokens.surfaceAlt),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else if (name.isNotBlank() && iconKey == "initial") {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isActive) tokens.onAccent else tokens.accent,
            )
        } else {
            Icon(
                imageVector = assistantIconFor(iconKey),
                contentDescription = name,
                tint = if (isActive) tokens.onAccent else tokens.accent,
                modifier = Modifier.size(size * 0.46f),
            )
        }
    }
}
