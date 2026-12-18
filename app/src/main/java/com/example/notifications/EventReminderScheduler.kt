package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.FestEvent
import java.util.Calendar

class EventReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventTitle = intent.getStringExtra(EXTRA_EVENT_TITLE) ?: return
        val venueName = intent.getStringExtra(EXTRA_VENUE_NAME) ?: "BHU Campus Venue"
        val startTime = intent.getStringExtra(EXTRA_START_TIME) ?: ""
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)

        EventReminderScheduler.ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            EventReminderScheduler.pendingIntentFlags()
        )

        val notification = NotificationCompat.Builder(context, EventReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fest)
            .setContentTitle("Starting in 30 mins: $eventTitle")
            .setContentText("$startTime • $venueName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    companion object {
        const val EXTRA_EVENT_TITLE = "extra_event_title"
        const val EXTRA_VENUE_NAME = "extra_venue_name"
        const val EXTRA_START_TIME = "extra_start_time"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}

object EventReminderScheduler {
    const val CHANNEL_ID = "aiu_fest_event_reminders"

    fun pendingIntentFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Event Schedule Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "30-minute reminders for events saved in My Schedule"
                }
                val manager = context.getSystemService(NotificationManager::class.java)
                manager?.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleReminder(context: Context, event: FestEvent, venueName: String) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = event.id.hashCode()
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            putExtra(EventReminderReceiver.EXTRA_EVENT_TITLE, event.title)
            putExtra(EventReminderReceiver.EXTRA_VENUE_NAME, venueName)
            putExtra(EventReminderReceiver.EXTRA_START_TIME, event.startTime)
            putExtra(EventReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            pendingIntentFlags()
        )

        val triggerAtMillis = computeReminderTimeMillis(event) ?: return
        runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelReminder(context: Context, eventId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, EventReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            intent,
            pendingIntentFlags()
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun computeReminderTimeMillis(event: FestEvent): Long? {
        if (event.day <= 0 || event.startTime.isBlank()) return null
        val now = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata"))
        val target = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(2027, Calendar.JANUARY, 6, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, event.day - 1)
        }
        val parts = event.startTime.trim().split(" ", ":")
        if (parts.size >= 3) {
            val hourRaw = parts[0].toIntOrNull() ?: 9
            val minute = parts[1].toIntOrNull() ?: 0
            val amPm = parts[2].uppercase()
            val hour24 = when {
                amPm == "PM" && hourRaw < 12 -> hourRaw + 12
                amPm == "AM" && hourRaw == 12 -> 0
                else -> hourRaw
            }
            target.set(Calendar.HOUR_OF_DAY, hour24)
            target.set(Calendar.MINUTE, minute)
            target.add(Calendar.MINUTE, -30)
        }
        return if (target.timeInMillis > now.timeInMillis) {
            target.timeInMillis
        } else {
            // Fallback: 30 seconds from now if event time already passed in current clock
            now.timeInMillis + 30_000L
        }
    }
}
