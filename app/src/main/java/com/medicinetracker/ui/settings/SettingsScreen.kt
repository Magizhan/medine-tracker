package com.medicinetracker.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medicinetracker.data.database.entity.MedicineEntity
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.ui.theme.*
import com.medicinetracker.util.DateUtils
import com.medicinetracker.util.TimeSlotCalculator
import com.medicinetracker.viewmodel.MedicineWithSchedules
import com.medicinetracker.viewmodel.SettingsViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: MedicineRepository,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repository))
) {
    val medicines by viewModel.medicines.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<MedicineEntity?>(null) }
    var showAddScheduleFor by remember { mutableStateOf<MedicineEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Notifications section
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = Primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Notifications", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text("Reminders & alarms", style = MaterialTheme.typography.labelMedium, color = PendingGrey)
                        }
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { viewModel.toggleNotifications(it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = Primary)
                    )
                }
            }
        }

        // Medications section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Medications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = PrimaryLight)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        // Medicine list
        items(medicines) { medWithSchedules ->
            MedicineCard(
                medWithSchedules = medWithSchedules,
                onDelete = { showDeleteDialog = medWithSchedules.medicine },
                onAddSchedule = { showAddScheduleFor = medWithSchedules.medicine },
                onDeleteSchedule = { viewModel.deleteSchedule(it) }
            )
        }

        // App info
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Medicine Tracker v1.0", style = MaterialTheme.typography.bodyMedium, color = PendingGrey)
                    Text("All data stored locally on this device", style = MaterialTheme.typography.labelMedium, color = PendingGrey)
                }
            }
        }
    }

    // Add medicine dialog (with schedule)
    if (showAddDialog) {
        AddMedicineDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, generic, type, eye, frequency, startDate, endDate, customTimes ->
                viewModel.addMedicineWithSchedule(name, generic, type, eye, frequency, startDate, endDate, customTimes)
                showAddDialog = false
            }
        )
    }

    // Add schedule to existing medicine
    showAddScheduleFor?.let { medicine ->
        AddScheduleDialog(
            medicineName = medicine.name,
            onDismiss = { showAddScheduleFor = null },
            onAdd = { eye, frequency, startDate, endDate, customTimes ->
                viewModel.addSchedule(medicine.id, eye, frequency, startDate, endDate, customTimes)
                showAddScheduleFor = null
            }
        )
    }

    // Delete confirmation
    showDeleteDialog?.let { medicine ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete ${medicine.name}?") },
            text = { Text("This will remove the medicine and all its schedules. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMedicine(medicine)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MissedRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun MedicineCard(
    medWithSchedules: MedicineWithSchedules,
    onDelete: () -> Unit,
    onAddSchedule: () -> Unit,
    onDeleteSchedule: (MedicineScheduleEntity) -> Unit
) {
    val med = medWithSchedules.medicine
    val schedules = medWithSchedules.schedules

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(med.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    if (med.genericName.isNotEmpty()) {
                        Text(med.genericName, style = MaterialTheme.typography.labelMedium, color = PendingGrey)
                    }
                    Text(
                        med.type.replace("_", " "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Primary
                    )
                }
                IconButton(onClick = onAddSchedule) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Add Schedule", tint = Primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MissedRed.copy(alpha = 0.7f))
                }
            }

            if (schedules.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                schedules.forEach { schedule ->
                    val startDate = LocalDate.ofEpochDay(schedule.startDate)
                    val endDate = LocalDate.ofEpochDay(schedule.endDate)
                    val times = TimeSlotCalculator.jsonToTimeSlots(schedule.timeSlotMinutes)
                    val timesStr = times.joinToString(", ") { TimeSlotCalculator.formatMinutes(it) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${schedule.eye} eye  |  ${schedule.frequencyPerDay}x/day",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "$startDate to $endDate",
                                style = MaterialTheme.typography.labelMedium,
                                color = PendingGrey
                            )
                            Text(
                                timesStr,
                                style = MaterialTheme.typography.labelMedium,
                                color = Primary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSchedule(schedule) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = PendingGrey, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

// Shared composable for time entry (used in both dialogs)
@Composable
fun TimeEntrySection(
    frequency: String,
    customTimes: List<Int>,
    onCustomTimesChange: (List<Int>) -> Unit
) {
    var customTimeHour by remember { mutableStateOf("") }
    var customTimeMinute by remember { mutableStateOf("") }

    Text("Times", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

    // Auto-calculated times from frequency
    val freq = frequency.toIntOrNull() ?: 1
    val autoTimes = TimeSlotCalculator.calculateTimeSlots(freq)
    Text(
        "Auto: ${autoTimes.joinToString(", ") { TimeSlotCalculator.formatMinutes(it) }}",
        style = MaterialTheme.typography.labelMedium,
        color = PendingGrey
    )

    Spacer(modifier = Modifier.height(4.dp))

    // Custom time override
    Text("Add custom time (overrides auto times):", style = MaterialTheme.typography.labelMedium)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = customTimeHour,
            onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) customTimeHour = v },
            label = { Text("HH") },
            placeholder = { Text("19") },
            singleLine = true,
            modifier = Modifier.width(76.dp)
        )
        Text(":", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = customTimeMinute,
            onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) customTimeMinute = v },
            label = { Text("MM") },
            placeholder = { Text("30") },
            singleLine = true,
            modifier = Modifier.width(76.dp)
        )
        FilledTonalButton(
            onClick = {
                val h = customTimeHour.toIntOrNull() ?: -1
                val m = customTimeMinute.toIntOrNull() ?: -1
                if (h in 0..23 && m in 0..59) {
                    val minutes = h * 60 + m
                    if (minutes !in customTimes) {
                        onCustomTimesChange((customTimes + minutes).sorted())
                    }
                    customTimeHour = ""
                    customTimeMinute = ""
                }
            }
        ) { Text("Add") }
    }

    // Show added custom times as chips
    if (customTimes.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text("Custom times (will be used instead of auto):", style = MaterialTheme.typography.labelMedium, color = Primary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            customTimes.forEach { t ->
                AssistChip(
                    onClick = { onCustomTimesChange(customTimes - t) },
                    label = { Text(TimeSlotCalculator.formatMinutes(t)) },
                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                )
            }
        }
    }
}

@Composable
fun DatePickerRow(
    label: String,
    date: LocalDate,
    onClick: () -> Unit
) {
    val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(date.format(dateFmt), style = MaterialTheme.typography.bodyMedium, color = Primary)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.localDateToMillis(initialDate)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onConfirm(DateUtils.millisToLocalDate(it)) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) { DatePicker(state = state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMedicineDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, generic: String, type: String, eye: String, frequency: Int, startDate: LocalDate, endDate: LocalDate, customTimes: List<Int>?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var genericName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("EYE_DROP") }
    var selectedEye by remember { mutableStateOf("BOTH") }
    var frequency by remember { mutableStateOf("1") }
    var customTimes by remember { mutableStateOf<List<Int>>(emptyList()) }
    val today = LocalDate.now()
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today.plusMonths(1)) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val types = listOf("EYE_DROP" to "Eye Drop", "TABLET" to "Tablet", "WIPE" to "Wipe", "OTHER" to "Other")
    val eyes = listOf("LEFT" to "Left", "RIGHT" to "Right", "BOTH" to "Both", "NA" to "N/A")
    val frequencies = listOf("1", "2", "3", "4", "5", "6")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Add Medicine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = genericName, onValueChange = { genericName = it },
                    label = { Text("Generic Name (optional)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEach { (value, label) ->
                        FilterChip(
                            selected = selectedType == value,
                            onClick = { selectedType = value },
                            label = { Text(label, fontSize = 13.sp) }
                        )
                    }
                }

                Text("Eye", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    eyes.forEach { (value, label) ->
                        FilterChip(
                            selected = selectedEye == value,
                            onClick = { selectedEye = value },
                            label = { Text(label, fontSize = 13.sp) }
                        )
                    }
                }

                Text("Frequency (times per day)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    frequencies.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text("${freq}x", fontSize = 13.sp) }
                        )
                    }
                }

                TimeEntrySection(
                    frequency = frequency,
                    customTimes = customTimes,
                    onCustomTimesChange = { customTimes = it }
                )

                DatePickerRow("Start Date", startDate) { showStartDatePicker = true }
                DatePickerRow("End Date", endDate) { showEndDatePicker = true }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val freq = frequency.toIntOrNull() ?: 1
                                val times = customTimes.ifEmpty { null }
                                onAdd(name, genericName, selectedType, selectedEye, freq, startDate, endDate, times)
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) { Text("Add Medicine") }
                }
            }
        }
    }

    if (showStartDatePicker) {
        AppDatePickerDialog(startDate, onDismiss = { showStartDatePicker = false }) { startDate = it }
    }
    if (showEndDatePicker) {
        AppDatePickerDialog(endDate, onDismiss = { showEndDatePicker = false }) { endDate = it }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScheduleDialog(
    medicineName: String,
    onDismiss: () -> Unit,
    onAdd: (eye: String, frequency: Int, startDate: LocalDate, endDate: LocalDate, customTimes: List<Int>?) -> Unit
) {
    var selectedEye by remember { mutableStateOf("BOTH") }
    var frequency by remember { mutableStateOf("1") }
    var customTimes by remember { mutableStateOf<List<Int>>(emptyList()) }
    val today = LocalDate.now()
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today.plusMonths(1)) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val eyes = listOf("LEFT" to "Left", "RIGHT" to "Right", "BOTH" to "Both", "NA" to "N/A")
    val frequencies = listOf("1", "2", "3", "4", "5", "6")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Add Schedule for $medicineName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                Text("Eye", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    eyes.forEach { (value, label) ->
                        FilterChip(
                            selected = selectedEye == value,
                            onClick = { selectedEye = value },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Frequency (times per day)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    frequencies.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text("${freq}x") }
                        )
                    }
                }

                TimeEntrySection(
                    frequency = frequency,
                    customTimes = customTimes,
                    onCustomTimesChange = { customTimes = it }
                )

                DatePickerRow("Start Date", startDate) { showStartDatePicker = true }
                DatePickerRow("End Date", endDate) { showEndDatePicker = true }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val freq = frequency.toIntOrNull() ?: 1
                            val times = customTimes.ifEmpty { null }
                            onAdd(selectedEye, freq, startDate, endDate, times)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) { Text("Add Schedule") }
                }
            }
        }
    }

    if (showStartDatePicker) {
        AppDatePickerDialog(startDate, onDismiss = { showStartDatePicker = false }) { startDate = it }
    }
    if (showEndDatePicker) {
        AppDatePickerDialog(endDate, onDismiss = { showEndDatePicker = false }) { endDate = it }
    }
}
