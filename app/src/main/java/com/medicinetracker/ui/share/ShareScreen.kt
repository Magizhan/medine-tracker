package com.medicinetracker.ui.share

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.ui.theme.*
import com.medicinetracker.viewmodel.ShareViewModel

@Composable
fun ShareScreen(
    repository: MedicineRepository,
    viewModel: ShareViewModel = viewModel(factory = ShareViewModel.Factory(repository))
) {
    val scheduleText by viewModel.scheduleText.collectAsState()
    val showTodayOnly by viewModel.showTodayOnly.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Share Schedule",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (showTodayOnly) "Today's Schedule" else "Week Schedule",
                style = MaterialTheme.typography.titleMedium
            )
            Switch(
                checked = !showTodayOnly,
                onCheckedChange = { viewModel.toggleView() },
                colors = SwitchDefaults.colors(checkedTrackColor = Primary)
            )
        }

        // Schedule preview
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Text(
                text = scheduleText.ifEmpty { "No schedule data available" },
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Share button
        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, scheduleText)
                    putExtra(Intent.EXTRA_SUBJECT, "Medicine Schedule")
                }
                context.startActivity(Intent.createChooser(intent, "Share Schedule"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary)
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share via WhatsApp / SMS", fontSize = 16.sp)
        }
    }
}
