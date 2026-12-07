import type { Locator, Page } from "@playwright/test";

// Human-paced input for recorded journeys: eased pointer paths, dwell times, slow drags.
// Clips are for people to watch, so every gesture is slower than a test would need.

const GLIDE_STEPS = 40;
const GLIDE_STEP_MS = 14;
const DWELL_MS = 350;
const PRESS_MS = 90;
const DRAG_STEPS = 30;
const DRAG_STEP_MS = 16;
const FALLBACK_VIEWPORT = { width: 1280, height: 800 };
const SHEET_GRAB_OFFSET_PX = 24;

const pointer = new WeakMap<Page, { x: number; y: number }>();

/** Cubic ease-in-out, so pointer paths accelerate out and settle in. */
export function easeInOut(t: number): number {
  return t < 0.5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2;
}

/** Cubic ease-out for drag distance (the sheet follows the finger and decelerates). */
function easeOut(t: number): number {
  return 1 - (1 - t) ** 3;
}

export async function pause(page: Page, ms: number = DWELL_MS): Promise<void> {
  await page.waitForTimeout(ms);
}

/** Moves the pointer along an eased path from its last known position. */
export async function glideTo(page: Page, x: number, y: number): Promise<void> {
  const size = page.viewportSize() ?? FALLBACK_VIEWPORT;
  const from = pointer.get(page) ?? { x: size.width / 2, y: size.height / 2 };
  for (let i = 1; i <= GLIDE_STEPS; i += 1) {
    const t = easeInOut(i / GLIDE_STEPS);
    await page.mouse.move(from.x + (x - from.x) * t, from.y + (y - from.y) * t);
    await page.waitForTimeout(GLIDE_STEP_MS);
  }
  pointer.set(page, { x, y });
}

/** Hovers, dwells, then presses and releases on the centre of a visible element. */
export async function tapSlowly(page: Page, target: Locator): Promise<void> {
  const element = target.first();
  await element.waitFor({ state: "visible", timeout: 15_000 });
  await element.scrollIntoViewIfNeeded();
  const box = await element.boundingBox();
  if (!box) throw new Error("tapSlowly: element has no bounding box");
  await glideTo(page, box.x + box.width / 2, box.y + box.height / 2);
  await pause(page, DWELL_MS);
  await page.mouse.down();
  await pause(page, PRESS_MS);
  await page.mouse.up();
}

/** Drags the bottom sheet (or the viewport centre when no dialog is open) downwards, then releases. */
export async function dragSheetDown(page: Page, distance: number): Promise<void> {
  const size = page.viewportSize() ?? FALLBACK_VIEWPORT;
  const sheet = page.getByRole("dialog").first();
  const box = (await sheet.count()) ? await sheet.boundingBox() : null;
  const x = size.width / 2;
  const y = box ? box.y + SHEET_GRAB_OFFSET_PX : size.height * 0.6;
  await glideTo(page, x, y);
  await pause(page, DWELL_MS);
  await page.mouse.down();
  for (let i = 1; i <= DRAG_STEPS; i += 1) {
    await page.mouse.move(x, y + distance * easeOut(i / DRAG_STEPS));
    await page.waitForTimeout(DRAG_STEP_MS);
  }
  await pause(page, DWELL_MS);
  await page.mouse.up();
}

/** Scrolls in small wheel notches with dwell, so scroll-reveal animations play on camera. */
export async function scrollSlowly(page: Page, notches: number, pxPerNotch = 120): Promise<void> {
  const size = page.viewportSize() ?? FALLBACK_VIEWPORT;
  await glideTo(page, size.width / 2, size.height / 2);
  for (let i = 0; i < notches; i += 1) {
    await page.mouse.wheel(0, pxPerNotch);
    await pause(page, 260);
  }
}
