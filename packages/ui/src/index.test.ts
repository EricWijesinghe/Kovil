import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

const source = readFileSync(new URL("./index.ts", import.meta.url), "utf8");

/** Each glass primitive is re-exported from its own module, so consumers import from "@kovil/ui". */
const PRIMITIVES: [name: string, file: string][] = [
  ["GlassCard", "GlassCard"],
  ["GlassSheet", "GlassSheet"],
  ["GlassTile", "GlassTile"],
  ["Price", "Price"],
  ["Button", "Button"],
  ["Chip", "Chip"],
  ["Badge", "Chip"],
  ["glassFill", "glassMaterial"],
  ["solidFill", "glassMaterial"],
  ["materialFor", "glassMaterial"],
];

describe("packages/ui index exports", () => {
  it.each(PRIMITIVES)("exports %s from ./%s", (name, file) => {
    const pattern = new RegExp(`export \\{[^}]*\\b${name}\\b[^}]*\\} from "\\./${file}"`);
    expect(source).toMatch(pattern);
  });
});
