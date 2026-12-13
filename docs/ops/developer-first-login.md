# DEVELOPER first sign-in (owner runbook)

Scope: granting the single DEVELOPER role to the owner account per ADR-063. Account: `EricWijesinghe@hotmail.com`.

The setup code is a secret. Copy it from `G:/KOVIL-escrow/developer-bootstrap-token.txt` straight into the "Developer setup code" field. Never paste it into chat, tickets, PR text, logs, screenshots, or shell history.

## Status (updated 2026-12-10)

| Piece | State |
|---|---|
| Backend: email-code sign-in, enrollment-only session, grant, Turnstile site key in public config (#759) | Merged |
| Infra: `KOVIL_TURNSTILE_SITE_KEY` in ECS task definitions, prod and stg (#770) | Merged. Task definitions carry it, but the running service must roll onto the new revision. |
| Console: Turnstile widget, email-code step with "Developer setup code" field, TOTP enrollment with QR, sign in again (#758) | Merged |
| Console: ADMIN chip contrast (#771) | Merged |
| Customer app: Turnstile on sign-in calls (#776) | Open, auto-merge on |
| Deploys | Deploy workflows are disabled on purpose. Prod runs the build from before #759 until the owner re-enables deploys and rolls the service. |

Until prod serves a non-null `turnstileSiteKey` from `GET https://api.kovilstyle.com/v1/config/public?audience=customer`, the console blocks every staff sign-in. That is intended: it never bypasses Turnstile.

Whether a DEVELOPER already exists is unknown. Only the database can answer. Query `user_role` for `role = 'DEVELOPER'` (read-only) before starting.

## Prerequisites (owner actions, not done by agents)

1. Re-enable deploys, then deploy `main` to prod so the API includes #759.
2. Roll the prod API service onto the task definition revision that has `KOVIL_TURNSTILE_SITE_KEY`. The deploy action copies the running revision, so this step must be explicit.
3. Check the public config:

   ```bash
   curl -s "https://api.kovilstyle.com/v1/config/public?audience=customer" | python3 -c "import sys,json; print('turnstileSiteKey set:', bool(json.load(sys.stdin).get('turnstileSiteKey')))"
   ```

   Expect `turnstileSiteKey set: True`.

## Steps

Open the console sign-in page on the console origin. Each step that shows the Turnstile widget needs it solved before the request goes out.

### 1. Email code with setup code (enrollment session)

1. On the email step, choose "First sign-in: set up your authenticator" (ko: 처음 로그인: 인증 앱 설정).
2. Enter `EricWijesinghe@hotmail.com`, solve Turnstile, request the code.
3. Open "Developer setup code" (ko: 개발자 설정 코드) and paste the value from the escrow file.
4. Enter the 6-digit email code and submit.

The console receives an enrollment-only session. It lasts 10 minutes, has no refresh token, and works only for authenticator enrollment and logout. No role is granted yet.

### 2. Enroll the authenticator (TOTP)

1. The console shows a QR code. Scan it with an authenticator app, then enter the 6-digit code.
2. Save the recovery codes offline. They are shown once.

### 3. Email code again with setup code (grant)

1. Repeat step 1 with the same email and the setup code still in the field.
2. The server answers with HTTP 403 and the message "DEVELOPER granted". The grant is written to the audit log as `role.bootstrap_granted`.
3. The console shows: "Developer role granted. Sign in again with your authenticator." (ko and en).

The grant happens once. Later attempts do nothing because a DEVELOPER exists.

### 4. Staff sign-in with MFA

1. Enter the email on the console sign-in page and solve Turnstile.
2. Use the passkey, or the TOTP code.
3. Confirm the console shows the Developer / Super User role (ADR-063).

### 5. Close the bootstrap

Remove or rotate the Secrets Manager secret `kovil/prod/bootstrap-developer-token` so no setup code stays valid. Record the date in the owner's ops log. Do not write the value anywhere.

## Staff granted later (STAFF, FINANCE, ADMIN, DEVELOPER)

An account given a console role after the bootstrap has no authenticator yet. On first sign-in:

1. On the console sign-in page choose "First sign-in: set up your authenticator", enter the email, solve Turnstile and request the code. Leave "Developer setup code" empty.
2. Enter the 6-digit email code. If the account is ACTIVE, holds a console role and has no TOTP and no passkey, the console receives the same 10-minute enrollment-only session (audited as `auth.staff_enrollment_session`).
3. Scan the QR code, confirm a 6-digit code, save the recovery codes, then sign in normally with email and the authenticator code.

Any other account (no console role, locked, already enrolled, unknown) gets one generic message, and no account is created. Granting a role means the grantee's inbox is enough to enrol, so grant only to verified addresses and ask the grantee to enrol promptly; the audit log shows each enrollment session.

## If something fails

- "bot check is not configured" in the console: the public config has no site key. Re-check the prerequisites.
- Turnstile failed or missing on request: the widget was not solved or the token expired. Solve it again.
- 403 without the "DEVELOPER granted" message on step 3: the setup code is wrong, the account has no TOTP yet, or a DEVELOPER already exists.
- Enrollment calls return 403: the enrollment session expired (10 minutes). Start again from step 1.
- Customer (Expo) app: sign-in with Turnstile needs #776 and a web deploy of the bridge page. The owner first-login path above uses the console only.
