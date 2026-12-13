import { expect, test } from "@playwright/test";
import { FLOW_USE, fixme, openSignedIn, sellerLanguage, sessionAs } from "./flow-helpers";

// Seller story chain: apply (S-01) → approved → product registration (s-reg-1..6, s-reg-done) → order confirm
// → invoice entry (s-invoice) → settlement (s-settle). Signed in as a seller; API answered from fixtures/api.
// Copy is the English pending locale (packages/i18n/locales/pending/seller-reg-wizard-shell.en.json) and
// seller-screen keys from packages/i18n/locales/en.json. Prototype ids: docs/design/company/prototype-screens.md.
// Overlap: PR #424 (invoice gate, xlsx upload) and PR #432 (sold-out cancel) change the invoice and order-list steps;
// those steps stay fixme until both merge.

test.use(FLOW_USE);

// Seller copy below is English; seller mode is Korean by default.
test.beforeEach(({ page }) => sellerLanguage(page, "en"));

const SELLER = sessionAs(["CUSTOMER", "SELLER"]);
const SELLER_APPLY_NO_SCREEN = "seller application form (s-apply) has no route; onboarding/status only shows status";
const APPROVAL_NO_SCREEN = "approval AlimTalk link and seller-terms gate are not built";
const REG_EXTRA_NO_SCREEN = "size conversion, measurement, image translation steps not in the product wizard";
const OVERLAP_424 = "overlaps PR #424 (invoice gate, xlsx upload); enable after merge";
const OVERLAP_432 = "overlaps PR #432 (sold-out cancel on order list); enable after merge";

test.describe("seller story chain: apply → approved → register → confirm → invoice → settle", () => {
  test.fixme(
    "S-01 · application form submits with business name and documents",
    fixme(SELLER_APPLY_NO_SCREEN),
    async ({ page }) => {
      await openSignedIn(page, "/seller/onboarding/status");
      await page.getByLabel("Business name").fill("Sample Seller");
      await page.getByRole("button", { name: "Submit application" }).click();
    },
  );

  test.fixme(
    "approved · first login after agreeing to seller terms lands on today's tasks",
    fixme(APPROVAL_NO_SCREEN),
    async ({ page }) => {
      await page.getByRole("checkbox", { name: "I agree to the seller terms and fee notice" }).check();
      await page.getByRole("button", { name: "Continue" }).click();
    },
  );

  // fixme: not on main: getByRole('heading', { name: 'Dashboard' }) missing in the customer build
  test.fixme("today's tasks (dashboard) renders after approval", async ({ page }) => {
    await openSignedIn(page, "/seller/dashboard", SELLER);
    await page.getByRole("heading", { name: "Dashboard" }).waitFor();
  });

  // fixme: not on main: getByRole('heading', { name: 'Add product' }) missing in the customer build
  test.fixme("s-reg-1 · basic info: product name is saved in Korean with translation hint", async ({ page }) => {
    await openSignedIn(page, "/seller/products/new", SELLER);
    await page.getByRole("heading", { name: "Add product" }).waitFor();
    await page.getByLabel("Product name").fill("샘플 원피스");
    await page.getByText("Saved in Korean. The name and description are translated automatically.").waitFor();
  });

  test.fixme(
    "s-reg-2 · Korean size selection shows US/EU/UK/JP conversion preview",
    fixme(REG_EXTRA_NO_SCREEN),
    async ({ page }) => {
      await page.getByRole("checkbox", { name: "95" }).check();
      await page.getByRole("region", { name: "Size conversion preview" }).waitFor();
    },
  );

  test.fixme(
    "s-reg-3 · measurements required: empty field blocks registration",
    fixme(REG_EXTRA_NO_SCREEN),
    async ({ page }) => {
      await page.getByRole("button", { name: "Submit for review" }).click();
      await page.getByText("Measurement is required").waitFor();
    },
  );

  test.fixme(
    "s-reg-4 · detail image original and translation side by side",
    fixme(REG_EXTRA_NO_SCREEN),
    async ({ page }) => {
      await page.getByRole("region", { name: "Original" }).waitFor();
      await page.getByRole("region", { name: "Translation" }).waitFor();
    },
  );

  test.fixme(
    "s-reg-5 · translation preview lets the seller edit the English product name",
    fixme(REG_EXTRA_NO_SCREEN),
    async ({ page }) => {
      await page.getByRole("textbox", { name: "Product name (English)" }).fill("Sample dress");
    },
  );

  // fixme: not on main: getByLabel('Style') missing in the customer build
  test.fixme("s-reg-6 · display attributes: style is selectable", async ({ page }) => {
    await openSignedIn(page, "/seller/products/new", SELLER);
    await page.getByLabel("Style").selectOption({ label: "Minimal" });
  });

  // fixme: not on main: getByRole('button', { name: 'Submit for review' }) missing in the customer build
  test.fixme("s-reg-done · submitted for review (copy from pending seller-reg-wizard-shell)", async ({ page }) => {
    await openSignedIn(page, "/seller/products/new", SELLER);
    await page.getByRole("button", { name: "Submit for review" }).click();
    await page.getByText("Enter a product name.").waitFor();
    await page.getByLabel("Product name").fill("샘플 원피스");
    await page.getByLabel("Price (KRW)").fill("59000");
    await page.getByRole("button", { name: "Submit for review" }).click();
    await page.getByRole("heading", { name: "Submitted" }).waitFor();
  });

  test.fixme(
    "s-orders · confirming an order moves it to preparing and blocks instant cancel",
    fixme(OVERLAP_432),
    async ({ page }) => {
      await openSignedIn(page, "/seller/orders", SELLER);
      await page.getByRole("row").first().getByRole("button", { name: "Mark preparing" }).click();
    },
  );

  test.fixme(
    "s-invoice · tracking number entry with courier marks the order shipped",
    fixme(OVERLAP_424),
    async ({ page }) => {
      await openSignedIn(page, "/seller/orders", SELLER);
      await page.getByLabel("Tracking number").first().fill("1234567890");
      await page.getByRole("button", { name: "Mark shipped" }).first().click();
    },
  );

  // fixme: not on main: getByRole('heading').first() missing in the customer build
  test.fixme("s-settle · settlement view loads without an error state", async ({ page }) => {
    await openSignedIn(page, "/seller/money/settlement", SELLER);
    await expect(page.getByRole("button", { name: "Try again" })).toHaveCount(0);
    await expect(page.getByRole("heading").first()).toBeVisible();
  });
});
