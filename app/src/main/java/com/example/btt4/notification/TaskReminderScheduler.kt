package com.example.btt4.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.btt4.R
import com.example.btt4.FcmMessageStore
import com.example.btt4.FcmNotice
import com.example.btt4.data.repository.NotificationRepository
import com.example.btt4.model.AppNotification
import com.example.btt4.model.ListTask
import java.text.SimpleDateFormat
import java.util.Locale

object TaskReminderScheduler {
    const val CHANNEL_ID = "todo_updates"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_MESSAGE = "reminder_message"
    const val EXTRA_TASK_ID = "reminder_task_id"

    fun schedule(context: Context, task: ListTask) {
        if (task.remindText == "Tắt") return
        val dueAt = runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { isLenient = false }
                .parse("${task.date} ${task.time}")?.time
        }.getOrNull() ?: return
        val now = System.currentTimeMillis()
        if (dueAt <= now) return
        val reminderTime = dueAt - 15 * 60 * 1000L
        val triggerAt = maxOf(now + 1_000L, reminderTime)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TITLE, "Sắp đến hạn: ${task.title}")
            putExtra(EXTRA_MESSAGE, "Công việc ${task.title} sẽ đến hạn lúc ${task.time}.")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, taskId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId,
            Intent(context, TaskReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(TaskReminderScheduler.EXTRA_TASK_ID, 0)
        val title = intent.getStringExtra(TaskReminderScheduler.EXTRA_TITLE) ?: "Sắp đến hạn"
        val message = intent.getStringExtra(TaskReminderScheduler.EXTRA_MESSAGE).orEmpty()
        val noticeId = "reminder-$taskId-${System.currentTimeMillis()}"
        NotificationRepository(context).addNotification(
            AppNotification(id = noticeId, title = title, message = message, type = "DUE_SOON")
        )
        FcmMessageStore.show(FcmNotice(title, message, noticeId, "DUE_SOON"))
        val notification = NotificationCompat.Builder(context, TaskReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(taskId, notification)
        } catch (_: SecurityException) {
            // Android notification permission may have been denied or revoked.
        }
    }
}
