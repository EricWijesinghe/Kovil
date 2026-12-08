/** Glass material weights. thin = lightest veil, thick = most opaque, closest to a solid card. */
export type GlassMaterial = "thin" | "regular" | "thick";

/**
 * Stacking for Glass. Decorative blur and sheen sit at `back`; children sit in a positioned `content` layer above
 * them. Web paints positioned (absolute) layers over non-positioned siblings regardless of DOM order, which is
 * why unpositioned icons and text were hidden under the blur.
 */
export const GLASS_LAYER = { back: 0, content: 1 } as const;

const CONTENT_LAYOUT = new Set(["flexDirection", "alignItems", "justifyContent", "flexWrap", "gap", "rowGap", "columnGap"]);

/** Splits a flattened style: layout (padding, flex, gap) moves to the content layer, paint and size stay on the surface. */
export function splitGlassStyle<T extends object>(flat: T): { surface: Partial<T>; content: Partial<T> } {
  const surface: Record<string, unknown> = {};
  const content: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(flat)) {
    const isLayout = key.startsWith("padding") || CONTENT_LAYOUT.has(key);
    (isLayout ? content : surface)[key] = value;
  }
  return { surface: surface as Partial<T>, content: content as Partial<T> };
}

/** Solid fallback for Reduce Transparency when no tint is given: opaque white. */
export const SOLID_GLASS = "#FFFFFF";

/** Max-transparency frost (ADR-030 rev.5): 22-44 % white. Edge highlights and the rim carry the glass, not fill. */
const FILL: Record<GlassMaterial, string> = {
  thin: "rgba(255,255,255,0.22)",
  regular: "rgba(255,255,255,0.32)",
  thick: "rgba(255,255,255,0.44)",
};

/** Blur strength multiplier on web / Android backdrop blur. */
const BLUR_SCALE: Record<GlassMaterial, number> = { thin: 0.6, regular: 1, thick: 1.25 };

/** Alpha byte appended to a #RRGGBB tint (about 8%, 12%, 18% opacity; rev.5 max transparency). */
const TINT_ALPHA: Record<GlassMaterial, string> = { thin: "14", regular: "1F", thick: "2E" };

const HEX_RGB = /^#[0-9a-f]{6}$/i;

/**
 * Resolves the material. Legacy `strong` maps to thick so existing call sites keep their look:
 * default -> regular, strong -> thick.
 */
export function materialFor(material: GlassMaterial | undefined, strong: boolean | undefined): GlassMaterial {
  return material ?? (strong ? "thick" : "regular");
}

/** iOS 26 liquid glass variant. Thick uses the heavier "regular" style; thin and regular keep the "clear" style. */
export function liquidStyleFor(material: GlassMaterial): "clear" | "regular" {
  return material === "thick" ? "regular" : "clear";
}

/** Blur intensity for the web/Android fallback, scaled per material. */
export function blurIntensity(base: number, material: GlassMaterial): number {
  return Math.round(base * BLUR_SCALE[material]);
}

/** Reduce Transparency removes the blur entirely: the solid tier paints opaque, so no backdrop is sampled. */
export function effectiveBlur(base: number, material: GlassMaterial, reduceTransparency: boolean): number {
  return reduceTransparency ? 0 : blurIntensity(base, material);
}

/**
 * Background for the translucent path. A tint is a #RRGGBB hue laid under the material at a
 * material-dependent alpha. Throws on malformed tints: they are developer input, fail loudly.
 */
export function glassFill(material: GlassMaterial, tint?: string): string {
  if (tint === undefined) return FILL[material];
  if (!HEX_RGB.test(tint)) throw new TypeError(`Glass tint must be #RRGGBB, got "${tint}"`);
  return `${tint}${TINT_ALPHA[material]}`;
}

/**
 * Background for the Reduce Transparency solid path. Tints become opaque so the hue survives;
 * callers must keep text on a tint at >= 4.5:1 (WCAG 2.2 AA).
 */
export function solidFill(tint?: string): string {
  if (tint === undefined) return SOLID_GLASS;
  if (!HEX_RGB.test(tint)) throw new TypeError(`Glass tint must be #RRGGBB, got "${tint}"`);
  return tint;
}

/** Render path for Glass: solid under Reduce Transparency, else liquid glass when the platform has it, else blur. */
export type GlassTier = "liquid" | "blur" | "solid";

export function glassTier(reduceTransparency: boolean, liquidAvailable: boolean): GlassTier {
  if (reduceTransparency) return "solid";
  return liquidAvailable ? "liquid" : "blur";
}
