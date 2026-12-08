// Shapes Style Dictionary tokens into the RN theme the components import (ADR-030).
// Arrays (aurora, blobs, gradient stops) are rebuilt from named tokens so tokens.json stays flat (rev.4 watery aurora).

/**
 * Flattens the DTCG source to {path, value} with `{a.b}` references resolved. The RN theme reads the
 * source rather than Style Dictionary's js-transformed tokens, which came out undefined for colors.
 */
export function flattenDtcg(source) {
  const flat = [];
  (function walk(node, path) {
    if (node && typeof node === "object" && "$value" in node) {
      flat.push({ path, value: node.$value });
      return;
    }
    for (const [key, child] of Object.entries(node)) if (!key.startsWith("$")) walk(child, [...path, key]);
  })(source, []);
  const byPath = new Map(flat.map((t) => [t.path.join("."), t]));
  const resolve = (value, depth = 0) => {
    const ref = typeof value === "string" ? /^\{([^}]+)\}$/.exec(value) : null;
    if (!ref) return value;
    const target = byPath.get(ref[1]);
    if (!target || depth > 8) throw new Error(`unresolved token reference ${value}`);
    return resolve(target.value, depth + 1);
  };
  return { allTokens: flat.map((t) => ({ path: t.path, value: resolve(t.value) })) };
}

function tree(dictionary) {
  const out = {};
  for (const token of dictionary.allTokens) {
    let node = out;
    for (const key of token.path.slice(0, -1)) node = node[key] ??= {};
    node[token.path.at(-1)] = token.value;
  }
  return out;
}

/** Pure: nested theme object keyed by export name. */
export function themeFrom(dictionary) {
  const t = tree(dictionary);
  const { blob, aurora, ...color } = t.color;
  const { sheen, tile1, tile2, tile3, tile4, tile5 } = t.gradient;
  return {
    color: {
      ...color,
      aurora: [aurora.start, aurora.mid1, aurora.mid2, aurora.end],
      blobs: [blob.sky, blob.periwinkle, blob.mint, blob.sun],
    },
    gradient: {
      cta: [color.saffron, color.saffronDeep],
      sheen: [sheen.top, sheen.mid, sheen.end],
      tiles: [tile1, tile2, tile3, tile4, tile5].map(({ start, end }) => [start, end]),
    },
    radius: t.radius,
    space: t.space,
    font: t.font,
    blur: t.blur,
    elevation: t.elevation,
  };
}

/** Emits dist/tokens.js (ESM constants). */
export function themeJs(dictionary) {
  return Object.entries(themeFrom(dictionary))
    .map(([name, value]) => `export const ${name} = ${JSON.stringify(value, null, 2)};\n`)
    .join("\n");
}

const typeOf = (v) => {
  if (Array.isArray(v)) return `readonly [${v.map(typeOf).join(", ")}]`;
  if (v !== null && typeof v === "object") return `{ ${Object.entries(v).map(([k, x]) => `readonly ${k}: ${typeOf(x)}`).join("; ")} }`;
  return typeof v === "string" ? "string" : "number";
};

/** Emits dist/tokens.d.ts so tsc sees the same shape as the JS. */
export function themeDts(dictionary) {
  return Object.entries(themeFrom(dictionary))
    .map(([name, value]) => `export declare const ${name}: ${typeOf(value)};\n`)
    .join("");
}
