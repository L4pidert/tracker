package com.diarytasks.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diarytasks.data.TaskItem
import com.diarytasks.data.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TasksScreen(repository: TaskRepository) {
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var tasks by remember { mutableStateOf<List<TaskItem>>(emptyList()) }
    var newTitle by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<TaskItem?>(null) }

    LaunchedEffect(refresh) {
        tasks = withContext(Dispatchers.IO) { repository.list() }
    }

    fun addTask() {
        val title = newTitle.trim()
        if (title.isEmpty()) return
        scope.launch {
            withContext(Dispatchers.IO) { repository.create(title) }
            newTitle = ""
            refresh++
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Задачи", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text("Новая задача") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Button(onClick = ::addTask, enabled = newTitle.isNotBlank()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Добавить")
            }
        }
        Spacer(Modifier.height(16.dp))

        if (tasks.isEmpty()) {
            Text(
                "Задач пока нет.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tasks, key = { it.id }) { task ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.payload.done,
                            onCheckedChange = { done ->
                                scope.launch {
                                    withContext(Dispatchers.IO) { repository.setDone(task, done) }
                                    refresh++
                                }
                            }
                        )
                        Column(Modifier.weight(1f).clickable { editing = task }) {
                            Text(
                                task.payload.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.payload.done) TextDecoration.LineThrough else null,
                                color = if (task.payload.done) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (task.payload.note.isNotBlank()) {
                                Text(
                                    task.payload.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { editing = task }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Редактировать задачу")
                        }
                    }
                }
            }
        }
    }

    editing?.let { task ->
        TaskEditDialog(
            task = task,
            onDismiss = { editing = null },
            onSave = { title, note, done ->
                scope.launch {
                    withContext(Dispatchers.IO) { repository.update(task, title, note, done) }
                    editing = null
                    refresh++
                }
            },
            onDelete = {
                scope.launch {
                    withContext(Dispatchers.IO) { repository.softDelete(task.id) }
                    editing = null
                    refresh++
                }
            }
        )
    }
}

@Composable
private fun TaskEditDialog(
    task: TaskItem,
    onDismiss: () -> Unit,
    onSave: (title: String, note: String, done: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(task.payload.title) }
    var note by remember { mutableStateOf(task.payload.note) }
    var done by remember { mutableStateOf(task.payload.done) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Задача") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Заметка") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = done, onCheckedChange = { done = it })
                    Text("Выполнена")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank()) onSave(title.trim(), note.trim(), done) }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}
