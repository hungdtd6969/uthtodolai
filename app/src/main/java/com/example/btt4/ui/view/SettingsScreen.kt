package com.example.btt4.ui.view

import com.example.btt4.model.*

import com.example.btt4.*

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SettingsBlue = Color(0xFF315CF5)
private val SettingsBackground = Color(0xFFF5F5F7)
private val SettingsText = Color(0xFF202124)
private val SettingsMuted = Color(0xFF77777F)

@Composable
fun SettingsScreen(
    userData: UserData,
    appearance: String,
    onAppearanceChange: (String) -> Unit,
    accentColor: Color,
    onAccentColorChange: (Color) -> Unit,
    reminderEnabled: Boolean,
    onReminderChange: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    dailySummaryEnabled: Boolean,
    onDailySummaryChange: (Boolean) -> Unit,
    onOpenHome: () -> Unit,
    onOpenTaskList: () -> Unit,
    onAddTask: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    var language by remember { mutableStateOf("Tiếng Việt") }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val isDark = appearance == "Tối"
    val pageBackground = if (isDark) Color.Black else SettingsBackground
    val cardColor = if (isDark) Color(0xFF1D1D1F) else Color.White
    val primaryText = if (isDark) Color(0xFFF5F5F7) else SettingsText
    val secondaryText = if (isDark) Color(0xFF9A9AA3) else SettingsMuted
    val dividerColor = if (isDark) Color(0xFF343438) else Color(0xFFE9E9ED)

    Box(Modifier.fillMaxSize().background(pageBackground)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(top = 30.dp, bottom = 100.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Cài đặt", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = primaryText)
                Box(Modifier.size(44.dp).clip(CircleShape).background(if (isDark) Color(0xFF1B2B55) else Color(0xFFE5ECFF)), contentAlignment = Alignment.Center) {
                    Text(userData.avatarText, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9BB5FF))
                }
            }

            Spacer(Modifier.height(18.dp))
            SettingsSectionTitle("GIAO DIỆN", secondaryText)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = cardColor) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Sáng", "Tối", "Tự động").forEach { option ->
                            AppearanceOption(
                                label = option,
                                selected = appearance == option,
                                dark = option == "Tối",
                                automatic = option == "Tự động",
                                selectedColor = accentColor,
                                unselectedColor = secondaryText,
                                modifier = Modifier.weight(1f),
                                onClick = { onAppearanceChange(option) }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(dividerColor))
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Màu chủ đạo", fontSize = 14.sp, color = primaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(SettingsBlue, Color(0xFF128B68), Color(0xFFD0440C), Color(0xFF7538E8)).forEach { color ->
                                Box(
                                    Modifier.size(if (accentColor == color) 34.dp else 28.dp)
                                        .clip(CircleShape)
                                        .then(if (accentColor == color) Modifier.border(2.dp, color, CircleShape).padding(3.dp) else Modifier)
                                        .background(color, CircleShape)
                                        .clickable { onAccentColorChange(color) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SettingsSectionTitle("THÔNG BÁO", secondaryText)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = cardColor) {
                Column {
                    SettingToggleRow("Nhắc việc", "Báo trước hạn chót 15 phút", reminderEnabled, onReminderChange, primaryText, secondaryText, isDark)
                    SettingsDivider(dividerColor)
                    SettingToggleRow("Âm thanh", "Phát âm khi có thông báo", soundEnabled, onSoundChange, primaryText, secondaryText, isDark)
                    SettingsDivider(dividerColor)
                    SettingToggleRow("Tổng kết cuối ngày", "Gửi lúc 21:00 mỗi tối", dailySummaryEnabled, onDailySummaryChange, primaryText, secondaryText, isDark)
                }
            }

            Spacer(Modifier.height(18.dp))
            SettingsSectionTitle("CHUNG", secondaryText)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = cardColor) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).clickable { showLanguageDialog = true }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ngôn ngữ", fontSize = 14.sp, color = primaryText)
                        Text(language, fontSize = 14.sp, color = secondaryText)
                    }
                    SettingsDivider(dividerColor)
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Giới thiệu UTH Todo", fontSize = 14.sp, color = primaryText)
                        Text("Phiên bản 1.0", fontSize = 14.sp, color = secondaryText)
                    }
                }
            }
        }

        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(72.dp), color = cardColor, shadowElevation = 8.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                SettingsNavItem("Trang chủ", Icons.Default.Home, false, onOpenHome)
                SettingsNavItem("Danh sách", Icons.AutoMirrored.Filled.FormatListBulleted, false, onOpenTaskList)
                Box(Modifier.size(54.dp).clip(CircleShape).background(accentColor).clickable(onClick = onAddTask), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm công việc", tint = Color.White, modifier = Modifier.size(29.dp))
                }
                SettingsNavItem("Thông báo", Icons.Default.NotificationsNone, false, onOpenNotifications)
                SettingsNavItem("Cài đặt", Icons.Default.Tune, true, {})
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = cardColor,
            title = { Text("Ngôn ngữ", color = primaryText) },
            text = {
                Column {
                    listOf("Tiếng Việt", "English").forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().clickable { language = option; showLanguageDialog = false }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (language == option) "●" else "○", color = accentColor)
                            Spacer(Modifier.width(12.dp))
                            Text(option, color = primaryText)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Đóng", color = accentColor) } }
        )
    }
}

@Composable
private fun AppearanceOption(
    label: String,
    selected: Boolean,
    dark: Boolean,
    automatic: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(15.dp))
                .background(if (dark) Color(0xFF080808) else Color(0xFFF5F5F7))
                .then(if (selected) Modifier.border(2.dp, selectedColor, RoundedCornerShape(15.dp)) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Column(Modifier.fillMaxWidth(0.78f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth(0.55f).height(8.dp).clip(RoundedCornerShape(6.dp)).background(if (dark) Color(0xFF515151) else Color(0xFFD0D0D5)))
                repeat(2) {
                    Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(7.dp)).background(if (dark) Color(0xFF292929) else Color.White))
                }
            }
            if (automatic) Box(Modifier.align(Alignment.Center).fillMaxSize().background(Color.White.copy(alpha = 0.52f)))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) selectedColor else unselectedColor)
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    primaryText: Color,
    secondaryText: Color,
    isDark: Boolean
) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, color = primaryText)
            Text(description, fontSize = 12.sp, color = secondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF2CC35B), uncheckedThumbColor = Color.White, uncheckedTrackColor = if (isDark) Color(0xFF45454A) else Color(0xFFC9C9CF), uncheckedBorderColor = if (isDark) Color(0xFF45454A) else Color(0xFFC9C9CF))
        )
    }
}

@Composable
private fun SettingsSectionTitle(text: String, color: Color) {
    Text(text, modifier = Modifier.padding(bottom = 10.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
}

@Composable
private fun SettingsDivider(color: Color) {
    Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(color))
}

@Composable
private fun SettingsNavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, contentDescription = label, tint = if (selected) SettingsBlue else Color(0xFF9A9AA3), modifier = Modifier.size(23.dp))
        Text(label, fontSize = 10.sp, color = if (selected) SettingsBlue else Color(0xFF9A9AA3), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}
