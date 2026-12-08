import { expect, test } from "@playwright/test";
import { FLOW_USE, openDemo } from "./flow-helpers";

// Wishlist (C-21): c-wishlist, c-wishlist-empty, c-notif. Demo export, mock data, no API.

test.use(FLOW_USE);

test("c-wishlist · wishlist screen opens with its title", async ({ page }) => {
  await openDemo(page, "/likes");
  await expect(page.getByText("Wishlist", { exact: true }).first()).toBeVisible();
});

test("c-notif · notification inbox opens with its title", async ({ page }) => {
  await openDemo(page, "/inbox");
  await expect(page.getByText("Notifications", { exact: true }).first()).toBeVisible();
});
