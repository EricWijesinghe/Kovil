# DEVELOPER first sign-in (owner runbook)

Scope: granting the single DEVELOPER role to the owner account per ADR-063. Account: `EricWijesinghe@hotmail.com`.

The setup code is a secret. Read it from `G:/KOVIL-escrow/developer-bootstrap-token.txt` into a shell variable or a password manager. Never paste it into chat, tickets, PR text, logs, screenshots, or shell history.

## Status (checked 2026-12-10)

Read-only checks. The sign-in path is not yet usable end to end. Do not start the steps below until the blockers are closed.

| Check | Result |
|---|---|
| `KOVIL_BOOTSTRAP_DEVELOPER_TOKEN` in prod | Wired as a Secrets Manager secret in task def `kovil-prod-api` (`bootstrap-developer-token`). Value not read. |
| `KOVIL_PASSKEY_ENABLED` in prod | Not set in task def, so default `false`. Passkey enrollment is off. |
| `TURNSTILE_SECRET_KEY` in prod | Wired. Prod verifies Turnstile (`CloudflareTurnstileVerifier`, profile `!local`). |
| Whether a DEVELOPER already exists | Unknown. Only the database can answer. Query `user_role` for `role = 'DEVELOPER'` (read-only). |

### Blockers

1. **Turnstile token is never sent.** `POST /v1/auth/otp/email` and `POST /v1/admin/auth/challenge` reject a missing `turnstileToken` in prod. Neither `apps/customer` nor `apps/console` sends one (no Turnstile widget exists in either app). Email codes cannot be requested, so no step below can run.
2. **Console has no email-code step.** `apps/console/src/auth/LoginPage.tsx` only does staff challenge, then passkey or TOTP. The "Developer setup code" field has nowhere to go until an email-code step exists.
3. **No reachable enrollment before DEVELOPER.** The grant requires TOTP or passkey already on the account (`DeveloperBootstrap.hasMfa`).
   - TOTP: `/v1/admin/mfa/totp/setup|confirm` requires `DEVELOPER|ADMIN|FINANCE|STAFF` (`SecurityConfig.ADMIN_ROLES`). A fresh CUSTOMER session gets 403. The console Security screen also needs a staff session.
   - Passkey: `/v1/auth/passkeys/*` works for any signed-in user, but only when `KOVIL_PASSKEY_ENABLED=true`, which is off in prod. No customer UI calls it.
   - Result: a new owner account cannot enroll an authenticator before it holds a staff role. That role needs DEVELOPER, which needs MFA.

Backend fixes (PR `feat(auth): developer first sign-in enrollment and turnstile site key`):

- Blocker 1 (backend half): `GET /v1/config/public` now returns `turnstileSiteKey` from env `KOVIL_TURNSTILE_SITE_KEY` (public value). Set it in the prod task definition; while blank, the API logs a startup WARN and clients cannot get a Turnstile token. Clients still need the widget.
- Blocker 3: email-code verify with the setup code, on the owner account with no TOTP or passkey and no DEVELOPER yet, returns an enrollment-only session (`refreshToken` null, access token `scope=mfa_enroll`, 10 minutes). It may call only `POST /v1/admin/mfa/totp/setup`, `POST /v1/admin/mfa/totp/confirm` and `POST /v1/auth/logout`; everything else is 403. Audited as `role.bootstrap_enrollment_session`. In step 2, use TOTP with this session.

## Steps (once the blockers are closed)

Set `API=<API base URL>` and `EMAIL=EricWijesinghe@hotmail.com`. Use `<TURNSTILE_TOKEN>` from the widget in each step that needs it.

### 1. Sign in by email code (no setup code)

1. Request a code: `POST $API/v1/auth/otp/email` with `{"email":"$EMAIL","turnstileToken":"<TURNSTILE_TOKEN>"}`. Expect 202.
2. Read the code from the owner inbox.
3. Verify: `POST $API/v1/auth/otp/verify` with `{"email":"$EMAIL","code":"<CODE>"}`. Expect 200 with a customer session. This creates the CUSTOMER account if it does not exist. No DEVELOPER yet.

### 2. Enroll an authenticator while signed in

Pick one. Both must finish before step 3.

- TOTP: sign in to the console Security screen and run setup and confirm. Needs a staff role on the account (see blocker 3).
- Passkey: with the step 1 access token, `POST $API/v1/auth/passkeys/options`, then create the credential in the browser, then `POST $API/v1/auth/passkeys`. Needs `KOVIL_PASSKEY_ENABLED=true` (see blocker 3).

Save the recovery codes offline.

### 3. Sign in by email code with the setup code

1. Request a new code (step 1.1, with a fresh Turnstile token).
2. Read the code from the inbox.
3. Verify with the header. Keep the value out of the terminal history:

   ```bash
   read -rs SETUP_CODE < "G:/KOVIL-escrow/developer-bootstrap-token.txt"
   curl -sS -X POST "$API/v1/auth/otp/verify" \
     -H "Content-Type: application/json" \
     -H "X-Developer-Bootstrap-Token: $SETUP_CODE" \
     --data "{\"email\":\"$EMAIL\",\"code\":\"<CODE>\"}" -o /dev/null -w "%{http_code}\n"
   unset SETUP_CODE
   ```

   Expect HTTP 403 with `AUTH_FORBIDDEN` and the message "DEVELOPER granted. Sign in again with your passkey or TOTP." The grant is written to the audit log as `role.bootstrap_granted`. A 403 with any other message means no grant; check the enrollment and the token.

The grant happens once. Later attempts do nothing because a DEVELOPER exists.

### 4. Sign in with MFA

1. Console: enter the email. The console calls `POST /v1/admin/auth/challenge` with the Turnstile token.
2. Use the passkey, or the TOTP code with `POST /v1/admin/auth/totp`.
3. Confirm the console shows the Developer / Super User role (ADR-063).

### 5. Close the bootstrap

Remove the bootstrap secret in Secrets Manager (`kovil/prod/bootstrap-developer-token`) or rotate it, so no setup code remains valid. Record the date in the owner's ops log. Do not write the value anywhere.

## If something fails

- 400 or `TURNSTILE_FAILED` on request: the Turnstile token is missing or expired. Request a new one.
- 403 without the grant message on verify: the header is missing or wrong, the account has no TOTP or passkey, or a DEVELOPER already exists.
- Enrollment 403: the account has no staff role. See blocker 3.
