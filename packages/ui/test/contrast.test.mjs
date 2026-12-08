// WCAG 2.2 AA gate for colour roles (ADR-030 rev.3, light-first). Every declared text/background pair must clear its minimum.
// Translucent backgrounds are composited over the white base (worst-case backdrop, NFR-A11Y-002).
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { flattenDtcg } from "../scripts/rn-theme.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const { allTokens } = flattenDtcg(JSON.parse(readFileSync(join(root, "tokens.json"), "utf8")));
const byPath = new Map(allTokens.map((t) => [t.path.join("."), t.value]));

const AA_TEXT = 4.5;
const AA_UI = 3;
const BASE = "color.light.bg";

/** Parses #rrggbb or rgba(r,g,b,a) into [r,g,b,a] with 0..255 channels and 0..1 alpha. */
export function parseColor(value) {
  const hex = /^#([0-9a-f]{6})$/i.exec(value);
  if (hex) return [0, 2, 4].map((i) => parseInt(hex[1].slice(i, i + 2), 16)).concat(1);
  const rgba = /^rgba\(([\d.]+),([\d.]+),([\d.]+),([\d.]+)\)$/.exec(value);
  if (rgba) return [Number(rgba[1]), Number(rgba[2]), Number(rgba[3]), Number(rgba[4])];
  throw new Error(`unsupported colour ${value}`);
}

/** Alpha-composites a colour over an opaque backdrop. */
export function over([r, g, b, a], [br, bg, bb]) {
  return [r * a + br * (1 - a), g * a + bg * (1 - a), b * a + bb * (1 - a)];
}

const channel = (v) => {
  const c = v / 255;
  return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
};
export const luminance = ([r, g, b]) => 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);

export function contrast(fgRgb, bgRgb) {
  const [hi, lo] = [luminance(fgRgb), luminance(bgRgb)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
}

// Each pair: foreground token, background token, minimum ratio.
const TEXT = (fg, bgs) => bgs.map((bg) => ({ fg, bg, min: AA_TEXT }));
const UI = (fg, bgs) => bgs.map((bg) => ({ fg, bg, min: AA_UI }));
// Light-first (ADR-030 rev.3): text sits on white, grouped grey, the calm surface, solid glass and frosted glass.
const SURFACES = ["color.light.bg", "color.light.paper", "color.surface.calm.bg", "color.solidGlass", "color.sky.wash", "color.sky.wash2"];
const GLASS = ["color.glass", "color.glassStrong"];

export const PAIRS = [
  ...TEXT("color.text", [...SURFACES, ...GLASS]),
  ...TEXT("color.textDim", [...SURFACES, ...GLASS]),
  ...TEXT("color.textFaint", SURFACES),
  // Filled roles: the label sits on the fill.
  { fg: "color.action.onBg", bg: "color.action.bg", min: AA_TEXT },
  { fg: "color.urgency.onBg", bg: "color.urgency.bg", min: AA_TEXT },
  { fg: "color.savings.onBg", bg: "color.savings.bg", min: AA_TEXT },
  { fg: "color.trust.onBg", bg: "color.trust.bg", min: AA_TEXT },
  { fg: "color.brand.onBg", bg: "color.brand.bg", min: AA_TEXT },
  // Rev.6 pink (#FF3E8A) carries black labels only: black on pink 5.7:1, white on pink 3.3:1 fails.
  { fg: "color.text", bg: "color.brand.bg", min: AA_TEXT },
  { fg: "color.warning.onBg", bg: "color.warning.bg", min: AA_TEXT },
  // Rev.4 sunny sparkle badges: ink label on yellow.
  { fg: "color.sparkle.onBg", bg: "color.sparkle.bg", min: AA_TEXT },
  { fg: "color.sparkle.text", bg: "color.sparkle.bg", min: AA_TEXT },
  // Deal amber fill (rev.4): ink label, never text.
  { fg: "color.ink", bg: "color.saffron", min: AA_TEXT },
  { fg: "color.onDanger", bg: "color.danger", min: AA_TEXT },
  // Coloured text on light surfaces.
  ...TEXT("color.action.text", SURFACES),
  ...TEXT("color.urgency.text", SURFACES),
  ...TEXT("color.savings.text", SURFACES),
  ...TEXT("color.trust.text", SURFACES),
  ...TEXT("color.brand.text", SURFACES),
  ...TEXT("color.warning.text", SURFACES),
  ...TEXT("color.sparkle.text", SURFACES),
  ...TEXT("color.success", SURFACES),
  ...TEXT("color.danger", SURFACES),
  // Light aliases stay gated for apps that still read color.light.*.
  ...TEXT("color.light.text", ["color.light.bg", "color.light.paper", "color.light.calmSurface"]),
  ...TEXT("color.light.textDim", ["color.light.bg", "color.light.paper", "color.light.calmSurface"]),
  { fg: "color.light.action.onBg", bg: "color.light.action.bg", min: AA_TEXT },
  { fg: "color.light.urgency.onBg", bg: "color.light.urgency.bg", min: AA_TEXT },
  { fg: "color.light.savings.onBg", bg: "color.light.savings.bg", min: AA_TEXT },
  { fg: "color.light.trust.onBg", bg: "color.light.trust.bg", min: AA_TEXT },
  { fg: "color.light.brand.onBg", bg: "color.light.brand.bg", min: AA_TEXT },
  ...TEXT("color.light.action.text", ["color.light.bg", "color.light.paper"]),
  ...TEXT("color.light.urgency.text", ["color.light.bg", "color.light.paper"]),
  ...TEXT("color.light.savings.text", ["color.light.bg", "color.light.paper"]),
  ...TEXT("color.light.trust.text", ["color.light.bg", "color.light.paper"]),
  ...TEXT("color.light.brand.text", ["color.light.bg", "color.light.paper"]),
  ...TEXT("color.light.danger.text", ["color.light.bg", "color.light.paper"]),
  ...TEXT("color.light.warning.text", ["color.light.bg", "color.light.paper"]),
  // ADR-030 rev.6 pink and black: black text on the pink wash, pink large text (3:1 only), pink focus ring on white.
  ...TEXT("color.text", ["color.brand.wash", "color.light.bg"]),
  ...UI("color.brand.textLarge", ["color.light.bg"]),
  ...UI("color.brand.bg", ["color.light.bg"]),
  // Non-text: brand focus on the calm surface needs 3:1. Glass hairlines are decorative (not gated).
  ...UI("color.brand.text", ["color.surface.calm.bg"]),
];

/** Contrast of fg over bg, compositing a translucent fg or bg over the white base it sits on. */
function pairRatio({ fg, bg }) {
  const bgValue = byPath.get(bg);
  const fgValue = byPath.get(fg);
  if (bgValue === undefined) throw new Error(`pair references missing token ${bg}`);
  if (fgValue === undefined) throw new Error(`pair references missing token ${fg}`);
  const baseRgb = parseColor(byPath.get(BASE)).slice(0, 3);
  const bgRgb = over(parseColor(bgValue), baseRgb);
  return contrast(over(parseColor(fgValue), bgRgb), bgRgb);
}

test("every declared colour pair meets its WCAG 2.2 AA minimum", () => {
  const failures = PAIRS.flatMap((pair) => {
    const ratio = pairRatio(pair);
    return ratio >= pair.min ? [] : [`${pair.fg} on ${pair.bg}: ${ratio.toFixed(2)} < ${pair.min}`];
  });
  assert.deepEqual(failures, []);
});

test("declared pairs reference tokens that exist", () => {
  for (const { fg, bg } of PAIRS) {
    assert.ok(byPath.has(fg), `missing ${fg}`);
    assert.ok(byPath.has(bg), `missing ${bg}`);
  }
});

test("contrast helper matches WCAG reference values", () => {
  assert.equal(Math.round(contrast([255, 255, 255], [0, 0, 0]) * 100) / 100, 21);
  assert.equal(Math.round(contrast([119, 119, 119], [255, 255, 255]) * 100) / 100, 4.48);
});
