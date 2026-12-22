package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.model.ApiMockRule
import com.example.model.MacroStep
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun ViewSourceSubPanel(
    htmlSource: String,
    onBack: () -> Unit,
    onShare: (String, String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var filter by remember { mutableStateOf("") }
    val display = remember(htmlSource, filter) {
        val trimmed = htmlSource.take(40_000)
        if (filter.isBlank()) trimmed
        else trimmed.lines().filter { it.contains(filter, ignoreCase = true) }.joinToString("\n")
    }
    SubPanelScaffold("View Source", onBack) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("Filter lines…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { clipboard.setText(AnnotatedString(htmlSource)) }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy HTML source")
                }
                IconButton(onClick = { onShare("HTML Source", htmlSource) }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share HTML source")
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Text(
                    text = display.ifBlank { "(empty source)" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(10.dp),
                )
            }
        }
    }
}

@Composable
fun CustomScriptSubPanel(
    scriptInput: String,
    output: String,
    onInputChange: (String) -> Unit,
    onRun: () -> Unit,
    onBack: () -> Unit,
) {
    SubPanelScaffold("Custom Script Runner", onBack) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = scriptInput,
                onValueChange = onInputChange,
                label = { Text("JavaScript expression") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                minLines = 5,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onRun, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(" Run Script")
            }
            if (output.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("RESULT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(output, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily))
                    }
                }
            }
        }
    }
}

@Composable
fun RequestEditorSubPanel(
    defaultUrl: String,
    output: String,
    onSend: (method: String, url: String, headers: String, body: String) -> Unit,
    onBack: () -> Unit,
) {
    var method by remember { mutableStateOf("GET") }
    var url by remember(defaultUrl) { mutableStateOf(defaultUrl.ifBlank { "https://httpbin.org/get" }) }
    var headers by remember { mutableStateOf("{\"Accept\":\"application/json\"}") }
    var body by remember { mutableStateOf("") }

    SubPanelScaffold("Request Editor", onBack) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("GET", "POST", "PUT", "DELETE").forEach { m ->
                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                }
            }
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = headers, onValueChange = { headers = it }, label = { Text("Headers (JSON)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            if (method != "GET") {
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Body") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
            Button(onClick = { onSend(method, url, headers, body) }, modifier = Modifier.fillMaxWidth()) {
                Text("Send fetch()")
            }
            if (output.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(output, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}

@Composable
fun ApiMockerSubPanel(
    rules: List<ApiMockRule>,
    onAdd: (pattern: String, status: Int, body: String) -> Unit,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var pattern by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("200") }
    var body by remember { mutableStateOf("{\"mocked\": true}") }

    SubPanelScaffold("API Response Mocker", onBack) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("URL contains") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.45f))
                }
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("JSON Response Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (pattern.isNotBlank()) {
                            onAdd(pattern, status.toIntOrNull() ?: 200, body)
                            pattern = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add Mock Rule") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (rules.isEmpty()) EmptySubPanelState("No active fetch() mock rules.")
            else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rules, key = { it.id }) { rule ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rule.statusCode} · ${rule.urlPattern}", style = MaterialTheme.typography.titleSmall)
                                Text(rule.jsonBody, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), maxLines = 2)
                            }
                            Switch(checked = rule.enabled, onCheckedChange = { onToggle(rule.id) })
                            IconButton(onClick = { onDelete(rule.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete mock rule", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LocationSpooferSubPanel(
    enabled: Boolean,
    lat: Double,
    lng: Double,
    onSave: (Boolean, Double, Double) -> Unit,
    onBack: () -> Unit,
) {
    var active by remember(enabled) { mutableStateOf(enabled) }
    var latText by remember(lat) { mutableStateOf(lat.toString()) }
    var lngText by remember(lng) { mutableStateOf(lng.toString()) }

    SubPanelScaffold("Location Spoofer", onBack) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Geolocation Mock", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Switch(checked = active, onCheckedChange = { active = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Latitude") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("Longitude") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Text("Presets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(onClick = { latText = "37.7749"; lngText = "-122.4194" }) { Text("SF") }
                FilledTonalButton(onClick = { latText = "51.5074"; lngText = "-0.1278" }) { Text("London") }
                FilledTonalButton(onClick = { latText = "35.6762"; lngText = "139.6503" }) { Text("Tokyo") }
            }
            Button(
                onClick = {
                    val la = latText.toDoubleOrNull() ?: lat
                    val lo = lngText.toDoubleOrNull() ?: lng
                    onSave(active, la, lo)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Apply Coordinates") }
        }
    }
}

@Composable
fun MacroRecorderSubPanel(
    recording: Boolean,
    steps: List<MacroStep>,
    onToggleRecord: () -> Unit,
    onReplay: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    SubPanelScaffold("Macro Recorder (${steps.size})", onBack, onClear) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onToggleRecord, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.FiberManualRecord, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(if (recording) " Pause" else " Record")
                }
                FilledTonalButton(onClick = onReplay, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Replay")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (steps.isEmpty()) EmptySubPanelState("Tap Record, then interact with elements on the page.")
            else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(steps, key = { it.id }) { s ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(9.dp)) {
                            Text(s.action.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(s.selector, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily))
                            if (s.value.isNotEmpty()) Text("value: ${s.value}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JsFormatterSubPanel(
    input: String,
    output: String,
    onInputChange: (String) -> Unit,
    onFormat: () -> Unit,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    SubPanelScaffold("JS Formatter", onBack) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text("Paste minified JavaScript") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                minLines = 5,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onFormat, modifier = Modifier.weight(1f)) { Text("Format / Beautify") }
                FilledTonalButton(onClick = { clipboard.setText(AnnotatedString(output)) }) { Text("Copy") }
            }
            if (output.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(output, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}
