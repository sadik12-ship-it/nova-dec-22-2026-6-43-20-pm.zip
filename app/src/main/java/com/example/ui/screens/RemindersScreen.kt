package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReminderEntity
import com.example.service.ReminderScheduler
import com.example.ui.theme.NovaBackgroundGradient
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaError
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.NovaPurpleLight
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    onCreateReminder: (title: String, message: String, hour: Int, minute: Int, repeatDaily: Boolean) -> Unit,
    onToggleReminder: (ReminderEntity, Boolean) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onQuickSetting: (String) -> Unit,
    onToggleFlashlight: (Boolean) -> Unit,
    onAddQuickSettingsTile: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showCreateSheet by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }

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
                    text = "Reminders & Controls",
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaTextPrimary,
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quick Settings Tile Setup Banner
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onAddQuickSettingsTile)
                            .testTag("add_qs_tile_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = NovaSurfaceElevated,
                        border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NovaCyan.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Widgets,
                                    contentDescription = null,
                                    tint = NovaCyan,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Settings Voice Tile",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NovaTextPrimary,
                                )
                                Text(
                                    text = "Tap to add NOVA Voice directly to your pull-down bar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaTextSecondary,
                                )
                            }
                        }
                    }
                }

                // Quick Device Controls
                item {
                    Text(
                        text = "Phone Controls",
                        style = MaterialTheme.typography.titleSmall,
                        color = NovaPurpleLight,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DeviceTile(
                                icon = Icons.Rounded.FlashlightOn,
                                label = if (torchOn) "Torch ON" else "Flashlight",
                                active = torchOn,
                                accent = NovaCyan,
                                onClick = {
                                    torchOn = !torchOn
                                    onToggleFlashlight(torchOn)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            DeviceTile(
                                icon = Icons.Rounded.Wifi,
                                label = "Wi-Fi Panel",
                                active = false,
                                accent = NovaBlue,
                                onClick = { onQuickSetting("wifi") },
                                modifier = Modifier.weight(1f),
                            )
                            DeviceTile(
                                icon = Icons.Rounded.Bluetooth,
                                label = "Bluetooth",
                                active = false,
                                accent = NovaPurpleLight,
                                onClick = { onQuickSetting("bluetooth") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DeviceTile(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                label = "Volume",
                                active = false,
                                accent = NovaPurple,
                                onClick = { onQuickSetting("volume") },
                                modifier = Modifier.weight(1f),
                            )
                            DeviceTile(
                                icon = Icons.Rounded.BrightnessHigh,
                                label = "Display",
                                active = false,
                                accent = NovaSuccess,
                                onClick = { onQuickSetting("brightness") },
                                modifier = Modifier.weight(1f),
                            )
                            DeviceTile(
                                icon = Icons.Rounded.DoNotDisturbOn,
                                label = "DND",
                                active = false,
                                accent = NovaError,
                                onClick = { onQuickSetting("dnd") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DeviceTile(
                                icon = Icons.Rounded.BatterySaver,
                                label = "Battery",
                                active = false,
                                accent = NovaSuccess,
                                onClick = { onQuickSetting("battery") },
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.weight(2f))
                        }
                    }
                }

                // Scheduled Notifications Header
                item {
                    Text(
                        text = "Scheduled Notifications",
                        style = MaterialTheme.typography.titleSmall,
                        color = NovaBlue,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                if (reminders.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = NovaSurfaceElevated,
                            border = BorderStroke(1.dp, NovaBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = NovaBlue.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "No scheduled notifications yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NovaTextPrimary,
                                )
                                Text(
                                    text = "Say \"সকাল ৭:০০ এর সময় আমায় Notification দাও\" in chat or tap + below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaTextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(reminders, key = { it.id }) { reminder ->
                        ReminderRowCard(
                            reminder = reminder,
                            onToggle = { enabled -> onToggleReminder(reminder, enabled) },
                            onDelete = { onDeleteReminder(reminder) },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = NovaBlue,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .testTag("add_reminder_fab"),
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = "Create reminder")
        }
    }

    if (showCreateSheet) {
        val timePickerState = rememberTimePickerState(initialHour = 7, initialMinute = 0, is24Hour = false)
        var title by remember { mutableStateOf("Morning Reminder") }
        var message by remember { mutableStateOf("Good morning! Time to start your day.") }
        var repeatDaily by remember { mutableStateOf(true) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NovaSurface,
            contentColor = NovaTextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Schedule Notification",
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaTextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
                TimePicker(state = timePickerState)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaPurple,
                        unfocusedBorderColor = NovaBorder,
                        focusedTextColor = NovaTextPrimary,
                        unfocusedTextColor = NovaTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Notification message") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaPurple,
                        unfocusedBorderColor = NovaBorder,
                        focusedTextColor = NovaTextPrimary,
                        unfocusedTextColor = NovaTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repeatDaily = !repeatDaily },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = repeatDaily,
                        onCheckedChange = { repeatDaily = it },
                        colors = CheckboxDefaults.colors(checkedColor = NovaPurple),
                    )
                    Text("Repeat every day", style = MaterialTheme.typography.bodyMedium, color = NovaTextPrimary)
                }
                Button(
                    onClick = {
                        onCreateReminder(
                            title.trim(),
                            message.trim(),
                            timePickerState.hour,
                            timePickerState.minute,
                            repeatDaily,
                        )
                        showCreateSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaPurple),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Set Notification", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DeviceTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.22f) else NovaSurfaceElevated,
        border = BorderStroke(1.dp, if (active) accent else NovaBorder),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else accent.copy(alpha = 0.9f),
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NovaTextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReminderRowCard(
    reminder: ReminderEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NovaSurfaceElevated,
        border = BorderStroke(1.dp, if (reminder.isEnabled) NovaBlue.copy(alpha = 0.45f) else NovaBorder),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = ReminderScheduler.formatTime(reminder.hour, reminder.minute),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (reminder.isEnabled) NovaCyan else NovaTextSecondary,
                )
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NovaTextPrimary,
                )
                Text(
                    text = if (reminder.isRepeatingDaily) "Daily notification" else ReminderScheduler.formatDateTime(reminder.triggerAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaTextSecondary,
                )
            }
            Switch(
                checked = reminder.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = NovaBlue,
                ),
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = NovaError,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
