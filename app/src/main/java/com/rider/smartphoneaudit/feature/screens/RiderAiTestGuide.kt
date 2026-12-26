package com.rider.smartphoneaudit.feature.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Offline, deterministic RIDER guide. Instructions are authored from the test method;
 * this is not presented as a cloud or generative-AI diagnosis.
 */
@Composable
fun RiderAiTestGuide(
    title: String,
    steps: List<String>,
    checkFor: String,
    limitation: String
) {
    var stepIndex by remember(title) { mutableIntStateOf(0) }
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("RIDER AI GUIDE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("OFFLINE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text("Step ${stepIndex + 1} of ${steps.size}", style = MaterialTheme.typography.labelMedium)
            Text(steps[stepIndex], style = MaterialTheme.typography.bodyMedium)
            Text("Kay check karayche: $checkFor", style = MaterialTheme.typography.bodySmall)
            Text(limitation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = stepIndex > 0,
                    onClick = { stepIndex-- }
                ) { Text("Back") }
                Button(
                    enabled = stepIndex < steps.lastIndex,
                    onClick = { stepIndex++ }
                ) { Text(if (stepIndex == steps.lastIndex) "Completed" else "Next step") }
                OutlinedButton(onClick = { stepIndex = 0 }) { Text("Restart") }
            }
        }
    }
}
