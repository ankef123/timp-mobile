package com.example.battleship.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.battleship.R

@Composable
fun RulesScreen(onBack: () -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.rules_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.rules_fleet))
            Text(stringResource(R.string.rules_placement))
            Text(stringResource(R.string.rules_scoring))
            Text(stringResource(R.string.rules_first_turn))
            Text(stringResource(R.string.rules_strategies))
            Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                for (i in 0..5) {
                    drawRect(
                        color = if (i == 1) Color(0xFFEF4444) else if (i == 3) Color(0xFFBAE6FD) else Color(0xFF94A3B8),
                        topLeft = Offset(i * size.width / 6, 20f),
                        size = androidx.compose.ui.geometry.Size(size.width / 7, size.width / 7)
                    )
                }
            }
            Text(stringResource(R.string.rules_legend))
            TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
        }
    }
}
