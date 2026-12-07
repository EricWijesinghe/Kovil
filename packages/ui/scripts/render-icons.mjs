// Renders the static glass layers to PNG at 1x/2x/3x with resvg. Run: pnpm --filter @kovil/ui render:icons
// `--check` renders to memory and fails when committed files in assets/icons drift from the source below.
import { Resvg } from "@resvg/resvg-js";
import { readFileSync, writeFileSync, mkdirSync, existsSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const OUT = join(dirname(fileURLToPath(import.meta.url)), "..", "assets", "icons");
const SIZE = 56;
const SCALES = [1, 2, 3];

/** Static layers (no animation): the pearl tile and the crystal jelly tile backdrops. */
const LAYERS = {
  "tile-pearl": `<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9FB4F5"/><stop offset="0.5" stop-color="#D9A6E0"/><stop offset="1" stop-color="#F7B9A3"/></linearGradient></defs><rect x="1" y="1" width="54" height="54" rx="16" fill="url(#g)" stroke="#FFFFFF" stroke-opacity="0.9" stroke-width="1.5"/>`,
  "jelly-blue": `<defs><linearGradient id="g" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1F5FBF" stop-opacity="0.7"/><stop offset="1" stop-color="#1F5FBF" stop-opacity="0.3"/></linearGradient></defs><circle cx="28" cy="28" r="26.25" fill="url(#g)" stroke="#FFFFFF" stroke-opacity="0.95" stroke-width="1.5"/>`,
};

function svgFor(body) {
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${SIZE}" height="${SIZE}" viewBox="0 0 ${SIZE} ${SIZE}">${body}</svg>`;
}

/** Pure render: SVG markup at a scale to PNG bytes. */
export function renderPng(body, scale) {
  const resvg = new Resvg(svgFor(body), { fitTo: { mode: "width", value: SIZE * scale } });
  return resvg.render().asPng();
}

function main() {
  const check = process.argv.includes("--check");
  let drift = 0;
  mkdirSync(OUT, { recursive: true });
  for (const [name, body] of Object.entries(LAYERS)) {
    for (const scale of SCALES) {
      const file = join(OUT, `${name}@${scale}x.png`);
      const bytes = renderPng(body, scale);
      if (check) {
        if (!existsSync(file) || !readFileSync(file).equals(bytes)) {
          console.error(`drift: ${file}`);
          drift += 1;
        }
      } else {
        writeFileSync(file, bytes);
        console.log(`wrote ${file} (${bytes.length} bytes)`);
      }
    }
  }
  if (drift > 0) process.exit(1);
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();
