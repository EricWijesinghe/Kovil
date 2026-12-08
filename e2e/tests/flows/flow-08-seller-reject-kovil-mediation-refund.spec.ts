import { test } from "@playwright/test";
import { FLOW_USE, fixme } from "./flow-helpers";

// Flow 8 (flows.csv, "Seller rejects → Kovil mediation → refund"). Prototype screens c-claim-rejected, c-claim-admin, a-claim,
// a-force-refund, a-refunds, c-refund-done. None of these screens exist on origin/main, so every step is fixme.
// Bodies are placeholders that state the prototype assertion; replace them with real selectors once the screens land.

test.use(FLOW_USE);

test.describe("Flow 8: seller rejects, Kovil mediation, refund", () => {
  test.fixme(
    "step 1 seller rejected: rejection reason translated, Get help from Kovil below it",
    fixme("customer app has no seller-rejected claim state or 'Get help from Kovil' action"),
    () => {
      // Prototype: c-claim-rejected shows the translated reason and the "Get help from Kovil" button.
    },
  );

  test.fixme(
    "step 2 Kovil admin joins the chat, shown with a black-label bubble",
    fixme("no claim chat in the customer app; no admin-join flow"),
    () => {
      // Prototype: c-claim-admin shows the admin's messages in a black-label bubble.
    },
  );

  test.fixme(
    "step 3 console help-request claim mediation with forced refund action",
    fixme("console has no help-request mediation screen (no claim mediation under apps/console/src/screens)"),
    () => {
      // Prototype: a-claim offers the forced refund action.
    },
  );

  test.fixme(
    "step 4 forced refund request awaiting finance approval",
    fixme("no forced-refund request or finance approval queue in the console"),
    () => {
      // Prototype: a-force-refund submits a refund request pending finance approval.
    },
  );

  test.fixme(
    "step 5 refund history: resend cancellation certificate and approve forced refund",
    fixme("console Returns screen shows refund amounts only; no certificate resend or forced-refund approval"),
    () => {
      // Prototype: a-refunds lists refunds, resends the cancellation certificate and approves forced refunds.
    },
  );

  test.fixme(
    "step 6 refund complete notice with amount",
    fixme("no customer-side refund complete notice for mediated claims"),
    () => {
      // Prototype: c-refund-done shows the refund amount and that reviews and OOTD points are reclaimed.
    },
  );
});
