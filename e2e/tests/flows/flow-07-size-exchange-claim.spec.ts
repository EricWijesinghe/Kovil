import { expect, test } from "@playwright/test";
import { FLOW_USE, ORDER_PATH, fixme, openSignedIn, orderAt } from "./flow-helpers";

// Flow 7 (flows.csv, "Size exchange claim (questionnaire → approval → exchange item)"). Prototype screens c-order-delivered,
// c-claim-1..5, c-claim-chat, c-claim-approved, c-exchange-shipped. The app uses a single request form (returns/new), not a
// five-step questionnaire with chat, so steps 2-5 map onto that form and the chat steps are fixme.

test.use(FLOW_USE);

const EXCHANGE_RETURN_PATH = "/returns/01938a00-0000-7000-8000-0000000000e7";

test.describe("Flow 7: size exchange claim", () => {
  // fixme: not on main: getByRole('button', { name: 'Request return or exchange', exact: true }) missing in the customer build
  test.fixme("step 1 delivered order offers Request return or exchange", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
    await expect(page.getByRole("button", { name: "Request return or exchange", exact: true })).toBeVisible();
  });

  test.fixme(
    "step 1 order detail offers Problem with order",
    fixme("prototype entry point 'Problem with order' is not on the app order detail; the entry is 'Request return or exchange'"),
    async ({ page }) => {
      await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
      await expect(page.getByRole("button", { name: "Problem with order" })).toBeVisible();
    },
  );

  // fixme: not on main: getByRole('button', { name: 'Request return or exchange', exact: true }) missing in the customer build
  test.fixme("step 2 request form asks for the request type: return or exchange", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
    await page.getByRole("button", { name: "Request return or exchange", exact: true }).click();
    await expect(page).toHaveURL(/\/returns\/new/);
    await expect(page.getByText("Request return or exchange", { exact: true }).first()).toBeVisible();
    await expect(page.getByText("Request type", { exact: true })).toBeVisible();
    await expect(page.getByText("Return (refund)", { exact: true })).toBeVisible();
    await expect(page.getByText("Exchange", { exact: true }).first()).toBeVisible();
  });

  // fixme: not on main: getByRole('button', { name: 'Request return or exchange', exact: true }) missing in the customer build
  test.fixme("step 3 request form asks for the reason", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
    await page.getByRole("button", { name: "Request return or exchange", exact: true }).click();
    await expect(page.getByText("Reason", { exact: true }).first()).toBeVisible();
  });

  test.fixme(
    "step 4 defect or wrong item requires photos before continuing, red line explains why",
    fixme("photo attachment is disabled ('Attach photos (coming soon)'); required-photo gate not built"),
    async ({ page }) => {
      await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
      await page.getByRole("button", { name: "Request return or exchange", exact: true }).click();
      await page.getByText("Defective", { exact: true }).click();
      await expect(page.getByRole("button", { name: "Submit request", exact: true })).toBeDisabled();
    },
  );

  // fixme: not on main: getByRole('button', { name: 'Request return or exchange', exact: true }) missing in the customer build
  test.fixme("step 5 request form has Send to seller for the desired resolution", async ({ page }) => {
    await openSignedIn(page, ORDER_PATH, orderAt("DELIVERED"));
    await page.getByRole("button", { name: "Request return or exchange", exact: true }).click();
    await expect(page.getByRole("button", { name: "Send to seller", exact: true })).toBeVisible();
  });

  test.fixme(
    "step 6 submitting opens a claim chat with a questionnaire summary card",
    fixme("returns are a form, not a seller chat; no claim chat or summary card exists"),
    async ({ page }) => {
      await openSignedIn(page, "/returns");
      await expect(page.getByText("Claim summary", { exact: true })).toBeVisible();
    },
  );

  test.fixme(
    "step 7 seller approved: return address shown in English on a card",
    fixme("no seller approval state or return-address card in the app"),
    async ({ page }) => {
      await openSignedIn(page, "/returns");
      await expect(page.getByText("Return address", { exact: true })).toBeVisible();
    },
  );

  // Claim fixture: fixtures/api/v1/returns/{id}/GET.json (exchange passed inspection, replacement waybill entered).
  test("step 8 exchange item shipped: shipping card with exchange tracking number", async ({ page }) => {
    await openSignedIn(page, EXCHANGE_RETURN_PATH);
    await expect(page.getByText("Exchange shipped", { exact: true })).toBeVisible();
    await expect(page.getByText("Courier: CJ Logistics", { exact: true })).toBeVisible();
    await expect(page.getByText("Tracking: 689312047710", { exact: true })).toBeVisible();
  });
});
