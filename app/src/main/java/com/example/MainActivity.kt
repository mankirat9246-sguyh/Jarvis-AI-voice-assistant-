package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.JarvisViewModel
import com.example.ui.JarvisVoiceScreen
import com.example.ui.theme.JarvisVoiceTheme

class MainActivity : ComponentActivity() {
    private val viewModel: JarvisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Full-bleed edge-to-edge dark obsidian system bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val micLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                viewModel.onMicPermissionResult(granted)
            }

            LaunchedEffect(Unit) {
                val alreadyGranted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.onMicPermissionResult(alreadyGranted)
                if (!alreadyGranted) {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            JarvisVoiceTheme(
                accentPrimary = uiState.activeCharacter.primaryColor,
                accentSecondary = uiState.activeCharacter.secondaryColor,
            ) {
                JarvisVoiceScreen(
                    uiState = uiState,
                    onRequestMicPermission = {
                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOrbClick = viewModel::onOrbClicked,
                    onSelectCharacter = { num -> viewModel.switchCharacter(num, speakGreeting = true) },
                    onCycleCharacter = viewModel::cycleCharacter,
                    onToggleWakeMode = viewModel::toggleWakeMode,
                    onOpenSettings = viewModel::openSettings,
                    onScriptModeChange = viewModel::setScriptMode,
                    onAutoListenChange = viewModel::setAutoListen,
                    onRgbGlowChange = viewModel::setRgbGlow,
                    onSpeechRateChange = viewModel::setSpeechRate,
                    onPitchOffsetChange = viewModel::setPitchOffset,
                    onVoiceSelected = viewModel::setPreferredVoice,
                    onQuickAction = viewModel::triggerQuickAction,
                    onToggleTorch = viewModel::toggleTorch,
                    onSubmitTextCommand = viewModel::submitTextCommand,
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onHostPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHostResume()
    }
}
