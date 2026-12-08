import { expect, test } from "@playwright/test";

const REPLY_EN = "Hello! Yes, the black one is restocked on Dec 12.";
const REPLY_KO = "안녕하세요! 블랙은 12월 12일 재입고 예정이에요.";

test.describe("chat list and translated room", () => {
  test("lists seller threads with an unread dot", async ({ page }) => {
    await page.goto("/en/chat");
    await expect(page.getByRole("heading", { name: "Chat" })).toBeVisible();
    await expect(page.getByRole("link", { name: /MIXXO/ })).toBeVisible();
    await expect(page.getByRole("img", { name: "Unread message" })).toBeVisible();
    await expect(page.getByText("Prototype:")).toHaveCount(0);
  });

  test("shows the translated seller reply and toggles to the original", async ({ page }) => {
    await page.goto("/en/chat");
    await page.getByRole("link", { name: /MIXXO/ }).click();
    await expect(page.getByText(REPLY_EN)).toBeVisible();
    await expect(page.getByText(REPLY_KO)).toHaveCount(0);

    await page.getByRole("button", { name: "See original" }).click();
    await expect(page.getByText(REPLY_KO)).toBeVisible();
    await expect(page.getByRole("button", { name: "Hide original" })).toBeVisible();

    await page.getByRole("button", { name: "Hide original" }).click();
    await expect(page.getByText(REPLY_KO)).toHaveCount(0);
  });
});
