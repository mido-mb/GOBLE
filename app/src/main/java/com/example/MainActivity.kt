package com.example
import com.example.extra.GoogleSync

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.util.BiometricLockHelper
import com.example.di.GobleAppContainer
import com.example.ui.GobleApp
import com.example.ui.GobleViewModel
import com.example.ui.components.GobleLogoMarkAnimated
import com.example.ui.theme.GobleFastThemePrefs
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.GobleTheme
import com.example.ui.theme.IbmPlexArabicFontFamily
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: GobleAppContainer
    private var incomingActionState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Remove model files downloaded by the retired offline mode.
        runCatching { java.io.File(filesDir, "models").deleteRecursively() }
        getSharedPreferences("goble_extra", MODE_PRIVATE).edit().remove("offline_fast").apply()
        GoogleSync.restore(this)
        appContainer = GobleAppContainer(applicationContext)
        enableEdgeToEdge()

        setContent {
            val vm: GobleViewModel = viewModel(
                factory = GobleViewModel.Factory(
                    application = application,
                    repository = appContainer.repository,
                    speechManager = appContainer.speechManager,
                )
            )
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var unlocked by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                handleIncomingIntent(intent, vm)
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GobleTheme(
                    themeMode = prefs.themeMode,
                    accentPreset = prefs.accentPreset,
                    customAccentHex = prefs.customAccentHex,
                    motionMode = prefs.motionMode,
                    ambientEffectsEnabled = prefs.ambientEffectsEnabled,
                    soundEffectsEnabled = prefs.soundEffectsEnabled,
                    liquidGlassEnabled = prefs.liquidGlassEnabled,
                ) {
                    val tokens = LocalGobleColors.current
                    val needsLock = prefs.biometricEnabled && !unlocked && BiometricLockHelper.isBiometricAvailable(this)

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (needsLock) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.background)
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
                                Text(
                                    stringResource(R.string.lock_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(onClick = {
                                    BiometricLockHelper.authenticate(
                                        activity = this@MainActivity,
                                        title = getString(R.string.lock_title),
                                        subtitle = getString(R.string.lock_subtitle),
                                        cancelLabel = getString(R.string.action_cancel),
                                        onSuccess = { unlocked = true },
                                        onError = { vm.showMessage(it) },
                                    )
                                }) {
                                    Text(stringResource(R.string.lock_unlock))
                                }
                            }
                        } else {
                            GobleApp(
                                viewModel = vm,
                                launchAction = incomingActionState.value,
                                onConsumeLaunchAction = { incomingActionState.value = null },
                            )
                        }

                        if (showSplash) {
                            GobleSplashOverlay(
                                onFinished = { showSplash = false },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        GobleFastThemePrefs.syncLauncherIconIfNeeded(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("goble_action")?.let { incomingActionState.value = it }
    }

    private fun handleIncomingIntent(intent: Intent?, vm: GobleViewModel) {
        if (intent == null) return
        intent.getStringExtra("goble_action")?.let {
            incomingActionState.value = it
            return
        }
        if (intent.action == Intent.ACTION_SEND) {
            when {
                intent.type == "text/plain" -> {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        vm.updateDraft(sharedText)
                    }
                }
                intent.type?.startsWith("image/") == true -> {
                    val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                    if (uri != null) vm.attachPhoto(uri)
                }
            }
        }
    }
}

@Composable
private fun GobleSplashOverlay(
    onFinished: () -> Unit,
) {
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val density = LocalDensity.current
    val easeOut = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(if (motion.isNone) 0.22f else 0f) }
    val rippleProgress = remember { Animatable(0f) }
    val underlineProgress = remember { Animatable(if (motion.isNone) 1f else 0f) }
    val wordText = "GOBLE"
    val letterProgress = remember {
        List(wordText.length) { Animatable(if (motion.isNone) 1f else 0f) }
    }
    val letterOffsetPx = remember(density) { with(density) { 16.dp.toPx() } }

    LaunchedEffect(Unit) {
        if (!motion.isNone) {
            launch {
                glowAlpha.animateTo(
                    targetValue = if (tokens.isDark) 0.28f else 0.14f,
                    animationSpec = tween(durationMillis = 600, easing = easeOut),
                )
            }
            launch {
                delay(620L)
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = easeOut),
                )
            }
            letterProgress.forEachIndexed { idx, anim ->
                launch {
                    delay(340L + idx * 65L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 360, easing = easeOut),
                    )
                }
            }
            launch {
                delay(580L)
                underlineProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 440, easing = easeOut),
                )
            }
            delay(GobleMotion.SPLASH_DRAW_MS + GobleMotion.SPLASH_HOLD_MS)
            launch {
                exitScale.animateTo(
                    targetValue = 1.05f,
                    animationSpec = tween(durationMillis = 300, easing = easeOut),
                )
            }
            exitAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = easeOut),
            )
        }
        onFinished()
    }

    val splashBg = Color(0xFF0D0D0D)
    val accent = tokens.accent
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                val s = exitScale.value
                scaleX = s
                scaleY = s
            }
            .background(splashBg)
            .drawWithCache {
                val center = Offset(size.width / 2f, size.height * 0.46f)
                val glowBrush = Brush.radialGradient(
                    colors = listOf(accent, Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.56f,
                )
                val baseRingRadius = size.minDimension * 0.14f
                val maxRingExpand = size.minDimension * 0.14f
                val ringStroke = Stroke(width = 2.dp.toPx())
                onDrawBehind {
                    drawRect(brush = glowBrush, alpha = glowAlpha.value)
                    val rp = rippleProgress.value
                    if (rp in 0.001f..0.999f) {
                        drawCircle(
                            color = accent.copy(alpha = (1f - rp) * 0.42f),
                            radius = baseRingRadius + rp * maxRingExpand,
                            center = center,
                            style = ringStroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Pure floating edge-less G mark matching #0D0D0D system splash & active theme accent
            GobleLogoMarkAnimated(
                size = 112.dp,
                bodyColor = Color.White,
                accentColor = accent,
                withDarkBadge = false,
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Letter-by-letter LTR reveal so "GOBLE" writes crisply even in Arabic RTL layout
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        wordText.forEachIndexed { idx, ch ->
                            val anim = letterProgress[idx]
                            Text(
                                text = ch.toString(),
                                fontFamily = IbmPlexArabicFontFamily,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (idx == 0) accent else Color.White,
                                modifier = Modifier.graphicsLayer {
                                    val p = anim.value
                                    alpha = p
                                    translationY = (1f - p) * letterOffsetPx
                                    val s = 0.86f + 0.14f * p
                                    scaleX = s
                                    scaleY = s
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .height(2.5.dp)
                            .width(64.dp)
                            .graphicsLayer {
                                val up = underlineProgress.value
                                scaleX = up
                                alpha = (up * 1.4f).coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .background(accent, shape = RoundedCornerShape(999.dp)),
                    )
                }
            }
        }
    }
}
