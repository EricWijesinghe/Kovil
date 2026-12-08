import { execFileSync, spawn, type ChildProcess } from "node:child_process";
import { mkdirSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, test, type Page } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";

// Console demo screenshots (VITE_DEMO=1 build with fixtures; no API). Builds in --mode demo, which the
// console's vite config allows and production builds refuse. Runs only under VISUAL_QA=1.

const REPO_ROOT = fileURLToPath(new URL("../../../", import.meta.url));
const OUT_DIR = fileURLToPath(new URL("../../screenshots/", import.meta.url));
const DEMO_DIST = join(tmpdir(), "kovil-console-demo");
const DEMO_PORT = 4174;
const DEMO_URL = `http://127.0.0.1:${DEMO_PORT}`;
const BLOCKING = new Set(["critical", "serious"]);

const ROUTES = ["/", "/review", "/orders", "/payouts", "/ads/campaigns", "/cms/pages", "/flags", "/fraud", "/support", "/trust", "/trust/takedowns", "/media/moderation"];
const SHOTS: Array<{ role: "STAFF" | "ADMIN" | "DEVELOPER"; path: string; viewport: "desktop" | "mobile"; locale: "en" | "ko" }> = [
  ...ROUTES.map((path) => ({ role: "ADMIN" as const, path, viewport: "desktop" as const, locale: "en" as const })),
  { role: "STAFF", path: "/", viewport: "desktop", locale: "ko" },
  { role: "STAFF", path: "/review", viewport: "mobile", locale: "en" },
  { role: "ADMIN", path: "/", viewport: "mobile", locale: "ko" },
  { role: "DEVELOPER", path: "/flags", viewport: "desktop", locale: "en" },
  { role: "ADMIN", path: "/payouts", viewport: "desktop", locale: "ko" },
  { role: "ADMIN", path: "/fraud", viewport: "desktop", locale: "ko" },
  { role: "ADMIN", path: "/trust", viewport: "mobile", locale: "ko" },
  { role: "ADMIN", path: "/media/moderation", viewport: "mobile", locale: "en" },
];

const VIEWPORTS = {
  mobile: { width: 390, height: 844 },
  desktop: { width: 1440, height: 900 },
} as const;

let server: ChildProcess | undefined;

async function waitForServer(url: string): Promise<void> {
  for (let attempt = 0; attempt < 60; attempt += 1) {
    const ok = await fetch(url).then((r) => r.ok).catch(() => false);
    if (ok) return;
    await new Promise((resolve) => setTimeout(resolve, 1000));
  }
  throw new Error(`demo console did not start at ${url}`);
}

test.beforeAll(async () => {
  test.setTimeout(10 * 60_000);
  mkdirSync(OUT_DIR, { recursive: true });
  const env = { ...process.env, VITE_DEMO: "1", VITE_API_BASE_URL: "http://127.0.0.1:8080" };
  const pnpm = process.platform === "win32" ? "pnpm.cmd" : "pnpm";
  execFileSync(pnpm, ["--filter", "@kovil/console", "exec", "vite", "build", "--mode", "demo", "--outDir", DEMO_DIST, "--emptyOutDir"], {
    cwd: REPO_ROOT,
    env,
    stdio: "inherit",
  });
  server = spawn(pnpm, ["--filter", "@kovil/console", "exec", "vite", "preview", "--outDir", DEMO_DIST, "--host", "127.0.0.1", "--port", String(DEMO_PORT), "--strictPort"], {
    cwd: REPO_ROOT,
    env,
    stdio: "ignore",
  });
  await waitForServer(DEMO_URL);
});

test.afterAll(() => {
  server?.kill();
});

async function shoot(page: Page, name: string): Promise<void> {
  await page.waitForLoadState("networkidle");
  await page.screenshot({ path: `${OUT_DIR}${name}.png`, fullPage: true });
}

for (const shot of SHOTS) {
  test(`demo ${shot.role} ${shot.path} ${shot.viewport} ${shot.locale}`, async ({ browser }) => {
    const context = await browser.newContext({
      viewport: VIEWPORTS[shot.viewport],
      locale: shot.locale === "ko" ? "ko-KR" : "en-US",
      reducedMotion: "reduce",
      colorScheme: "light",
    });
    const page = await context.newPage();
    try {
      const response = await page.goto(`${DEMO_URL}${shot.path}?demo=${shot.role}`);
      expect(response?.status(), "demo console must not 5xx").toBeLessThan(500);
      const name = `demo-${shot.role.toLowerCase()}-${shot.path.replace(/\//g, "-").replace(/^-$/, "home")}-${shot.viewport}-${shot.locale}`;
      await shoot(page, name);
      const results = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag22aa"]).analyze();
      const blocking = results.violations.filter((v) => BLOCKING.has(v.impact ?? ""));
      expect(blocking.map((v) => `${v.id}: ${v.help}`)).toEqual([]);
    } finally {
      await context.close();
    }
  });
}
