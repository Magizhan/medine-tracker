package com.medicinetracker.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.medicinetracker.MainActivity

object NotificationHelper {

    const val CHANNEL_REMINDER = "medicine_reminders"
    const val CHANNEL_ALARM = "medicine_alarms"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            "Medicine Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminders for scheduled medicines"
            enableVibration(true)
        }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Medicine Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Urgent alarms for overdue medicines"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 1000, 500, 1000, 500, 1000)
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), audioAttributes)
            setBypassDnd(true)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(alarmChannel)
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        timeMinutes: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = PendingIntent.getBroadcast(
            context, notificationId + 10000,
            Intent(context, MarkDoneReceiver::class.java).apply {
                putExtra("time_minutes", timeMinutes)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_menu_save, "Mark All Done", markDoneIntent)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()

        manager.notify(notificationId, notification)
    }

    fun showAlarmNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        timeMinutes: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Full-screen intent — launches the alarm activity even on lock screen
        val fullScreenIntent = Intent(context, FullScreenAlarmActivity::class.java).apply {
            putExtra("time_minutes", timeMinutes)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
        val fullScreenPending = PendingIntent.getActivity(
            context, notificationId + 20000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Mark done from notification
        val markDoneIntent = PendingIntent.getBroadcast(
            context, notificationId + 30000,
            Intent(context, MarkDoneReceiver::class.java).apply {
                putExtra("time_minutes", timeMinutes)
                putExtra("dismiss_alarm_notif_id", notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPending, true)  // key: shows on lock screen
            .setSound(alarmSound)
            .setVibrate(longArrayOf(0, 1000, 500, 1000, 500, 1000))
            .setOngoing(true)   // can't swipe away
            .setAutoCancel(false)
            .addAction(android.R.drawable.ic_menu_save, "Mark All Done", markDoneIntent)
            .build()

        manager.notify(notificationId, notification)
    }
}
