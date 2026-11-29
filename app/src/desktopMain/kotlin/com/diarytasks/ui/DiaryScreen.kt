package com.diarytasks.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diarytasks.data.DiaryEntry
import com.diarytasks.data.DiaryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DiaryScreen(repository: DiaryRepository) {
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf<List<DiaryEntry>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<DiaryEntry?>(null) }

    // Редактор
    var editTitle by remember { mutableStateOf("") }
    var editText by remember { mutableStateOf("") }
    var dirty by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        entries = withContext(Dispatchers.IO) { repository.list() }
    }

    fun openEntry(entry: DiaryEntry) {
        selectedId = entry.id
        editTitle = entry.payload.title
        editText = entry.payload.text
        dirty = false
    }

    fun newEntry() {
        selectedId = null
        editTitle = ""
        editText = ""
        dirty = false
    }

    fun save() {
        if (editTitle.isBlank() && editText.isBlank()) return
        scope.launch {
            val id = withContext(Dispatchers.IO) { repository.save(selectedId, editTitle, editText) }
            selectedId = id
            dirty = false
            refresh++
        }
    }

    Row(Modifier.fillMaxSize()) {
        // Список записей
        Column(Modifier.width(320.dp).fillMaxHeight().padding(16.dp)) {
            Button(onClick = ::newEntry, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Новая запись")
            }
            Spacer(Modifier.height(12.dp))
            if (entries.isEmpty()) {
                Text(
                    "Записей пока нет — начните с первой.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries, key = { it.id }) { entry ->
                    val selected = entry.id == selectedId
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().clickable { openEntry(entry) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                entry.payload.title.ifBlank { "Без названия" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                formatDateTime(entry.payload.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.payload.text.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    entry.payload.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        VerticalDivider()

        // Редактор
        Column(Modifier.weight(1f).fillMaxHeight().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (selectedId == null) "Новая запись" else "Редактирование",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (selectedId != null) {
                    val current = entries.firstOrNull { it.id == selectedId }
                    IconButton(onClick = { current?.let { confirmDelete = it } }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Удалить запись",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = editTitle,
                onValueChange = { editTitle = it; dirty = true },
                label = { Text("Заголовок") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = editText,
                onValueChange = { editText = it; dirty = true },
                label = { Text("Текст записи") },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = ::save, enabled = dirty && (editTitle.isNotBlank() || editText.isNotBlank())) {
                    Text("Сохранить")
                }
            }
        }
    }

    confirmDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Удалить запись?") },
            text = { Text("«${entry.payload.title.ifBlank { "Без названия" }}» будет удалена. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { repository.softDelete(entry.id) }
                        confirmDelete = null
                        newEntry()
                        refresh++
                    }
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Отмена") }
            }
        )
    }
}
