package com.dailyapps.wakeupalarm.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dailyapps.wakeupalarm.domain.Difficulty
import com.dailyapps.wakeupalarm.domain.TaskType

/**
 * Full-screen Bottom Sheet for selecting the alarm mission and difficulty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionPickerSheet(
    taskType: TaskType,
    difficulty: Difficulty,
    onDismiss: () -> Unit,
    onConfirm: (TaskType, Difficulty) -> Unit
) {
    var selectedTaskType by remember { mutableStateOf(taskType) }
    var selectedDifficulty by remember { mutableStateOf(difficulty) }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Wake-up Mission",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(24.dp))

            Text("Select Task", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            
            TaskType.entries.forEach { type ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedTaskType == type,
                        onClick = { selectedTaskType = type }
                    )
                    Text(
                        text = when(type) {
                            TaskType.MATH -> "Solve Math Problems"
                            TaskType.SHAKE -> "Shake the Device"
                        },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Difficulty", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            
            Difficulty.entries.forEach { diff ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedDifficulty == diff,
                        onClick = { selectedDifficulty = diff }
                    )
                    Text(text = diff.name.lowercase().replaceFirstChar { it.uppercase() }, modifier = Modifier.padding(start = 8.dp))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { onConfirm(selectedTaskType, selectedDifficulty) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirm")
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
