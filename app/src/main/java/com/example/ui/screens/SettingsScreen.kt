package com.example.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.NovaSettings
import com.example.ui.theme.NovaBackgroundGradient
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaError
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.NovaPurpleLight
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary

@Composable
fun SettingsScreen(
    settings: NovaSettings,
    onLanguageChange: (String) -> Unit,
    onMemoryToggle: (Boolean) -> Unit,
    onAutoSpeakToggle: (Boolean) -> Unit,
    onDefaultWebSearchToggle: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onAddQuickSettingsTile: () -> Unit,
    onClearAllChats: () -> Unit,
    onClearAllMemories: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true
    val exactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    } else true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBackgroundGradient),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = NovaTextPrimary,
                    )
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaTextPrimary,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionLabel("Assistant Language")
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NovaSurfaceElevated,
                        border = BorderStroke(1.dp, NovaBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("auto" to "Auto", "bn" to "বাংলা", "en" to "English").forEach { (code, label) ->
                                FilterChip(
                                    selected = settings.language == code,
                                    onClick = { onLanguageChange(code) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NovaPurple.copy(alpha = 0.25f),
                                        selectedLabelColor = NovaPurpleLight,
                                    ),
                                )
                            }
                        }
                    }
                }

                item {
                    SectionLabel("Intelligence & Voice")
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NovaSurfaceElevated,
                        border = BorderStroke(1.dp, NovaBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ToggleRow(
                                title = "Remember Context (Memory)",
                                subtitle = "Use saved facts across all chats",
                                checked = settings.memoryEnabled,
                                onCheckedChange = onMemoryToggle,
                            )
                            ToggleRow(
                                title = "Default Web Search",
                                subtitle = "Search the web automatically on every question",
                                checked = settings.defaultWebSearch,
                                onCheckedChange = onDefaultWebSearchToggle,
                            )
                            ToggleRow(
                                title = "Auto-Speak Replies",
                                subtitle = "Read NOVA answers aloud automatically",
                                checked = settings.autoSpeakReplies,
                                onCheckedChange = onAutoSpeakToggle,
                            )
                            Column {
                                Text(
                                    text = "Voice Speed: ${String.format("%.1fx", settings.speechRate)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NovaTextPrimary,
                                )
                                Slider(
                                    value = settings.speechRate,
                                    onValueChange = onSpeechRateChange,
                                    valueRange = 0.6f..1.6f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = NovaPurpleLight,
                                        activeTrackColor = NovaPurple,
                                    ),
                                )
                            }
                        }
                    }
                }

                item {
                    SectionLabel("Quick Settings & Permissions")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionSettingRow(
                            icon = Icons.Rounded.Widgets,
                            title = "Add NOVA Voice Tile",
                            subtitle = "Launch voice assistant from Quick Settings shade",
                            status = "Setup",
                            statusColor = NovaCyan,
                            onClick = onAddQuickSettingsTile,
                        )
                        ActionSettingRow(
                            icon = Icons.Rounded.Mic,
                            title = "Microphone Permission",
                            subtitle = "Required for live voice chat",
                            status = if (micGranted) "Granted" else "Grant",
                            statusColor = if (micGranted) NovaSuccess else NovaPurpleLight,
                            onClick = onRequestMicPermission,
                        )
                        ActionSettingRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Notification Permission",
                            subtitle = "Needed to deliver 7:00 AM alerts and reminders",
                            status = if (notifGranted) "Granted" else "Grant",
                            statusColor = if (notifGranted) NovaSuccess else NovaBlue,
                            onClick = onRequestNotifPermission,
                        )
                        ActionSettingRow(
                            icon = Icons.Rounded.Alarm,
                            title = "Exact Alarms",
                            subtitle = "Ensures reminders fire right on the minute",
                            status = if (exactAlarmGranted) "Enabled" else "Allow",
                            statusColor = if (exactAlarmGranted) NovaSuccess else NovaCyan,
                            onClick = onOpenExactAlarmSettings,
                        )
                    }
                }

                item {
                    SectionLabel("Data Management")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionSettingRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Clear Chat History",
                            subtitle = "Removes all saved conversations from this device",
                            status = "Clear",
                            statusColor = NovaError,
                            onClick = onClearAllChats,
                        )
                        ActionSettingRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Clear All Memories",
                            subtitle = "Removes all saved personal facts",
                            status = "Clear",
                            statusColor = NovaError,
                            onClick = onClearAllMemories,
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "NOVA · com.sadik.nova · Powered by Gemini AI Logic",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaTextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = NovaPurpleLight,
        modifier = Modifier.padding(bottom = 6.dp, start = 4.dp),
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = NovaTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NovaPurple,
            ),
        )
    }
}

@Composable
private fun ActionSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    status: String,
    statusColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = NovaSurfaceElevated,
        border = BorderStroke(1.dp, NovaBorder),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = statusColor)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = NovaTextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = statusColor.copy(alpha = 0.16f),
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
