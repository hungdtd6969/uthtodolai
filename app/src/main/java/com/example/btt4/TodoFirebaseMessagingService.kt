package com.example.btt4

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.example.btt4.data.repository.NotificationRepository
import com.example.btt4.model.AppNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class FcmNotice(
    val title: String,
    val body: String,
    val id: String = UUID.randomUUID().toString(),
    val type: String = "PUSH"
)

object FcmMessageStore {
    private val _latest = MutableStateFlow<FcmNotice?>(null)
    val latest = _latest.asStateFlow()
    private val _events = MutableSharedFlow<FcmNotice>(extraBufferCapacity = 16)
    val events = _events

    fun show(notice: FcmNotice) {
        _latest.value = notice
        _events.tryEmit(notice)
    }

    fun clear() {
        _latest.value = null
    }
}

class TodoFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM_TOKEN", token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        val notice = FcmNotice(title, body)
        NotificationRepository(applicationContext).addNotification(
            AppNotification(
                id = notice.id,
                title = title,
                message = body,
                type = "PUSH"
            )
        )
        FcmMessageStore.show(notice)
        showSystemNotification(title, body)
    }

    private fun showSystemNotification(title: String, body: String) {
        val channelId = "todo_updates"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Thông báo UTH Todo",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
        if (pendingIntent != null) notificationBuilder.setContentIntent(pendingIntent)
        val notification = notificationBuilder.build()

        try {
            NotificationManagerCompat.from(this)
                .notify(System.currentTimeMillis().toInt(), notification)
        } catch (error: SecurityException) {
            Log.w("FCM", "Notification permission was not granted", error)
        }
    }
}
