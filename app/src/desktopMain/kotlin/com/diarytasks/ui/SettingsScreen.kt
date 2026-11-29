package com.diarytasks.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.diarytasks.crypto.Vault
import com.diarytasks.data.AppPaths
import com.diarytasks.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(db: AppDatabase, vault: Vault, onLock: () -> Unit) {
    val scope = rememberCoroutineScope()

    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordMessage by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    var newRecoveryKey by remember { mutableStateOf<String?>(null) }
    var recoverySaved by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineMedium)

        // Хранилище
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Хранилище", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Данные хранятся локально: ${AppPaths.dataDir().absolutePath}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Все записи и задачи зашифрованы (AES-256-GCM). Расшифровать их можно только вашим паролем.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Смена пароля
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Смена пароля", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it; passwordMessage = null },
                    label = { Text("Текущий пароль") },
                    singleLine = true,
                    isError = passwordError,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; passwordMessage = null },
                    label = { Text("Новый пароль") },
                    singleLine = true,
                    isError = passwordError,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; passwordMessage = null },
                    label = { Text("Повторите новый пароль") },
                    singleLine = true,
                    isError = passwordError,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                passwordMessage?.let {
                    Text(
                        it,
                        color = if (passwordError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = {
                        when {
                            newPassword.length < 6 -> {
                                passwordError = true
                                passwordMessage = "Новый пароль должен быть не короче 6 символов"
                            }
                            newPassword != confirmPassword -> {
                                passwordError = true
                                passwordMessage = "Новые пароли не совпадают"
                            }
                            else -> scope.launch {
                                busy = true
                                val ok = withContext(Dispatchers.IO) {
                                    // Проверяем старый пароль на отдельном экземпляре,
                                    // не затрагивая текущую разблокированную сессию
                                    if (Vault(db).unlock(oldPassword.toCharArray())) {
                                        vault.setPassword(newPassword.toCharArray())
                                        true
                                    } else false
                                }
                                busy = false
                                passwordError = !ok
                                passwordMessage = if (ok) {
                                    oldPassword = ""; newPassword = ""; confirmPassword = ""
                                    "Пароль изменён"
                                } else "Неверный текущий пароль"
                            }
                        }
                    },
                    enabled = !busy && oldPassword.isNotEmpty() && newPassword.isNotEmpty()
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("Сменить пароль")
                }
            }
        }

        // Ключ восстановления
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ключ восстановления", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Можно сгенерировать новый ключ — старый при этом перестанет работать.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = {
                    recoverySaved = false
                    newRecoveryKey = vault.regenerateRecoveryKey()
                }) {
                    Text("Сгенерировать новый ключ")
                }
            }
        }

        // Блокировка
        OutlinedButton(onClick = onLock, modifier = Modifier.fillMaxWidth()) {
            Text("Заблокировать хранилище")
        }

        Text(
            "Дневник и задачи · версия 1.0.0",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    newRecoveryKey?.let { key ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Новый ключ восстановления") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Сохраните ключ — он показывается один раз. Старый ключ больше не работает.")
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            key,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp).fillMaxWidth()
                        )
                    }
                    Row {
                        Checkbox(checked = recoverySaved, onCheckedChange = { recoverySaved = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Я сохранил(а) новый ключ")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { newRecoveryKey = null }, enabled = recoverySaved) {
                    Text("Готово")
                }
            }
        )
    }
}

