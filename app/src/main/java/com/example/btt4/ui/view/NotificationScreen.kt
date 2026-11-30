package com.example.btt4.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.btt4.model.AppNotification
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NoticeBlue = Color(0xFF315CF5)
private val NoticeBackground = Color(0xFFF5F5F7)

@Composable
fun NotificationScreen(
    notifications: List<AppNotification>,
    onScreenOpened: () -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenHome: () -> Unit,
    onOpenTaskList: () -> Unit,
    onAddTask: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LaunchedEffect(Unit) { onScreenOpened() }
    val unreadCount = notifications.count { !it.isRead }
    Box(Modifier.fillMaxSize().background(NoticeBackground)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 30.dp, bottom = 88.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Thông báo", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color(0xFF202124))
                    Text(
                        if (unreadCount > 0) "$unreadCount thông báo chưa đọc" else "Cập nhật và nhắc việc của bạn",
                        fontSize = 14.sp,
                        color = Color(0xFF77777F)
                    )
                }
                if (unreadCount > 0) {
                    TextButton(onClick = onMarkAllRead) {
                        Text("Đánh dấu đã đọc", color = NoticeBlue, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            if (notifications.isEmpty()) {
                EmptyNotifications(onAddTask = onAddTask, onOpenSettings = onOpenSettings)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(notifications, key = { it.id }) { notice ->
                        NotificationCard(
                            notification = notice,
                            onClick = { onMarkRead(notice.id) }
                        )
                    }
                }
            }
        }

        Surface(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(72.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoticeNavItem("Trang chủ", Icons.Default.Home, false, onOpenHome)
                NoticeNavItem("Danh sách", Icons.AutoMirrored.Filled.FormatListBulleted, false, onOpenTaskList)
                Box(
                    Modifier.size(52.dp).shadow(5.dp, CircleShape).background(NoticeBlue, CircleShape)
                        .clickable(onClick = onAddTask),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm công việc", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                NoticeNavItem("Thông báo", Icons.Default.Notifications, true) {}
                NoticeNavItem("Cài đặt", Icons.Default.Tune, false, onOpenSettings)
            }
        }
    }
}

@Composable
private fun EmptyNotifications(onAddTask: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(104.dp).clip(CircleShape).background(Color(0xFFE8EDFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = NoticeBlue, modifier = Modifier.size(46.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Chưa có thông báo nào", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF202124))
        Spacer(Modifier.height(6.dp))
        Text(
            "Khi có việc sắp đến hạn hoặc cập nhật mới, bạn sẽ thấy chúng ở đây.",
            fontSize = 14.sp,
            color = Color(0xFF77777F),
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onAddTask,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NoticeBlue)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Thêm việc cần làm", modifier = Modifier.padding(start = 6.dp), fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onOpenSettings) {
            Text("Cài đặt nhắc việc", color = NoticeBlue)
        }
    }
}

@Composable
private fun NotificationCard(notification: AppNotification, onClick: () -> Unit) {
    val isOverdue = notification.title.contains("quá hạn", ignoreCase = true)
    val isCompleted = notification.title.contains("tốt lắm", ignoreCase = true)
    val iconColor = when {
        isOverdue -> Color(0xFFE57952)
        isCompleted -> Color(0xFF3C9A68)
        notification.type == "PUSH" -> Color(0xFFE66A2C)
        else -> NoticeBlue
    }
    val iconBackground = when {
        isOverdue -> Color(0xFFFFEEE9)
        isCompleted -> Color(0xFFE8F5EE)
        notification.type == "PUSH" -> Color(0xFFFFF1E8)
        else -> Color(0xFFE8EDFF)
    }
    Surface(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (notification.isRead) Color.White else Color(0xFFF0F4FF)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    when {
                        isCompleted || notification.isRead -> Icons.Default.Check
                        isOverdue -> Icons.Default.WarningAmber
                        else -> Icons.Default.Notifications
                    },
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(notification.title, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF202124))
                    Text(formatNoticeTime(notification.createdAt), fontSize = 11.sp, color = Color(0xFF77777F))
                    if (!notification.isRead) {
                        Spacer(Modifier.size(8.dp))
                        Box(Modifier.size(7.dp).clip(CircleShape).background(NoticeBlue))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(notification.message, fontSize = 13.sp, color = Color(0xFF66666F), lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun NoticeNavItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) NoticeBlue else Color(0xFF64748B), modifier = Modifier.size(23.dp))
        Text(label, fontSize = 10.sp, color = if (selected) NoticeBlue else Color(0xFF64748B))
    }
}

private fun formatNoticeTime(timestamp: Long): String {
    val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.US)
    val today = dateFormat.format(Date())
    val noticeDay = dateFormat.format(Date(timestamp))
    if (noticeDay == dateFormat.format(Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000L))) {
        return "Hôm qua"
    }
    return if (noticeDay == today) {
        SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(Date(timestamp))
    } else {
        SimpleDateFormat("dd/MM", Locale("vi", "VN")).format(Date(timestamp))
    }
}
