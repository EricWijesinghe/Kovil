import { mkdirSync, rmSync } from "node:fs";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import type { Browser, BrowserContext, Page } from "@playwright/test";

// Records one journey at one viewport into <OUT>/<name>-<viewport>.webm (converted later by convert-clips.sh).

export const OUT_DIR = process.env.CLIPS_OUT ?? fileURLToPath(new URL("../../clips-out/", import.meta.url));

export const VIEWPORTS = {
  desktop: { width: 1280, height: 800, isMobile: false },
  mobile: { width: 390, height: 844, isMobile: true },
} as const;

export type ViewportName = keyof typeof VIEWPORTS;

export interface Recorded {
  context: BrowserContext;
  page: Page;
}

export async function openRecording(browser: Browser, name: string, viewport: ViewportName, locale = "en-US"): Promise<Recorded> {
  const size = VIEWPORTS[viewport];
  const rawDir = join(OUT_DIR, "raw", `${name}-${viewport}`);
  rmSync(rawDir, { recursive: true, force: true });
  mkdirSync(rawDir, { recursive: true });
  const context = await browser.newContext({
    viewport: { width: size.width, height: size.height },
    isMobile: size.isMobile,
    deviceScaleFactor: 2,
    locale,
    colorScheme: "light",
    reducedMotion: "no-preference",
    recordVideo: { dir: rawDir, size: { width: size.width, height: size.height } },
  });
  return { context, page: await context.newPage() };
}

/** Closes the context (finalises the video) and copies the .webm to OUT_DIR under a stable name. */
export async function closeRecording(recorded: Recorded, name: string, viewport: ViewportName): Promise<void> {
  const video = recorded.page.video();
  await recorded.context.close();
  mkdirSync(OUT_DIR, { recursive: true });
  if (video) await video.saveAs(join(OUT_DIR, `${name}-${viewport}.webm`));
}
