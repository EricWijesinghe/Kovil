# Wiring: SNS signature verification (#175)

- New config: `kovil.notify.email.sns-topic-arn` (env, e.g. `KOVIL_NOTIFY_EMAIL_SNS_TOPIC_ARN`). Blank rejects every SNS message (fail closed). Set to the SES event topic ARN in prod/uat/stg.
- `sns-token` (existing) stays as the second factor on `?token=`.
- Endpoint `POST /v1/notify/ses/events`: header `x-amz-sns-message-type` no longer read; dispatch uses the signed `Type` field.
- No new migration. Replay guard (MessageId, TTL 1h) and cert cache (24h) are in memory, per instance.
- Rejections return 403 `sns message rejected` (generic). Cert download failure returns 502.
- OpenAPI: no contract change (`/v1/notify/ses/events` already documents 200/403).
