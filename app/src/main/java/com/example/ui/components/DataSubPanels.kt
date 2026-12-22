package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DownloadEntry
import com.example.data.HistoryEntry
import com.example.data.VaultDisplayEntry
import com.example.model.ApiCapture
import com.example.model.AuditFinding
import com.example.model.ConsoleEntry
import com.example.model.ExtractedImage
import com.example.model.ExtractedLink
import com.example.model.NetworkLog
import com.example.model.StoragePair
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubPanelScaffold(
    title: String,
    onBack: () -> Unit,
    onClear: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back to tools list",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onClear != null) {
                TextButton(onClick = onClear) {
                    Text(stringResource(R.string.clear_all), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

@Composable
fun EmptySubPanelState(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatTime(ts: Long): String =
    SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(ts))

@Composable
fun HistorySubPanel(
    items: List<HistoryEntry>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClear: () -> Unit,
) {
    SubPanelScaffold("History (${items.size})", onBack, onClear) {
        if (items.isEmpty()) EmptySubPanelState("No browsing history yet.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { h ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenUrl(h.url) },
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(h.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatTime(h.timestamp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDelete(h.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete history", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsSubPanel(
    items: List<DownloadEntry>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClear: () -> Unit,
) {
    SubPanelScaffold("Downloads (${items.size})", onBack, onClear) {
        if (items.isEmpty()) EmptySubPanelState("No downloads recorded yet.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { d ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenUrl(d.url) },
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${d.status} · ${formatTime(d.timestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                            Text(d.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDelete(d.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete download", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultSubPanel(
    items: List<VaultDisplayEntry>,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit,
    onClear: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    SubPanelScaffold("Saved Passwords (${items.size})", onBack, onClear) {
        if (items.isEmpty()) EmptySubPanelState("Submit a login form to save encrypted passwords here.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { entry ->
                var reveal by remember(entry.id) { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.host, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { reveal = !reveal }) {
                                Icon(if (reveal) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Toggle password visibility", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { clipboard.setText(AnnotatedString(entry.password)) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy password", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDelete(entry.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete credential", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text("User: ${entry.username.ifBlank { "(none)" }}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Pass: ${if (reveal) entry.password else "•".repeat(entry.password.length.coerceIn(6, 12))}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RequestSnifferSubPanel(
    logs: List<NetworkLog>,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(logs, filter) {
        when (filter) {
            "BLOCKED" -> logs.filter { it.blocked }
            "API" -> logs.filter { it.resourceType == "API" }
            else -> logs
        }
    }
    val clipboard = LocalClipboardManager.current
    SubPanelScaffold("Request Sniffer (${filtered.size})", onBack, onClear) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("ALL", "API", "BLOCKED").forEach { tag ->
                    FilterChip(
                        selected = filter == tag,
                        onClick = { filter = tag },
                        label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            if (filtered.isEmpty()) EmptySubPanelState("No intercepted requests matching filter.")
            else LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (log.blocked) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${log.method} · ${log.resourceType} · ${log.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (log.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    log.url,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { clipboard.setText(AnnotatedString(log.url)) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy URL", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleLogsSubPanel(
    logs: List<ConsoleEntry>,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    SubPanelScaffold("Console Logs (${logs.size})", onBack, onClear) {
        if (logs.isEmpty()) EmptySubPanelState("No console messages captured yet.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(logs, key = { it.id }) { c ->
                val color = when (c.level) {
                    "ERROR" -> MaterialTheme.colorScheme.error
                    "WARNING" -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.tertiary
                }
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("${c.level} · ${c.source}:${c.line}", style = MaterialTheme.typography.labelSmall, color = color)
                        Text(c.message, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily))
                    }
                }
            }
        }
    }
}

@Composable
fun ApiExtractorSubPanel(
    captures: List<ApiCapture>,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    SubPanelScaffold("API Extractor (${captures.size})", onBack) {
        if (captures.isEmpty()) EmptySubPanelState("No XHR/fetch JSON responses captured yet.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(captures, key = { it.id }) { cap ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${cap.method} ${cap.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { clipboard.setText(AnnotatedString(cap.bodySnippet)) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy response body", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(cap.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            cap.bodySnippet.take(360),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaSnifferSubPanel(
    urls: List<String>,
    onBack: () -> Unit,
    onDownload: (String) -> Unit,
    onClear: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    SubPanelScaffold("Video Sniffer (${urls.size})", onBack, onClear) {
        if (urls.isEmpty()) EmptySubPanelState("No M3U8, MP4, or WebM media streams detected yet.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(urls) { url ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(url, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { clipboard.setText(AnnotatedString(url)) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy media URL", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDownload(url) }) {
                            Icon(Icons.Outlined.Download, contentDescription = "Download media", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtractLinksSubPanel(
    links: List<ExtractedLink>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    SubPanelScaffold("Links (${links.size})", onBack) {
        if (links.isEmpty()) EmptySubPanelState("No links extracted.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(links) { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onOpenUrl(item.href) },
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.href, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { clipboard.setText(AnnotatedString(item.href)) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtractImagesSubPanel(
    images: List<ExtractedImage>,
    onBack: () -> Unit,
    onDownload: (String) -> Unit,
) {
    SubPanelScaffold("Images (${images.size})", onBack) {
        if (images.isEmpty()) EmptySubPanelState("No images found on page.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(images) { img ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = img.src,
                            contentDescription = img.alt.ifBlank { "Extracted image" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${img.width}×${img.height}px", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(img.src, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDownload(img.src) }) {
                            Icon(Icons.Outlined.Download, contentDescription = "Download image", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuditFindingsSubPanel(
    title: String,
    findings: List<AuditFinding>,
    onBack: () -> Unit,
) {
    SubPanelScaffold(title, onBack) {
        if (findings.isEmpty()) EmptySubPanelState("No findings returned.")
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(findings) { f ->
                val (icon, tint) = when (f.severity) {
                    "OK" -> Icons.Outlined.CheckCircle to MaterialTheme.colorScheme.tertiary
                    "WARN" -> Icons.Outlined.WarningAmber to MaterialTheme.colorScheme.error
                    else -> Icons.Outlined.Info to MaterialTheme.colorScheme.secondary
                }
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(icon, contentDescription = f.severity, tint = tint, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.title, style = MaterialTheme.typography.titleSmall)
                            Text(f.detail, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeyValueEditorSubPanel(
    title: String,
    items: List<StoragePair>,
    editMode: Boolean,
    showScopePicker: Boolean,
    onBack: () -> Unit,
    onUpsert: (scope: String, key: String, value: String) -> Unit,
    onDelete: (scope: String, key: String) -> Unit,
    onClearAll: (() -> Unit)? = null,
) {
    var keyText by remember { mutableStateOf("") }
    var valText by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(if (showScopePicker) "local" else "cookie") }

    SubPanelScaffold("$title (${items.size})", onBack, onClearAll) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (editMode) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showScopePicker) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("local", "session").forEach { s ->
                                FilterChip(selected = scope == s, onClick = { scope = s }, label = { Text("${s}Storage") })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = keyText,
                            onValueChange = { keyText = it },
                            label = { Text("Key") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = valText,
                            onValueChange = { valText = it },
                            label = { Text("Value") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            if (keyText.isNotBlank()) {
                                onUpsert(scope, keyText, valText)
                                keyText = ""
                                valText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Text("Save Entry")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            if (items.isEmpty()) EmptySubPanelState("No entries found for this site.")
            else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items) { pair ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${pair.scope}: ${pair.key}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    pair.value,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (editMode) {
                                IconButton(onClick = { onDelete(pair.scope, pair.key) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
