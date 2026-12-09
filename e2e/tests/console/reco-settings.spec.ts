import { expect, test, type Route } from "@playwright/test";

// A-24: admin tunes the home feed. Backend calls are mocked so the spec runs without the API.
const SAVED = { preference: 0.4, season: 0.2, recency: 0.2, popularity: 0.2, exploreEvery: 5, newExposureDays: 7 };
const ADMIN = { id: "2", displayName: "Ops", roles: ["ADMIN"], mfaEnrolled: true };

const cors = (route: Route, status: number, json: unknown) =>
  route.fulfill({
    status,
    json,
    headers: {
      "access-control-allow-origin": route.request().headers().origin ?? "*",
      "access-control-allow-credentials": "true",
      "access-control-allow-headers": "content-type",
      "access-control-allow-methods": "GET, PUT, POST, OPTIONS",
    },
  });

test.describe("recommendation settings", () => {
  test("admin sees the preview, edits the exploration ratio and saves the change", async ({ page }) => {
    let current: unknown = SAVED;
    await page.addInitScript(() => localStorage.setItem("kovil.locale.v1", "en"));
    await page.route("**/v1/admin/me", (route) => cors(route, 200, ADMIN));
    await page.route("**/v1/feed/home**", (route) => cors(route, 200, { items: [], nextCursor: null }));
    await page.route("**/v1/admin/reco/weights", (route) => {
      const request = route.request();
      if (request.method() === "OPTIONS") return cors(route, 204, {});
      if (request.method() === "PUT") {
        current = request.postDataJSON();
        return cors(route, 200, current);
      }
      return cors(route, 200, current);
    });

    await page.goto("/reco");
    await expect(page.getByRole("heading", { name: "Recommendation settings" })).toBeVisible({ timeout: 15_000 });
    await expect(page.getByText("Sum: 1.00")).toBeVisible();
    await expect(page.getByRole("button", { name: "Save" })).toBeDisabled();

    await page.getByLabel("Exploration tile").fill("20");
    await expect(page.getByText("exploration ratio must be a whole number from 2 to 20")).toHaveCount(0);
    await page.getByLabel("Exploration tile").fill("3");
    await expect(page.getByRole("button", { name: "Save" })).toBeEnabled();

    await page.getByRole("button", { name: "Save" }).click();
    await expect(page.getByText("Saved")).toBeVisible();
    expect(current).toMatchObject({ exploreEvery: 3, preference: 0.4 });
  });
});
