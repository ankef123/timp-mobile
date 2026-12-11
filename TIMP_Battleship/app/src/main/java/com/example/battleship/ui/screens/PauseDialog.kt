package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PauseDialog(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSaveExit: () -> Unit,
    onCancel: () -> Unit
) {
    var confirmRestart by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Пауза") },
        text = {
            if (confirmRestart) Text("Перезапустить партию?")
            else Text("Игра приостановлена. Активное время не увеличивается.")
        },
        confirmButton = {
            if (confirmRestart) {
                TextButton(onClick = onRestart) { Text("Перезапустить") }
            } else {
                TextButton(onClick = onResume) { Text("Продолжить") }
            }
        },
        dismissButton = {
            Column {
                if (!confirmRestart) {
                    TextButton(onClick = { confirmRestart = true }) { Text("Перезапуск") }
                    TextButton(onClick = onSaveExit) { Text("Сохранить и выйти") }
                }
                TextButton(onClick = onCancel) { Text("Отмена") }
            }
        }
    )
}
