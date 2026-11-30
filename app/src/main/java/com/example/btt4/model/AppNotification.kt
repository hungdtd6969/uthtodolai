package com.example.btt4.model

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val type: String = "REMINDER"
)
