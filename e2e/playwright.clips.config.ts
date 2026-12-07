import { defineConfig } from "@playwright/test";

// Transition clips (tests/clips): one worker, slow human-paced journeys, no retries (a retry would
// record a second take). Motion is ON here on purpose; the main config forces reducedMotion.
export default defineConfig({
  testDir: "./tests/clips",
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 240_000,
  reporter: "list",
  use: {
    trace: "off",
    screenshot: "off",
    video: "off",
  },
  projects: [{ name: "clips", use: { browserName: "chromium" } }],
});
