import { expect, test, type Route } from "@playwright/test";

// The console calls the API on its own origin (ADR-035), so mocked responses echo CORS headers.
const cors = (route: Route, status: number, json: unknown) =>
  route.fulfill({
    status,
    json,
    headers: {
      "access-control-allow-origin": route.request().headers().origin ?? "*",
      "access-control-allow-credentials": "true",
      "access-control-allow-headers": "content-type",
      "access-control-allow-methods": "GET, POST, OPTIONS",
    },
  });

// Staff login: email, then the second-factor prompt. Backend calls are mocked so the spec runs without the API.
test.describe("admin login", () => {
  test("first visit opens in Korean (planner design fix: console defaults to ko)", async ({ page }) => {
    await page.route("**/v1/admin/me", (route) => cors(route, 401, { code: "UNAUTHENTICATED" }));
    await page.goto("/");
    await expect(page.getByRole("heading", { name: "콘솔 로그인" })).toBeVisible({ timeout: 15_000 });
  });

  test("a stored English choice keeps the console in English", async ({ page }) => {
    await page.route("**/v1/admin/me", (route) => cors(route, 401, { code: "UNAUTHENTICATED" }));
    await page.addInitScript(() => localStorage.setItem("kovil.locale.v1", "en"));
    await page.goto("/");
    await expect(page.getByRole("heading", { name: "Sign in to the console" })).toBeVisible({ timeout: 15_000 });
  });

  test("signed-out staff reach the email step, then the 2FA prompt", async ({ page }) => {
    await page.route("**/v1/admin/me", (route) => cors(route, 401, { code: "UNAUTHENTICATED" }));
    await page.addInitScript(() => localStorage.setItem("kovil.locale.v1", "en"));
    // Turnstile: public config carries the site key; the Cloudflare script is stubbed to answer at once.
    await page.route("**/v1/config/public**", (route) =>
      cors(route, 200, { version: 1, settings: { "integrations.turnstile.site_key": "1x00000000000000000000AA" }, flags: {} }),
    );
    await page.route("https://challenges.cloudflare.com/**", (route) =>
      route.fulfill({
        contentType: "text/javascript",
        body: "window.turnstile={render:function(el,o){setTimeout(function(){o.callback('e2e-token')});return 'w'},remove:function(){}};",
      }),
    );
    await page.route("**/v1/admin/auth/challenge", (route) =>
      cors(route, 200, { challengeId: "challenge-1", passkey: null, totpAllowed: true }),
    );

    await page.goto("/");
    // The session query resolves after first paint in the built app; allow it to settle before asserting.
    await expect(page.getByRole("heading", { name: "Sign in to the console" })).toBeVisible({ timeout: 15_000 });

    await page.getByLabel("Staff email").fill("finance@kovil.example");
    await page.getByRole("button", { name: "Continue" }).click();

    await expect(page.getByLabel("6-digit code")).toBeVisible();
    await expect(page.getByRole("button", { name: "Verify" })).toBeDisabled();
  });
});
