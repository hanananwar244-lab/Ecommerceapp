package com.example.data.remote.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.LocalPreferencesStore
import com.example.domain.model.AppNotification
import com.example.domain.model.NotificationType
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DawoodMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("DawoodFCM", "Refreshed FCM token received")
        serviceScope.launch {
            LocalPreferencesStore(applicationContext).saveFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: return
        val typeRaw = message.data["type"] ?: NotificationType.PROMO.name
        val targetId = message.data["targetId"]
        val notifType = NotificationType.entries.firstOrNull {
            it.name.equals(typeRaw, ignoreCase = true)
        } ?: NotificationType.PROMO

        val appNotification = AppNotification(
            id = "fcm_${System.currentTimeMillis()}",
            title = title,
            body = body,
            type = notifType,
            targetId = targetId,
            readStatus = false,
            createdAtMillis = System.currentTimeMillis(),
        )

        serviceScope.launch {
            LocalPreferencesStore(applicationContext).addGuestNotification(appNotification)
        }

        showSystemNotification(title = title, body = body, type = notifType.name, targetId = targetId)
    }

    private fun showSystemNotification(
        title: String,
        body: String,
        type: String,
        targetId: String?,
    ) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = getString(R.string.notification_channel_id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIF_TYPE, type)
            if (!targetId.isNullOrBlank()) {
                putExtra(EXTRA_NOTIF_TARGET_ID, targetId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    companion object {
        const val EXTRA_NOTIF_TYPE = "extra_notif_type"
        const val EXTRA_NOTIF_TARGET_ID = "extra_notif_target_id"
    }
}
