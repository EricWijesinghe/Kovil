// Shapes Style Dictionary tokens into the RN theme the components import (ADR-030).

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

/** Pure: nested theme object keyed by export name. Flat material: no gradients, blur or elevation (guide v1.3 2.4, P3). */
export function themeFrom(dictionary) {
  const t = tree(dictionary);
  return {
    color: t.color,
    radius: t.radius,
    space: t.space,
    font: t.font,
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
