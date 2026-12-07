package com.example.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.TvOffReminder
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    reminders: List<TvOffReminder>,
    onAddReminder: (title: String, hour: Int, minute: Int, repeatDaily: Boolean, autoSendTvOff: Boolean) -> Unit,
    onAddQuickTimer: (minutes: Int) -> Unit,
    onToggleReminder: (Int, Boolean) -> Unit,
    onDeleteReminder: (Int) -> Unit,
    onTestReminder: (TvOffReminder) -> Unit
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanMobileCard(elevated = true) {
                CleanSectionHeader(
                    icon = Icons.Rounded.Alarm,
                    title = "TV Auto-Off Reminders",
                    subtitle = "Get an exact-time alert & auto-send TV Off signal when it's bedtime"
                )

                CleanPrimaryPillButton(
                    label = "Create Custom Time Reminder",
                    icon = Icons.Rounded.AddAlarm,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "reminders_create_custom"
                )

                Text(
                    text = "Quick One-Tap Timers",
                    color = CleanTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanToggleChip(
                        label = "+15 min",
                        selected = false,
                        onClick = { onAddQuickTimer(15) },
                        testTag = "reminder_quick_15m"
                    )
                    CleanToggleChip(
                        label = "+30 min",
                        selected = false,
                        onClick = { onAddQuickTimer(30) },
                        testTag = "reminder_quick_30m"
                    )
                    CleanToggleChip(
                        label = "+1 hour",
                        selected = false,
                        onClick = { onAddQuickTimer(60) },
                        testTag = "reminder_quick_60m"
                    )
                    CleanToggleChip(
                        label = "10:30 PM Daily",
                        selected = false,
                        onClick = { onAddReminder("Night TV Off", 22, 30, true, true) },
                        testTag = "reminder_quick_2230"
                    )
                    CleanToggleChip(
                        label = "11:00 PM Daily",
                        selected = false,
                        onClick = { onAddReminder("Late Sleep TV Off", 23, 0, true, true) },
                        testTag = "reminder_quick_2300"
                    )
                }
            }
        }

        if (reminders.isEmpty()) {
            item {
                CleanMobileCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "No reminders yet",
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No TV Auto-Off Reminders Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = CleanTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap a quick timer above or create an exact-time schedule. At the exact minute, your phone notifies you and can automatically turn off the TV.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanTextSecondary
                        )
                    }
                }
            }
        } else {
            items(reminders, key = { it.id }) { reminder ->
                ReminderItemCard(
                    reminder = reminder,
                    onToggle = { onToggleReminder(reminder.id, it) },
                    onTest = { onTestReminder(reminder) },
                    onDelete = { onDeleteReminder(reminder.id) }
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateReminderDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, hour, minute, repeatDaily, autoSend ->
                onAddReminder(title, hour, minute, repeatDaily, autoSend)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ReminderItemCard(
    reminder: TvOffReminder,
    onToggle: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    CleanMobileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.formattedTime12h(),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (reminder.enabled) Color.White else CleanTextSecondary
                )
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (reminder.enabled) Color.White else CleanTextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = CleanTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (reminder.repeatDaily) "Daily" else "Once",
                            color = CleanTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = CleanTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (reminder.autoSendTvOff) "Auto TV-Off + Alert" else "Alert Only",
                            color = CleanTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Switch(
                checked = reminder.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = Color.White,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFF333333)
                ),
                modifier = Modifier.testTag("reminder_toggle_${reminder.id}")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CleanPrimaryPillButton(
                label = "Test Alert",
                icon = Icons.Rounded.NotificationsActive,
                inverted = false,
                onClick = onTest,
                modifier = Modifier.weight(1f),
                testTag = "reminder_test_${reminder.id}"
            )
            CleanPrimaryPillButton(
                label = "Delete",
                icon = Icons.Rounded.DeleteOutline,
                inverted = false,
                onClick = onDelete,
                testTag = "reminder_delete_${reminder.id}"
            )
        }
    }
}

@Composable
private fun CreateReminderDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, hour: Int, minute: Int, repeatDaily: Boolean, autoSendTvOff: Boolean) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("Bedtime TV Off") }
    var hour12 by rememberSaveable { mutableIntStateOf(10) }
    var minute by rememberSaveable { mutableIntStateOf(30) }
    var isPm by rememberSaveable { mutableStateOf(true) }
    var repeatDaily by rememberSaveable { mutableStateOf(true) }
    var autoSendOff by rememberSaveable { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text("Schedule TV Auto-Off", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = CleanHairline,
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = CleanTextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_dialog_title")
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0A0A0A),
                    border = BorderStroke(1.dp, CleanHairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeStepperColumn(
                            value = String.format(Locale.US, "%02d", hour12),
                            onIncrement = { hour12 = if (hour12 >= 12) 1 else hour12 + 1 },
                            onDecrement = { hour12 = if (hour12 <= 1) 12 else hour12 - 1 },
                            label = "Hour"
                        )
                        Text(":", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        TimeStepperColumn(
                            value = String.format(Locale.US, "%02d", minute),
                            onIncrement = { minute = (minute + 5) % 60 },
                            onDecrement = { minute = if (minute < 5) 55 else minute - 5 },
                            label = "Min"
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CleanToggleChip(
                                label = "AM",
                                selected = !isPm,
                                onClick = { isPm = false }
                            )
                            CleanToggleChip(
                                label = "PM",
                                selected = isPm,
                                onClick = { isPm = true }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Repeat Every Day", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = repeatDaily,
                        onCheckedChange = { repeatDaily = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Send TV Off Signal", color = Color.White, fontSize = 14.sp)
                        Text(
                            text = "Sends power-off command over Wi-Fi/BT at alarm time",
                            color = CleanTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = autoSendOff,
                        onCheckedChange = { autoSendOff = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White
                        )
                    )
                }
            }
        },
        confirmButton = {
            CleanPrimaryPillButton(
                label = "Save Reminder",
                icon = Icons.Rounded.Add,
                onClick = {
                    val hour24 = when {
                        !isPm && hour12 == 12 -> 0
                        isPm && hour12 != 12 -> hour12 + 12
                        else -> hour12
                    }
                    onConfirm(title, hour24, minute, repeatDaily, autoSendOff)
                },
                testTag = "reminder_dialog_save"
            )
        },
        dismissButton = {
            CleanPrimaryPillButton(
                label = "Cancel",
                inverted = false,
                onClick = onDismiss,
                testTag = "reminder_dialog_cancel"
            )
        }
    )
}

@Composable
private fun TimeStepperColumn(
    value: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onIncrement) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Increase $label", tint = Color.White)
        }
        Text(
            text = value,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        IconButton(onClick = onDecrement) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Decrease $label", tint = Color.White)
        }
    }
}
