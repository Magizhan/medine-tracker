package com.medicinetracker

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.medicinetracker.data.database.entity.MedicineEntity
import com.medicinetracker.data.database.entity.MedicineScheduleEntity
import com.medicinetracker.notification.AlarmScheduler
import com.medicinetracker.ui.navigation.AppNavigation
import com.medicinetracker.ui.theme.DoneGreen
import com.medicinetracker.ui.theme.MedicineTrackerTheme
import com.medicinetracker.ui.theme.Primary
import com.medicinetracker.ui.theme.OverdueAmber
import com.medicinetracker.util.TimeSlotCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    // Onboarding steps: 0=notifications, 1=battery, 2=exact alarm, 3=done
    private var onboardingStep = mutableStateOf(0)
    private var onboardingComplete = mutableStateOf(false)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onboardingStep.value = 1 // move to battery step
        }
        // Even if denied, move forward
        onboardingStep.value = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as MedicineTrackerApp
        val prefs = getSharedPreferences("medicine_tracker", MODE_PRIVATE)

        // Check if onboarding was already completed
        onboardingComplete.value = prefs.getBoolean("onboarding_done", false)

        // If already onboarded, skip straight to app
        if (onboardingComplete.value) {
            onboardingStep.value = 3
        } else {
            // Check which steps are already satisfied
            val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
            } else true

            val hasBatteryExempt = isIgnoringBatteryOptimizations()

            if (hasNotifPerm && hasBatteryExempt) {
                onboardingStep.value = 3
                prefs.edit().putBoolean("onboarding_done", true).apply()
                onboardingComplete.value = true
            } else if (hasNotifPerm) {
                onboardingStep.value = 1
            }
        }

        // Add test entries and schedule alarms
        CoroutineScope(Dispatchers.IO).launch {
            addTestEntries(app)
            AlarmScheduler.scheduleAlarmsForToday(this@MainActivity, app.repository)
        }

        setContent {
            MedicineTrackerTheme {
                val step by onboardingStep
                val complete by onboardingComplete

                if (!complete && step < 3) {
                    OnboardingScreen(
                        step = step,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onboardingStep.value = 1
                            }
                        },
                        onRequestBattery = {
                            requestBatteryOptimizationExemption()
                        },
                        onRequestExactAlarm = {
                            requestExactAlarmPermission()
                        },
                        onSkipStep = {
                            onboardingStep.value = step + 1
                        },
                        onFinish = {
                            prefs.edit().putBoolean("onboarding_done", true).apply()
                            onboardingComplete.value = true
                            onboardingStep.value = 3
                            scheduleAlarms()
                        },
                        isBatteryOptimized = !isIgnoringBatteryOptimizations(),
                        hasExactAlarm = hasExactAlarmPermission()
                    )
                } else {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AppNavigation(repository = app.repository)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check permissions when returning from settings
        val step = onboardingStep.value
        if (step == 1 && isIgnoringBatteryOptimizations()) {
            onboardingStep.value = 2
        }
        if (step == 2 && hasExactAlarmPermission()) {
            val prefs = getSharedPreferences("medicine_tracker", MODE_PRIVATE)
            prefs.edit().putBoolean("onboarding_done", true).apply()
            onboardingComplete.value = true
            onboardingStep.value = 3
            scheduleAlarms()
        }
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun hasExactAlarmPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            return am.canScheduleExactAlarms()
        }
        return true
    }

    private fun requestBatteryOptimizationExemption() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            // Fallback: open battery settings
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) { }
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                })
            } catch (_: Exception) { }
        }
    }

    private fun scheduleAlarms() {
        val app = application as MedicineTrackerApp
        CoroutineScope(Dispatchers.IO).launch {
            AlarmScheduler.scheduleAlarmsForToday(this@MainActivity, app.repository)
        }
    }

    private suspend fun addTestEntries(app: MedicineTrackerApp) {
        val prefs = getSharedPreferences("medicine_tracker", MODE_PRIVATE)
        if (!prefs.getBoolean("is_dev_device", false)) {
            val medicines = app.database.medicineDao().getAllMedicinesList()
            if (medicines.isNotEmpty()) {
                prefs.edit().putBoolean("is_dev_device", true).apply()
            } else {
                return
            }
        }

        val testKey = "test_entries_v5_added"
        if (prefs.getBoolean(testKey, false)) return

        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)

        val testNotifId = app.repository.addMedicine(
            MedicineEntity(name = "TEST Notif 7:45 PM", genericName = "Delete after testing", type = "EYE_DROP")
        )
        app.repository.addSchedule(
            MedicineScheduleEntity(
                medicineId = testNotifId, eye = "BOTH", frequencyPerDay = 1,
                startDate = today.toEpochDay(), endDate = tomorrow.toEpochDay(),
                timeSlotMinutes = TimeSlotCalculator.timeSlotsToJson(listOf(19 * 60 + 45))
            )
        )

        val testAlarmId = app.repository.addMedicine(
            MedicineEntity(name = "TEST Alarm 7:46 PM", genericName = "Delete after testing - alarm at 7:56 PM", type = "EYE_DROP")
        )
        app.repository.addSchedule(
            MedicineScheduleEntity(
                medicineId = testAlarmId, eye = "BOTH", frequencyPerDay = 1,
                startDate = today.toEpochDay(), endDate = tomorrow.toEpochDay(),
                timeSlotMinutes = TimeSlotCalculator.timeSlotsToJson(listOf(19 * 60 + 46))
            )
        )

        prefs.edit().putBoolean(testKey, true).apply()
        AlarmScheduler.scheduleAlarmsForToday(this, app.repository)
    }
}

@Composable
fun OnboardingScreen(
    step: Int,
    onRequestNotifications: () -> Unit,
    onRequestBattery: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onSkipStep: () -> Unit,
    onFinish: () -> Unit,
    isBatteryOptimized: Boolean,
    hasExactAlarm: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Step indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 32.dp)
            ) {
                (0..2).forEach { i ->
                    Surface(
                        modifier = Modifier
                            .height(4.dp)
                            .width(40.dp),
                        shape = RoundedCornerShape(2.dp),
                        color = if (i <= step) Primary else Primary.copy(alpha = 0.2f)
                    ) {}
                }
            }

            when (step) {
                0 -> OnboardingStep(
                    icon = Icons.Default.Notifications,
                    iconColor = Primary,
                    title = "Enable Notifications",
                    description = "Medicine Tracker needs notification permission to remind you about eye drops and medicines on time.",
                    buttonText = "Allow Notifications",
                    onAction = onRequestNotifications,
                    onSkip = onSkipStep
                )
                1 -> OnboardingStep(
                    icon = Icons.Default.BatteryAlert,
                    iconColor = OverdueAmber,
                    title = "Disable Battery Optimization",
                    description = "This is important! Without this, your phone may kill the app in the background and alarms won't ring when the phone is locked.\n\nTap below and select \"Allow\" to let Medicine Tracker run in the background.",
                    buttonText = if (isBatteryOptimized) "Disable Battery Optimization" else "Already Done",
                    onAction = if (isBatteryOptimized) onRequestBattery else onSkipStep,
                    onSkip = onSkipStep,
                    showDoneIcon = !isBatteryOptimized
                )
                2 -> OnboardingStep(
                    icon = Icons.Default.Alarm,
                    iconColor = Primary,
                    title = "Allow Exact Alarms",
                    description = "This lets Medicine Tracker set precise reminders at the exact times your medicines are due.",
                    buttonText = if (!hasExactAlarm) "Allow Exact Alarms" else "All Set!",
                    onAction = if (!hasExactAlarm) onRequestExactAlarm else onFinish,
                    onSkip = onFinish,
                    showDoneIcon = hasExactAlarm,
                    skipText = "Finish Setup"
                )
            }
        }
    }
}

@Composable
fun OnboardingStep(
    icon: ImageVector,
    iconColor: androidx.compose.ui.graphics.Color,
    title: String,
    description: String,
    buttonText: String,
    onAction: () -> Unit,
    onSkip: () -> Unit,
    showDoneIcon: Boolean = false,
    skipText: String = "Skip for now"
) {
    if (showDoneIcon) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = DoneGreen
        )
    } else {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = iconColor
        )
    }

    Spacer(modifier = Modifier.height(24.dp))

    Text(
        title,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        description,
        fontSize = 17.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        lineHeight = 24.sp
    )

    Spacer(modifier = Modifier.height(40.dp))

    Button(
        onClick = onAction,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (showDoneIcon) DoneGreen else Primary
        )
    ) {
        Text(buttonText, fontSize = 18.sp)
    }

    Spacer(modifier = Modifier.height(16.dp))

    TextButton(onClick = onSkip) {
        Text(skipText, fontSize = 16.sp)
    }
}
