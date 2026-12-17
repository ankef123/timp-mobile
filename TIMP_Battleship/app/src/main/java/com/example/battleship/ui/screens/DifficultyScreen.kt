package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.battleship.ui.components.NavalCard
import com.example.battleship.ui.components.PrimaryActionButton
import com.example.battleship.ui.components.ShipGraphic

@Composable
fun DifficultyScreen(defaultDifficulty: Difficulty, onSelected: (Difficulty) -> Unit) {
    var selected by remember(defaultDifficulty) { mutableStateOf(defaultDifficulty) }
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.difficulty_title), style = MaterialTheme.typography.headlineMedium)
            listOf(
                Difficulty.EASY to R.string.difficulty_easy_description,
                Difficulty.NORMAL to R.string.difficulty_normal_description,
                Difficulty.HARD to R.string.difficulty_hard_description
            ).forEach { (difficulty, description) ->
                NavalCard(
                    selected = selected == difficulty,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selected = difficulty }
                ) {
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        ShipGraphic(length = when (difficulty) {
                            Difficulty.EASY -> 1
                            Difficulty.NORMAL -> 2
                            Difficulty.HARD -> 4
                        }, compactSize = 52.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(when (difficulty) {
                                Difficulty.EASY -> R.string.settings_easy
                                Difficulty.NORMAL -> R.string.settings_normal
                                Difficulty.HARD -> R.string.settings_hard
                            }), style = MaterialTheme.typography.titleLarge)
                            Text(descriptionToText(description), style = MaterialTheme.typography.bodyMedium)
                        }
                        RadioButton(selected = selected == difficulty, onClick = { selected = difficulty })
                    }
                }
            }
            PrimaryActionButton(
                text = stringResource(R.string.difficulty_continue),
                onClick = { onSelected(selected) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun descriptionToText(resource: Int): String = stringResource(resource)
