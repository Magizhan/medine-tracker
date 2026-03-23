package com.medicinetracker.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medicinetracker.data.model.*
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.ui.theme.*
import com.medicinetracker.util.TimeSlotCalculator
import com.medicinetracker.viewmodel.ScheduleViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    repository: MedicineRepository,
    viewModel: ScheduleViewModel = viewModel(factory = ScheduleViewModel.Factory(repository))
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val doseGroups by viewModel.doseGroups.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Date selector header
        DateHeader(
            date = selectedDate,
            onPrevious = { viewModel.previousDay() },
            onNext = { viewModel.nextDay() },
            onToday = { viewModel.goToToday() },
            onDateClick = { showDatePicker = true },
            isToday = selectedDate == LocalDate.now()
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
        } else if (doseGroups.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.EventAvailable,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = PendingGrey
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No medicines scheduled for this day",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PendingGrey
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
            val isToday = selectedDate == LocalDate.now()

            // Track a scroll trigger that increments on every resume
            var scrollTrigger by remember { mutableStateOf(0) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        scrollTrigger++
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Find where "NOW" falls — the index of the first upcoming group
            val now = LocalTime.now()
            val nowInsertIndex = if (isToday) {
                doseGroups.indexOfFirst { it.time.isAfter(now) }
            } else -1

            // Auto-scroll to current time on load, tab switch, and date change
            LaunchedEffect(scrollTrigger, doseGroups, selectedDate) {
                if (isToday && doseGroups.isNotEmpty()) {
                    val currentNow = LocalTime.now()
                    val targetIndex = doseGroups.indexOfFirst { group ->
                        val groupEndWindow = group.time.plusMinutes(30)
                        currentNow.isBefore(groupEndWindow)
                    }
                    // Account for NOW divider items inserted before this index
                    val nowDividersBefore = if (nowInsertIndex in 0..targetIndex) 1 else 0
                    val scrollTo = when {
                        targetIndex > 0 -> targetIndex - 1 + nowDividersBefore
                        targetIndex == 0 -> 0
                        else -> doseGroups.size - 1 + (if (nowInsertIndex >= 0) 1 else 0)
                    }
                    listState.animateScrollToItem(scrollTo)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(doseGroups) { index, group ->
                    // Insert NOW indicator between past and upcoming groups
                    if (index == nowInsertIndex && isToday) {
                        NowIndicator()
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    DoseGroupCard(
                        group = group,
                        onToggleDose = { doseId, isDone ->
                            viewModel.toggleDose(doseId, isDone)
                        }
                    )
                }
                // If all groups are in the past, show NOW at the end
                if (isToday && nowInsertIndex == -1 && doseGroups.isNotEmpty()) {
                    item {
                        NowIndicator()
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = com.medicinetracker.util.DateUtils.localDateToMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.selectDate(com.medicinetracker.util.DateUtils.millisToLocalDate(millis))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DateHeader(
    date: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onDateClick: () -> Unit,
    isToday: Boolean
) {
    Surface(
        color = Primary,
        shadowElevation = 4.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.Default.ChevronLeft, "Previous day", tint = Color.White, modifier = Modifier.size(32.dp))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onDateClick() }
                ) {
                    if (isToday) {
                        Text("Today", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    Text(
                        date.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy")),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onNext) {
                    Icon(Icons.Default.ChevronRight, "Next day", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }

            if (!isToday) {
                TextButton(
                    onClick = onToday,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Go to Today", color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

@Composable
fun DoseGroupCard(
    group: ScheduledDoseGroup,
    onToggleDose: (Long, Boolean) -> Unit
) {
    val now = LocalTime.now()
    val allDone = group.doses.all { it.status == DoseStatus.DONE }
    val anyMissed = group.doses.any { it.status == DoseStatus.MISSED }
    val isPast = group.time.isBefore(now) && LocalDate.now() == LocalDate.now() // always true for today check
    val isCurrent = !allDone && group.time.hour == now.hour && kotlin.math.abs(group.time.minute - now.minute) < 30

    val borderColor = when {
        allDone -> DoneGreen
        isCurrent -> CurrentBlue
        anyMissed -> MissedRed
        else -> Color.Transparent
    }

    val backgroundColor = when {
        allDone -> DoneGreen.copy(alpha = 0.05f)
        isCurrent -> CurrentBlue.copy(alpha = 0.05f)
        else -> CardBackground
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (borderColor != Color.Transparent) Modifier.border(2.dp, borderColor, RoundedCornerShape(12.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Time header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    if (allDone) Icons.Default.CheckCircle else Icons.Default.Schedule,
                    contentDescription = null,
                    tint = if (allDone) DoneGreen else if (isCurrent) CurrentBlue else PendingGrey,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    TimeSlotCalculator.formatMinutes(
                        group.time.hour * 60 + group.time.minute
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (allDone) DoneGreen else MaterialTheme.colorScheme.onSurface
                )
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Dose rows
            group.doses.forEach { dose ->
                DoseRow(dose = dose, onToggle = { onToggleDose(dose.doseCompletionId, dose.status == DoseStatus.DONE) })
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
fun DoseRow(
    dose: ScheduledDose,
    onToggle: () -> Unit
) {
    val isDone = dose.status == DoseStatus.DONE

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Eye indicator badge
        if (dose.eye != Eye.NA) {
            EyeBadge(eye = dose.eye)
            Spacer(modifier = Modifier.width(12.dp))
        }

        // Medicine info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                dose.medicineName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                color = if (isDone) PendingGrey else MaterialTheme.colorScheme.onSurface
            )
            if (dose.genericName.isNotEmpty()) {
                Text(
                    dose.genericName,
                    style = MaterialTheme.typography.labelMedium,
                    color = PendingGrey
                )
            }
        }

        // Large checkbox
        Checkbox(
            checked = isDone,
            onCheckedChange = { onToggle() },
            modifier = Modifier.size(48.dp),
            colors = CheckboxDefaults.colors(
                checkedColor = DoneGreen,
                uncheckedColor = PendingGrey
            )
        )
    }
}

@Composable
fun EyeBadge(eye: Eye) {
    val (text, color) = when (eye) {
        Eye.LEFT -> "L" to LeftEyeBlue
        Eye.RIGHT -> "R" to RightEyeOrange
        Eye.BOTH -> "B" to BothEyesPurple
        Eye.NA -> "" to PendingGrey
    }

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
            .border(1.5.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun NowIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(MissedRed)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .background(MissedRed)
        )
        Text(
            "  NOW  ",
            color = MissedRed,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .background(MissedRed)
        )
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(MissedRed)
        )
    }
}
