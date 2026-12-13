import { expect, test } from "@playwright/test";
import { FLOW_USE, openSignedIn } from "./flow-helpers";

// Wishlist (C-21): c-wishlist, c-wishlist-empty, c-notif. Signed in; likes from fixtures/api/v1/me/likes.

test.use(FLOW_USE);

test("c-wishlist · wishlist screen opens with its title", async ({ page }) => {
  await openSignedIn(page, "/likes");
  await expect(page.getByText("Wishlist", { exact: true }).first()).toBeVisible();
});

test("c-wishlist · count and on-sale header, sale price and sold-out card", async ({ page }) => {
  await openSignedIn(page, "/likes");
  await expect(page.getByText("3 items", { exact: true })).toBeVisible();
  await expect(page.getByText("1 on sale now", { exact: true })).toBeVisible();
  await expect(page.getByText("Sold out", { exact: true }).first()).toBeVisible();
});

test("c-my · profile shows the wishlist counter", async ({ page }) => {
  await openSignedIn(page, "/profile");
  // First "Wishlist" button is the counter tile (count from fixtures/api/v1/me/likes/count); the second is the menu row.
  await expect(page.getByRole("button", { name: "Wishlist", exact: true }).first()).toContainText("3");
});

test("c-notif · notification inbox opens with its title", async ({ page }) => {
  await openSignedIn(page, "/inbox");
  await expect(page.getByText("Notifications", { exact: true }).first()).toBeVisible();
});
