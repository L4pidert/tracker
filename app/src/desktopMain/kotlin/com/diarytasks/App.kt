package com.diarytasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.diarytasks.crypto.Vault
import com.diarytasks.data.DatabaseFactory
import com.diarytasks.ui.DiaryTasksTheme
import com.diarytasks.ui.MainScreen
import com.diarytasks.ui.RecoveryKeyScreen
import com.diarytasks.ui.SetupScreen
import com.diarytasks.ui.UnlockScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface VaultUiState {
    data object Loading : VaultUiState
    data object Setup : VaultUiState
    data class ShowRecovery(val key: String) : VaultUiState
    data object Locked : VaultUiState
    data object Recovery : VaultUiState
    data object RecoveryNewPassword : VaultUiState
    data object Unlocked : VaultUiState
}

@Composable
fun App() {
    val db = remember { DatabaseFactory.create() }
    val vault = remember { Vault(db) }
    var state by remember { mutableStateOf<VaultUiState>(VaultUiState.Loading) }

    LaunchedEffect(Unit) {
        state = withContext(Dispatchers.IO) {
            if (vault.isInitialized) VaultUiState.Locked else VaultUiState.Setup
        }
    }

    DiaryTasksTheme {
        when (val s = state) {
            VaultUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            VaultUiState.Setup -> SetupScreen(
                onSetup = { password ->
                    val recoveryKey = withContext(Dispatchers.IO) { vault.setup(password) }
                    state = VaultUiState.ShowRecovery(recoveryKey)
                }
            )

            is VaultUiState.ShowRecovery -> RecoveryKeyScreen(
                recoveryKey = s.key,
                onConfirmed = { state = VaultUiState.Unlocked }
            )

            VaultUiState.Locked -> UnlockScreen(
                onUnlock = { password ->
                    val ok = withContext(Dispatchers.IO) { vault.unlock(password) }
                    if (ok) state = VaultUiState.Unlocked
                    ok
                },
                onForgotPassword = { state = VaultUiState.Recovery }
            )

            VaultUiState.Recovery -> com.diarytasks.ui.RecoveryUnlockScreen(
                onUnlock = { recoveryInput ->
                    val ok = withContext(Dispatchers.IO) { vault.unlockWithRecovery(recoveryInput) }
                    if (ok) state = VaultUiState.RecoveryNewPassword
                    ok
                },
                onBack = { state = VaultUiState.Locked }
            )

            VaultUiState.RecoveryNewPassword -> com.diarytasks.ui.NewPasswordAfterRecoveryScreen(
                onPasswordSet = { password ->
                    withContext(Dispatchers.IO) { vault.setPassword(password) }
                    state = VaultUiState.Unlocked
                }
            )

            VaultUiState.Unlocked -> MainScreen(
                db = db,
                vault = vault,
                onLock = {
                    vault.lock()
                    state = VaultUiState.Locked
                }
            )
        }
    }
}
