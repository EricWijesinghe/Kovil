// Lays out the KOVIL logo exactly as the company logo board (브랜드/로고_시안.html) does, with the repo's OFL fonts,
// and records each glyph's pen position and baseline. Values below are the board's CSS (logo C):
//   icon (section C, "1. 처음 시안 (블랙 바탕)"): 140x140 #111 box, kovil Poppins 800 40px tracking -1.5px #FF3E8A,
//        STYLE Montserrat 900 11px tracking 5px #FFF, margin-top 4px, padding-left 5px, flex-centred.
//   header (logo C on white): kovil 34px tracking -1.5px #FF3E8A, STYLE 11px tracking 7px #111, margin-top 4px, padding-left 7px.
// Usage (repo root): node scripts/brand-assets/measure-board.mjs <outdir>   -> <outdir>/measure.json
// Needs Chromium for @playwright/test (pnpm -C e2e install-browsers).
import { createRequire } from "node:module";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../..");
const { chromium } = createRequire(path.join(root, "e2e/package.json"))("@playwright/test");
const fontsDir = path.join(root, "apps/customer/assets/fonts");
const outDir = path.resolve(process.argv[2] ?? ".");
const fontUrl = (f) => 'file:///' + path.join(fontsDir, f).replace(/\\/g, '/');
const P = '#FF3E8A';
const B = '<i class="bl"></i>';
// Icon variant 1 ("처음 시안 (블랙 바탕)") and logo C header cell, copied from the board's markup.
const icon = `<div class="ico big" id="icon" style="background:#111;"><span style="text-align:center"><span class="l a" style="color:${P};font-size:40px;display:block">${B}kovil</span><span style="font:900 11px Montserrat,sans-serif;letter-spacing:5px;color:#fff;display:block;margin-top:4px;padding-left:5px">${B}STYLE</span></span></div>`;
const header = `<div class="w" id="hdr"><span style="text-align:center" id="hdrInner"><span class="l a" style="color:${P};display:block">${B}kovil</span><span style="font:900 11px Montserrat,sans-serif;letter-spacing:7px;color:#111;display:block;margin-top:4px;padding-left:7px">${B}STYLE</span></span></div>`;
const html = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
@font-face{font-family:Poppins;font-weight:800;src:url(${fontUrl('Poppins-ExtraBold.ttf')})}
@font-face{font-family:Montserrat;font-weight:900;src:url(${fontUrl('Montserrat-Black.ttf')})}
*{box-sizing:border-box;min-width:0}
body{margin:0;background:#f6f6f7;color:#111;font:16px/1.55 system-ui,sans-serif}
.w{border-radius:14px;display:flex;align-items:center;justify-content:center;min-height:96px;padding:8px;background:#fff;border:1px solid #eee;width:220px}
.ico{width:96px;height:96px;border-radius:22px;display:flex;align-items:center;justify-content:center;background:#111}
.ico.big{width:140px;height:140px;border-radius:32px}
.l{line-height:1;white-space:nowrap}
.a{font:800 34px Poppins,sans-serif;letter-spacing:-1.5px}
.bl{display:inline-block;width:0;height:0;vertical-align:baseline}
</style></head><body>${icon}<div style="height:20px"></div>${header}</body></html>`;
const pagePath = path.join(outDir, 'board-layout.html');
fs.writeFileSync(pagePath, html);
await (async () => {
  const b = await chromium.launch();
  const pg = await b.newPage({ viewport: { width: 400, height: 300 }, deviceScaleFactor: 4 });
  await pg.goto('file:///' + pagePath.replace(/\\/g, '/'));
  await pg.evaluate(() => document.fonts.ready);
  const out = await pg.evaluate(() => {
    const res = {};
    for (const [id, boxId] of [['icon', 'icon'], ['header', 'hdrInner']]) {
      const box = document.getElementById(boxId).getBoundingClientRect();
      const runs = [];
      for (const bl of document.getElementById(id === 'icon' ? 'icon' : 'hdr').querySelectorAll('.bl')) {
        const span = bl.parentElement;
        const cs = getComputedStyle(span);
        const t = bl.nextSibling;
        const baseline = bl.getBoundingClientRect().top;
        const xs = [];
        for (let i = 0; i < t.data.length; i++) {
          const r = document.createRange(); r.setStart(t, i); r.setEnd(t, i + 1);
          xs.push(r.getBoundingClientRect().left);
        }
        runs.push({ text: t.data, font: cs.fontFamily, size: parseFloat(cs.fontSize), color: cs.color, baseline, xs });
      }
      res[id] = { box: { x: box.x, y: box.y, w: box.width, h: box.height }, runs };
    }
    return res;
  });
  fs.writeFileSync(path.join(outDir, 'measure.json'), JSON.stringify(out, null, 1));
  await pg.locator('#icon').screenshot({ path: path.join(outDir, 'icon-board-4x.png') });
  await b.close();
  console.log('measured', path.join(outDir, 'measure.json'));
})();
