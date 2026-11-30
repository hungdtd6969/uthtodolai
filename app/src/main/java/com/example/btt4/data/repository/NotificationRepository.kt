package com.example.btt4.data.repository

import android.content.Context
import com.example.btt4.model.AppNotification
import org.json.JSONArray
import org.json.JSONObject

fun compactNotificationFeed(notifications: List<AppNotification>): List<AppNotification> =
    notifications
        .sortedByDescending { it.createdAt }
        .distinctBy { notification ->
            when {
                notification.type == "DUE_SOON" || notification.title.contains("sắp đến hạn", ignoreCase = true) -> "DUE_SOON"
                notification.type == "OVERDUE" || notification.title.contains("quá hạn", ignoreCase = true) -> "OVERDUE"
                notification.type == "COMPLETED" || notification.title.contains("tốt lắm", ignoreCase = true) -> "COMPLETED"
                else -> "REMINDER"
            }
        }
        .take(4)

/** Local history for in-app notices. Remote push delivery remains handled by Firebase Messaging. */
class NotificationRepository(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "uth_todo_notifications",
        Context.MODE_PRIVATE
    )

    fun getNotifications(): List<AppNotification> = runCatching {
        val rows = JSONArray(preferences.getString(KEY_NOTIFICATIONS, "[]"))
        (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            AppNotification(
                id = row.optString("id"),
                title = row.optString("title"),
                message = row.optString("message"),
                createdAt = row.optLong("createdAt"),
                isRead = row.optBoolean("isRead"),
                type = row.optString("type", "REMINDER")
            )
        }.sortedByDescending { it.createdAt }
    }.getOrDefault(emptyList()).let(::compactNotificationFeed)

    fun saveNotifications(notifications: List<AppNotification>) {
        val rows = JSONArray()
        compactNotificationFeed(notifications).forEach { item ->
            rows.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("message", item.message)
                    .put("createdAt", item.createdAt)
                    .put("isRead", item.isRead)
                    .put("type", item.type)
            )
        }
        preferences.edit().putString(KEY_NOTIFICATIONS, rows.toString()).apply()
    }

    fun addNotification(notification: AppNotification) {
        val current = getNotifications()
        if (current.any { it.id == notification.id }) return
        saveNotifications(compactNotificationFeed(listOf(notification) + current))
    }

    private companion object {
        const val KEY_NOTIFICATIONS = "items"
    }
}
