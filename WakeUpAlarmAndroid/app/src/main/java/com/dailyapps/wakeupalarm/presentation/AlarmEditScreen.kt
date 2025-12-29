package com.dailyapps.wakeupalarm.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dailyapps.wakeupalarm.data.RingtoneProvider
import com.dailyapps.wakeupalarm.domain.DayOfWeek
import com.dailyapps.wakeupalarm.domain.Difficulty
import com.dailyapps.wakeupalarm.domain.TaskType
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditScreen(
    alarmId: Long = -1L,
    onNavigateBack: () -> Unit,
    viewModel: AlarmEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }
    var showMissionPicker by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Alarm Details", fontWeight = FontWeight.Medium) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, "Close")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.saveAlarm() },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Time Picker Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.2f)
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    VerticalTimePicker(
                        hour = uiState.time.hour,
                        minute = uiState.time.minute,
                        onTimeChange = { hour, minute ->
                            viewModel.updateTime(hour, minute)
                        }
                    )
                }

                // Settings Section
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(2f),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DaysSelector(
                            selectedDays = uiState.selectedDays,
                            onDayToggle = { viewModel.toggleDay(it) }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        // Mission Item
                        ListItem(
                            leadingContent = { Icon(Icons.Rounded.Settings, null) },
                            headlineContent = { Text("Mission") },
                            supportingContent = { Text("${uiState.taskType.name} • ${uiState.difficulty.name}") },
                            trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                            modifier = Modifier.clickable { showMissionPicker = true },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )

                        // Ringtone Item
                        ListItem(
                            leadingContent = { Icon(Icons.Rounded.Notifications, null) },
                            headlineContent = { Text("Sound") },
                            supportingContent = { Text(RingtoneProvider.getByFileName(uiState.ringtoneName).name) },
                            trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                            modifier = Modifier.clickable { showSoundPicker = true },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )

                        OutlinedTextField(
                            value = uiState.label,
                            onValueChange = { viewModel.updateLabel(it) },
                            label = { Text("Label") },
                            placeholder = { Text("Wake up...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (alarmId != -1L) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Delete Alarm")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMissionPicker) {
        MissionPickerSheet(
            taskType = uiState.taskType,
            difficulty = uiState.difficulty,
            onDismiss = { showMissionPicker = false },
            onConfirm = { taskType: TaskType, difficulty: Difficulty ->
                viewModel.updateTaskType(taskType)
                viewModel.updateDifficulty(difficulty)
                showMissionPicker = false
            }
        )
    }

    if (showSoundPicker) {
        SoundSelectionSheet(
            currentRingtoneName = uiState.ringtoneName,
            onDismiss = { showSoundPicker = false },
            onSoundSelected = { ringtone ->
                viewModel.updateRingtone(ringtone)
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Alarm?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteAlarm(); showDeleteDialog = false }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerticalTimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberPicker(value = hour, range = 0..23, onValueChange = { onTimeChange(it, minute) })
        Text(":", style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(horizontal = 8.dp))
        NumberPicker(value = minute, range = 0..59, onValueChange = { onTimeChange(hour, it) })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NumberPicker(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val itemCount = range.count()
    val itemHeight = 64.dp
    val pickerHeight = itemHeight * 3 
    
    val middleIndex = 50000
    val offset = middleIndex - (middleIndex % itemCount)
    
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = offset + value - 1)

    // Dışarıdan gelen value değiştiğinde listeyi senkronize et (Örn: Veri yüklendiğinde)
    LaunchedEffect(value) {
        val centerIndex = listState.firstVisibleItemIndex + 1
        val currentPickerValue = ((centerIndex - offset) % itemCount + itemCount) % itemCount
        if (currentPickerValue != value && !listState.isScrollInProgress) {
            listState.scrollToItem(offset + value - 1)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .map { index -> 
                val centerIndex = index + 1
                ((centerIndex - offset) % itemCount + itemCount) % itemCount 
            }
            .distinctUntilChanged()
            .collect { actualValue ->
                // Sadece kullanıcı kaydırdığında ViewModel'i güncelle
                if (actualValue != value && listState.isScrollInProgress) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(actualValue)
                }
            }
    }

    Box(
        modifier = Modifier
            .width(80.dp)
            .height(pickerHeight),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
            shape = RoundedCornerShape(12.dp)
        ) {}
        
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(100000) { index ->
                val itemValue = ((index - offset) % itemCount + itemCount) % itemCount
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%02d", itemValue),
                        style = MaterialTheme.typography.displayMedium,
                        color = if (itemValue == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

@Composable
fun DaysSelector(selectedDays: Set<DayOfWeek>, onDayToggle: (DayOfWeek) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        DayOfWeek.entries.forEach { day ->
            val isSelected = selectedDays.contains(day)
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                border = BorderStroke(1.dp, if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline),
                onClick = { onDayToggle(day) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(day.name.take(1), color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
