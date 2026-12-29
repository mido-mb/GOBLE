package com.example
import com.example.extra.OfflineModelManager
import com.example.extra.GoogleSync

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.GobleTheme
import com.example.ui.theme.IbmPlexArabicFontFamily
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.gobleEnter
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: GobleAppContainer
    private var incomingActionState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OfflineModelManager.init(this)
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

                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(tween(GobleMotion.SCREEN_MS)),
                        ) {
                            LaunchedEffect(Unit) {
                                delay(GobleMotion.SPLASH_DRAW_MS + GobleMotion.SPLASH_HOLD_MS)
                                showSplash = false
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.background),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                GobleLogoMarkAnimated(size = 82.dp)
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = stringResource(R.string.brand_name),
                                    fontFamily = IbmPlexArabicFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.gobleEnter(key = "splash_brand", delayMs = 260L),
                                )
                            }
                        }
                    }
                }
            }
        }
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
