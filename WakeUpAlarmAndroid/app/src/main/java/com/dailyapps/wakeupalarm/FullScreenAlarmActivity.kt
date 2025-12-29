package com.dailyapps.wakeupalarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dailyapps.wakeupalarm.domain.TaskType
import com.dailyapps.wakeupalarm.presentation.FullScreenAlarmViewModel
import com.dailyapps.wakeupalarm.service.ACTION_STOP_ALARM
import com.dailyapps.wakeupalarm.service.AlarmService
import com.dailyapps.wakeupalarm.ui.theme.WakeUpAlarmTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlin.random.Random

private const val EXTRA_ALARM_ID = "extra_alarm_id"

/**
 * Full-screen activity that appears over the lock screen when alarm fires.
 * Forces the user to solve a math puzzle or shake to dismiss the alarm.
 *
 * CRITICAL: Uses proper window flags and KeyguardManager for lock screen display.
 */
@AndroidEntryPoint
class FullScreenAlarmActivity : ComponentActivity() {

    private var alarmId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Intent'ten alarmId'yi al - doğru key ile
        alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        Log.d("FullScreenAlarm", "Received alarmId: $alarmId")

        // CRITICAL: Setup window flags for lock screen display and wake up
        setupLockScreenAndWakeUp()

        setContent {
            WakeUpAlarmTheme {
                FullScreenAlarmContent(
                    alarmId = alarmId,
                    onDismiss = { dismissAlarm() }
                )
            }
        }
    }

    /**
     * CRITICAL FIX for Bug 2: Lock Screen Wake-Up
     * This method ensures the activity shows on the lock screen and wakes up the device
     * Includes special handling for Xiaomi/MIUI devices
     */
    private fun setupLockScreenAndWakeUp() {
        // For Android 8.1 (API 27) and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)

            // Dismiss keyguard (unlock screen) - requires permission on some devices
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                keyguardManager.requestDismissKeyguard(this, null)
            }
        } else {
            // For older Android versions (API 26-27)
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }

        // CRITICAL for Xiaomi/MIUI: Additional window flags
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )

        // Make sure the activity is shown above lock screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        // Ensure activity appears over lock screen
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    private fun dismissAlarm() {
        // Stop the alarm service
        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        startService(stopIntent)

        // Launch MainActivity with wake up summary
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TO_WAKEUP, true)
        }
        startActivity(mainIntent)

        // Close this activity
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Prevent back button from dismissing alarm
        // User must solve the puzzle
        // Don't call super.onBackPressed()
    }
}

@Composable
fun FullScreenAlarmContent(
    alarmId: Long,
    onDismiss: () -> Unit,
    viewModel: FullScreenAlarmViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Show loading state while fetching alarm details
    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    // Switch between Math and Shake based on taskType from database
    when (uiState.taskType) {
        TaskType.MATH -> MathPuzzleScreen(
            difficulty = uiState.difficulty,
            onDismiss = onDismiss
        )
        TaskType.SHAKE -> ShakePuzzleScreen(
            onDismiss = onDismiss
        )
    }
}

@Composable
fun MathPuzzleScreen(
    difficulty: com.dailyapps.wakeupalarm.domain.Difficulty,
    onDismiss: () -> Unit
) {
    var mathProblem by remember { mutableStateOf(generateMathProblem(difficulty)) }
    var userAnswer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.error
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Alarm icon and title
            Text(
                text = "⏰",
                fontSize = 72.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                text = "ALARM!",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            // Math problem
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Solve this to stop the alarm:",
                        fontSize = 16.sp,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Text(
                        text = mathProblem.question,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    OutlinedTextField(
                        value = userAnswer,
                        onValueChange = { userAnswer = it },
                        label = { Text("Your Answer") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        )
                    )

                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            // Submit button
            Button(
                onClick = {
                    val answer = userAnswer.toIntOrNull()
                    if (answer == mathProblem.answer) {
                        onDismiss()
                    } else {
                        errorMessage = "Wrong answer! Try again."
                        mathProblem = generateMathProblem(difficulty)
                        userAnswer = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = "SUBMIT",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ShakePuzzleScreen(
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.error
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "📳",
                fontSize = 72.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                text = "SHAKE YOUR PHONE!",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            Card(
                modifier = Modifier.padding(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Shake your device vigorously to dismiss the alarm",
                        fontSize = 16.sp,
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // TODO: Implement shake detection using accelerometer sensor
            // For now, show a temporary dismiss button
            Button(
                onClick = { onDismiss() },
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Text("Dismiss (Shake not yet implemented)")
            }
        }
    }
}

data class MathProblem(
    val question: String,
    val answer: Int
)

fun generateMathProblem(difficulty: com.dailyapps.wakeupalarm.domain.Difficulty): MathProblem {
    return when (difficulty) {
        com.dailyapps.wakeupalarm.domain.Difficulty.EASY -> {
            val num1 = Random.nextInt(10, 50)
            val num2 = Random.nextInt(10, 50)
            val operation = Random.nextInt(0, 2)
            when (operation) {
                0 -> MathProblem("$num1 + $num2 = ?", num1 + num2)
                else -> MathProblem("$num1 - $num2 = ?", num1 - num2)
            }
        }
        com.dailyapps.wakeupalarm.domain.Difficulty.MEDIUM -> {
            val num1 = Random.nextInt(5, 20)
            val num2 = Random.nextInt(2, 12)
            MathProblem("$num1 × $num2 = ?", num1 * num2)
        }
        com.dailyapps.wakeupalarm.domain.Difficulty.HARD -> {
            val num1 = Random.nextInt(10, 30)
            val num2 = Random.nextInt(5, 15)
            val num3 = Random.nextInt(2, 10)
            val intermediate = num1 + num2
            val answer = intermediate * num3
            MathProblem("($num1 + $num2) × $num3 = ?", answer)
        }
    }
}
