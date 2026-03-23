package com.medicinetracker.ui.trends

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medicinetracker.data.model.AdherenceStats
import com.medicinetracker.data.model.MissedDoseInfo
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.ui.theme.*
import com.medicinetracker.util.TimeSlotCalculator
import com.medicinetracker.viewmodel.TrendsViewModel
import java.time.format.DateTimeFormatter

@Composable
fun TrendsScreen(
    repository: MedicineRepository,
    viewModel: TrendsViewModel = viewModel(factory = TrendsViewModel.Factory(repository))
) {
    val todayStats by viewModel.todayStats.collectAsState()
    val weekStats by viewModel.weekStats.collectAsState()
    val monthStats by viewModel.monthStats.collectAsState()
    val missedDoses by viewModel.missedDoses.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadStats() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Adherence",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Adherence rings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AdherenceRing(stats = todayStats, label = "Today", modifier = Modifier.weight(1f))
                AdherenceRing(stats = weekStats, label = "Week", modifier = Modifier.weight(1f))
                AdherenceRing(stats = monthStats, label = "Month", modifier = Modifier.weight(1f))
            }
        }

        // Stats summary
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("This Month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatItem("Total", "${monthStats.totalDoses}", Primary)
                        StatItem("Done", "${monthStats.completedDoses}", DoneGreen)
                        StatItem("Missed", "${monthStats.missedDoses}", MissedRed)
                    }
                }
            }
        }

        // Missed doses
        if (missedDoses.isNotEmpty()) {
            item {
                Text(
                    "Missed Doses",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(missedDoses.take(20)) { missed ->
                MissedDoseRow(missed)
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DoneGreen.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("No missed doses this month!", style = MaterialTheme.typography.bodyLarge, color = DoneGreen)
                    }
                }
            }
        }
    }
}

@Composable
fun AdherenceRing(stats: AdherenceStats, label: String, modifier: Modifier = Modifier) {
    val percentage = stats.percentage
    val color = when {
        percentage >= 80f -> AdherenceGood
        percentage >= 50f -> AdherenceMedium
        else -> AdherenceBad
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(90.dp)) {
                // Background ring
                drawArc(
                    color = Color.LightGray.copy(alpha = 0.3f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 10f, cap = StrokeCap.Round)
                )
                // Progress ring
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * (percentage / 100f),
                    useCenter = false,
                    style = Stroke(width = 10f, cap = StrokeCap.Round)
                )
            }
            Text(
                "${percentage.toInt()}%",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = PendingGrey)
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = PendingGrey)
    }
}

@Composable
fun MissedDoseRow(missed: MissedDoseInfo) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MissedRed.copy(alpha = 0.05f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MissedRed, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${missed.medicineName} - ${missed.eye.display} Eye",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${missed.date.format(DateTimeFormatter.ofPattern("d MMM"))} at ${TimeSlotCalculator.formatMinutes(missed.time.hour * 60 + missed.time.minute)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PendingGrey
                )
            }
        }
    }
}
