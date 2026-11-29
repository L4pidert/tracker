package com.diarytasks.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Скрыть пароль" else "Показать пароль"
                )
            }
        },
        modifier = modifier
    )
}

@Composable
private fun CenteredCard(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(Modifier.width(440.dp)) {
            Column(
                Modifier.padding(32.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )
        }
    }
}

/** Первый запуск: создание пароля. */
@Composable
fun SetupScreen(onSetup: suspend (CharArray) -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    CenteredCard {
        Text("Добро пожаловать", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Придумайте пароль. Он шифрует ваши записи — восстановить его без ключа восстановления невозможно.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PasswordField(password, { password = it; error = null }, "Пароль", Modifier.fillMaxWidth())
        PasswordField(confirm, { confirm = it; error = null }, "Повторите пароль", Modifier.fillMaxWidth(), isError = error != null)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Button(
            onClick = {
                when {
                    password.length < 6 -> error = "Пароль должен быть не короче 6 символов"
                    password != confirm -> error = "Пароли не совпадают"
                    else -> scope.launch {
                        busy = true
                        onSetup(password.toCharArray())
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Создать хранилище")
        }
    }
}

/** Показ recovery key после создания хранилища. */
@Composable
fun RecoveryKeyScreen(recoveryKey: String, onConfirmed: () -> Unit) {
    var saved by remember { mutableStateOf(false) }

    CenteredCard {
        Text("Ключ восстановления", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Запишите этот ключ и храните его в надёжном месте (на бумаге или в менеджере паролей). " +
                "Если вы забудете пароль, только этот ключ позволит вернуть доступ к записям. " +
                "Ключ показывается один раз.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                recoveryKey,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = saved, onCheckedChange = { saved = it })
            Text("Я сохранил(а) ключ восстановления", style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = onConfirmed, enabled = saved, modifier = Modifier.fillMaxWidth()) {
            Text("Продолжить")
        }
    }
}

/** Обычная разблокировка паролем. */
@Composable
fun UnlockScreen(onUnlock: suspend (CharArray) -> Boolean, onForgotPassword: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    CenteredCard {
        Text("Дневник и задачи", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Введите пароль, чтобы разблокировать хранилище.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PasswordField(
            password,
            { password = it; error = null },
            "Пароль",
            Modifier.fillMaxWidth(),
            isError = error != null
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    val ok = onUnlock(password.toCharArray())
                    busy = false
                    if (!ok) error = "Неверный пароль"
                    password = ""
                }
            },
            enabled = !busy && password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Разблокировать")
        }
        TextButton(onClick = onForgotPassword, modifier = Modifier.fillMaxWidth()) {
            Text("Забыли пароль? Восстановить по ключу")
        }
    }
}

/** Вход по recovery key. */
@Composable
fun RecoveryUnlockScreen(onUnlock: suspend (String) -> Boolean, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    CenteredCard {
        Text("Восстановление доступа", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Введите ключ восстановления, который вы сохранили при создании хранилища.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = key,
            onValueChange = { key = it; error = null },
            label = { Text("Ключ восстановления") },
            placeholder = { Text("XXXX-XXXX-…") },
            isError = error != null,
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    val ok = onUnlock(key)
                    busy = false
                    if (!ok) error = "Неверный ключ восстановления"
                }
            },
            enabled = !busy && key.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Восстановить")
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Назад") }
    }
}

/** После входа по recovery key — обязательная установка нового пароля. */
@Composable
fun NewPasswordAfterRecoveryScreen(onPasswordSet: suspend (CharArray) -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    CenteredCard {
        Text("Новый пароль", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Доступ восстановлен. Задайте новый пароль — записи останутся нетронутыми.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PasswordField(password, { password = it; error = null }, "Новый пароль", Modifier.fillMaxWidth())
        PasswordField(confirm, { confirm = it; error = null }, "Повторите пароль", Modifier.fillMaxWidth(), isError = error != null)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Button(
            onClick = {
                when {
                    password.length < 6 -> error = "Пароль должен быть не короче 6 символов"
                    password != confirm -> error = "Пароли не совпадают"
                    else -> scope.launch {
                        busy = true
                        onPasswordSet(password.toCharArray())
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Сохранить пароль")
        }
    }
}
