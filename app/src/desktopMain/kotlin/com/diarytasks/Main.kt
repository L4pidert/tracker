package com.diarytasks

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import java.awt.Dimension

fun main() = application {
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
