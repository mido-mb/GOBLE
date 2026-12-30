package com.example.ui.screens

import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.example.domain.model.GoblePreferences
import com.example.ui.theme.LocalGobleColors
import kotlin.math.max

/**
 * Renders a user-selected photo or looping silent video strictly behind foreground UI.
 * Uses hardware clipping + adaptive theme-aware gradient scrim so buttons, inputs,
 * and text always remain crisp and never get covered by media bounds.
 */
@Composable
fun GobleMediaBackground(
    uriString: String,
    isVideo: Boolean,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    if (uriString.isBlank()) return
    val tokens = LocalGobleColors.current
    val baseColor = tokens.background
    val topAlpha = if (tokens.isDark) 0.50f else 0.62f
    val midAlpha = if (tokens.isDark) 0.30f else 0.44f
    val bottomAlpha = if (tokens.isDark) 0.72f else 0.80f

    val scrimBrush = remember(baseColor, topAlpha, midAlpha, bottomAlpha) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to baseColor.copy(alpha = topAlpha),
                0.35f to baseColor.copy(alpha = midAlpha),
                0.70f to baseColor.copy(alpha = midAlpha * 1.15f),
                1.0f to baseColor.copy(alpha = bottomAlpha),
            ),
        )
    }

    Box(
        modifier = modifier
            .zIndex(-1f)
            .clipToBounds()
            .graphicsLayer { clip = true },
    ) {
        if (isVideo) {
            GobleVideoBackground(uriString)
        } else {
            AsyncImage(
                model = Uri.parse(uriString),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush),
        )
    }
}

@Composable
private fun GobleVideoBackground(uriString: String) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val textureView = remember { TextureView(context) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    fun applyCenterCrop() {
        val mp = player ?: return
        val viewWidth = textureView.width.toFloat()
        val viewHeight = textureView.height.toFloat()
        val videoWidth = mp.videoWidth.toFloat()
        val videoHeight = mp.videoHeight.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0f || videoHeight <= 0f) return
        val videoAspect = videoWidth / videoHeight
        val viewAspect = viewWidth / viewHeight
        val sx: Float
        val sy: Float
        if (videoAspect > viewAspect) {
            // Video is wider than container: expand X to maintain exact aspect ratio
            sx = videoAspect / viewAspect
            sy = 1f
        } else {
            // Video is taller than container: expand Y to maintain exact aspect ratio
            sx = 1f
            sy = viewAspect / videoAspect
        }
        val matrix = Matrix()
        matrix.setScale(sx, sy, viewWidth / 2f, viewHeight / 2f)
        textureView.setTransform(matrix)
    }

    DisposableEffect(uriString) {
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setDataSource(context, Uri.parse(uriString))
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnPreparedListener { prepared -> applyCenterCrop(); prepared.start() }
            mp.setOnVideoSizeChangedListener { _, _, _ -> applyCenterCrop() }
            mp.setOnErrorListener { _, _, _ -> true }
            if (textureView.isAvailable) {
                textureView.surfaceTexture?.let { mp.setSurface(Surface(it)) }
            }
            mp.prepareAsync()
        } catch (_: Exception) {}
        onDispose {
            try { mp.stop() } catch (_: Exception) {}
            mp.release()
            if (player === mp) player = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> try { if (player?.isPlaying == true) player?.pause() } catch (_: Exception) {}
                Lifecycle.Event.ON_RESUME -> try { player?.start() } catch (_: Exception) {}
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = {
            textureView.apply {
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyCenterCrop() }
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        try { player?.setSurface(Surface(surface)) } catch (_: Exception) {}
                        applyCenterCrop()
                    }
                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) { applyCenterCrop() }
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        try { player?.setSurface(null) } catch (_: Exception) {}
                        return true
                    }
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    )
}

@Composable
fun GobleBackgroundSettingsCard(
    preferences: GoblePreferences,
    onSetBackgrounds: (String, String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    fun persist(uri: Uri) {
        try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
    }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persist(uri)
            onSetBackgrounds(uri.toString(), preferences.chatBackgroundUri, preferences.chatBackgroundIsVideo)
        }
    }
    val chatLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persist(uri)
            val isVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
            onSetBackgrounds(preferences.homeBackgroundUri, uri.toString(), isVideo)
        }
    }
    val tokens = LocalGobleColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "الخلفيات المخصصة", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(
                text = "فيديو كخلفية للشاشة الرئيسية، وفيديو أو صورة كخلفية للدردشة. يعمل الفيديو بدون صوت وبشفافية متوازنة حتى تبقى الأزرار والنصوص واضحة تماماً.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "خلفية الشاشة الرئيسية (فيديو)", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
            BackgroundPreview(preferences.homeBackgroundUri, true, "الخلفية الافتراضية")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f),
            ) {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = { homeLauncher.launch(arrayOf("video/*")) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("اختيار فيديو") }
                if (preferences.homeBackgroundUri.isNotBlank()) {
                    OutlinedButton(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSetBackgrounds("", preferences.chatBackgroundUri, preferences.chatBackgroundIsVideo) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("إزالة") }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "خلفية الدردشة (فيديو أو صورة)", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
            BackgroundPreview(preferences.chatBackgroundUri, preferences.chatBackgroundIsVideo, "الخلفية الافتراضية")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f),
            ) {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = { chatLauncher.launch(arrayOf("video/*", "image/*")) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("اختيار فيديو أو صورة") }
                if (preferences.chatBackgroundUri.isNotBlank()) {
                    OutlinedButton(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSetBackgrounds(preferences.homeBackgroundUri, "", false) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("إزالة") }
                }
            }
        }
    }
}

@Composable
private fun BackgroundPreview(uriString: String, isVideo: Boolean, emptyText: String) {
    val tokens = LocalGobleColors.current
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = tokens.surfaceAlt,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .zIndex(0f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .clipToBounds()
                .graphicsLayer {
                    clip = true
                    this.shape = shape
                },
            contentAlignment = Alignment.Center,
        ) {
            if (uriString.isBlank()) {
                Text(text = emptyText, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            } else {
                GobleMediaBackground(
                    uriString = uriString,
                    isVideo = isVideo,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
