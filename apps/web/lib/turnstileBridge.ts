/**
 * Turnstile bridge for the native customer app (iOS/Android have no widget). The app opens
 * /<locale>/turnstile in a WebView; this page renders the Cloudflare widget on kovilstyle.com (the
 * widget's hostname) and posts `{type:"turnstile", token}` or `{type:"turnstile", error}` to
 * window.ReactNativeWebView. No analytics, no cookies, never cached. The site key comes from public config.
 */

const CLOUDFLARE = "https://challenges.cloudflare.com";
const SCRIPT_URL = `${CLOUDFLARE}/turnstile/v0/api.js?render=explicit&onload=kovilTurnstileReady`;

// Inline so the page is one response. Plain ES5 for old Android WebViews. First result wins.
const SCRIPT = `(function () {
  var api = __API__;
  var sent = false;
  function post(msg) {
    if (sent) return;
    sent = true;
    var rn = window.ReactNativeWebView;
    if (rn && rn.postMessage) rn.postMessage(JSON.stringify(msg));
  }
  function fail(code) { post({ type: "turnstile", error: code }); }
  function render(key) {
    window.turnstile.render("#widget", {
      sitekey: key,
      callback: function (token) { post({ type: "turnstile", token: token }); },
      "error-callback": function () { fail("challenge_failed"); },
      "expired-callback": function () { fail("expired"); },
      "timeout-callback": function () { fail("timeout"); }
    });
  }
  window.kovilTurnstileReady = function () {
    if (!api) return fail("config_unavailable");
    fetch(api + "/v1/config/public?audience=customer", { credentials: "omit", cache: "no-store" })
      .then(function (r) { if (!r.ok) throw new Error("config"); return r.json(); })
      .then(function (doc) {
        var key = doc && doc.turnstileSiteKey;
        if (typeof key !== "string" || !key) return fail("site_key_missing");
        render(key);
      })
      .catch(function () { fail("config_unavailable"); });
  };
  var s = document.createElement("script");
  s.src = __SRC__;
  s.async = true;
  s.onerror = function () { fail("script_unavailable"); };
  document.head.appendChild(s);
})();`;

/** JSON for an inline script: `<` is escaped so the value cannot close the script element. */
const inlineJson = (value: string): string => JSON.stringify(value).replace(/</g, "\\u003c");

export function bridgeHtml(apiBase: string, locale: string): string {
  const script = SCRIPT.replace("__API__", () => inlineJson(apiBase.replace(/\/+$/, ""))).replace("__SRC__", () => inlineJson(SCRIPT_URL));
  return `<!doctype html>
<html lang="${encodeURIComponent(locale)}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex, nofollow">
<meta name="referrer" content="no-referrer">
<title>KOVIL</title>
<style>html,body{margin:0;height:100%;background:#fff}body{display:flex;align-items:center;justify-content:center}</style>
</head>
<body>
<div id="widget"></div>
<script>${script}</script>
</body>
</html>`;
}

export function bridgeCsp(apiBase: string): string {
  return [
    "default-src 'none'",
    `script-src 'unsafe-inline' ${CLOUDFLARE}`,
    "style-src 'unsafe-inline'",
    `frame-src ${CLOUDFLARE}`,
    `connect-src ${apiBase.trim()}`.trimEnd(),
    "img-src 'self'",
    "frame-ancestors 'none'",
    "base-uri 'none'",
    "form-action 'none'",
  ].join("; ");
}

export function bridgeHeaders(apiBase: string): Record<string, string> {
  return {
    "Content-Type": "text/html; charset=utf-8",
    "Cache-Control": "no-store",
    "Content-Security-Policy": bridgeCsp(apiBase),
    "X-Robots-Tag": "noindex, nofollow",
    "Referrer-Policy": "no-referrer",
  };
}
