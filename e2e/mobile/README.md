# Maestro mobile flows (customer and Manager apps)

Run against a dev build or simulator; see docs/qa/test-strategy-runbook.md section 4.

    maestro test -e APP_ID=com.kovil.app -e TEST_EMAIL=... -e TEST_PASSWORD=... -e SIZE=M flows/sign-in.yaml
    maestro test -e APP_ID=com.kovil.app -e SIZE=M flows/browse-to-cart.yaml

Selectors are text/accessibility labels from `apps/customer`. Not run in CI PRs (nightly and RC only).

KOVIL Manager (`apps/manager`, staff app): sign-in with a seeded STAFF account, dashboard, queues, sign-out.
`TEST_TOTP` is generated just before the run from the account's TOTP secret; the stg API must serve the Turnstile test site key.

    maestro test -e APP_ID=com.kovilstyle.manager -e TEST_EMAIL=... -e TEST_TOTP=$(oathtool --totp -b "$STAFF_TOTP_SECRET") flows/manager-smoke.yaml

Its selectors are `testID`s; `apps/manager/src/smokeFlow.test.ts` fails PR CI when one no longer exists.
