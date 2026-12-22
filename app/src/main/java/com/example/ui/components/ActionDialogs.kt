package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.UserAgentPresets
import com.example.model.ActiveDialog
import com.example.model.BrowserTab

@Composable
fun BrowserDialogsHost(
    activeDialog: ActiveDialog,
    tabs: List<BrowserTab>,
    activeTabId: Long,
    currentUserAgent: String,
    currentZoom: Int,
    currentTitle: String,
    currentGoogleEmail: String,
    currentChiiServer: String,
    onDismiss: () -> Unit,
    onSaveUa: (String) -> Unit,
    onSaveZoom: (Int) -> Unit,
    onSaveTitle: (String) -> Unit,
    onTranslate: (String) -> Unit,
    onSaveGoogleEmail: (String) -> Unit,
    onInjectChii: (String) -> Unit,
    onNewTab: () -> Unit,
    onSwitchTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
) {
    when (activeDialog) {
        ActiveDialog.None -> Unit

        ActiveDialog.SpoofUserAgent -> {
            var ua by remember(currentUserAgent) { mutableStateOf(currentUserAgent) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Spoof User-Agent") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ua,
                            onValueChange = { ua = it },
                            label = { Text("Custom UA (blank = default)") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(onClick = { ua = UserAgentPresets.DESKTOP_CHROME }) { Text("Desktop") }
                            FilledTonalButton(onClick = { ua = UserAgentPresets.IOS_SAFARI }) { Text("iOS") }
                            FilledTonalButton(onClick = { ua = UserAgentPresets.ANDROID_FIREFOX }) { Text("Firefox") }
                        }
                    }
                },
                confirmButton = { Button(onClick = { onSaveUa(ua) }) { Text("Apply") } },
                dismissButton = { TextButton(onClick = { onSaveUa("") }) { Text("Reset") } },
            )
        }

        ActiveDialog.TextZoom -> {
            var zoom by remember(currentZoom) { mutableFloatStateOf(currentZoom.toFloat()) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Text Zoom: ${zoom.toInt()}%") },
                text = {
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it; onSaveZoom(it.toInt()) },
                        valueRange = 50f..200f,
                        steps = 14,
                    )
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
            )
        }

        ActiveDialog.EditTitle -> {
            var title by remember(currentTitle) { mutableStateOf(currentTitle) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Edit Page Title") },
                text = {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("New document.title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = { Button(onClick = { onSaveTitle(title) }) { Text("Update") } },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
            )
        }

        ActiveDialog.TranslatePicker -> {
            val languages = listOf(
                "en" to "English",
                "es" to "Spanish",
                "fr" to "French",
                "de" to "German",
                "hi" to "Hindi",
                "ja" to "Japanese",
                "zh-CN" to "Chinese",
            )
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Translate Page") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        languages.forEach { (code, name) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTranslate(code) },
                            ) {
                                Text(name, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
            )
        }

        ActiveDialog.GoogleHintEmail -> {
            var email by remember(currentGoogleEmail) { mutableStateOf(currentGoogleEmail) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Auto Sign (Google)") },
                text = {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Google email hint") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = { Button(onClick = { onSaveGoogleEmail(email) }) { Text("Save & Fill") } },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
            )
        }

        ActiveDialog.ChiiServer -> {
            var server by remember(currentChiiServer) { mutableStateOf(currentChiiServer) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Chii Remote DevTools") },
                text = {
                    OutlinedTextField(
                        value = server,
                        onValueChange = { server = it },
                        label = { Text("Server URL (e.g. https://host:8080)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = { Button(onClick = { onInjectChii(server) }) { Text("Inject") } },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
            )
        }

        ActiveDialog.TabSwitcher -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tabs (${tabs.size})", modifier = Modifier.weight(1f))
                        IconButton(onClick = onNewTab) {
                            Icon(Icons.Outlined.Add, contentDescription = "New tab")
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tabs.forEach { tab ->
                            val isActive = tab.id == activeTabId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSwitchTab(tab.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tab.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (tab.url.isNotBlank()) {
                                            Text(tab.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onCloseTab(tab.id) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Close tab", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
            )
        }
    }
}
