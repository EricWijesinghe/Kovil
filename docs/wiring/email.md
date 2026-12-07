# Wiring: email slice (V67)

Shared files this slice does not edit. Merge agent or auth owner applies:

1. `backend/kovil-app/src/main/java/com/kovil/auth/internal/SecurityConfig.java` `PUBLIC_POST_ROUTES`: add `"/v1/notify/unsubscribe"` and `"/v1/notify/ses/events"`. Without this, mail-client one-click POSTs get 401.
2. Env / config (`kovil.notify.email.*`):
   - `public-base-url` (required in prod; absolute https origin). Marketing mail fails closed without it.
   - `sns-token` (required in prod; shared secret in the SNS HTTPS subscription URL `?token=`). Blank rejects all events.
   - `configuration-set` (SES configuration set with SNS event destination for Bounce and Complaint).
   - `provider=ses` already selects the gateway; `from` unchanged.
3. SNS topic subscription: confirm via `SubscriptionConfirmation` (handled automatically; host must match `sns.<region>.amazonaws.com`).
4. Error code `UNSUBSCRIBE_TOKEN_INVALID` (400) is new; openapi `ErrorCode` enum needs it if enumerated.
5. Permission `notify:template:preview` seeded in V67 for ADMIN and STAFF.
6. Console: preview page (if any) calls `GET /v1/admin/notify/email-templates/{key}/preview`; render `html` only in a sandboxed iframe.

Not wired: signup OTP still uses `SesOtpMailer` plain ko text (`OtpSender` carries no locale). Switch to `EmailTemplateKey.SIGNUP_OTP` once the OTP port takes a locale.
