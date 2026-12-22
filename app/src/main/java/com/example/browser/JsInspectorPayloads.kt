package com.example.browser

import org.json.JSONObject

object JsInspectorPayloads {
    fun nightModeScript(enabled: Boolean): String = """
        (function(){
          var id = '__dp_night_style';
          var old = document.getElementById(id);
          if (!$enabled) { if (old) old.remove(); return; }
          if (!old) {
            var st = document.createElement('style');
            st.id = id;
            st.textContent = 'html{filter:invert(1) hue-rotate(180deg)!important;background:#111!important;} img,video,picture,canvas,svg{filter:invert(1) hue-rotate(180deg)!important;}';
            document.head.appendChild(st);
          }
        })();
    """.trimIndent()

    fun autoScrollScript(enabled: Boolean): String = """
        (function(){
          if (window.__dpScrollTimer) { clearInterval(window.__dpScrollTimer); window.__dpScrollTimer = null; }
          if ($enabled) {
            window.__dpScrollTimer = setInterval(function(){ window.scrollBy(0, 2); }, 25);
          }
        })();
    """.trimIndent()

    fun liveTextScript(enabled: Boolean): String =
        "document.designMode = '${if (enabled) "on" else "off"}';"

    fun colorFontInspectorScript(enabled: Boolean): String = """
        (function(){
          window.__dpInspectActive = $enabled;
          if (!window.__dpInspectBound) {
            window.__dpInspectBound = true;
            document.addEventListener('click', function(e){
              if (!window.__dpInspectActive) return;
              e.preventDefault(); e.stopPropagation();
              var el = e.target;
              if (!el) return;
              if (window.__dpLastInsp) window.__dpLastInsp.style.outline = '';
              el.style.outline = '2px solid #06B6D4';
              window.__dpLastInsp = el;
              var cs = getComputedStyle(el);
              var r = el.getBoundingClientRect();
              var payload = JSON.stringify({
                tag: el.tagName.toLowerCase() + (el.id ? '#' + el.id : ''),
                color: cs.color,
                background: cs.backgroundColor,
                fontFamily: cs.fontFamily.split(',')[0].replace(/['"]/g,''),
                fontSize: cs.fontSize,
                fontWeight: cs.fontWeight,
                dimensions: Math.round(r.width) + 'x' + Math.round(r.height) + 'px'
              });
              if (window.${JsPayloads.BRIDGE_NAME}) {
                window.${JsPayloads.BRIDGE_NAME}.onElementInspected(payload);
              }
            }, true);
          }
          if (!$enabled && window.__dpLastInsp) {
            window.__dpLastInsp.style.outline = '';
            window.__dpLastInsp = null;
          }
        })();
    """.trimIndent()

    fun domSpyScript(enabled: Boolean): String = """
        (function(){
          var id = '__dp_domspy_style';
          var old = document.getElementById(id);
          if (!$enabled) {
            if (old) old.remove();
            var tip = document.getElementById('__dp_domspy_tip');
            if (tip) tip.remove();
            window.__dpDomSpy = false;
            return;
          }
          window.__dpDomSpy = true;
          if (!old) {
            var st = document.createElement('style');
            st.id = id;
            st.textContent = '*{outline:1px solid rgba(34,211,238,0.28)!important;}';
            document.head.appendChild(st);
          }
          if (!document.getElementById('__dp_domspy_tip')) {
            var d = document.createElement('div');
            d.id = '__dp_domspy_tip';
            d.style.cssText = 'position:fixed;bottom:10px;left:10px;z-index:999999;background:#0f172a;color:#22d3ee;padding:6px 10px;border-radius:8px;font:12px monospace;box-shadow:0 4px 16px rgba(0,0,0,.4);pointer-events:none;';
            d.textContent = 'DomSpy v1.1: tap any element';
            document.body.appendChild(d);
          }
          if (!window.__dpDomSpyBound) {
            window.__dpDomSpyBound = true;
            document.addEventListener('click', function(e){
              if (!window.__dpDomSpy) return;
              var tip = document.getElementById('__dp_domspy_tip');
              if (!tip) return;
              var el = e.target;
              var r = el.getBoundingClientRect();
              tip.textContent = '<' + el.tagName.toLowerCase() + (el.id ? '#' + el.id : '') + '> ' + Math.round(r.width) + '×' + Math.round(r.height);
            }, true);
          }
        })();
    """.trimIndent()

    fun hyperSnifferScript(enabled: Boolean): String = """
        (function(){
          var id = '__dp_hyper_panel';
          var old = document.getElementById(id);
          if (!$enabled) { if (old) old.remove(); window.__dpHyper = false; return; }
          window.__dpHyper = true;
          if (old) return;
          var box = document.createElement('div');
          box.id = id;
          box.style.cssText = 'position:fixed;bottom:12px;right:10px;max-width:260px;max-height:150px;overflow:auto;z-index:999998;background:rgba(15,23,42,.92);color:#e2e8f0;padding:8px 10px;border-radius:10px;font:11px monospace;border:1px solid #22d3ee;';
          var forms = document.forms.length, links = document.links.length, imgs = document.images.length, scripts = document.scripts.length;
          box.innerHTML = '<b style="color:#22d3ee">HyperSniffer</b><br>Forms: ' + forms + ' · Links: ' + links + '<br>Images: ' + imgs + ' · Scripts: ' + scripts + '<br>Storage keys: ' + localStorage.length;
          document.body.appendChild(box);
        })();
    """.trimIndent()

    const val TOGGLE_GRAYSCALE = """
        (function(){
          var id = '__dp_gray_style';
          var old = document.getElementById(id);
          if (old) { old.remove(); return 'Grayscale OFF'; }
          var st = document.createElement('style'); st.id = id;
          st.textContent = 'html{filter:grayscale(100%)!important;}';
          document.head.appendChild(st);
          return 'Grayscale ON';
        })();
    """

    const val TOGGLE_FLIP_IMAGES = """
        (function(){
          var id = '__dp_flip_style';
          var old = document.getElementById(id);
          if (old) { old.remove(); return 'Flip Images OFF'; }
          var st = document.createElement('style'); st.id = id;
          st.textContent = 'img,picture{transform:scaleX(-1)!important;}';
          document.head.appendChild(st);
          return 'Flip Images ON';
        })();
    """

    const val TOGGLE_SKELETON = """
        (function(){
          var id = '__dp_skel_style';
          var old = document.getElementById(id);
          if (old) { old.remove(); return 'Skeleton Mode OFF'; }
          var st = document.createElement('style'); st.id = id;
          st.textContent = 'body *{color:transparent!important;background:#cbd5e1!important;border-color:#94a3b8!important;}';
          document.head.appendChild(st);
          return 'Skeleton Mode ON';
        })();
    """

    const val TOGGLE_LAYOUT_BOUNDS = """
        (function(){
          var id = '__dp_bounds_style';
          var old = document.getElementById(id);
          if (old) { old.remove(); return 'Layout Boundaries OFF'; }
          var st = document.createElement('style'); st.id = id;
          st.textContent = '*{outline:1px dashed rgba(37,99,235,0.55)!important;}';
          document.head.appendChild(st);
          return 'Layout Boundaries ON';
        })();
    """

    const val TOGGLE_MATRIX_MODE = """
        (function(){
          var c = document.getElementById('__dp_matrix');
          if (c) { c.remove(); clearInterval(window.__dpMatrixT); return 'Matrix Mode OFF'; }
          c = document.createElement('canvas'); c.id = '__dp_matrix';
          c.style.cssText = 'position:fixed;inset:0;width:100vw;height:100vh;z-index:999990;pointer-events:none;opacity:0.42;';
          document.body.appendChild(c);
          var ctx = c.getContext('2d');
          c.width = window.innerWidth; c.height = window.innerHeight;
          var cols = Math.floor(c.width / 14), drops = Array(cols).fill(1);
          window.__dpMatrixT = setInterval(function(){
            ctx.fillStyle = 'rgba(0,0,0,0.08)'; ctx.fillRect(0,0,c.width,c.height);
            ctx.fillStyle = '#22c55e'; ctx.font = '13px monospace';
            for (var i=0;i<drops.length;i++){
              var ch = String.fromCharCode(0x30A0 + Math.random()*96);
              ctx.fillText(ch, i*14, drops[i]*14);
              if (drops[i]*14 > c.height && Math.random() > 0.975) drops[i] = 0;
              drops[i]++;
            }
          }, 50);
          return 'Matrix Mode ON';
        })();
    """

    const val KILL_STICKY = """
        (function(){
          var count = 0;
          document.querySelectorAll('*').forEach(function(el){
            if (el.id && el.id.indexOf('__dp_') === 0) return;
            var pos = getComputedStyle(el).position;
            if (pos === 'sticky' || pos === 'fixed') { el.style.display = 'none'; count++; }
          });
          return 'Hidden ' + count + ' fixed/sticky element(s)';
        })();
    """

    const val UNLOCK_RIGHT_CLICK = """
        (function(){
          ['contextmenu','copy','cut','selectstart','mousedown'].forEach(function(ev){
            document.addEventListener(ev, function(e){ e.stopPropagation(); }, true);
          });
          var st = document.createElement('style');
          st.textContent = '*{user-select:auto!important;-webkit-user-select:auto!important;}';
          document.head.appendChild(st);
          document.oncontextmenu = null; document.onselectstart = null;
          return 'Context menu & text selection unlocked';
        })();
    """

    const val CLEAN_BLUR_OVERLAYS = """
        (function(){
          var n = 0;
          document.documentElement.style.overflow = 'auto';
          document.body.style.overflow = 'auto';
          document.querySelectorAll('*').forEach(function(el){
            var cs = getComputedStyle(el);
            if (cs.filter && cs.filter.indexOf('blur') !== -1) { el.style.filter = 'none'; n++; }
          });
          return 'Cleared ' + n + ' blur filter(s) & restored scroll';
        })();
    """

    const val ENABLE_ALL_BUTTONS = """
        (function(){
          var n = 0;
          document.querySelectorAll('button[disabled],input[disabled],select[disabled],textarea[disabled]').forEach(function(el){
            el.removeAttribute('disabled'); el.disabled = false; n++;
          });
          return 'Enabled ' + n + ' control(s)';
        })();
    """

    const val SHOW_HIDDEN_INPUTS = """
        (function(){
          var n = 0;
          document.querySelectorAll('input[type="hidden"]').forEach(function(el){
            el.type = 'text';
            el.style.cssText += ';border:1px dashed #ef4444;background:#fef2f2;color:#991b1b;padding:2px 6px;margin:2px;font:12px monospace;';
            el.title = 'Hidden: ' + (el.name || el.id || 'unnamed');
            n++;
          });
          return 'Revealed ' + n + ' hidden input(s)';
        })();
    """

    const val REVEAL_PASSWORDS = """
        (function(){
          var n = 0;
          document.querySelectorAll('input[type="password"]').forEach(function(el){
            el.type = 'text'; n++;
          });
          return 'Revealed ' + n + ' password field(s)';
        })();
    """

    const val TOGGLE_FORM_NOVALIDATE = """
        (function(){
          var forms = document.querySelectorAll('form');
          forms.forEach(function(f){ f.noValidate = !f.noValidate; });
          return 'Toggled novalidate on ' + forms.length + ' form(s)';
        })();
    """

    const val ANTI_REDIRECT = """
        (function(){
          var metas = document.querySelectorAll('meta[http-equiv="refresh" i]');
          metas.forEach(function(m){ m.remove(); });
          window.onbeforeunload = function(){ return 'Anti-Redirect guard active'; };
          return 'Removed ' + metas.length + ' meta-refresh tag(s) & armed unload guard';
        })();
    """

    fun editTitleScript(newTitle: String): String =
        "document.title = ${JSONObject.quote(newTitle)}; document.title;"

    const val EXTRACT_LINKS = """
        (function(){
          var seen = {}, out = [];
          for (var i=0;i<document.links.length;i++){
            var a = document.links[i], h = a.href || '';
            if (h && !seen[h]) { seen[h] = 1; out.push({ href: h, label: (a.innerText || h).trim().slice(0,80) }); }
            if (out.length >= 250) break;
          }
          return JSON.stringify(out);
        })();
    """

    const val EXTRACT_IMAGES = """
        (function(){
          var seen = {}, out = [];
          document.querySelectorAll('img').forEach(function(img){
            var s = img.currentSrc || img.src || '';
            if (s && !seen[s] && out.length < 150) {
              seen[s] = 1;
              out.push({ src: s, alt: (img.alt || '').slice(0,60), width: img.naturalWidth || 0, height: img.naturalHeight || 0 });
            }
          });
          return JSON.stringify(out);
        })();
    """

    const val EXTRACT_MEDIA = """
        (function(){
          var out = [];
          document.querySelectorAll('video, source, audio').forEach(function(el){
            var s = el.currentSrc || el.src || '';
            if (s && out.indexOf(s) === -1) out.push(s);
          });
          return JSON.stringify(out);
        })();
    """

    const val DUMP_STORAGE = """
        (function(){
          var out = [];
          try { for (var i=0;i<localStorage.length;i++){ var k = localStorage.key(i); out.push({ scope:'local', key:k, value:String(localStorage.getItem(k)||'') }); } } catch(_){}
          try { for (var j=0;j<sessionStorage.length;j++){ var k2 = sessionStorage.key(j); out.push({ scope:'session', key:k2, value:String(sessionStorage.getItem(k2)||'') }); } } catch(_){}
          return JSON.stringify(out);
        })();
    """

    fun setStorageScript(scope: String, key: String, value: String): String {
        val store = if (scope == "session") "sessionStorage" else "localStorage"
        return "$store.setItem(${JSONObject.quote(key)}, ${JSONObject.quote(value)});"
    }

    fun deleteStorageScript(scope: String, key: String): String {
        val store = if (scope == "session") "sessionStorage" else "localStorage"
        return "$store.removeItem(${JSONObject.quote(key)});"
    }

    fun clearStorageScript(): String = "localStorage.clear(); sessionStorage.clear();"

    const val HEADER_DUMPER = """
        (function(){
          fetch(location.href, { method: 'HEAD', cache: 'no-store' }).then(function(r){
            var arr = [{ title: 'HTTP Status', severity: r.ok ? 'OK' : 'WARN', detail: r.status + ' ' + r.statusText }];
            r.headers.forEach(function(v, k){
              arr.push({ title: k, severity: 'INFO', detail: v });
            });
            if (window.${JsPayloads.BRIDGE_NAME}) window.${JsPayloads.BRIDGE_NAME}.onHeadersDumped(JSON.stringify(arr));
          }).catch(function(e){
            if (window.${JsPayloads.BRIDGE_NAME}) window.${JsPayloads.BRIDGE_NAME}.onHeadersDumped(JSON.stringify([{ title: 'Error', severity: 'WARN', detail: String(e) }]));
          });
        })();
    """

    const val SOURCE_SCANNER = """
        (function(){
          var html = document.documentElement.outerHTML || '';
          var scripts = document.scripts.length;
          var inlineScripts = Array.from(document.scripts).filter(function(s){ return !s.src; }).length;
          var metas = document.querySelectorAll('meta').length;
          var comments = (html.match(/<!--[\s\S]*?-->/g) || []).length;
          var endpoints = (html.match(/https?:\/\/[^\s"'<>]+\/(api|v\d+)\/[^\s"'<>]*/gi) || []).slice(0, 12);
          var out = [
            { severity: 'INFO', title: 'Document Size', detail: (html.length / 1024).toFixed(1) + ' KB HTML' },
            { severity: 'INFO', title: 'Scripts', detail: scripts + ' total (' + inlineScripts + ' inline)' },
            { severity: 'INFO', title: 'Meta Tags & Comments', detail: metas + ' meta · ' + comments + ' HTML comments' },
            { severity: 'INFO', title: 'Forms / Links / Images', detail: document.forms.length + ' forms · ' + document.links.length + ' links · ' + document.images.length + ' images' }
          ];
          endpoints.forEach(function(u){ out.push({ severity: 'OK', title: 'Detected Endpoint', detail: u }); });
          return JSON.stringify(out);
        })();
    """

    const val SECURITY_FORM_AUDIT = """
        (function(){
          var out = [];
          var forms = document.querySelectorAll('form');
          if (!forms.length) return JSON.stringify([{ severity: 'INFO', title: 'No Forms Found', detail: 'Current page contains 0 <form> elements.' }]);
          forms.forEach(function(f, idx){
            var act = f.getAttribute('action') || location.href;
            var insecure = act.indexOf('http://') === 0;
            out.push({
              severity: insecure ? 'WARN' : 'OK',
              title: 'Form #' + (idx+1) + ' (' + (f.method || 'GET').toUpperCase() + ')',
              detail: (insecure ? 'Plain HTTP action: ' : 'Action: ') + act.slice(0, 120)
            });
            var pw = f.querySelector('input[type="password"]');
            if (pw && f.method && f.method.toLowerCase() === 'get') {
              out.push({ severity: 'WARN', title: 'Password via GET', detail: 'Form #' + (idx+1) + ' submits password in URL query.' });
            }
            var hasToken = !!f.querySelector('input[name*="csrf" i], input[name*="token" i]');
            out.push({
              severity: hasToken ? 'OK' : 'INFO',
              title: 'CSRF Token Field',
              detail: hasToken ? 'Detected hidden token field' : 'No obvious csrf/token input found'
            });
          });
          return JSON.stringify(out);
        })();
    """

    const val CSP_AND_INPUT_CHECK = """
        (function(){
          var out = [];
          var csp = document.querySelector('meta[http-equiv="Content-Security-Policy" i]');
          out.push({
            severity: csp ? 'OK' : 'WARN',
            title: 'CSP Meta Tag',
            detail: csp ? (csp.content || '').slice(0, 180) : 'No meta Content-Security-Policy detected (check HTTP headers too).'
          });
          var inline = Array.from(document.scripts).filter(function(s){ return !s.src; }).length;
          out.push({
            severity: inline > 5 ? 'WARN' : 'INFO',
            title: 'Inline Script Blocks',
            detail: inline + ' inline <script> block(s) found on page.'
          });
          var https = location.protocol === 'https:';
          out.push({
            severity: https ? 'OK' : 'WARN',
            title: 'Transport Security',
            detail: https ? 'Loaded over HTTPS' : 'Insecure HTTP origin'
          });
          return JSON.stringify(out);
        })();
    """

    const val FRAME_CHECK = """
        (function(){
          fetch(location.href, { method: 'HEAD', cache: 'no-store' }).then(function(r){
            var xfo = r.headers.get('x-frame-options');
            var csp = r.headers.get('content-security-policy');
            var hasFA = csp && csp.toLowerCase().indexOf('frame-ancestors') !== -1;
            var out = [
              { severity: xfo ? 'OK' : 'WARN', title: 'X-Frame-Options', detail: xfo || 'Not set' },
              { severity: hasFA ? 'OK' : 'INFO', title: 'CSP frame-ancestors', detail: hasFA ? 'Present in CSP header' : 'Not detected in CSP header' }
            ];
            if (window.${JsPayloads.BRIDGE_NAME}) window.${JsPayloads.BRIDGE_NAME}.onAuditResult('Frame Protection Check', JSON.stringify(out));
          }).catch(function(e){
            if (window.${JsPayloads.BRIDGE_NAME}) window.${JsPayloads.BRIDGE_NAME}.onAuditResult('Frame Protection Check', JSON.stringify([{ severity: 'INFO', title: 'Header Check Unavailable', detail: String(e) }]));
          });
        })();
    """
}
