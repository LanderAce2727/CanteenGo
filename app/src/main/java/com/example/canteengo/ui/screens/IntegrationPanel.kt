package com.example.canteengo.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Administrative operational views; uses the existing application theme. */
@Composable
fun IntegrationPanel(
    output: String,
    onView: (String) -> Unit,
    onDailyReport: (String, String) -> Unit
) {
    var day by rememberSaveable {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Manila")
        }.format(Date(System.currentTimeMillis() - 86400000)))
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Synchronization & daily summaries", style = MaterialTheme.typography.titleMedium)
            listOf("history" to "Import history", "exceptions" to "Rejected imports",
                "catalog" to "Partner catalog", "jobs" to "Scheduled jobs").forEach { (key, label) ->
                OutlinedButton(onClick = { onView(key) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
            }
            Text("Partner catalog data is separate from your live menu and prices.")
            OutlinedTextField(value = day, onValueChange = { day = it.take(10) },
                label = { Text("Summary date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("json", "csv", "xml").forEach { format ->
                    TextButton(onClick = { onDailyReport(day, format) },
                        enabled = day.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")),
                        modifier = Modifier.weight(1f)) { Text(format.uppercase()) }
                }
            }
            if (output.isNotBlank()) {
                SelectionContainer {
                    Text(output, modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
