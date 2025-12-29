package com.dailyapps.wakeupalarm.presentation

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dailyapps.wakeupalarm.data.AppRingtone
import com.dailyapps.wakeupalarm.data.RingtoneProvider

/**
 * Full-screen Bottom Sheet for selecting custom alarm sounds.
 * Save button is fixed at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSelectionSheet(
    currentRingtoneName: String,
    onDismiss: () -> Unit,
    onSoundSelected: (AppRingtone) -> Unit
) {
    val context = LocalContext.current
    val allRingtones = remember { RingtoneProvider.getAllRingtones() }
    val currentRingtone = remember(currentRingtoneName) {
        RingtoneProvider.getByFileName(currentRingtoneName)
    }

    var selectedRingtone by remember { mutableStateOf(currentRingtone) }
    var previewingRingtone by remember { mutableStateOf<AppRingtone?>(null) }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mediaPlayerManager = remember { MediaPlayerManager(context) }

    DisposableEffect(Unit) {
        onDispose { mediaPlayerManager.release() }
    }

    ModalBottomSheet(
        onDismissRequest = {
            mediaPlayerManager.stop()
            onDismiss()
        },
        sheetState = sheetState,
        dragHandle = null,
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Select Sound", fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Button(
                        onClick = {
                            mediaPlayerManager.stop()
                            onSoundSelected(selectedRingtone)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .height(56.dp)
                    ) {
                        Text("Save Sound", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allRingtones) { ringtone ->
                    SoundItem(
                        ringtone = ringtone,
                        isSelected = selectedRingtone.fileName == ringtone.fileName,
                        isPreviewing = previewingRingtone?.fileName == ringtone.fileName,
                        onClick = { selectedRingtone = ringtone },
                        onPreviewToggle = {
                            if (previewingRingtone?.fileName == ringtone.fileName) {
                                mediaPlayerManager.stop()
                                previewingRingtone = null
                            } else {
                                mediaPlayerManager.play(ringtone.fileName)
                                previewingRingtone = ringtone
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundItem(
    ringtone: AppRingtone,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onClick: () -> Unit,
    onPreviewToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Text(
                text = ringtone.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )

            IconButton(onClick = onPreviewToggle) {
                Icon(
                    imageVector = if (isPreviewing) Icons.Default.Close else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (isPreviewing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private class MediaPlayerManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    fun play(fileName: String) {
        stop()
        try {
            val soundId = context.resources.getIdentifier(fileName, "raw", context.packageName)
            if (soundId == 0) return
            mediaPlayer = MediaPlayer.create(context, soundId).apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setOnCompletionListener { release() }
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        try { mediaPlayer?.stop() } catch (e: Exception) {}
        mediaPlayer?.release()
        mediaPlayer = null
    }

    fun release() = stop()
}
