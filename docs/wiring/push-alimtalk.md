# push-alimtalk wiring (F11-03 / F11-04)

## Customer app (owner of `_layout` wires this)
- Call `registerPushDevice(accessToken, locale)` from `apps/customer/src/notifications/pushRegistration.ts` after login. Store the returned id.
- Call `unregisterPushDevice(accessToken, id)` before clearing the session on logout.
- Set `EXPO_PUBLIC_EAS_PROJECT_ID` in EAS env.
- `expo-notifications` added to `apps/customer/package.json` as `~58.0.0` (guessed to match SDK 58; run `npx expo install expo-notifications` to pin).

## Backend env (fail-closed defaults)
- `kovil.notify.push.provider`: `expo` (real) | `local` (logs only) | unset (= `none`, every push fails, chain falls to SMS).
- `kovil.notify.alimtalk.provider`: `solapi` (real) | `local` | unset (= `none`, falls to SMS).
- `kovil.integration.solapi.alimtalk.pf-id`: Kakao channel pfId. Required with `solapi` (app fails at startup if blank).
- `kovil.notify.alimtalk.templates.<ko|en>.<TEMPLATE_KEY>=<Kakao template code>`: owner-approved codes. Missing code = not sent, SMS fallback.
- `kovil.notify.push.receipt-poll-ms` (default 900000) receipt sweep interval.

## Owner gates
- Kakao channel registration and template approval (codes above). Approved template text must match `TemplateCatalog` copy.
- SOLAPI sender number and Expo project id.

## Shared-file edits
- `notify_message.channel` check now includes `ALIMTALK` (V42).
- `ChannelRouter` chain: PUSH, ALIMTALK (service only, rides sms toggle), SMS, EMAIL.
- `NotifyConfig`: push default changed from logging to fail-closed; SMS and email defaults untouched (still logging when unset: pre-existing, needs the same treatment).

## Endpoints
- `POST /v1/me/push-tokens` (201 `{id}`), `DELETE /v1/me/push-tokens/{id}` (204). OpenAPI: `docs/openapi-pending/push-alimtalk.yaml`.
