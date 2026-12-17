package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.battleship.R

@Composable
fun PauseDialog(
    saveError: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSaveExit: (onComplete: (Boolean) -> Unit) -> Unit,
    onCancel: () -> Unit
) {
    var confirmRestart by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    BackHandler {
        if (!saving) {
            if (confirmRestart) confirmRestart = false else onCancel()
        }
    }
    AlertDialog(
        onDismissRequest = {
            if (!saving) {
                if (confirmRestart) confirmRestart = false else onCancel()
            }
        },
        title = { Text(stringResource(R.string.pause_title)) },
        text = {
            Column {
                Text(if (confirmRestart) stringResource(R.string.pause_confirm_restart) else stringResource(R.string.pause_description))
                if (saving) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pause_saving))
                    }
                }
                if (saveError && !confirmRestart) {
                    Text(stringResource(R.string.game_save_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (confirmRestart) {
                TextButton(onClick = onRestart, enabled = !saving) { Text(stringResource(R.string.pause_restart)) }
            } else {
                TextButton(onClick = onResume, enabled = !saving) { Text(stringResource(R.string.pause_resume)) }
            }
        },
        dismissButton = {
            Column {
                if (!confirmRestart) {
                    TextButton(onClick = { confirmRestart = true }, enabled = !saving) { Text(stringResource(R.string.pause_restart)) }
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            saving = true
                            onSaveExit { saving = false }
                        }
                    ) { Text(stringResource(R.string.pause_save_exit)) }
                } else {
                    TextButton(onClick = { confirmRestart = false }) { Text(stringResource(R.string.settings_cancel)) }
                }
            }
        }
    )
}
