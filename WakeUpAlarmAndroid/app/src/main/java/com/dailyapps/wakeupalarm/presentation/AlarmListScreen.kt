package com.dailyapps.wakeupalarm.presentation

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dailyapps.wakeupalarm.domain.Alarm
import com.dailyapps.wakeupalarm.domain.DayOfWeek
import com.dailyapps.wakeupalarm.util.PermissionHelper
import com.dailyapps.wakeupalarm.util.PermissionStatus
import com.dailyapps.wakeupalarm.util.VolumeStatus
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    viewModel: AlarmListViewModel = hiltViewModel(),
    onNavigateToEdit: (Long) -> Unit = {}
) {
    val alarms by viewModel.alarms.collectAsState()
    val volumeStatus by viewModel.volumeStatus.collectAsState()
    val context = LocalContext.current

    // Recheck volume status when screen resumes
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkVolumeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Notification permission for Android 13+
    val notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        null
    }

    // Check exact alarm permission for Android 12+
    var canScheduleExactAlarms by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            canScheduleExactAlarms = alarmManager.canScheduleExactAlarms()
        }
    }

    val notificationGranted = notificationPermission?.status?.isGranted ?: true
    val permissionsGranted = notificationGranted && canScheduleExactAlarms

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "PureWake",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            if (permissionsGranted) {
                FloatingActionButton(
                    onClick = { onNavigateToEdit(-1L) },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Alarm")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Show volume warning banner
            VolumeWarningBanner(
                volumeStatus = volumeStatus,
                onFixVolume = { viewModel.fixAlarmVolume() },
                onOpenDndSettings = {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    context.startActivity(intent)
                }
            )

            // Show permission status card
            PermissionStatusCard()

            if (!permissionsGranted) {
                PermissionWarning(
                    context = context,
                    needsNotification = !notificationGranted,
                    needsExactAlarm = !canScheduleExactAlarms,
                    notificationPermission = notificationPermission,
                    onPermissionsChanged = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                            canScheduleExactAlarms = alarmManager.canScheduleExactAlarms()
                        }
                    }
                )
            }

            if (alarms.isEmpty()) {
                EmptyState()
            } else {
                AlarmList(
                    alarms = alarms,
                    onToggle = { alarm -> viewModel.toggleAlarm(alarm) },
                    onDelete = { alarm -> viewModel.deleteAlarm(alarm) },
                    onEdit = { alarm -> onNavigateToEdit(alarm.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionWarning(
    context: Context,
    needsNotification: Boolean,
    needsExactAlarm: Boolean,
    notificationPermission: PermissionState?,
    onPermissionsChanged: () -> Unit
) {
    // Recheck permissions when activity resumes
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onPermissionsChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                "⚠️ Permissions Required",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (needsNotification) {
                Text(
                    "• Notification permission (required for Android 13+)",
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            if (needsExactAlarm) {
                Text(
                    "• Exact alarm scheduling permission",
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Request notification permission button
            if (needsNotification && notificationPermission != null) {
                Button(
                    onClick = { notificationPermission.launchPermissionRequest() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grant Notification Permission")
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Request exact alarm permission button
            if (needsExactAlarm) {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grant Exact Alarm Permission")
                }
            }
        }
    }
}

@Composable
fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "⏰",
                fontSize = 72.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "No alarms yet",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Tap + to add your first alarm",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AlarmList(
    alarms: List<Alarm>,
    onToggle: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
    onEdit: (Alarm) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(alarms, key = { it.id }) { alarm ->
            AlarmItem(
                alarm = alarm,
                onToggle = { onToggle(alarm) },
                onDelete = { onDelete(alarm) },
                onClick = { onEdit(alarm) }
            )
        }
    }
}

@Composable
fun AlarmItem(
    alarm: Alarm,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit = {}
) {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val timeString = timeFormat.format(Date(alarm.timeMillis))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    timeString,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (alarm.isEnabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    }
                )
                if (alarm.label.isNotEmpty()) {
                    Text(
                        alarm.label,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "Difficulty: ${alarm.difficulty.name}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alarm.daysOfWeek.isNotEmpty()) {
                    Text(
                        formatDaysOfWeek(alarm.daysOfWeek),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

fun formatDaysOfWeek(daysOfWeek: Set<DayOfWeek>): String {
    if (daysOfWeek.isEmpty()) return ""

    val dayNames = mapOf(
        DayOfWeek.MONDAY to "Pzt",
        DayOfWeek.TUESDAY to "Sal",
        DayOfWeek.WEDNESDAY to "Çar",
        DayOfWeek.THURSDAY to "Per",
        DayOfWeek.FRIDAY to "Cum",
        DayOfWeek.SATURDAY to "Cmt",
        DayOfWeek.SUNDAY to "Paz"
    )

    val sortedDays = daysOfWeek.sortedBy { it.ordinal }
    val dayStrings = sortedDays.map { dayNames[it] ?: it.name }

    return when {
        daysOfWeek.size == 7 -> "Her gün"
        daysOfWeek.size == 5 && !daysOfWeek.contains(DayOfWeek.SATURDAY) && !daysOfWeek.contains(DayOfWeek.SUNDAY) -> "Hafta içi"
        daysOfWeek.size == 2 && daysOfWeek.contains(DayOfWeek.SATURDAY) && daysOfWeek.contains(DayOfWeek.SUNDAY) -> "Hafta sonu"
        else -> dayStrings.joinToString(", ")
    }
}

@Composable
fun PermissionStatusCard() {
    val context = LocalContext.current
    var permissionStatus by remember { mutableStateOf(PermissionStatus()) }
    var isExpanded by remember { mutableStateOf(false) }

    // Check permissions when screen is visible
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionStatus = PermissionStatus(
                    canShowOnLockScreen = PermissionHelper.canShowOnLockScreen(context),
                    isBatteryOptimizationDisabled = PermissionHelper.isBatteryOptimizationDisabled(context),
                    hasDndAccess = PermissionHelper.hasDndAccess(context)
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        // Initial check
        permissionStatus = PermissionStatus(
            canShowOnLockScreen = PermissionHelper.canShowOnLockScreen(context),
            isBatteryOptimizationDisabled = PermissionHelper.isBatteryOptimizationDisabled(context),
            hasDndAccess = PermissionHelper.hasDndAccess(context)
        )

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val allPermissionsGranted = permissionStatus.canShowOnLockScreen &&
            permissionStatus.isBatteryOptimizationDisabled

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clickable { isExpanded = !isExpanded },
        colors = CardDefaults.cardColors(
            containerColor = if (allPermissionsGranted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (allPermissionsGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (allPermissionsGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (allPermissionsGranted) "✓ Tüm İzinler Verildi" else "⚠ İzinler Gerekli",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (allPermissionsGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (isExpanded) "▲" else "▼",
                    color = if (allPermissionsGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider()
                Spacer(modifier = Modifier.height(12.dp))

                PermissionItem(
                    title = "Kilit Ekranında Göster",
                    description = "Alarmin kilit ekranında açılması için gerekli",
                    isGranted = permissionStatus.canShowOnLockScreen,
                    onClick = { PermissionHelper.openOverlaySettings(context) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                PermissionItem(
                    title = "Pil Optimizasyonu Kapalı",
                    description = "Arka planda çalışma için gerekli",
                    isGranted = permissionStatus.isBatteryOptimizationDisabled,
                    onClick = { PermissionHelper.openBatteryOptimizationSettings(context) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                PermissionItem(
                    title = "Otomatik Başlatma ve Arka Plan",
                    description = "Xiaomi/MIUI için uygulama ayarları",
                    isGranted = null, // Can't detect these Xiaomi-specific permissions
                    onClick = { PermissionHelper.openAppSettings(context) }
                )
            }
        }
    }
}

@Composable
fun PermissionItem(
    title: String,
    description: String,
    isGranted: Boolean?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when (isGranted) {
                true -> Icons.Default.CheckCircle
                false -> Icons.Default.Warning
                null -> Icons.Default.Warning
            },
            contentDescription = null,
            tint = when (isGranted) {
                true -> Color(0xFF4CAF50)
                false -> Color(0xFFF44336)
                null -> Color(0xFFFF9800)
            },
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "Ayarlar →",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun VolumeWarningBanner(
    volumeStatus: VolumeStatus,
    onFixVolume: () -> Unit,
    onOpenDndSettings: () -> Unit
) {
    // Show warning if volume is low
    if (volumeStatus.isVolumeLow) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (volumeStatus.volumePercentage == 0) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    Color(0xFFFFA726) // Orange for warning
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Volume Warning",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (volumeStatus.volumePercentage == 0) "🔇 Alarm Sesi Kapalı!" else "🔉 Alarm Sesi Düşük!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Şu an: %${volumeStatus.volumePercentage} • Alarmın duyulabilmesi için sesi artırın",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
                Button(
                    onClick = onFixVolume,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFFD32F2F)
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Düzelt", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Show separate warning for DND mode
    if (volumeStatus.isDndBlocking) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFD32F2F) // Red for critical
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "DND Warning",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "⚠️ Rahatsız Etmeyin Modu Açık!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Durum: ${volumeStatus.dndDescription} • Alarm engellenebilir",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
                Button(
                    onClick = onOpenDndSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFFD32F2F)
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Ayarlar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
