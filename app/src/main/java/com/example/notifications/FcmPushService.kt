package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.messaging.messaging
import java.util.concurrent.ConcurrentHashMap

class AiuFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmTopicManager.subscribeBaseTopics()
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: getString(R.string.app_name)
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: return
        val type = remoteMessage.data["type"].orEmpty()

        showPushNotification(
            context = applicationContext,
            title = title,
            body = body,
            isHighPriority = type.equals("alert", ignoreCase = true)
        )
    }

    companion object {
        const val CHANNEL_ID = "aiu_fest_notices"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Festival Notices & Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Official announcements, alerts, and contingent updates for Kashi Yuva Mahotsav"
                    }
                    context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
                }
            }
        }

        fun showPushNotification(
            context: Context,
            title: String,
            body: String,
            isHighPriority: Boolean
        ) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val notifId = (title + body).hashCode()
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                launchIntent,
                EventReminderScheduler.pendingIntentFlags()
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_fest)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(if (isHighPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            }
        }
    }
}

object FcmTopicManager {
    private const val TAG = "FcmTopics"
    private val subscribedTopics = ConcurrentHashMap.newKeySet<String>()

    fun subscribeBaseTopics() {
        subscribeTopic("all")
        subscribeTopic("alerts")
    }

    fun syncPreferencesTopics(myContingentId: String?, savedEventIds: Set<String>) {
        subscribeBaseTopics()
        val desiredContingentTopic = myContingentId?.takeIf { it.isNotBlank() }?.let { sanitizeTopic("contingent_$it") }
        val desiredEventTopics = savedEventIds.map { sanitizeTopic("event_$it") }.toSet()

        // Unsubscribe stale contingent / event topics
        subscribedTopics.toList().forEach { topic ->
            if (topic.startsWith("contingent_") && topic != desiredContingentTopic) {
                unsubscribeTopic(topic)
            } else if (topic.startsWith("event_") && !desiredEventTopics.contains(topic)) {
                unsubscribeTopic(topic)
            }
        }

        if (desiredContingentTopic != null) subscribeTopic(desiredContingentTopic)
        desiredEventTopics.forEach(::subscribeTopic)
    }

    private fun subscribeTopic(topic: String) {
        if (!subscribedTopics.add(topic)) return
        runCatching {
            Firebase.messaging.subscribeToTopic(topic)
        }.onFailure {
            subscribedTopics.remove(topic)
            Log.d(TAG, "Topic subscribe skipped for $topic")
        }
    }

    private fun unsubscribeTopic(topic: String) {
        subscribedTopics.remove(topic)
        runCatching {
            Firebase.messaging.unsubscribeFromTopic(topic)
        }.onFailure {
            Log.d(TAG, "Topic unsubscribe skipped for $topic")
        }
    }

    fun sanitizeTopic(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9-_.~%]"), "_").take(120)
}
