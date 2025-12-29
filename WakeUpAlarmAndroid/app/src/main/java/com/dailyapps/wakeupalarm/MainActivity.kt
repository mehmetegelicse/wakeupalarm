package com.dailyapps.wakeupalarm

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dailyapps.wakeupalarm.presentation.PureWakeNavigation
import com.dailyapps.wakeupalarm.presentation.Screen
import com.dailyapps.wakeupalarm.ui.theme.WakeUpAlarmTheme
import dagger.hilt.android.AndroidEntryPoint

const val EXTRA_NAVIGATE_TO_WAKEUP = "extra_navigate_to_wakeup"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var startDestination by mutableStateOf(Screen.AlarmList.route)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if we should navigate to wake up summary
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            WakeUpAlarmTheme {
                PureWakeNavigation(startDestination = startDestination)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val shouldNavigateToWakeUp = intent?.getBooleanExtra(EXTRA_NAVIGATE_TO_WAKEUP, false) ?: false
        if (shouldNavigateToWakeUp) {
            startDestination = Screen.WakeUpSummary.route
            // Clear the extra to prevent navigating again on rotation
            intent?.removeExtra(EXTRA_NAVIGATE_TO_WAKEUP)
        }
    }
}
