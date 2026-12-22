package com.example.model

data class PendingCredential(
    val host: String,
    val username: String,
    val password: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class NetworkLog(
    val id: Long,
    val url: String,
    val method: String = "GET",
    val resourceType: String = "RES",
    val status: String = "",
    val blocked: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

data class ApiCapture(
    val id: Long,
    val url: String,
    val method: String,
    val status: Int,
    val bodySnippet: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class ConsoleEntry(
    val id: Long,
    val level: String,
    val message: String,
    val source: String,
    val line: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

data class StoragePair(
    val scope: String, // "local" | "session" | "cookie"
    val key: String,
    val value: String,
)

data class ApiMockRule(
    val id: Long,
    val urlPattern: String,
    val statusCode: Int = 200,
    val jsonBody: String,
    val enabled: Boolean = true,
)

data class MacroStep(
    val id: Long,
    val action: String, // "click" | "input"
    val selector: String,
    val value: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

data class ColorFontInfo(
    val tag: String,
    val color: String,
    val background: String,
    val fontFamily: String,
    val fontSize: String,
    val fontWeight: String,
    val dimensions: String,
)

data class AuditFinding(
    val severity: String, // "OK" | "WARN" | "INFO"
    val title: String,
    val detail: String,
)

data class ExtractedLink(
    val href: String,
    val label: String,
)

data class ExtractedImage(
    val src: String,
    val alt: String,
    val width: Int,
    val height: Int,
)

data class BrowserTab(
    val id: Long,
    val url: String,
    val title: String,
    val isHome: Boolean,
)

sealed interface ActivePanel {
    data object None : ActivePanel
    data object History : ActivePanel
    data object Downloads : ActivePanel
    data object SavedPasswords : ActivePanel
    data object RequestSniffer : ActivePanel
    data object ConsoleLogs : ActivePanel
    data object ApiExtractor : ActivePanel
    data object VideoSniffer : ActivePanel
    data class Cookies(val editMode: Boolean) : ActivePanel
    data class Storage(val editMode: Boolean) : ActivePanel
    data object ExtractLinks : ActivePanel
    data object ExtractImages : ActivePanel
    data object HeaderDumper : ActivePanel
    data object SourceScanner : ActivePanel
    data class SecurityAudit(val title: String) : ActivePanel
    data object ViewSource : ActivePanel
    data object CustomScript : ActivePanel
    data object RequestEditor : ActivePanel
    data object ApiMocker : ActivePanel
    data object LocationSpoofer : ActivePanel
    data object MacroRecorder : ActivePanel
    data object JsFormatter : ActivePanel
}

sealed interface ActiveDialog {
    data object None : ActiveDialog
    data object SpoofUserAgent : ActiveDialog
    data object TextZoom : ActiveDialog
    data object EditTitle : ActiveDialog
    data object TranslatePicker : ActiveDialog
    data object GoogleHintEmail : ActiveDialog
    data object ChiiServer : ActiveDialog
    data object TabSwitcher : ActiveDialog
}
