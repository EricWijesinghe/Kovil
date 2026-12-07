# sqs-outbox wiring (F11-02)

- ECS env (api + worker, stg/uat/prod): `NOTIFY_EVENTS_QUEUE_URL` = output `notify_events_queue_url` of `infra/terraform/envs/<env>`. Required when `kovil.events.sqs.enabled=true`; startup fails without it.
- IAM: worker task role needs `sqs:SendMessage` on the outbox targets, `sqs:ReceiveMessage`, `sqs:DeleteMessage` on the `kovil-<env>-notify-events` queue. API task role needs nothing (it only writes `event_outbox`).
- Worker task: profiles `worker,<env>` pick up `kovil.events.sqs.worker-enabled=true` (relay and consumer).
- Local: `dev` profile defaults to in-process listeners. Set `KOVIL_EVENTS_SQS_ENABLED=true` plus worker profile to use ElasticMQ (`compose/elasticmq`, queue `kovil-dev-notify-events`). SDK needs dummy AWS credentials locally.
- Ops: `event_outbox.status = 'DLQ'` rows need an alert (no metric yet). SQS DLQ `kovil-<env>-notify-events-dlq` needs a CloudWatch alarm.
