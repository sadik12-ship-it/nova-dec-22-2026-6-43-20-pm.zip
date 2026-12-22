package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.ai.configureAppCheck
import com.example.ui.NovaApp
import com.example.ui.NovaDestination
import com.example.ui.NovaViewModel
import com.example.ui.theme.NovaTheme

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_START_VOICE = "extra_start_voice"
        const val EXTRA_OPEN_REMINDERS = "extra_open_reminders"
    }

    private val viewModel: NovaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        handleLaunchIntent(intent)

        setContent {
            NovaTheme {
                NovaApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        when {
            intent.getBooleanExtra(EXTRA_START_VOICE, false) ||
                intent.action == Intent.ACTION_ASSIST -> {
                intent.removeExtra(EXTRA_START_VOICE)
                viewModel.navigateTo(NovaDestination.VOICE)
                val micGranted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (micGranted) {
                    viewModel.startVoiceListening()
                }
            }
            intent.getBooleanExtra(EXTRA_OPEN_REMINDERS, false) -> {
                intent.removeExtra(EXTRA_OPEN_REMINDERS)
                viewModel.navigateTo(NovaDestination.REMINDERS)
            }
        }
    }
}
