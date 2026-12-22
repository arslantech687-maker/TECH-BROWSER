package com.example.model

enum class ToolType {
    ACTION,
    TOGGLE,
}

data class ToolItem(
    val id: String,
    val label: String,
    val type: ToolType,
    val defaultEnabled: Boolean = false,
    val hasBadge: Boolean = false,
    val subtitle: String = "",
)

data class ToolSection(
    val title: String,
    val items: List<ToolItem>,
)

object ToolsCatalog {
    val sections: List<ToolSection> = listOf(
        ToolSection(
            title = "AI & AUTOFILL",
            items = listOf(
                ToolItem("auto_sign_fill", "Auto Sign Fill", ToolType.ACTION, subtitle = "Fill matching vault credentials"),
                ToolItem("auto_sign_google", "Auto Sign (Google)", ToolType.ACTION, subtitle = "Fill configured Google email hint"),
            ),
        ),
        ToolSection(
            title = "ESSENTIALS",
            items = listOf(
                ToolItem("req_sniffer", "Request Sniffer", ToolType.ACTION, subtitle = "Live XHR, fetch & resource logs"),
                ToolItem("temp_mail", "Temp Mail", ToolType.ACTION, subtitle = "Open disposable inbox tab"),
                ToolItem("downloads", "Downloads", ToolType.ACTION, subtitle = "Saved files & queue history"),
                ToolItem("history", "History", ToolType.ACTION, subtitle = "Visited pages timeline"),
                ToolItem("saved_passwords", "Saved Passwords", ToolType.ACTION, subtitle = "Encrypted local vault"),
                ToolItem("translate", "Translate", ToolType.ACTION, subtitle = "Translate current page"),
            ),
        ),
        ToolSection(
            title = "SYSTEM CONTROLS",
            items = listOf(
                ToolItem("data_saver", "Data Saver Mode", ToolType.TOGGLE, subtitle = "Block heavy network images"),
                ToolItem("compat_mode", "Compatibility Headers", ToolType.TOGGLE, subtitle = "Standard mobile headers & cookies"),
                ToolItem("turbo_mode", "Turbo Speed Mode", ToolType.TOGGLE, subtitle = "Aggressive cache-first loading"),
                ToolItem("auto_eruda", "Auto-Inject Eruda", ToolType.TOGGLE, subtitle = "Load Eruda on every page"),
                ToolItem("desktop_mode", "Desktop Mode", ToolType.TOGGLE, subtitle = "Desktop UA & wide viewport"),
                ToolItem("adblock_pro", "AdBlock Pro", ToolType.TOGGLE, defaultEnabled = true, subtitle = "Filter ad networks"),
                ToolItem("webrtc_block", "WebRTC Blocker", ToolType.TOGGLE, subtitle = "Stub RTCPeerConnection"),
                ToolItem("force_https", "Force HTTPS", ToolType.TOGGLE, subtitle = "Upgrade http:// links"),
                ToolItem("block_loc_cam", "Block Location/Cam", ToolType.TOGGLE, defaultEnabled = true, subtitle = "Deny sensor prompts"),
                ToolItem("fps_meter", "FPS Meter", ToolType.TOGGLE, subtitle = "Live frame rate HUD"),
                ToolItem("auto_scroll", "Auto Scroll", ToolType.TOGGLE, subtitle = "Smooth continuous scroll"),
                ToolItem("anti_tracker", "Anti-Tracker", ToolType.TOGGLE, defaultEnabled = true, subtitle = "Strip tracking params & beacons"),
                ToolItem("prevent_sleep", "Prevent Sleep", ToolType.TOGGLE, subtitle = "Keep screen awake"),
                ToolItem("block_popups", "Block Popups", ToolType.TOGGLE, defaultEnabled = true, subtitle = "Block window.open popups"),
                ToolItem("dnt", "Do Not Track", ToolType.TOGGLE, defaultEnabled = true, subtitle = "Send DNT: 1 header"),
                ToolItem("night_web", "Night Mode (Web)", ToolType.TOGGLE, subtitle = "Smart dark invert CSS"),
                ToolItem("js_engine", "JavaScript Engine", ToolType.TOGGLE, defaultEnabled = true, subtitle = "Enable page scripts"),
                ToolItem("color_font_insp", "Color & Font Inspector", ToolType.TOGGLE, hasBadge = true, subtitle = "Tap any element to inspect"),
            ),
        ),
        ToolSection(
            title = "INJECTORS",
            items = listOf(
                ToolItem("eruda", "Eruda Console", ToolType.TOGGLE, subtitle = "Mobile DevTools overlay"),
                ToolItem("vconsole", "vConsole", ToolType.TOGGLE, subtitle = "Lightweight mobile console"),
                ToolItem("hypersniffer", "HyperSniffer", ToolType.TOGGLE, subtitle = "DOM & fetch overlay logger"),
                ToolItem("domspy", "DomSpy v1.1", ToolType.TOGGLE, subtitle = "Tap element outline & box info"),
                ToolItem("chii", "Chii DevTools", ToolType.TOGGLE, subtitle = "Connect remote Chii server"),
                ToolItem("inject_jq", "Inject jQuery", ToolType.ACTION, subtitle = "Load jQuery 3.7 CDN"),
                ToolItem("inject_axios", "Inject Axios", ToolType.ACTION, subtitle = "Load Axios HTTP client CDN"),
                ToolItem("custom_script", "Custom Script", ToolType.ACTION, subtitle = "Write & run JS in page"),
            ),
        ),
        ToolSection(
            title = "DEVELOPER TOOLS",
            items = listOf(
                ToolItem("clear_cookies", "Clear Cookies", ToolType.ACTION, subtitle = "Remove all WebView cookies"),
                ToolItem("spoof_ua", "Spoof UserAgent", ToolType.ACTION, subtitle = "Pick device UA preset"),
                ToolItem("text_zoom", "Set Text Zoom", ToolType.ACTION, subtitle = "Adjust 50%–200% zoom"),
                ToolItem("req_editor", "Request Editor", ToolType.ACTION, subtitle = "Send custom fetch request"),
                ToolItem("api_extractor", "API Response Extractor", ToolType.ACTION, subtitle = "Captured JSON payloads"),
                ToolItem("src_scanner", "Source Code Scanner", ToolType.ACTION, subtitle = "Inspect scripts, endpoints & meta"),
                ToolItem("form_audit", "Security Form Audit", ToolType.ACTION, subtitle = "Check form action & autocomplete"),
                ToolItem("csp_check", "CSP & Input Check", ToolType.ACTION, subtitle = "Audit CSP meta & inline scripts"),
                ToolItem("frame_check", "Frame Protection Check", ToolType.ACTION, subtitle = "Inspect X-Frame-Options & CSP"),
                ToolItem("header_dump", "Header Dumper", ToolType.ACTION, subtitle = "Fetch HEAD response headers"),
                ToolItem("unlock_rc", "Unlock Right Click", ToolType.ACTION, subtitle = "Restore selection & context menu"),
                ToolItem("clean_overlays", "Clean Blur Overlays", ToolType.ACTION, subtitle = "Clear blur filters & scroll lock"),
                ToolItem("enable_btns", "Enable All Buttons", ToolType.ACTION, subtitle = "Remove disabled attributes"),
                ToolItem("show_hidden", "Show Hidden Inputs", ToolType.ACTION, subtitle = "Reveal hidden form fields"),
                ToolItem("reveal_pw", "Reveal Passwords", ToolType.ACTION, subtitle = "Toggle password fields to text"),
                ToolItem("anti_redirect", "Anti-Redirect", ToolType.ACTION, subtitle = "Guard auto meta redirects"),
                ToolItem("form_novalidate", "Form Constraint Tester", ToolType.ACTION, subtitle = "Toggle novalidate for testing"),
                ToolItem("view_cookies", "View Cookies", ToolType.ACTION, subtitle = "Inspect active site cookies"),
                ToolItem("storage_mgr", "Storage Manager", ToolType.ACTION, subtitle = "Inspect local & session storage"),
            ),
        ),
        ToolSection(
            title = "ADVANCED TOOLS",
            items = listOf(
                ToolItem("cookie_pro", "Cookie Editor Pro", ToolType.ACTION, hasBadge = true, subtitle = "Add, edit & delete cookies"),
                ToolItem("storage_pro", "Storage Editor Pro", ToolType.ACTION, hasBadge = true, subtitle = "Edit localStorage & sessionStorage"),
                ToolItem("loc_spoofer", "Location Spoofer", ToolType.ACTION, hasBadge = true, subtitle = "Mock geolocation coordinates"),
                ToolItem("api_mocker", "API Response Mocker", ToolType.ACTION, hasBadge = true, subtitle = "Mock fetch URL responses"),
                ToolItem("macro_rec", "Macro Recording", ToolType.ACTION, hasBadge = true, subtitle = "Record & replay click/input steps"),
                ToolItem("console_logs", "Console Logs", ToolType.ACTION, subtitle = "Live console messages"),
                ToolItem("extract_links", "Extract All Links", ToolType.ACTION, subtitle = "Unique hyperlinks on page"),
                ToolItem("extract_imgs", "Extract Images", ToolType.ACTION, subtitle = "Image URLs with previews"),
                ToolItem("js_deob", "JS Formatter", ToolType.ACTION, subtitle = "Beautify minified JavaScript"),
            ),
        ),
        ToolSection(
            title = "VISUAL TOOLS",
            items = listOf(
                ToolItem("live_text", "Live Text Editor", ToolType.TOGGLE, subtitle = "Toggle document.designMode"),
                ToolItem("matrix_mode", "Matrix Mode", ToolType.ACTION, subtitle = "Toggle falling code rain"),
                ToolItem("skeleton_mode", "Skeleton Mode", ToolType.ACTION, subtitle = "Wireframe block preview"),
                ToolItem("layout_bounds", "Layout Boundaries", ToolType.ACTION, subtitle = "Dashed outlines on all DOM nodes"),
                ToolItem("kill_sticky", "Kill Sticky Elements", ToolType.ACTION, subtitle = "Hide fixed & sticky bars"),
                ToolItem("edit_title", "Edit Page Title", ToolType.ACTION, subtitle = "Update document.title"),
                ToolItem("flip_imgs", "Flip Images", ToolType.ACTION, subtitle = "Mirror images horizontally"),
                ToolItem("grayscale", "Grayscale", ToolType.ACTION, subtitle = "Desaturate page rendering"),
            ),
        ),
        ToolSection(
            title = "UTILITIES",
            items = listOf(
                ToolItem("video_sniffer", "Video Sniffer (M3U8)", ToolType.ACTION, subtitle = "Detected M3U8, MP4 & WebM"),
                ToolItem("find_text", "Find text in Page", ToolType.ACTION, subtitle = "Highlight & jump matches"),
                ToolItem("dl_source", "Download Source (Full)", ToolType.ACTION, subtitle = "Export full HTML document"),
                ToolItem("rotate_screen", "Rotate Web Screen", ToolType.ACTION, subtitle = "Toggle landscape / portrait"),
                ToolItem("view_source", "View Source Code", ToolType.ACTION, subtitle = "Inspect formatted HTML"),
            ),
        ),
    )

    fun defaultToggleMap(): Map<String, Boolean> =
        sections.flatMap { it.items }
            .filter { it.type == ToolType.TOGGLE }
            .associate { it.id to it.defaultEnabled }
}
