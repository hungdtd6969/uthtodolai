package com.example.btt4.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt4.FcmMessageStore
import com.example.btt4.model.ListTask
import com.example.btt4.data.repository.NotificationRepository
import com.example.btt4.data.repository.compactNotificationFeed
import com.example.btt4.model.AppNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CompletionCounts(val morning: Int = 0, val afternoon: Int = 0)

class NotificationViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotificationRepository(application)
    private val completionPreferences = application.getSharedPreferences("uth_todo_completion_counts", 0)
    private val loadedNotifications = repository.getNotifications()
    private val savedNotifications = loadedNotifications.filterNot {
        it.type == "DEMO" || it.id.startsWith("demo-")
    }
    private val _notifications = MutableStateFlow(
        compactNotificationFeed(savedNotifications.ifEmpty { sampleNotifications() })
    )
    val notifications = _notifications.asStateFlow()
    private val _completionCounts = MutableStateFlow(readCompletionCounts())
    val completionCounts = _completionCounts.asStateFlow()
    private var demoTimeoutStarted = false

    init {
        if (savedNotifications.size != loadedNotifications.size) {
            repository.saveNotifications(savedNotifications)
        }
        viewModelScope.launch {
            FcmMessageStore.events.collect { notice ->
                val item = AppNotification(
                    id = notice.id,
                    title = notice.title,
                    message = notice.body,
                    type = notice.type
                )
                updateItems { items -> if (items.any { it.id == item.id }) items else listOf(item) + items }
            }
        }
    }

    fun startDemoTimeout() {
        if (demoTimeoutStarted) return
        demoTimeoutStarted = true
        viewModelScope.launch {
            delay(10_000)
            updateItems { emptyList() }
        }
    }

    fun addTaskReminder(task: ListTask) {
        if (task.remindText == "Tắt") return
        addNotification(
            title = "Nhắc việc",
            message = "${task.title} · ${task.dueText}. Bạn sẽ được nhắc trước hạn.",
            type = "REMINDER"
        )
    }

    fun addTaskCompleted(task: ListTask) {
        val now = Calendar.getInstance()
        val isMorning = now.get(Calendar.HOUR_OF_DAY) < 12
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now.time)
        val periodKey = if (isMorning) "morning" else "afternoon"
        val key = "${day}_$periodKey"
        val count = completionPreferences.getInt(key, 0) + 1
        completionPreferences.edit().putInt(key, count).apply()
        _completionCounts.value = readCompletionCounts(now.time)

        val periodLabel = if (isMorning) "buổi sáng nay" else "buổi chiều nay"
        addNotification(
            title = "Làm tốt lắm!",
            message = "Bạn đã xong $count việc trong $periodLabel. Vừa hoàn thành: ${task.title}.",
            type = "COMPLETED"
        )
    }

    fun markAsRead(id: String) = updateItems { items ->
        items.map { if (it.id == id) it.copy(isRead = true) else it }
    }

    fun markAllAsRead() = updateItems { items -> items.map { it.copy(isRead = true) } }

    fun delete(id: String) = updateItems { items -> items.filterNot { it.id == id } }

    fun clearAll() = updateItems { emptyList() }

    private fun addNotification(title: String, message: String, type: String) {
        val item = AppNotification(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            type = type
        )
        updateItems { items -> listOf(item) + items }
    }

    private fun sampleNotifications(): List<AppNotification> {
        val now = System.currentTimeMillis()
        return listOf(
            AppNotification(
                id = "demo-due-soon",
                title = "Sắp đến hạn",
                message = "Ôn chương 3 – Cấu trúc dữ liệu lúc 14:00.",
                createdAt = now,
                type = "DUE_SOON"
            ),
            AppNotification(
                id = "demo-overdue",
                title = "Đã quá hạn",
                message = "Bài đọc tham khảo môn Mạng máy tính chưa xong.",
                createdAt = now - 60 * 60 * 1000L,
                type = "OVERDUE"
            ),
            AppNotification(
                id = "demo-completed",
                title = "Làm tốt lắm!",
                message = "Bạn đã xong 2 việc trong sáng nay.",
                createdAt = now - 2 * 60 * 60 * 1000L,
                type = "COMPLETED"
            ),
            AppNotification(
                id = "demo-reminder",
                title = "Nhắc việc",
                message = "Họp nhóm đồ án trong tuần này.",
                createdAt = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis,
                type = "REMINDER"
            )
        )
    }

    private fun readCompletionCounts(date: Date = Date()): CompletionCounts {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        return CompletionCounts(
            morning = completionPreferences.getInt("${day}_morning", 0),
            afternoon = completionPreferences.getInt("${day}_afternoon", 0)
        )
    }

    private inline fun updateItems(transform: (List<AppNotification>) -> List<AppNotification>) {
        _notifications.update { current ->
            compactNotificationFeed(transform(current)).also(repository::saveNotifications)
        }
    }
}
