// Rasterizes the outlined icon SVG (outline-logo.py) to the app/web PNGs with Chromium. No fonts involved.
// Usage (repo root): node scripts/brand-assets/rasterize.mjs <outdir>/icon.svg <outdir>
// Then copy: icon.png splash.png favicon.png adaptive-icon.png -> apps/customer/assets; icon-192/512.png -> apps/web/public;
// icon.svg -> apps/{customer,console,seller,web}/public; kovilLogoPaths.ts -> packages/ui/src. Re-pin: scripts/logo-lock --print.
import { createRequire } from "node:module";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../..");
const { chromium } = createRequire(path.join(root, "e2e/package.json"))("@playwright/test");
const [svgPath, outDir] = process.argv.slice(2);
const svg = fs.readFileSync(svgPath, 'utf8');
// [file, canvas px, icon box px, transparent background]
const jobs = [
  ['icon.png', 1024, 1024, false],
  ['splash.png', 1024, 1024, false],
  ['favicon.png', 192, 192, false],
  ['icon-192.png', 192, 192, false],
  ['icon-512.png', 512, 512, false],
  ['icon-check-4x.png', 560, 560, false], // compare with measure-board's icon-board-4x.png
  // Android adaptive foreground: same composition, 140 box -> the 72dp visible area of the 108dp layer (ink stays inside the 66dp safe circle), transparent.
  ['adaptive-icon.png', 1024, Math.round((72 / 108) * 1024), true],
];
await (async () => {
  const b = await chromium.launch();
  for (const [file, canvas, boxPx, transparent] of jobs) {
    const pg = await b.newPage({ viewport: { width: canvas, height: canvas }, deviceScaleFactor: 1 });
    const inner = transparent ? svg.replace(/<rect[^>]*\/>/, '') : svg;
    const off = (canvas - boxPx) / 2;
    await pg.setContent(`<html><body style="margin:0;background:transparent"><div style="position:absolute;left:${off}px;top:${off}px;width:${boxPx}px;height:${boxPx}px">${inner.replace('<svg ', `<svg width="${boxPx}" height="${boxPx}" `)}</div></body></html>`);
    await pg.screenshot({ path: path.join(outDir, file), omitBackground: transparent, clip: { x: 0, y: 0, width: canvas, height: canvas } });
    await pg.close();
  }
  await b.close();
  console.log('rasterized', jobs.map((j) => j[0]).join(' '));
})();
