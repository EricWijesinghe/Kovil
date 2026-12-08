import { expect, test } from "@playwright/test";

// Staff login: email, then the second-factor prompt. Backend calls are mocked so the spec runs without the API.
test.describe("admin login", () => {
  test("signed-out staff reach the email step, then the 2FA prompt", async ({ page }) => {
    await page.route("**/v1/admin/me", (route) => route.fulfill({ status: 401, json: { code: "UNAUTHENTICATED" } }));
    await page.route("**/v1/admin/auth/challenge", (route) =>
      route.fulfill({ status: 200, json: { challengeId: "challenge-1", passkey: null, totpAllowed: true } }),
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
