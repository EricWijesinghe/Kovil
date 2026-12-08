import { defineConfig, devices } from "@playwright/test";

// Base URLs come from env so CI can point at built, locally served apps (see e2e.yml).
const CONSOLE_URL = process.env.CONSOLE_BASE_URL ?? "http://localhost:4173";
const WEB_URL = process.env.WEB_BASE_URL ?? "http://localhost:3000";
const CUSTOMER_URL = process.env.CUSTOMER_BASE_URL ?? "http://127.0.0.1:8081";

export default defineConfig({
  testDir: "./tests",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: process.env.CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
    // Reduce motion for deterministic screenshots and a11y checks (docs/06 22.6).
    reducedMotion: "reduce",
  },
  projects: [
    {
      name: "console-chromium",
      testDir: "./tests/console",
      use: { ...devices["Desktop Chrome"], baseURL: CONSOLE_URL },
    },
    {
      name: "web-chromium",
      testDir: "./tests/web",
      use: { ...devices["Desktop Chrome"], baseURL: WEB_URL },
    },
    {
      name: "web-mobile-chromium",
      testDir: "./tests/web",
      use: { ...devices["Pixel 7"], baseURL: WEB_URL },
    },
    {
      name: "sandbox",
      testDir: "./tests/sandbox",
      use: { ...devices["Desktop Chrome"], baseURL: WEB_URL },
    },
    // Representative flows 1-14 (docs/design/company/flows.md): PR playwright job serves the customer demo export and sets FLOWS_E2E.
    // Flow 13 step 1 overrides baseURL to CONSOLE_BASE_URL inside its spec.
    ...(process.env.FLOWS_E2E
      ? [{ name: "flows", testDir: "./tests/flows", use: { ...devices["Desktop Chrome"], baseURL: CUSTOMER_URL } }]
      : []),
    // Visual QA screenshots: opt-in so PR and nightly runs stay unchanged (see e2e.yml `visual` job).
    ...(process.env.VISUAL_QA
      ? [{ name: "visual", testDir: "./tests/visual", use: { ...devices["Desktop Chrome"] } }]
      : []),
  ],
});
