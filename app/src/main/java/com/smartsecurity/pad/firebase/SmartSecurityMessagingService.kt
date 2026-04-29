package com.smartsecurity.pad.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.smartsecurity.pad.R
import com.smartsecurity.pad.ui.dashboard.DashboardActivity

/**
 * Handles incoming Firebase Cloud Messaging (FCM) push notifications.
 *
 * This service is triggered even when the app is CLOSED or in the background.
 * The Cloud Function (functions/index.js) detects status = "ALERT" in Firebase
 * and sends a push to the "PAD_001_alerts" topic, which this service receives
 * and displays as a high-priority heads-up notification.
 */
class SmartSecurityMessagingService : FirebaseMessagingService() {

    companion object {
        const val CHANNEL_ID   = "smart_security_alerts"
        const val CHANNEL_NAME = "Security Alerts"
        const val NOTIFICATION_ID = 1001
        const val ALERT_TOPIC  = "PAD_001_alerts"
        private const val TAG  = "FCMService"

        /**
         * Subscribe this device to the PAD_001_alerts FCM topic.
         * Call this once after login so the device receives push notifications
         * even when the app is closed.
         */
        fun subscribeToAlerts() {
            FirebaseMessaging.getInstance()
                .subscribeToTopic(ALERT_TOPIC)
                .addOnSuccessListener {
                    Log.d(TAG, "Subscribed to topic: $ALERT_TOPIC")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to subscribe to topic: ${e.message}")
                }
        }

        /**
         * Unsubscribe from alerts — call this on logout.
         */
        fun unsubscribeFromAlerts() {
            FirebaseMessaging.getInstance()
                .unsubscribeFromTopic(ALERT_TOPIC)
                .addOnSuccessListener {
                    Log.d(TAG, "Unsubscribed from topic: $ALERT_TOPIC")
                }
        }
    }

    /**
     * Called when the FCM token is refreshed.
     * Re-subscribe to the topic with the new token.
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM token refreshed — re-subscribing to alerts topic")
        subscribeToAlerts()
    }

    /**
     * Called when a push notification arrives while the app is in the FOREGROUND.
     * When the app is in the background/closed, FCM automatically shows the
     * notification using the data in the "notification" payload from the Cloud Function.
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "FCM message received from: ${message.from}")

        val title = message.notification?.title ?: "⚠ Security Alert!"
        val body  = message.notification?.body  ?: "Intrusion detected on PAD_001!"

        // Show our custom notification (foreground case)
        showNotification(title, body)
    }

    // ──────────────────────────────────────────────────────────
    // Notification builder
    // ──────────────────────────────────────────────────────────

    private fun showNotification(title: String, body: String) {
        createNotificationChannel()

        // Tapping the notification opens DashboardActivity
        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("from_notification", true)
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, pendingFlags)

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)   // Heads-up on Android < 8
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // Show on lock screen
            .setSound(defaultSoundUri)
            .setVibrate(longArrayOf(0, 400, 200, 400, 200, 400))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setColor(ContextCompat.getColor(this, R.color.colorAlert))
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH  // Required for heads-up notifications
            ).apply {
                description = "Real-time security alerts from PAD_001"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 400)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
