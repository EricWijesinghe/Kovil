import { expect, test } from "@playwright/test";
import { FLOW_USE, openDemo } from "./flow-helpers";

// Wishlist (C-21): c-wishlist, c-wishlist-empty, c-notif. Demo export, mock data, no API.

test.use(FLOW_USE);

test("c-wishlist · wishlist screen opens with its title", async ({ page }) => {
  await openDemo(page, "/likes");
  await expect(page.getByText("Wishlist", { exact: true }).first()).toBeVisible();
});

test("c-wishlist · count and on-sale header, sale price and sold-out card", async ({ page }) => {
  await openDemo(page, "/likes");
  await expect(page.getByText("3 items", { exact: true })).toBeVisible();
  await expect(page.getByText("1 on sale now", { exact: true })).toBeVisible();
  await expect(page.getByText("Sold out", { exact: true }).first()).toBeVisible();
});

test("c-my · profile shows the wishlist counter", async ({ page }) => {
  await openDemo(page, "/profile");
  await expect(page.getByRole("button", { name: /^Wishlist, 3$/ })).toBeVisible();
});

test("c-notif · notification inbox opens with its title", async ({ page }) => {
  await openDemo(page, "/inbox");
  await expect(page.getByText("Notifications", { exact: true }).first()).toBeVisible();
});
