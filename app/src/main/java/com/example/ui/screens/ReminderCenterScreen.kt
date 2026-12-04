package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.device.LocalReminder
import com.example.device.ReminderScheduler
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReminderCenterScreen() {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf<Long?>(null) }
    var reminders by remember { mutableStateOf(ReminderScheduler.list(context)) }
    var status by remember { mutableStateOf("") }
    var notificationsAllowed by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = it
        if (!it) status = "Notification permission is off. Reminders will be saved, but alerts may not appear."
    }

    fun chooseDateTime() {
        val initial = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val date = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        date.set(Calendar.HOUR_OF_DAY, hour)
                        date.set(Calendar.MINUTE, minute)
                        date.set(Calendar.SECOND, 0)
                        date.set(Calendar.MILLISECOND, 0)
                        selectedTime = date.timeInMillis
                    },
                    initial.get(Calendar.HOUR_OF_DAY),
                    initial.get(Calendar.MINUTE),
                    false
                ).show()
            },
            initial.get(Calendar.YEAR),
            initial.get(Calendar.MONTH),
            initial.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun refresh() {
        reminders = ReminderScheduler.list(context)
    }

    CosmicBackdrop(accentColor = AmberSignal) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Reminder Center", "Private, on-device reminders · Android alarm scheduling")
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("CREATE A REMINDER", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(140) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("What should Mikasa remind you?") },
                        placeholder = { Text("e.g. Take a break, study, call home") },
                        minLines = 2
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { chooseDateTime() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text(selectedTime?.let { SimpleDateFormat("EEE, dd MMM · hh:mm a", Locale.getDefault()).format(Date(it)) } ?: "Choose date & time")
                    }
                    if (!notificationsAllowed) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Allow notifications so Android can show reminder alerts.", color = AmberSignal, style = MaterialTheme.typography.bodySmall)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Allow notifications")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val whenAt = selectedTime
                            if (title.isBlank()) {
                                status = "Write a reminder first."
                            } else if (whenAt == null) {
                                status = "Choose a date and time."
                            } else {
                                ReminderScheduler.schedule(context, title, whenAt)
                                    .onSuccess {
                                        status = "Reminder saved on this phone."
                                        title = ""
                                        selectedTime = null
                                        refresh()
                                    }
                                    .onFailure { status = it.localizedMessage ?: "Could not schedule reminder." }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save reminder")
                    }
                    if (status.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(status, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                SectionHeader("Scheduled on this device (${reminders.size})")
            }
            if (reminders.isEmpty()) {
                item {
                    GlassCard(accentColor = TextSecondary) {
                        Text("No reminders yet", color = TextPrimary)
                        Text("Your reminders stay on this phone and are rescheduled after reboot.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                items(reminders, key = { it.id }) { reminder ->
                    ReminderRow(
                        reminder = reminder,
                        onDelete = {
                            ReminderScheduler.cancel(context, reminder.id)
                            refresh()
                            status = "Reminder deleted."
                        }
                    )
                }
            }
            item {
                GlassCard(accentColor = NeonEmerald) {
                    Text("PRIVACY & RELIABILITY", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    Text(
                        "Reminders are stored locally on this device. They do not upload their text to the cloud. Android may delay alerts during battery-saving or Doze modes; exact-to-the-minute delivery is not guaranteed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(reminder: LocalReminder, onDelete: () -> Unit) {
    GlassCard(accentColor = MikasaCrimson) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(reminder.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text(
                    SimpleDateFormat("EEE, dd MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(reminder.triggerAtMillis)),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = MikasaCrimson)
            }
        }
    }
}
