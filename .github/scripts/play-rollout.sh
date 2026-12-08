#!/usr/bin/env bash
# Staged rollout on the Google Play production track via the Android Publisher API.
# Usage: play-rollout.sh <status|start|advance|halt|resume>
#   start   new production release at 10% from the newest internal-track build
#   advance 10% -> 50% -> 100% (no-op when no rollout is in progress or already at 100%)
#   halt    pause the rollout (users stop receiving the build; existing installs keep it)
#   resume  continue a halted rollout
# Env: PLAY_SA_JSON (service account key JSON), PKG (default com.kovilstyle.app).
set -euo pipefail

ACTION="${1:?usage: play-rollout.sh <status|start|advance|halt|resume>}"
PKG="${PKG:-com.kovilstyle.app}"
API="https://androidpublisher.googleapis.com/androidpublisher/v3/applications/$PKG"
TOKEN=""

b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }

fetch_token() {
  local now header claims sig key
  now=$(date +%s)
  header=$(printf '{"alg":"RS256","typ":"JWT"}' | b64url)
  claims=$(jq -cn --arg iss "$(jq -r .client_email <<<"$PLAY_SA_JSON")" --argjson iat "$now" \
    '{iss:$iss,scope:"https://www.googleapis.com/auth/androidpublisher",aud:"https://oauth2.googleapis.com/token",iat:$iat,exp:($iat+3600)}' | b64url)
  key=$(mktemp)
  trap 'rm -f "$key"' RETURN
  jq -r .private_key <<<"$PLAY_SA_JSON" > "$key"
  sig=$(printf '%s.%s' "$header" "$claims" | openssl dgst -sha256 -sign "$key" -binary | b64url)
  curl -fsS -X POST https://oauth2.googleapis.com/token \
    --data-urlencode grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer \
    --data-urlencode "assertion=$header.$claims.$sig" | jq -r .access_token
}

# api METHOD PATH [JSON_BODY]: fails the script on any non-2xx response.
api() {
  local args=(-fsS -X "$1" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json")
  [ -n "${3:-}" ] && args+=(--data "$3")
  curl "${args[@]}" "$API$2"
}

# Writes the production track in the open edit; body is a single release built from $1 (jq filter over the current release).
put_release() {
  local body
  body=$(jq -cn --argjson r "$1" '{track:"production",releases:[$r]}')
  api PUT "/edits/$EDIT/tracks/production" "$body" >/dev/null
  api POST "/edits/$EDIT:commit" >/dev/null
  echo "production: $(jq -c . <<<"$1")"
}

main() {
  TOKEN=$(fetch_token)
  EDIT=$(api POST /edits | jq -r .id)
  trap 'api DELETE "/edits/$EDIT" >/dev/null 2>&1 || true' EXIT

  local prod internal current
  prod=$(api GET "/edits/$EDIT/tracks/production")
  current=$(jq -c '[.releases[]? | select(.status=="inProgress" or .status=="halted")] | first // empty' <<<"$prod")

  case "$ACTION" in
    status)
      echo "production: ${current:-none in progress}"
      ;;
    start)
      [ -z "$current" ] || { echo "rollout already active: $current" >&2; exit 1; }
      internal=$(api GET "/edits/$EDIT/tracks/internal")
      release=$(jq -c '[.releases[]? | select(.status=="completed") | .versionCodes[]? | tonumber] | max // empty | tostring
        | {status:"inProgress", userFraction:0.1, versionCodes:[.]}' <<<"$internal")
      [ -n "$release" ] || { echo "no completed build on the internal track" >&2; exit 1; }
      put_release "$release"
      ;;
    advance)
      [ -n "$current" ] || { echo "no production rollout in progress; nothing to advance"; exit 0; }
      if [ "$(jq -r .status <<<"$current")" != "inProgress" ]; then echo "rollout halted; resume before advancing"; exit 0; fi
      next=$(jq -r '.userFraction // 0 | if . < 0.5 then "0.5" elif . < 1 then "1" else "done" end' <<<"$current")
      if [ "$next" = "done" ]; then echo "rollout already at 100%; nothing to advance"; exit 0; fi
      release=$(jq -c --arg next "$next" 'if $next == "1" then {status:"completed", versionCodes:.versionCodes}
        else {status:"inProgress", userFraction:($next|tonumber), versionCodes:.versionCodes} end' <<<"$current")
      put_release "$release"
      ;;
    halt | resume)
      [ -n "$current" ] || { echo "no production rollout to $ACTION" >&2; exit 1; }
      local status="halted"
      [ "$ACTION" = "resume" ] && status="inProgress"
      put_release "$(jq -c --arg s "$status" '{status:$s,versionCodes:.versionCodes} + (if .userFraction then {userFraction:.userFraction} else {} end)' <<<"$current")"
      ;;
    *)
      echo "unknown action: $ACTION" >&2
      exit 2
      ;;
  esac
}

main
