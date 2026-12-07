import { expect, test } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";

// WCAG 2.2 AA gate: 0 critical/serious axe violations per page (docs/06 22.6).
const PAGES = ["/en", "/en/blog", "/en/news", "/en/sell"];
const BLOCKING = new Set(["critical", "serious"]);

for (const path of PAGES) {
  test(`axe: no critical/serious violations on ${path}`, async ({ page }) => {
    // Reduced motion freezes the hero entrance fade, so axe samples final colours, not a mid-fade blend.
    await page.emulateMedia({ reducedMotion: "reduce" });
    const response = await page.goto(path);
    expect(response?.status()).toBeLessThan(500);
    const results = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag22aa"]).analyze();
    const blocking = results.violations.filter((v) => BLOCKING.has(v.impact ?? ""));
    // Failure output lists each offending element so the contrast pair is visible in CI logs.
    expect(
      blocking.flatMap((v) =>
        v.nodes.map((n) => `${v.id} ${n.target.join(" ")} ${n.failureSummary ?? ""}`.trim()),
      ),
    ).toEqual([]);
  });
}

test("reduce-motion disables running animations (glass fallback regression)", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/en");
  const animated = await page.evaluate(() =>
    Array.from(document.querySelectorAll("*")).filter((el) => {
      const d = getComputedStyle(el).animationDuration;
      return d !== "0s" && d !== "" && parseFloat(d) > 1;
    }).length,
  );
  expect(animated).toBe(0);
});
