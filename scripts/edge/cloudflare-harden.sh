#!/usr/bin/env bash
# Idempotent edge hardening for kovilstyle.com via the Cloudflare API.
# Needs CF_API_TOKEN, CF_ACCOUNT_ID in env. Never prints the token.
# Plan-gated features (bot management, rate-limit count, managed WAF) report SKIPPED instead of failing.
set -uo pipefail

API="https://api.cloudflare.com/client/v4"
ZONE_NAME="${ZONE_NAME:-kovilstyle.com}"
API_HOST="api.kovilstyle.com"
WEB_HOSTS='"kovilstyle.com" "www.kovilstyle.com" "app.kovilstyle.com" "console.kovilstyle.com" "api.kovilstyle.com"'
FAILED=0

cf() { # method path [json]
  curl -sS -X "$1" "$API$2" \
    -H "Authorization: Bearer $CF_API_TOKEN" -H "Content-Type: application/json" \
    ${3:+--data "$3"}
}

report() { # label response
  if [ "$(jq -r '.success' <<<"$2")" = "true" ]; then
    echo "OK      $1"
  else
    echo "FAILED  $1: $(jq -c '.errors' <<<"$2" | head -c 400)"
    FAILED=1
  fi
}

skip() { echo "SKIPPED $1: $2"; }

ZONE_ID=$(cf GET "/zones?name=$ZONE_NAME&account.id=$CF_ACCOUNT_ID" | jq -r '.result[0].id // empty')
if [ -z "$ZONE_ID" ]; then echo "FAILED  zone lookup $ZONE_NAME"; exit 1; fi
echo "zone $ZONE_NAME resolved"

# 1. Zone settings: TLS, HTTPS, HSTS (preload-ready).
setting() { report "setting $1" "$(cf PATCH "/zones/$ZONE_ID/settings/$1" "{\"value\":$2}")"; }
setting ssl '"strict"'
setting always_use_https '"on"'
setting min_tls_version '"1.2"'
setting tls_1_3 '"on"'
setting automatic_https_rewrites '"on"'
setting browser_check '"on"'
setting security_header '{"strict_transport_security":{"enabled":true,"max_age":31536000,"include_subdomains":true,"preload":true,"nosniff":true}}'

# 2. Bot Fight Mode (free and pro plans; enterprise uses bot_management fields).
BOT=$(cf PUT "/zones/$ZONE_ID/bot_management" '{"fight_mode":true,"enable_js":true}')
if [ "$(jq -r '.success' <<<"$BOT")" = "true" ]; then echo "OK      bot fight mode"; else skip "bot fight mode" "$(jq -c '.errors' <<<"$BOT" | head -c 200)"; fi

# 3. Rate limiting on auth, payments, orders (API host only). Free plan allows one rule.
RL_RULES=$(jq -n --arg h "$API_HOST" '[
  {"description":"kovil auth rate limit","enabled":true,
   "expression":"(http.host eq \"\($h)\" and starts_with(http.request.uri.path, \"/v1/auth/\"))",
   "action":"block","ratelimit":{"characteristics":["ip.src","cf.colo.id"],"period":60,"requests_per_period":60,"mitigation_timeout":600}},
  {"description":"kovil payments rate limit","enabled":true,
   "expression":"(http.host eq \"\($h)\" and starts_with(http.request.uri.path, \"/v1/payments/\"))",
   "action":"block","ratelimit":{"characteristics":["ip.src","cf.colo.id"],"period":60,"requests_per_period":30,"mitigation_timeout":600}},
  {"description":"kovil orders rate limit","enabled":true,
   "expression":"(http.host eq \"\($h)\" and starts_with(http.request.uri.path, \"/v1/orders/\"))",
   "action":"block","ratelimit":{"characteristics":["ip.src","cf.colo.id"],"period":60,"requests_per_period":60,"mitigation_timeout":600}}
]')
RL=$(cf PUT "/zones/$ZONE_ID/rulesets/phases/http_ratelimit/entrypoint" "{\"rules\":$RL_RULES}")
if [ "$(jq -r '.success' <<<"$RL")" = "true" ]; then echo "OK      rate limit rules"; else skip "rate limit rules" "$(jq -c '.errors' <<<"$RL" | head -c 300)"; fi

# 4. Managed WAF (Cloudflare Managed Ruleset). OWASP Core needs Pro+, so it is attempted separately.
WAF_RULES='[{"description":"Cloudflare Managed Ruleset","enabled":true,"expression":"true","action":"execute",
  "action_parameters":{"id":"efb7b8c949ac4650a09736fc376e9aee","version":"latest"}}]'
WAF=$(cf PUT "/zones/$ZONE_ID/rulesets/phases/http_request_firewall_managed/entrypoint" "{\"rules\":$WAF_RULES}")
if [ "$(jq -r '.success' <<<"$WAF")" = "true" ]; then echo "OK      managed WAF"; else skip "managed WAF" "$(jq -c '.errors' <<<"$WAF" | head -c 300)"; fi

# 5. Security response headers for all public hosts (CSP, frame-ancestors, nosniff, referrer, permissions).
CSP="default-src 'self'; script-src 'self' 'unsafe-inline' https://challenges.cloudflare.com https://*.tosspayments.com; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https:; font-src 'self' data: https:; connect-src 'self' https://api.kovilstyle.com https://*.tosspayments.com https://challenges.cloudflare.com; frame-src 'self' https://challenges.cloudflare.com https://*.tosspayments.com; frame-ancestors 'none'; base-uri 'self'; object-src 'none'; form-action 'self'"
HDR_RULES=$(jq -n --arg csp "$CSP" --arg hosts "$WEB_HOSTS" '[{"description":"kovil security headers","enabled":true,
  "expression":"(http.host in {\($hosts)})","action":"rewrite",
  "action_parameters":{"headers":{
    "Content-Security-Policy":{"operation":"set","value":$csp},
    "X-Content-Type-Options":{"operation":"set","value":"nosniff"},
    "X-Frame-Options":{"operation":"set","value":"DENY"},
    "Referrer-Policy":{"operation":"set","value":"strict-origin-when-cross-origin"},
    "Permissions-Policy":{"operation":"set","value":"camera=(), microphone=(), geolocation=(self), payment=(self)"}}}}]')
HDR=$(cf PUT "/zones/$ZONE_ID/rulesets/phases/http_response_headers_transform/entrypoint" "{\"rules\":$HDR_RULES}")
report "security headers transform" "$HDR"

exit "$FAILED"
