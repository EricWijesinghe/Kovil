# Maestro mobile flows (customer app)

Run against a dev build or simulator; see docs/qa/test-strategy-runbook.md section 4.

    maestro test -e APP_ID=com.kovil.app -e TEST_EMAIL=... -e TEST_PASSWORD=... -e SIZE=M flows/sign-in.yaml
    maestro test -e APP_ID=com.kovil.app -e SIZE=M flows/browse-to-cart.yaml

Selectors are text/accessibility labels from `apps/customer`. Not run in CI PRs (nightly and RC only).
