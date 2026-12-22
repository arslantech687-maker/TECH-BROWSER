package com.example.browser

import com.example.model.ApiMockRule
import com.example.model.MacroStep
import org.json.JSONArray
import org.json.JSONObject

object JsPayloads {
    const val BRIDGE_NAME = "DevPulseBridge"

    fun coreHooksScript(blockPopups: Boolean, webRtcBlock: Boolean): String = """
        (function(){
          if (window.__dpCoreInstalled) {
            window.__dpBlockPopups = $blockPopups;
            return;
          }
          window.__dpCoreInstalled = true;
          window.__dpBlockPopups = $blockPopups;
          window.__dpMockRules = window.__dpMockRules || [];
          window.__dpMacroActive = false;

          // Password form capture -> Top Save Password Prompt Bar
          document.addEventListener('submit', function(e){
            try {
              var form = e.target;
              if (!form || !form.querySelector) return;
              var pw = form.querySelector('input[type="password"]');
              if (!pw || !pw.value) return;
              var userEl = form.querySelector('input[type="email"], input[name*="user" i], input[name*="email" i], input[name*="login" i], input[type="text"]');
              var user = userEl ? (userEl.value || '') : '';
              var host = location.hostname || location.href;
              if (window.$BRIDGE_NAME) {
                window.$BRIDGE_NAME.onCredentialSubmitted(host, user, pw.value);
              }
            } catch(_) {}
          }, true);

          // Popup blocker
          var _open = window.open;
          window.open = function(){
            if (window.__dpBlockPopups) {
              console.warn('[DevPulse] Blocked popup:', arguments[0]);
              return null;
            }
            return _open.apply(this, arguments);
          };

          // WebRTC stub when requested
          if ($webRtcBlock) {
            try {
              ['RTCPeerConnection', 'webkitRTCPeerConnection', 'mozRTCPeerConnection'].forEach(function(k){
                if (window[k]) {
                  Object.defineProperty(window, k, { configurable: true, writable: true, value: undefined });
                }
              });
            } catch(_) {}
          }

          // Fetch interceptor for Request Sniffer, API Extractor, and API Response Mocker
          if (window.fetch) {
            var _fetch = window.fetch;
            window.fetch = function(input, init){
              var url = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
              var method = (init && init.method) ? init.method.toUpperCase() : 'GET';
              // Check mock rules
              var rules = window.__dpMockRules || [];
              for (var i = 0; i < rules.length; i++) {
                var r = rules[i];
                if (r.enabled && r.pattern && url.indexOf(r.pattern) !== -1) {
                  if (window.$BRIDGE_NAME) {
                    window.$BRIDGE_NAME.onApiCapture(url, method + ' [MOCK]', r.status || 200, r.body || '');
                  }
                  return Promise.resolve(new Response(r.body || '{}', {
                    status: r.status || 200,
                    headers: { 'Content-Type': 'application/json', 'X-DevPulse-Mock': 'true' }
                  }));
                }
              }
              return _fetch.apply(this, arguments).then(function(resp){
                try {
                  var ct = (resp.headers && resp.headers.get('content-type')) || '';
                  if (resp.clone && (ct.indexOf('json') !== -1 || ct.indexOf('text') !== -1 || url.indexOf('/api/') !== -1)) {
                    resp.clone().text().then(function(txt){
                      if (window.$BRIDGE_NAME) {
                        window.$BRIDGE_NAME.onApiCapture(url, method, resp.status, (txt || '').slice(0, 4000));
                      }
                    }).catch(function(){});
                  }
                } catch(_) {}
                return resp;
              });
            };
          }

          // XHR interceptor
          try {
            var _openXhr = XMLHttpRequest.prototype.open;
            var _sendXhr = XMLHttpRequest.prototype.send;
            XMLHttpRequest.prototype.open = function(m, u){
              this.__dpMethod = (m || 'GET').toUpperCase();
              this.__dpUrl = u || '';
              return _openXhr.apply(this, arguments);
            };
            XMLHttpRequest.prototype.send = function(){
              var self = this;
              this.addEventListener('load', function(){
                try {
                  if (window.$BRIDGE_NAME && self.__dpUrl) {
                    var body = '';
                    try { body = String(self.responseText || '').slice(0, 4000); } catch(_) {}
                    window.$BRIDGE_NAME.onApiCapture(self.__dpUrl, self.__dpMethod || 'XHR', self.status || 0, body);
                  }
                } catch(_) {}
              });
              return _sendXhr.apply(this, arguments);
            };
          } catch(_) {}

          // Macro recorder helper
          function buildSelector(el){
            if (!el || !el.tagName) return '';
            if (el.id) return '#' + el.id;
            var tag = el.tagName.toLowerCase();
            if (el.name) return tag + '[name="' + el.name + '"]';
            if (el.className && typeof el.className === 'string') {
              var cls = el.className.trim().split(/\s+/).filter(Boolean).slice(0,2).join('.');
              if (cls) return tag + '.' + cls;
            }
            return tag;
          }
          document.addEventListener('click', function(e){
            if (!window.__dpMacroActive || !window.$BRIDGE_NAME) return;
            var sel = buildSelector(e.target);
            if (sel) window.$BRIDGE_NAME.onMacroEvent('click', sel, '');
          }, true);
          document.addEventListener('change', function(e){
            if (!window.__dpMacroActive || !window.$BRIDGE_NAME) return;
            var el = e.target;
            if (!el) return;
            var sel = buildSelector(el);
            if (sel && typeof el.value === 'string') {
              window.$BRIDGE_NAME.onMacroEvent('input', sel, el.value);
            }
          }, true);
        })();
    """.trimIndent()

    fun syncMockRulesScript(rules: List<ApiMockRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject()
                    .put("pattern", r.urlPattern)
                    .put("status", r.statusCode)
                    .put("body", r.jsonBody)
                    .put("enabled", r.enabled),
            )
        }
        return "window.__dpMockRules = $arr;"
    }

    fun setMacroRecordingScript(active: Boolean): String =
        "window.__dpMacroActive = $active;"

    fun replayMacroScript(steps: List<MacroStep>): String {
        val arr = JSONArray()
        steps.forEach { s ->
            arr.put(
                JSONObject()
                    .put("action", s.action)
                    .put("selector", s.selector)
                    .put("value", s.value),
            )
        }
        return """
            (function(steps){
              steps.forEach(function(s, idx){
                setTimeout(function(){
                  var el = document.querySelector(s.selector);
                  if (!el) return;
                  if (s.action === 'click') { el.click(); }
                  else if (s.action === 'input') {
                    el.value = s.value;
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                  }
                }, idx * 450);
              });
            })($arr);
        """.trimIndent()
    }

    fun autoFillScript(username: String, password: String): String {
        val u = JSONObject.quote(username)
        val p = JSONObject.quote(password)
        return """
            (function(){
              var u = $u, p = $p, filled = 0;
              var userEl = document.querySelector('input[type="email"], input[name*="email" i], input[name*="user" i], input[name*="login" i], input[type="text"]');
              if (userEl && u) {
                userEl.value = u;
                userEl.dispatchEvent(new Event('input', { bubbles: true }));
                userEl.dispatchEvent(new Event('change', { bubbles: true }));
                filled++;
              }
              var pwEl = document.querySelector('input[type="password"]');
              if (pwEl && p) {
                pwEl.value = p;
                pwEl.dispatchEvent(new Event('input', { bubbles: true }));
                pwEl.dispatchEvent(new Event('change', { bubbles: true }));
                filled++;
              }
              return filled > 0 ? ('Filled ' + filled + ' field(s)') : 'No login inputs found on this page';
            })();
        """.trimIndent()
    }

    fun fillEmailHintScript(email: String): String {
        val e = JSONObject.quote(email)
        return """
            (function(){
              var el = document.querySelector('input[type="email"], input[name*="email" i], input[id*="email" i], input[name*="identifier" i]');
              if (!el) return 'No email input found on this page';
              el.value = $e;
              el.dispatchEvent(new Event('input', { bubbles: true }));
              el.dispatchEvent(new Event('change', { bubbles: true }));
              return 'Filled Google email hint';
            })();
        """.trimIndent()
    }

    fun injectExternalScript(url: String, onLoadJs: String = ""): String {
        val quotedUrl = JSONObject.quote(url)
        return """
            (function(){
              var src = $quotedUrl;
              if (document.querySelector('script[src="' + src + '"]')) { $onLoadJs return 'Already loaded'; }
              var s = document.createElement('script');
              s.src = src;
              s.onload = function(){ $onLoadJs };
              document.head.appendChild(s);
              return 'Injected';
            })();
        """.trimIndent()
    }

    fun locationSpoofScript(enabled: Boolean, lat: Double, lng: Double): String {
        if (!enabled) return "window.__dpLocSpoof = false;"
        return """
            (function(){
              if (!navigator.geolocation) return;
              window.__dpLocSpoof = true;
              var mockPos = function(){
                return {
                  coords: {
                    latitude: $lat, longitude: $lng, accuracy: 12,
                    altitude: null, altitudeAccuracy: null, heading: null, speed: null
                  },
                  timestamp: Date.now()
                };
              };
              navigator.geolocation.getCurrentPosition = function(ok){ if (ok) ok(mockPos()); };
              navigator.geolocation.watchPosition = function(ok){ if (ok) ok(mockPos()); return 1; };
            })();
        """.trimIndent()
    }

    fun customFetchScript(method: String, url: String, headersJson: String, body: String): String {
        val m = JSONObject.quote(method)
        val u = JSONObject.quote(url)
        val b = JSONObject.quote(body)
        return """
            (function(){
              var opts = { method: $m, headers: {} };
              try { opts.headers = JSON.parse(${JSONObject.quote(headersJson.ifBlank { "{}" })}); } catch(_) {}
              if (opts.method !== 'GET' && opts.method !== 'HEAD' && $b) opts.body = $b;
              fetch($u, opts).then(function(r){
                var h = [];
                r.headers.forEach(function(v, k){ h.push(k + ': ' + v); });
                return r.text().then(function(t){
                  if (window.$BRIDGE_NAME) {
                    window.$BRIDGE_NAME.onRequestEditorResult(r.status + ' ' + r.statusText + '\n' + h.join('\n') + '\n\n' + t.slice(0, 6000));
                  }
                });
              }).catch(function(err){
                if (window.$BRIDGE_NAME) window.$BRIDGE_NAME.onRequestEditorResult('Error: ' + err);
              });
            })();
        """.trimIndent()
    }
}
