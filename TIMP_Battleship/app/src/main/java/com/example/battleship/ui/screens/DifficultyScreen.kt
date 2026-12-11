package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.battleship.model.Difficulty
import com.example.battleship.R

@Composable
fun DifficultyScreen(defaultDifficulty: Difficulty, onSelected: (Difficulty) -> Unit) {
    var selected by remember(defaultDifficulty) { mutableStateOf(defaultDifficulty) }
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.difficulty_title), style = MaterialTheme.typography.headlineMedium)
            listOf(
                Difficulty.EASY to R.string.difficulty_easy_description,
                Difficulty.NORMAL to R.string.difficulty_normal_description,
                Difficulty.HARD to R.string.difficulty_hard_description
            ).forEach { (difficulty, description) ->
                Card(
                    onClick = { selected = difficulty },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected == difficulty) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        RadioButton(selected = selected == difficulty, onClick = { selected = difficulty })
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(when (difficulty) {
                            Difficulty.EASY -> R.string.settings_easy
                            Difficulty.NORMAL -> R.string.settings_normal
                            Difficulty.HARD -> R.string.settings_hard
                        }), style = MaterialTheme.typography.titleLarge)
                        }
                        Text(stringResource(description))
                    }
                }
            }
            Button(onClick = { onSelected(selected) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.difficulty_continue))
            }
        }
    }
}
