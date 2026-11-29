package com.diarytasks

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import com.diarytasks.data.AppPaths
import java.awt.Dimension
import java.io.File
import java.time.Instant

fun main() {
    installCrashLogger()
    application {
        val windowState = rememberWindowState(width = 1150.dp, height = 760.dp)
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "Дневник и задачи"
        ) {
            window.minimumSize = Dimension(940, 620)
            App()
        }
    }
}

/** Пишет необработанные падения в crash.log рядом с базой данных. */
private fun installCrashLogger() {
    val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        runCatching {
            val log = File(AppPaths.dataDir(), "crash.log")
            log.appendText("---- ${Instant.now()} [${thread.name}] ----\n")
            log.appendText(error.stackTraceToString())
            log.appendText("\n")
        }
        defaultHandler?.uncaughtException(thread, error)
    }
}
