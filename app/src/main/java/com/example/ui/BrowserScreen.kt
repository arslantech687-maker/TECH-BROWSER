package com.example.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.WindowManager
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.applyWebViewSettings
import com.example.browser.createDevPulseWebView
import com.example.model.ActiveDialog
import com.example.model.ActivePanel
import com.example.ui.components.ApiExtractorSubPanel
import com.example.ui.components.ApiMockerSubPanel
import com.example.ui.components.AuditFindingsSubPanel
import com.example.ui.components.BottomNavBar
import com.example.ui.components.BrowserDialogsHost
import com.example.ui.components.ConsoleLogsSubPanel
import com.example.ui.components.CustomScriptSubPanel
import com.example.ui.components.DownloadsSubPanel
import com.example.ui.components.ElementInspectorCard
import com.example.ui.components.ExtractImagesSubPanel
import com.example.ui.components.ExtractLinksSubPanel
import com.example.ui.components.FpsHudPill
import com.example.ui.components.FpsMonitorEffect
import com.example.ui.components.HistorySubPanel
import com.example.ui.components.HomeStartPage
import com.example.ui.components.JsFormatterSubPanel
import com.example.ui.components.KeyValueEditorSubPanel
import com.example.ui.components.LocationSpooferSubPanel
import com.example.ui.components.MacroRecorderSubPanel
import com.example.ui.components.MacroRecordingPill
import com.example.ui.components.MediaSnifferSubPanel
import com.example.ui.components.OmniboxTopBar
import com.example.ui.components.RequestEditorSubPanel
import com.example.ui.components.RequestSnifferSubPanel
import com.example.ui.components.SavePasswordBar
import com.example.ui.components.ToolsDrawerOverlay
import com.example.ui.components.VaultSubPanel
import com.example.ui.components.ViewSourceSubPanel
import com.example.viewmodel.BrowserViewModel

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val focusManager = LocalFocusManager.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val vault by viewModel.vault.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val (webView, webViewSink) = remember {
        createDevPulseWebView(context, viewModel)
    }

    DisposableEffect(webView) {
        viewModel.webViewSink = webViewSink
        onDispose {
            viewModel.webViewSink = null
            webView.destroy()
        }
    }

    // Bind reactive DataStore settings to WebView
    LaunchedEffect(settings) {
        applyWebViewSettings(webView, settings)
        val keepAwake = settings.toggles["prevent_sleep"] == true
        activity?.window?.let { win ->
            if (keepAwake) win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Collect toast/snackbar notifications
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Collect orientation toggle requests
    LaunchedEffect(Unit) {
        viewModel.orientationEvent.collect { landscape ->
            activity?.requestedOrientation = if (landscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Collect text share requests (e.g. Download Source)
    LaunchedEffect(Unit) {
        viewModel.shareTextEvent.collect { (title, body) ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, body.take(100_000))
            }
            runCatching {
                context.startActivity(Intent.createChooser(shareIntent, title))
            }
        }
    }

    // Live FPS monitor effect
    val fpsEnabled = settings.toggles["fps_meter"] == true
    FpsMonitorEffect(enabled = fpsEnabled, onFpsUpdate = viewModel::updateFps)

    // Back gesture hierarchy
    BackHandler(
        enabled = uiState.drawerOpen || uiState.findActive || !uiState.isHome,
    ) {
        when {
            uiState.drawerOpen && uiState.activePanel != ActivePanel.None -> viewModel.closePanel()
            uiState.drawerOpen -> viewModel.setDrawerOpen(false)
            uiState.findActive -> viewModel.closeFind()
            webView.canGoBack() -> webView.goBack()
            else -> viewModel.goHome()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Omnibox Bar
            OmniboxTopBar(
                addressInput = uiState.addressInput,
                currentUrl = uiState.currentUrl,
                isHome = uiState.isHome,
                isLoading = uiState.isLoading,
                progress = uiState.progress,
                blockedCount = uiState.blockedCount,
                findActive = uiState.findActive,
                findQuery = uiState.findQuery,
                findMatches = uiState.findMatches,
                onAddressChange = viewModel::updateAddressInput,
                onGo = {
                    focusManager.clearFocus()
                    viewModel.navigateFromInput(uiState.addressInput)
                },
                onReloadOrStop = {
                    if (uiState.isLoading) webViewSink.stopLoading()
                    else webViewSink.reload()
                },
                onOpenToolsMenu = {
                    focusManager.clearFocus()
                    viewModel.setDrawerOpen(true)
                },
                onOpenSniffer = {
                    focusManager.clearFocus()
                    viewModel.setDrawerOpen(true)
                    viewModel.onActionClicked("req_sniffer")
                },
                onFindQueryChange = viewModel::updateFindQuery,
                onFindPrev = { webViewSink.findNext(false) },
                onFindNext = { webViewSink.findNext(true) },
                onFindClose = viewModel::closeFind,
            )

            // Browser content viewport
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Keep WebView mounted underneath so state/cookies/scroll survive Home toggle
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize(),
                    update = { view ->
                        view.visibility = if (uiState.isHome) android.view.View.INVISIBLE else android.view.View.VISIBLE
                    },
                )

                // Start Page overlay
                if (uiState.isHome) {
                    HomeStartPage(
                        blockedCount = uiState.blockedCount,
                        requestCount = uiState.networkLogs.size,
                        historyCount = history.size,
                        vaultCount = vault.size,
                        darkUiMode = settings.darkUiMode,
                        onToggleTheme = viewModel::toggleDarkUiMode,
                        onOpenUrl = viewModel::openUrl,
                        onOpenTools = { viewModel.setDrawerOpen(true) },
                        onOpenHistory = {
                            viewModel.setDrawerOpen(true)
                            viewModel.onActionClicked("history")
                        },
                        onOpenVault = {
                            viewModel.setDrawerOpen(true)
                            viewModel.onActionClicked("saved_passwords")
                        },
                        onOpenSniffer = {
                            viewModel.setDrawerOpen(true)
                            viewModel.onActionClicked("req_sniffer")
                        },
                    )
                }

                // Floating Top Save Password Prompt Bar
                SavePasswordBar(
                    credential = uiState.pendingCredential,
                    onSave = viewModel::savePendingCredential,
                    onDismiss = viewModel::dismissPendingCredential,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                // Floating FPS Meter HUD
                androidx.compose.animation.AnimatedVisibility(
                    visible = fpsEnabled,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = if (uiState.pendingCredential != null) 78.dp else 10.dp),
                ) {
                    FpsHudPill(fps = uiState.fpsValue)
                }

                // Floating Macro Recording Indicator
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.macroRecording,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 10.dp, top = if (uiState.pendingCredential != null) 78.dp else 10.dp),
                ) {
                    MacroRecordingPill(
                        stepCount = uiState.macroSteps.size,
                        onOpenPanel = {
                            viewModel.setDrawerOpen(true)
                            viewModel.onActionClicked("macro_rec")
                        },
                    )
                }

                // Floating Color & Font Inspector card
                val inspected = uiState.inspectedElement
                if (inspected != null && !uiState.isHome) {
                    ElementInspectorCard(
                        info = inspected,
                        onDismiss = viewModel::dismissInspectorCard,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                    )
                }

                // Snackbar host above bottom bar
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                )
            }

            // Bottom Navigation Toolbar
            BottomNavBar(
                canGoBack = uiState.canGoBack,
                canGoForward = uiState.canGoForward,
                isHome = uiState.isHome,
                tabCount = uiState.tabs.size,
                requestCount = uiState.networkLogs.size,
                consoleCount = uiState.consoleLogs.size,
                onBack = { webViewSink.goBack() },
                onForward = { webViewSink.goForward() },
                onHome = { viewModel.goHome() },
                onOpenTabs = { viewModel.setDialog(ActiveDialog.TabSwitcher) },
                onOpenConsole = {
                    viewModel.setDrawerOpen(true)
                    viewModel.onActionClicked("console_logs")
                },
                onOpenTools = { viewModel.setDrawerOpen(true) },
            )
        }

        // Three-Dot Tools Drawer Overlay + Sub-Panels
        ToolsDrawerOverlay(
            visible = uiState.drawerOpen,
            searchQuery = uiState.toolSearch,
            toggles = settings.toggles,
            activePanel = uiState.activePanel,
            onSearchChange = viewModel::updateToolSearch,
            onToggleChanged = viewModel::onToggleChanged,
            onActionClicked = viewModel::onActionClicked,
            onCloseDrawer = { viewModel.setDrawerOpen(false) },
            subPanelContent = {
                when (val panel = uiState.activePanel) {
                    ActivePanel.None -> Unit
                    ActivePanel.History -> HistorySubPanel(
                        items = history,
                        onBack = viewModel::closePanel,
                        onOpenUrl = viewModel::openUrl,
                        onDelete = viewModel::deleteHistory,
                        onClear = viewModel::clearHistory,
                    )
                    ActivePanel.Downloads -> DownloadsSubPanel(
                        items = downloads,
                        onBack = viewModel::closePanel,
                        onOpenUrl = viewModel::openUrl,
                        onDelete = viewModel::deleteDownload,
                        onClear = viewModel::clearDownloads,
                    )
                    ActivePanel.SavedPasswords -> VaultSubPanel(
                        items = vault,
                        onBack = viewModel::closePanel,
                        onDelete = viewModel::deleteVaultEntry,
                        onClear = viewModel::clearVault,
                    )
                    ActivePanel.RequestSniffer -> RequestSnifferSubPanel(
                        logs = uiState.networkLogs,
                        onBack = viewModel::closePanel,
                        onClear = viewModel::clearNetworkLogs,
                    )
                    ActivePanel.ConsoleLogs -> ConsoleLogsSubPanel(
                        logs = uiState.consoleLogs,
                        onBack = viewModel::closePanel,
                        onClear = viewModel::clearConsoleLogs,
                    )
                    ActivePanel.ApiExtractor -> ApiExtractorSubPanel(
                        captures = uiState.apiCaptures,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.VideoSniffer -> MediaSnifferSubPanel(
                        urls = uiState.mediaUrls,
                        onBack = viewModel::closePanel,
                        onDownload = { url -> viewModel.enqueueDownload(url) },
                        onClear = viewModel::clearMediaUrls,
                    )
                    is ActivePanel.Cookies -> KeyValueEditorSubPanel(
                        title = if (panel.editMode) "Cookie Editor Pro" else "Cookies",
                        items = uiState.cookieItems,
                        editMode = panel.editMode,
                        showScopePicker = false,
                        onBack = viewModel::closePanel,
                        onUpsert = { _, k, v -> viewModel.upsertCookie(k, v) },
                        onDelete = { _, k -> viewModel.deleteCookie(k) },
                        onClearAll = if (panel.editMode) {
                            { viewModel.onActionClicked("clear_cookies") }
                        } else null,
                    )
                    is ActivePanel.Storage -> KeyValueEditorSubPanel(
                        title = if (panel.editMode) "Storage Editor Pro" else "Storage Manager",
                        items = uiState.storageItems,
                        editMode = panel.editMode,
                        showScopePicker = true,
                        onBack = viewModel::closePanel,
                        onUpsert = viewModel::upsertStorage,
                        onDelete = viewModel::deleteStorage,
                        onClearAll = if (panel.editMode) viewModel::clearAllStorage else null,
                    )
                    ActivePanel.ExtractLinks -> ExtractLinksSubPanel(
                        links = uiState.extractedLinks,
                        onBack = viewModel::closePanel,
                        onOpenUrl = viewModel::openUrl,
                    )
                    ActivePanel.ExtractImages -> ExtractImagesSubPanel(
                        images = uiState.extractedImages,
                        onBack = viewModel::closePanel,
                        onDownload = { url -> viewModel.enqueueDownload(url) },
                    )
                    ActivePanel.HeaderDumper -> AuditFindingsSubPanel(
                        title = "Response Headers",
                        findings = uiState.auditFindings,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.SourceScanner -> AuditFindingsSubPanel(
                        title = "Source Code Scanner",
                        findings = uiState.auditFindings,
                        onBack = viewModel::closePanel,
                    )
                    is ActivePanel.SecurityAudit -> AuditFindingsSubPanel(
                        title = panel.title,
                        findings = uiState.auditFindings,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.ViewSource -> ViewSourceSubPanel(
                        htmlSource = uiState.pageSource,
                        onBack = viewModel::closePanel,
                        onShare = viewModel::shareText,
                    )
                    ActivePanel.CustomScript -> CustomScriptSubPanel(
                        scriptInput = uiState.customScriptInput,
                        output = uiState.customScriptOutput,
                        onInputChange = viewModel::updateCustomScriptInput,
                        onRun = viewModel::runCustomScript,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.RequestEditor -> RequestEditorSubPanel(
                        defaultUrl = uiState.currentUrl,
                        output = uiState.requestEditorOutput,
                        onSend = viewModel::executeCustomRequest,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.ApiMocker -> ApiMockerSubPanel(
                        rules = uiState.apiMockRules,
                        onAdd = viewModel::addMockRule,
                        onToggle = viewModel::toggleMockRule,
                        onDelete = viewModel::deleteMockRule,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.LocationSpoofer -> LocationSpooferSubPanel(
                        enabled = settings.spoofEnabled,
                        lat = settings.spoofLat,
                        lng = settings.spoofLng,
                        onSave = viewModel::saveLocationSpoof,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.MacroRecorder -> MacroRecorderSubPanel(
                        recording = uiState.macroRecording,
                        steps = uiState.macroSteps,
                        onToggleRecord = viewModel::toggleMacroRecording,
                        onReplay = viewModel::replayMacro,
                        onClear = viewModel::clearMacroSteps,
                        onBack = viewModel::closePanel,
                    )
                    ActivePanel.JsFormatter -> JsFormatterSubPanel(
                        input = uiState.jsFormatterInput,
                        output = uiState.jsFormatterOutput,
                        onInputChange = viewModel::updateJsFormatterInput,
                        onFormat = viewModel::runJsFormatter,
                        onBack = viewModel::closePanel,
                    )
                }
            },
        )

        // Dialogs Host
        BrowserDialogsHost(
            activeDialog = uiState.activeDialog,
            tabs = uiState.tabs,
            activeTabId = uiState.activeTabId,
            currentUserAgent = settings.customUserAgent,
            currentZoom = settings.textZoomPercent,
            currentTitle = uiState.pageTitle,
            currentGoogleEmail = settings.googleHintEmail,
            currentChiiServer = uiState.chiiServerUrl,
            onDismiss = { viewModel.setDialog(ActiveDialog.None) },
            onSaveUa = viewModel::saveUserAgent,
            onSaveZoom = viewModel::saveTextZoom,
            onSaveTitle = viewModel::applyPageTitle,
            onTranslate = viewModel::translateCurrentPage,
            onSaveGoogleEmail = viewModel::saveGoogleHintEmail,
            onInjectChii = viewModel::injectChii,
            onNewTab = { viewModel.newTab() },
            onSwitchTab = viewModel::switchTab,
            onCloseTab = viewModel::closeTab,
        )
    }
}
