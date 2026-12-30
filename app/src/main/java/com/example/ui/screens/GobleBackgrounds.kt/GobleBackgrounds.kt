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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.example.domain.model.GoblePreferences
import kotlin.math.max

@Composable
fun GobleMediaBackground(uriString: String, isVideo: Boolean, modifier: Modifier = Modifier.fillMaxSize()) {
    if (uriString.isBlank()) return
    Box(modifier = modifier) {
        if (isVideo) {
            GobleVideoBackground(uriString)
        } else {
            AsyncImage(model = Uri.parse(uriString), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))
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
        val viewWidth = textureView.width
        val viewHeight = textureView.height
        val videoWidth = mp.videoWidth
        val videoHeight = mp.videoHeight
        if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
        val scaleX = videoWidth.toFloat() / viewWidth.toFloat()
        val scaleY = videoHeight.toFloat() / viewHeight.toFloat()
        val maxScale = max(scaleX, scaleY)
        val matrix = Matrix()
        matrix.setScale(maxScale / scaleX, maxScale / scaleY, viewWidth / 2f, viewHeight / 2f)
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
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
fun GobleBackgroundSettingsCard(preferences: GoblePreferences, onSetBackgrounds: (String, String, Boolean) -> Unit) {
    val context = LocalContext.current
    fun persist(uri: Uri) {
        try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
    }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { persist(uri); onSetBackgrounds(uri.toString(), preferences.chatBackgroundUri, preferences.chatBackgroundIsVideo) }
    }
    val chatLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persist(uri)
            val isVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
            onSetBackgrounds(preferences.homeBackgroundUri, uri.toString(), isVideo)
        }
    }
    val tokens = com.example.ui.theme.LocalGobleColors.current
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "الخلفيات المخصصة", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(
                text = "فيديو كخلفية للشاشة الرئيسية، وفيديو أو صورة كخلفية للدردشة. يعمل الفيديو بدون صوت ويتوقف عند مغادرة الشاشة.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "خلفية الشاشة الرئيسية (فيديو)", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
            BackgroundPreview(preferences.homeBackgroundUri, true, "الخلفية الافتراضية")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(shape = RoundedCornerShape(12.dp), onClick = { homeLauncher.launch(arrayOf("video/*")) }) { Text("اختيار فيديو") }
                if (preferences.homeBackgroundUri.isNotBlank()) {
                    OutlinedButton(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSetBackgrounds("", preferences.chatBackgroundUri, preferences.chatBackgroundIsVideo) },
                    ) { Text("إزالة") }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "خلفية الدردشة (فيديو أو صورة)", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
            BackgroundPreview(preferences.chatBackgroundUri, preferences.chatBackgroundIsVideo, "الخلفية الافتراضية")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(shape = RoundedCornerShape(12.dp), onClick = { chatLauncher.launch(arrayOf("video/*", "image/*")) }) { Text("اختيار فيديو أو صورة") }
                if (preferences.chatBackgroundUri.isNotBlank()) {
                    OutlinedButton(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSetBackgrounds(preferences.homeBackgroundUri, "", false) },
                    ) { Text("إزالة") }
                }
            }
        }
    }
}

@Composable
private fun BackgroundPreview(uriString: String, isVideo: Boolean, emptyText: String) {
    Box(modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        if (uriString.isBlank()) {
            Text(text = emptyText, style = MaterialTheme.typography.bodyMedium)
        } else {
            GobleMediaBackground(uriString = uriString, isVideo = isVideo)
        }
    }
}
