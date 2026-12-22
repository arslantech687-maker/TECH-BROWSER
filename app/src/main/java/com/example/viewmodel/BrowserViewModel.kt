package com.example.viewmodel

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.AdBlockFilter
import com.example.browser.JsFormatter
import com.example.browser.JsInspectorPayloads
import com.example.browser.JsPayloads
import com.example.data.BrowserDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserRepository
import com.example.data.BrowserSettingsSnapshot
import com.example.data.DownloadEntry
import com.example.data.HistoryEntry
import com.example.data.VaultDisplayEntry
import com.example.model.ActiveDialog
import com.example.model.ActivePanel
import com.example.model.ApiCapture
import com.example.model.ApiMockRule
import com.example.model.AuditFinding
import com.example.model.BrowserTab
import com.example.model.ColorFontInfo
import com.example.model.ConsoleEntry
import com.example.model.ExtractedImage
import com.example.model.ExtractedLink
import com.example.model.MacroStep
import com.example.model.NetworkLog
import com.example.model.PendingCredential
import com.example.model.StoragePair
import com.example.model.ToolsCatalog
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

interface WebViewActionSink {
    fun loadUrl(url: String)
    fun reload()
    fun stopLoading()
    fun goBack()
    fun goForward()
    fun evalJs(script: String, onResult: ((String) -> Unit)? = null)
    fun findInPage(query: String)
    fun findNext(forward: Boolean)
    fun clearFind()
    fun clearAllCookies(onDone: () -> Unit)
    fun getCookiesForUrl(url: String): String
    fun setCookie(url: String, cookiePair: String)
}

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab(1L, "", "Start Page", true)),
    val activeTabId: Long = 1L,
    val addressInput: String = "",
    val currentUrl: String = "",
    val pageTitle: String = "DevPulse",
    val isHome: Boolean = true,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val drawerOpen: Boolean = false,
    val toolSearch: String = "",
    val activePanel: ActivePanel = ActivePanel.None,
    val activeDialog: ActiveDialog = ActiveDialog.None,
    val pendingCredential: PendingCredential? = null,
    val findActive: Boolean = false,
    val findQuery: String = "",
    val findMatches: String = "0/0",
    val isLandscape: Boolean = false,
    val fpsValue: Int = 60,
    val inspectedElement: ColorFontInfo? = null,
    val networkLogs: List<NetworkLog> = emptyList(),
    val apiCaptures: List<ApiCapture> = emptyList(),
    val consoleLogs: List<ConsoleEntry> = emptyList(),
    val mediaUrls: List<String> = emptyList(),
    val storageItems: List<StoragePair> = emptyList(),
    val cookieItems: List<StoragePair> = emptyList(),
    val extractedLinks: List<ExtractedLink> = emptyList(),
    val extractedImages: List<ExtractedImage> = emptyList(),
    val auditFindings: List<AuditFinding> = emptyList(),
    val pageSource: String = "",
    val customScriptInput: String = "document.title",
    val customScriptOutput: String = "",
    val requestEditorOutput: String = "",
    val jsFormatterInput: String = "",
    val jsFormatterOutput: String = "",
    val apiMockRules: List<ApiMockRule> = emptyList(),
    val macroRecording: Boolean = false,
    val macroSteps: List<MacroStep> = emptyList(),
    val chiiServerUrl: String = "",
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BrowserDatabase.getInstance(application)
    private val prefs = BrowserPreferences(application)
    private val repo = BrowserRepository(db.browserDao(), prefs)
    private val idGen = AtomicLong(100L)

    var webViewSink: WebViewActionSink? = null

    val history: StateFlow<List<HistoryEntry>> = repo.history.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )
    val downloads: StateFlow<List<DownloadEntry>> = repo.downloads.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )
    val vault: StateFlow<List<VaultDisplayEntry>> = repo.vault.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )
    val settings: StateFlow<BrowserSettingsSnapshot> = repo.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettingsSnapshot(),
    )

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastEvent = _toastEvent.asSharedFlow()

    private val _orientationEvent = MutableSharedFlow<Boolean>(extraBufferCapacity = 2)
    val orientationEvent = _orientationEvent.asSharedFlow()

    private val _shareTextEvent = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 2)
    val shareTextEvent = _shareTextEvent.asSharedFlow()

    fun toggleEnabled(id: String): Boolean =
        settings.value.toggles[id] ?: ToolsCatalog.defaultToggleMap()[id] ?: false

    fun updateAddressInput(value: String) {
        _uiState.update { it.copy(addressInput = value) }
    }

    fun navigateFromInput(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val looksLikeUrl = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            (trimmed.contains('.') && !trimmed.contains(' ')) ||
            trimmed.startsWith("localhost")
        var target = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            looksLikeUrl -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
        }
        if (toggleEnabled("force_https") && target.startsWith("http://", ignoreCase = true)) {
            if (!target.startsWith("http://localhost") && !target.startsWith("http://127.0.0.1")) {
                target = "https://" + target.removePrefix("http://")
            }
        }
        if (toggleEnabled("anti_tracker")) {
            target = AdBlockFilter.stripTrackingParams(target)
        }
        openUrl(target)
    }

    fun openUrl(url: String) {
        _uiState.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id == state.activeTabId) tab.copy(url = url, isHome = false) else tab
            }
            state.copy(
                tabs = updatedTabs,
                currentUrl = url,
                addressInput = url,
                isHome = false,
                drawerOpen = false,
                activePanel = ActivePanel.None,
            )
        }
        webViewSink?.loadUrl(url)
    }

    fun goHome() {
        _uiState.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id == state.activeTabId) tab.copy(url = "", title = "Start Page", isHome = true) else tab
            }
            state.copy(
                tabs = updatedTabs,
                currentUrl = "",
                addressInput = "",
                pageTitle = "DevPulse",
                isHome = true,
                isLoading = false,
                progress = 0,
                drawerOpen = false,
                activePanel = ActivePanel.None,
                inspectedElement = null,
            )
        }
    }

    fun newTab(initialUrl: String = "") {
        val newId = idGen.incrementAndGet()
        val isHome = initialUrl.isBlank()
        val newTab = BrowserTab(newId, initialUrl, if (isHome) "Start Page" else initialUrl, isHome)
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newId,
                currentUrl = initialUrl,
                addressInput = initialUrl,
                pageTitle = newTab.title,
                isHome = isHome,
                activeDialog = ActiveDialog.None,
                drawerOpen = false,
            )
        }
        if (!isHome) webViewSink?.loadUrl(initialUrl)
    }

    fun switchTab(tabId: Long) {
        val target = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                currentUrl = target.url,
                addressInput = target.url,
                pageTitle = target.title,
                isHome = target.isHome,
                activeDialog = ActiveDialog.None,
            )
        }
        if (!target.isHome && target.url.isNotBlank()) {
            webViewSink?.loadUrl(target.url)
        }
    }

    fun closeTab(tabId: Long) {
        val current = _uiState.value
        if (current.tabs.size <= 1) {
            goHome()
            _uiState.update { it.copy(activeDialog = ActiveDialog.None) }
            return
        }
        val remaining = current.tabs.filterNot { it.id == tabId }
        val nextActive = if (current.activeTabId == tabId) remaining.last() else remaining.first { it.id == current.activeTabId }
        _uiState.update {
            it.copy(
                tabs = remaining,
                activeTabId = nextActive.id,
                currentUrl = nextActive.url,
                addressInput = nextActive.url,
                pageTitle = nextActive.title,
                isHome = nextActive.isHome,
            )
        }
        if (!nextActive.isHome && nextActive.url.isNotBlank()) {
            webViewSink?.loadUrl(nextActive.url)
        }
    }

    // Drawer & Panel controls
    fun setDrawerOpen(open: Boolean) {
        _uiState.update { it.copy(drawerOpen = open) }
    }

    fun updateToolSearch(query: String) {
        _uiState.update { it.copy(toolSearch = query) }
    }

    fun closePanel() {
        _uiState.update { it.copy(activePanel = ActivePanel.None) }
    }

    fun setDialog(dialog: ActiveDialog) {
        _uiState.update { it.copy(activeDialog = dialog) }
    }

    fun toggleDarkUiMode() {
        viewModelScope.launch {
            repo.setDarkUiMode(!settings.value.darkUiMode)
        }
    }

    // WebView callbacks
    fun onPageStarted(url: String) {
        _uiState.update { state ->
            state.copy(
                currentUrl = url,
                addressInput = url,
                isHome = false,
                isLoading = true,
                progress = 10,
            )
        }
    }

    fun onPageFinished(url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id == state.activeTabId) tab.copy(url = url, title = title.ifBlank { url }, isHome = false) else tab
            }
            state.copy(
                tabs = updatedTabs,
                currentUrl = url,
                addressInput = url,
                pageTitle = title.ifBlank { url },
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        viewModelScope.launch {
            repo.recordHistory(url, title)
        }
        injectActivePageHooks()
    }

    fun onProgressChanged(progress: Int, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                progress = progress,
                isLoading = progress in 1..99,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun injectActivePageHooks() {
        val sink = webViewSink ?: return
        val t = settings.value.toggles
        sink.evalJs(
            JsPayloads.coreHooksScript(
                blockPopups = t["block_popups"] ?: true,
                webRtcBlock = t["webrtc_block"] ?: false,
            ),
        )
        sink.evalJs(JsPayloads.syncMockRulesScript(_uiState.value.apiMockRules))
        sink.evalJs(JsPayloads.setMacroRecordingScript(_uiState.value.macroRecording))
        if (t["night_web"] == true) sink.evalJs(JsInspectorPayloads.nightModeScript(true))
        if (t["auto_scroll"] == true) sink.evalJs(JsInspectorPayloads.autoScrollScript(true))
        if (t["live_text"] == true) sink.evalJs(JsInspectorPayloads.liveTextScript(true))
        if (t["color_font_insp"] == true) sink.evalJs(JsInspectorPayloads.colorFontInspectorScript(true))
        if (t["domspy"] == true) sink.evalJs(JsInspectorPayloads.domSpyScript(true))
        if (t["hypersniffer"] == true) sink.evalJs(JsInspectorPayloads.hyperSnifferScript(true))
        if (t["auto_eruda"] == true || t["eruda"] == true) {
            sink.evalJs(JsPayloads.injectExternalScript("https://cdn.jsdelivr.net/npm/eruda", "if(window.eruda)eruda.init();"))
        }
        if (t["vconsole"] == true) {
            sink.evalJs(JsPayloads.injectExternalScript("https://cdn.jsdelivr.net/npm/vconsole", "if(window.VConsole)new VConsole();"))
        }
        if (settings.value.spoofEnabled) {
            sink.evalJs(JsPayloads.locationSpoofScript(true, settings.value.spoofLat, settings.value.spoofLng))
        }
    }

    fun recordNetworkRequest(url: String, method: String, resourceType: String, blocked: Boolean) {
        if (blocked) {
            _uiState.update { it.copy(blockedCount = it.blockedCount + 1) }
        }
        val entry = NetworkLog(
            id = idGen.incrementAndGet(),
            url = url,
            method = method,
            resourceType = resourceType,
            status = if (blocked) "BLOCKED" else "NET",
            blocked = blocked,
        )
        _uiState.update { state ->
            val media = if (AdBlockFilter.isMediaUrl(url) && url !in state.mediaUrls) {
                (listOf(url) + state.mediaUrls).take(80)
            } else state.mediaUrls
            state.copy(
                networkLogs = (listOf(entry) + state.networkLogs).take(180),
                mediaUrls = media,
            )
        }
    }

    fun onApiCapture(url: String, method: String, status: Int, bodySnippet: String) {
        val cap = ApiCapture(idGen.incrementAndGet(), url, method, status, bodySnippet)
        val log = NetworkLog(
            id = idGen.incrementAndGet(),
            url = url,
            method = method,
            resourceType = "API",
            status = status.toString(),
            blocked = false,
        )
        _uiState.update { state ->
            state.copy(
                apiCaptures = (listOf(cap) + state.apiCaptures).take(60),
                networkLogs = (listOf(log) + state.networkLogs).take(180),
            )
        }
    }

    fun onConsoleMessage(level: String, message: String, source: String, line: Int) {
        val entry = ConsoleEntry(idGen.incrementAndGet(), level, message, source, line)
        _uiState.update { it.copy(consoleLogs = (listOf(entry) + it.consoleLogs).take(200)) }
    }

    fun onCredentialSubmitted(host: String, username: String, password: String) {
        _uiState.update {
            it.copy(pendingCredential = PendingCredential(host, username, password))
        }
    }

    fun savePendingCredential() {
        val pending = _uiState.value.pendingCredential ?: return
        viewModelScope.launch {
            repo.saveCredential(pending.host, pending.username, pending.password)
            _uiState.update { it.copy(pendingCredential = null) }
            showToast("Password saved to encrypted vault")
        }
    }

    fun dismissPendingCredential() {
        _uiState.update { it.copy(pendingCredential = null) }
    }

    fun onElementInspected(json: String) {
        runCatching {
            val obj = JSONObject(json)
            ColorFontInfo(
                tag = obj.optString("tag"),
                color = obj.optString("color"),
                background = obj.optString("background"),
                fontFamily = obj.optString("fontFamily"),
                fontSize = obj.optString("fontSize"),
                fontWeight = obj.optString("fontWeight"),
                dimensions = obj.optString("dimensions"),
            )
        }.onSuccess { info ->
            _uiState.update { it.copy(inspectedElement = info) }
        }
    }

    fun dismissInspectorCard() {
        _uiState.update { it.copy(inspectedElement = null) }
    }

    fun updateFps(fps: Int) {
        _uiState.update { it.copy(fpsValue = fps) }
    }

    fun onRequestEditorResult(result: String) {
        _uiState.update { it.copy(requestEditorOutput = result) }
    }

    fun onHeadersDumped(json: String) {
        _uiState.update {
            it.copy(
                auditFindings = parseFindings(json),
                activePanel = ActivePanel.HeaderDumper,
            )
        }
    }

    fun onAuditResult(title: String, json: String) {
        _uiState.update {
            it.copy(
                auditFindings = parseFindings(json),
                activePanel = ActivePanel.SecurityAudit(title),
            )
        }
    }

    fun onMacroEvent(action: String, selector: String, value: String) {
        val step = MacroStep(idGen.incrementAndGet(), action, selector, value)
        _uiState.update { it.copy(macroSteps = it.macroSteps + step) }
    }

    // Download helper using Android DownloadManager (zero extra permissions)
    fun enqueueDownload(url: String, suggestedName: String = "", mimeType: String = "") {
        val fileName = suggestedName.ifBlank {
            Uri.parse(url).lastPathSegment?.substringBefore("?")?.ifBlank { "download_file" } ?: "download_file"
        }
        var status = "Logged"
        try {
            if (url.startsWith("http://") || url.startsWith("https://")) {
                val request = DownloadManager.Request(Uri.parse(url))
                    .setTitle(fileName)
                    .setDescription("Downloading via DevPulse")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                val dm = getApplication<Application>().getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                status = "Downloading"
            }
        } catch (_: Exception) {
            status = "Queued (log only)"
        }
        viewModelScope.launch {
            repo.recordDownload(fileName, url, mimeType, status = status)
            showToast("Download started: $fileName")
        }
    }

    // Toggles handler
    fun onToggleChanged(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repo.setToggle(id, enabled)
        }
        val sink = webViewSink
        when (id) {
            "night_web" -> sink?.evalJs(JsInspectorPayloads.nightModeScript(enabled))
            "auto_scroll" -> sink?.evalJs(JsInspectorPayloads.autoScrollScript(enabled))
            "live_text" -> sink?.evalJs(JsInspectorPayloads.liveTextScript(enabled))
            "color_font_insp" -> {
                sink?.evalJs(JsInspectorPayloads.colorFontInspectorScript(enabled))
                if (!enabled) _uiState.update { it.copy(inspectedElement = null) }
            }
            "domspy" -> sink?.evalJs(JsInspectorPayloads.domSpyScript(enabled))
            "hypersniffer" -> sink?.evalJs(JsInspectorPayloads.hyperSnifferScript(enabled))
            "eruda", "auto_eruda" -> {
                if (enabled) sink?.evalJs(JsPayloads.injectExternalScript("https://cdn.jsdelivr.net/npm/eruda", "if(window.eruda)eruda.init();"))
            }
            "vconsole" -> {
                if (enabled) sink?.evalJs(JsPayloads.injectExternalScript("https://cdn.jsdelivr.net/npm/vconsole", "if(window.VConsole)new VConsole();"))
            }
            "chii" -> {
                if (enabled) {
                    if (_uiState.value.chiiServerUrl.isBlank()) {
                        setDialog(ActiveDialog.ChiiServer)
                    } else {
                        injectChii(_uiState.value.chiiServerUrl)
                    }
                }
            }
            "block_popups", "webrtc_block" -> {
                val curPopups = if (id == "block_popups") enabled else (settings.value.toggles["block_popups"] ?: true)
                val curWebRtc = if (id == "webrtc_block") enabled else (settings.value.toggles["webrtc_block"] ?: false)
                sink?.evalJs(JsPayloads.coreHooksScript(curPopups, curWebRtc))
            }
            "desktop_mode" -> {
                if (!_uiState.value.isHome) sink?.reload()
            }
        }
    }

    fun injectChii(serverUrl: String) {
        val clean = serverUrl.trim().trimEnd('/')
        if (clean.isBlank()) return
        _uiState.update { it.copy(chiiServerUrl = clean, activeDialog = ActiveDialog.None) }
        val scriptUrl = if (clean.endsWith(".js")) clean else "$clean/target.js"
        webViewSink?.evalJs(JsPayloads.injectExternalScript(scriptUrl)) {
            showToast("Chii target injected from $clean")
        }
    }

    // Actions handler
    fun onActionClicked(id: String) {
        val sink = webViewSink
        when (id) {
            "auto_sign_fill" -> {
                val host = runCatching { Uri.parse(_uiState.value.currentUrl).host.orEmpty() }.getOrDefault("")
                if (host.isBlank()) {
                    showToast("Open a login page first")
                    return
                }
                viewModelScope.launch {
                    val cred = repo.findCredentialForHost(host.lowercase())
                    if (cred == null) {
                        showToast("No saved credentials for $host")
                    } else {
                        sink?.evalJs(JsPayloads.autoFillScript(cred.username, cred.password)) { res ->
                            showToast(unquoteJs(res))
                        }
                        setDrawerOpen(false)
                    }
                }
            }
            "auto_sign_google" -> {
                val email = settings.value.googleHintEmail
                if (email.isBlank()) {
                    setDialog(ActiveDialog.GoogleHintEmail)
                } else {
                    sink?.evalJs(JsPayloads.fillEmailHintScript(email)) { res ->
                        showToast(unquoteJs(res))
                    }
                    setDrawerOpen(false)
                }
            }
            "req_sniffer" -> _uiState.update { it.copy(activePanel = ActivePanel.RequestSniffer) }
            "temp_mail" -> openUrl("https://www.guerrillamail.com")
            "downloads" -> _uiState.update { it.copy(activePanel = ActivePanel.Downloads) }
            "history" -> _uiState.update { it.copy(activePanel = ActivePanel.History) }
            "saved_passwords" -> _uiState.update { it.copy(activePanel = ActivePanel.SavedPasswords) }
            "translate" -> {
                if (_uiState.value.isHome || _uiState.value.currentUrl.isBlank()) {
                    showToast("Open a web page to translate")
                } else setDialog(ActiveDialog.TranslatePicker)
            }
            "inject_jq" -> evalWithToast(JsPayloads.injectExternalScript("https://code.jquery.com/jquery-3.7.1.min.js"), "jQuery 3.7 injected")
            "inject_axios" -> evalWithToast(JsPayloads.injectExternalScript("https://cdn.jsdelivr.net/npm/axios/dist/axios.min.js"), "Axios injected")
            "custom_script" -> _uiState.update { it.copy(activePanel = ActivePanel.CustomScript) }
            "clear_cookies" -> {
                sink?.clearAllCookies {
                    showToast("All cookies cleared")
                    refreshCookies()
                }
            }
            "spoof_ua" -> setDialog(ActiveDialog.SpoofUserAgent)
            "text_zoom" -> setDialog(ActiveDialog.TextZoom)
            "req_editor" -> _uiState.update { it.copy(activePanel = ActivePanel.RequestEditor) }
            "api_extractor" -> _uiState.update { it.copy(activePanel = ActivePanel.ApiExtractor) }
            "src_scanner" -> {
                sink?.evalJs(JsInspectorPayloads.SOURCE_SCANNER) { raw ->
                    _uiState.update {
                        it.copy(
                            auditFindings = parseFindings(unquoteJs(raw)),
                            activePanel = ActivePanel.SourceScanner,
                        )
                    }
                } ?: showToast("Open a page first")
            }
            "form_audit" -> {
                sink?.evalJs(JsInspectorPayloads.SECURITY_FORM_AUDIT) { raw ->
                    _uiState.update {
                        it.copy(
                            auditFindings = parseFindings(unquoteJs(raw)),
                            activePanel = ActivePanel.SecurityAudit("Security Form Audit"),
                        )
                    }
                } ?: showToast("Open a page first")
            }
            "csp_check" -> {
                sink?.evalJs(JsInspectorPayloads.CSP_AND_INPUT_CHECK) { raw ->
                    _uiState.update {
                        it.copy(
                            auditFindings = parseFindings(unquoteJs(raw)),
                            activePanel = ActivePanel.SecurityAudit("CSP & Input Check"),
                        )
                    }
                } ?: showToast("Open a page first")
            }
            "frame_check" -> {
                sink?.evalJs(JsInspectorPayloads.FRAME_CHECK) ?: showToast("Open a page first")
            }
            "header_dump" -> {
                sink?.evalJs(JsInspectorPayloads.HEADER_DUMPER) ?: showToast("Open a page first")
            }
            "unlock_rc" -> evalWithToast(JsInspectorPayloads.UNLOCK_RIGHT_CLICK)
            "clean_overlays" -> evalWithToast(JsInspectorPayloads.CLEAN_BLUR_OVERLAYS)
            "enable_btns" -> evalWithToast(JsInspectorPayloads.ENABLE_ALL_BUTTONS)
            "show_hidden" -> evalWithToast(JsInspectorPayloads.SHOW_HIDDEN_INPUTS)
            "reveal_pw" -> evalWithToast(JsInspectorPayloads.REVEAL_PASSWORDS)
            "anti_redirect" -> evalWithToast(JsInspectorPayloads.ANTI_REDIRECT)
            "form_novalidate" -> evalWithToast(JsInspectorPayloads.TOGGLE_FORM_NOVALIDATE)
            "view_cookies" -> {
                refreshCookies()
                _uiState.update { it.copy(activePanel = ActivePanel.Cookies(editMode = false)) }
            }
            "cookie_pro" -> {
                refreshCookies()
                _uiState.update { it.copy(activePanel = ActivePanel.Cookies(editMode = true)) }
            }
            "storage_mgr" -> {
                refreshStorage()
                _uiState.update { it.copy(activePanel = ActivePanel.Storage(editMode = false)) }
            }
            "storage_pro" -> {
                refreshStorage()
                _uiState.update { it.copy(activePanel = ActivePanel.Storage(editMode = true)) }
            }
            "loc_spoofer" -> _uiState.update { it.copy(activePanel = ActivePanel.LocationSpoofer) }
            "api_mocker" -> _uiState.update { it.copy(activePanel = ActivePanel.ApiMocker) }
            "macro_rec" -> _uiState.update { it.copy(activePanel = ActivePanel.MacroRecorder) }
            "console_logs" -> _uiState.update { it.copy(activePanel = ActivePanel.ConsoleLogs) }
            "extract_links" -> {
                sink?.evalJs(JsInspectorPayloads.EXTRACT_LINKS) { raw ->
                    _uiState.update {
                        it.copy(
                            extractedLinks = parseLinks(unquoteJs(raw)),
                            activePanel = ActivePanel.ExtractLinks,
                        )
                    }
                } ?: showToast("Open a page first")
            }
            "extract_imgs" -> {
                sink?.evalJs(JsInspectorPayloads.EXTRACT_IMAGES) { raw ->
                    _uiState.update {
                        it.copy(
                            extractedImages = parseImages(unquoteJs(raw)),
                            activePanel = ActivePanel.ExtractImages,
                        )
                    }
                } ?: showToast("Open a page first")
            }
            "js_deob" -> _uiState.update { it.copy(activePanel = ActivePanel.JsFormatter) }
            "matrix_mode" -> evalWithToast(JsInspectorPayloads.TOGGLE_MATRIX_MODE)
            "skeleton_mode" -> evalWithToast(JsInspectorPayloads.TOGGLE_SKELETON)
            "layout_bounds" -> evalWithToast(JsInspectorPayloads.TOGGLE_LAYOUT_BOUNDS)
            "kill_sticky" -> evalWithToast(JsInspectorPayloads.KILL_STICKY)
            "edit_title" -> setDialog(ActiveDialog.EditTitle)
            "flip_imgs" -> evalWithToast(JsInspectorPayloads.TOGGLE_FLIP_IMAGES)
            "grayscale" -> evalWithToast(JsInspectorPayloads.TOGGLE_GRAYSCALE)
            "video_sniffer" -> {
                sink?.evalJs(JsInspectorPayloads.EXTRACT_MEDIA) { raw ->
                    val domMedia = parseStringArray(unquoteJs(raw))
                    _uiState.update { state ->
                        state.copy(
                            mediaUrls = (domMedia + state.mediaUrls).distinct(),
                            activePanel = ActivePanel.VideoSniffer,
                        )
                    }
                } ?: _uiState.update { it.copy(activePanel = ActivePanel.VideoSniffer) }
            }
            "find_text" -> {
                _uiState.update { it.copy(findActive = true, drawerOpen = false) }
            }
            "dl_source" -> {
                sink?.evalJs("document.documentElement.outerHTML") { raw ->
                    val html = unquoteJs(raw)
                    _shareTextEvent.tryEmit("Page HTML Source" to html)
                } ?: showToast("Open a page first")
            }
            "rotate_screen" -> {
                val next = !_uiState.value.isLandscape
                _uiState.update { it.copy(isLandscape = next) }
                _orientationEvent.tryEmit(next)
                showToast(if (next) "Landscape mode" else "Portrait mode")
            }
            "view_source" -> {
                sink?.evalJs("document.documentElement.outerHTML") { raw ->
                    _uiState.update {
                        it.copy(
                            pageSource = unquoteJs(raw),
                            activePanel = ActivePanel.ViewSource,
                        )
                    }
                } ?: showToast("Open a page first")
            }
        }
    }

    // Sub-panel mutators
    fun clearHistory() = viewModelScope.launch { repo.clearHistory(); showToast("History cleared") }
    fun deleteHistory(id: Long) = viewModelScope.launch { repo.deleteHistory(id) }
    fun clearDownloads() = viewModelScope.launch { repo.clearDownloads(); showToast("Downloads cleared") }
    fun deleteDownload(id: Long) = viewModelScope.launch { repo.deleteDownload(id) }
    fun clearVault() = viewModelScope.launch { repo.clearVault(); showToast("Vault cleared") }
    fun deleteVaultEntry(id: Long) = viewModelScope.launch { repo.deleteCredential(id) }
    fun clearNetworkLogs() = _uiState.update { it.copy(networkLogs = emptyList(), apiCaptures = emptyList()) }
    fun clearConsoleLogs() = _uiState.update { it.copy(consoleLogs = emptyList()) }
    fun clearMediaUrls() = _uiState.update { it.copy(mediaUrls = emptyList()) }

    fun refreshCookies() {
        val url = _uiState.value.currentUrl
        val raw = if (url.isNotBlank()) webViewSink?.getCookiesForUrl(url).orEmpty() else ""
        val parsed = raw.split(";").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else StoragePair("cookie", part.substring(0, idx).trim(), part.substring(idx + 1).trim())
        }
        _uiState.update { it.copy(cookieItems = parsed) }
    }

    fun upsertCookie(name: String, value: String) {
        val url = _uiState.value.currentUrl
        if (url.isBlank() || name.isBlank()) return
        webViewSink?.setCookie(url, "${name.trim()}=${value.trim()}; path=/")
        refreshCookies()
        showToast("Cookie updated: $name")
    }

    fun deleteCookie(name: String) {
        val url = _uiState.value.currentUrl
        if (url.isBlank()) return
        webViewSink?.setCookie(url, "$name=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/")
        refreshCookies()
    }

    fun refreshStorage() {
        webViewSink?.evalJs(JsInspectorPayloads.DUMP_STORAGE) { raw ->
            val arr = runCatching { JSONArray(unquoteJs(raw)) }.getOrNull() ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(StoragePair(o.optString("scope"), o.optString("key"), o.optString("value")))
                }
            }
            _uiState.update { it.copy(storageItems = list) }
        }
    }

    fun upsertStorage(scope: String, key: String, value: String) {
        if (key.isBlank()) return
        webViewSink?.evalJs(JsInspectorPayloads.setStorageScript(scope, key.trim(), value)) {
            refreshStorage()
            showToast("Saved $scope.$key")
        }
    }

    fun deleteStorage(scope: String, key: String) {
        webViewSink?.evalJs(JsInspectorPayloads.deleteStorageScript(scope, key)) {
            refreshStorage()
        }
    }

    fun clearAllStorage() {
        webViewSink?.evalJs(JsInspectorPayloads.clearStorageScript()) {
            refreshStorage()
            showToast("Web storage cleared")
        }
    }

    fun updateCustomScriptInput(code: String) {
        _uiState.update { it.copy(customScriptInput = code) }
    }

    fun runCustomScript() {
        val code = _uiState.value.customScriptInput
        if (code.isBlank()) return
        webViewSink?.evalJs(code) { res ->
            _uiState.update { it.copy(customScriptOutput = unquoteJs(res).ifBlank { "(undefined)" }) }
        } ?: showToast("Open a web page first")
    }

    fun executeCustomRequest(method: String, url: String, headersJson: String, body: String) {
        _uiState.update { it.copy(requestEditorOutput = "Sending $method $url…") }
        webViewSink?.evalJs(JsPayloads.customFetchScript(method, url, headersJson, body))
            ?: _uiState.update { it.copy(requestEditorOutput = "Open a web page first to execute fetch().") }
    }

    fun addMockRule(pattern: String, status: Int, body: String) {
        if (pattern.isBlank()) return
        val rule = ApiMockRule(idGen.incrementAndGet(), pattern.trim(), status, body.ifBlank { "{}" })
        val updated = listOf(rule) + _uiState.value.apiMockRules
        _uiState.update { it.copy(apiMockRules = updated) }
        webViewSink?.evalJs(JsPayloads.syncMockRulesScript(updated))
        showToast("Mock rule added for $pattern")
    }

    fun toggleMockRule(id: Long) {
        val updated = _uiState.value.apiMockRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        _uiState.update { it.copy(apiMockRules = updated) }
        webViewSink?.evalJs(JsPayloads.syncMockRulesScript(updated))
    }

    fun deleteMockRule(id: Long) {
        val updated = _uiState.value.apiMockRules.filterNot { it.id == id }
        _uiState.update { it.copy(apiMockRules = updated) }
        webViewSink?.evalJs(JsPayloads.syncMockRulesScript(updated))
    }

    fun saveLocationSpoof(enabled: Boolean, lat: Double, lng: Double) {
        viewModelScope.launch { repo.setLocationSpoof(enabled, lat, lng) }
        webViewSink?.evalJs(JsPayloads.locationSpoofScript(enabled, lat, lng))
        showToast(if (enabled) "Location spoofed ($lat, $lng)" else "Location spoof disabled")
    }

    fun toggleMacroRecording() {
        val next = !_uiState.value.macroRecording
        _uiState.update { it.copy(macroRecording = next) }
        webViewSink?.evalJs(JsPayloads.setMacroRecordingScript(next))
        showToast(if (next) "Macro recording started" else "Macro recording paused")
    }

    fun replayMacro() {
        val steps = _uiState.value.macroSteps
        if (steps.isEmpty()) {
            showToast("No recorded macro steps")
            return
        }
        webViewSink?.evalJs(JsPayloads.replayMacroScript(steps))
        showToast("Replaying ${steps.size} step(s)")
    }

    fun clearMacroSteps() = _uiState.update { it.copy(macroSteps = emptyList()) }

    fun updateJsFormatterInput(text: String) = _uiState.update { it.copy(jsFormatterInput = text) }

    fun runJsFormatter() {
        val formatted = JsFormatter.format(_uiState.value.jsFormatterInput)
        _uiState.update { it.copy(jsFormatterOutput = formatted) }
    }

    // Dialog saves
    fun saveUserAgent(ua: String) {
        viewModelScope.launch { repo.setCustomUserAgent(ua) }
        setDialog(ActiveDialog.None)
        showToast(if (ua.isBlank()) "Default User-Agent restored" else "User-Agent updated")
        if (!_uiState.value.isHome) webViewSink?.reload()
    }

    fun saveTextZoom(zoom: Int) {
        viewModelScope.launch { repo.setTextZoom(zoom) }
    }

    fun applyPageTitle(title: String) {
        setDialog(ActiveDialog.None)
        webViewSink?.evalJs(JsInspectorPayloads.editTitleScript(title)) {
            _uiState.update { it.copy(pageTitle = title) }
            showToast("Page title updated")
        }
    }

    fun translateCurrentPage(langCode: String) {
        val current = _uiState.value.currentUrl
        setDialog(ActiveDialog.None)
        if (current.isBlank()) return
        openUrl("https://translate.google.com/translate?sl=auto&tl=$langCode&u=${Uri.encode(current)}")
    }

    fun saveGoogleHintEmail(email: String) {
        viewModelScope.launch { repo.setGoogleHintEmail(email) }
        setDialog(ActiveDialog.None)
        if (email.isNotBlank()) {
            webViewSink?.evalJs(JsPayloads.fillEmailHintScript(email)) { res ->
                showToast(unquoteJs(res))
            }
        }
    }

    // Find in page
    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findQuery = query) }
        if (query.isNotEmpty()) webViewSink?.findInPage(query)
        else webViewSink?.clearFind()
    }

    fun updateFindMatches(active: Int, total: Int) {
        val display = if (total == 0) "0/0" else "${active + 1}/$total"
        _uiState.update { it.copy(findMatches = display) }
    }

    fun closeFind() {
        webViewSink?.clearFind()
        _uiState.update { it.copy(findActive = false, findQuery = "", findMatches = "0/0") }
    }

    fun shareText(title: String, body: String) {
        _shareTextEvent.tryEmit(title to body)
    }

    private fun evalWithToast(script: String, fallback: String? = null) {
        val sink = webViewSink
        if (sink == null || _uiState.value.isHome) {
            showToast("Open a web page first")
            return
        }
        sink.evalJs(script) { res ->
            val msg = unquoteJs(res).ifBlank { fallback.orEmpty() }
            if (msg.isNotBlank()) showToast(msg)
        }
    }

    private fun showToast(msg: String) {
        _toastEvent.tryEmit(msg)
    }

    private fun unquoteJs(raw: String): String {
        if (raw == "null" || raw == "undefined") return ""
        return try {
            if (raw.startsWith("\"") && raw.endsWith("\"")) {
                JSONObject("{\"v\":$raw}").optString("v")
            } else raw
        } catch (_: Exception) {
            raw.trim('"')
        }
    }

    private fun parseFindings(json: String): List<AuditFinding> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(AuditFinding(o.optString("severity", "INFO"), o.optString("title"), o.optString("detail")))
            }
        }
    }

    private fun parseLinks(json: String): List<ExtractedLink> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(ExtractedLink(o.optString("href"), o.optString("label")))
            }
        }
    }

    private fun parseImages(json: String): List<ExtractedImage> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(ExtractedImage(o.optString("src"), o.optString("alt"), o.optInt("width"), o.optInt("height")))
            }
        }
    }

    private fun parseStringArray(json: String): List<String> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i)
                if (s.isNotBlank()) add(s)
            }
        }
    }
}
