package com.diarytasks.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.diarytasks.crypto.Vault
import com.diarytasks.data.DiaryRepository
import com.diarytasks.data.TaskRepository
import com.diarytasks.db.AppDatabase

private enum class AppTab(val label: String, val icon: ImageVector) {
    Diary("Дневник", Icons.AutoMirrored.Filled.MenuBook),
    Tasks("Задачи", Icons.Filled.CheckCircle),
    Settings("Настройки", Icons.Filled.Settings)
}

@Composable
fun MainScreen(db: AppDatabase, vault: Vault, onLock: () -> Unit) {
    val masterKey = remember { vault.masterKey ?: error("Хранилище заблокировано") }
    val diaryRepository = remember { DiaryRepository(db, masterKey) }
    val taskRepository = remember { TaskRepository(db, masterKey) }
    var tab by remember { mutableStateOf(AppTab.Diary) }

    Row(Modifier.fillMaxSize()) {
        NavigationRail {
            Spacer(Modifier.weight(1f))
            AppTab.entries.forEach { item ->
                NavigationRailItem(
                    selected = tab == item,
                    onClick = { tab = item },
                    icon = { Icon(item.icon, contentDescription = item.label) },
                    label = { Text(item.label) }
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onLock) {
                Icon(Icons.Filled.Lock, contentDescription = "Заблокировать")
            }
            Spacer(Modifier.weight(0.1f))
        }

        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (tab) {
                AppTab.Diary -> DiaryScreen(diaryRepository)
                AppTab.Tasks -> TasksScreen(taskRepository)
                AppTab.Settings -> SettingsScreen(db, vault, onLock)
            }
        }
    }
}
