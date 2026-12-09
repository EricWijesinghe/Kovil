// Builds dist/tokens.css (web CSS vars), dist/tokens.js and dist/tokens.d.ts (RN theme) from tokens.json (ADR-030).
// packages/ui/src/tokens.ts re-exports dist, so no hand-mirrored copy exists; scripts/check-tokens.mjs gates drift.
import { appendFileSync, readFileSync } from "node:fs";
import StyleDictionary from "style-dictionary";
import { flattenDtcg, themeDts, themeJs } from "./scripts/rn-theme.mjs";

const rnDictionary = flattenDtcg(JSON.parse(readFileSync(new URL("./tokens.json", import.meta.url), "utf8")));

// Short console names (apps/console/src/index.css) whose DTCG groups collide with color.action/urgency/trust/brand.
const CSS_ALIASES = {
  canvas: "color.light.bg",
  dim: "color.light.textDim",
  faint: "color.textFaint",
  action: "color.light.action.bg",
  urgency: "color.light.urgency.bg",
  trust: "color.light.trust.bg",
  brand: "color.light.brand.bg",
};
// Same colour as the console literal; check-tokens compares values textually, so keep this syntax.
const CSS_HAIRLINE = "#eeeeee";
// Console-only sidebar (prototype v1.3 .a .side: #1F1F1F, items #bbb, active #ffffff1f) and ADMIN chip (.adm #F04438, darkened to #D92D20 for WCAG AA text contrast 4.83:1).
// Literals like the hairline: check-tokens compares textually.
const CSS_CONSOLE = {
  "console-side": "#1f1f1f",
  "console-side-text": "#bbbbbb",
  "console-side-muted": "#888888",
  "console-side-line": "#333333",
  "console-side-hover": "#ffffff12",
  "console-side-active": "#ffffff1f",
  "admin-chip": "#d92d20",
};

/** Resolved-value :root block appended to tokens.css; throws on a missing path so the build fails closed. */
function cssAliasBlock(dictionary) {
  const byPath = new Map(dictionary.allTokens.map((t) => [t.path.join("."), t.value]));
  const lines = Object.entries(CSS_ALIASES).map(([name, path]) => {
    if (!byPath.has(path)) throw new Error(`css alias --color-${name} targets missing token ${path}`);
    return `  --color-${name}: ${byPath.get(path)};`;
  });
  const consoleLines = Object.entries(CSS_CONSOLE).map(([name, value]) => `  --color-${name}: ${value};`);
  return `:root {\n  --color-hairline: ${CSS_HAIRLINE};\n${[...lines, ...consoleLines].join("\n")}\n}\n`;
}

const sd = new StyleDictionary({
  source: ["tokens.json"],
  // tokens.json is W3C DTCG ($value); without this SD reads `value`, emits undefined and the d.ts says number.
  usesDtcg: true,
  platforms: {
    css: {
      transformGroup: "css",
      buildPath: "dist/",
      files: [{ destination: "tokens.css", format: "css/variables", options: { outputReferences: true } }],
    },
    rn: {
      transformGroup: "js",
      buildPath: "dist/",
      files: [
        { destination: "tokens.js", format: "kovil/rn-theme-js" },
        { destination: "tokens.d.ts", format: "kovil/rn-theme-dts" },
      ],
    },
  },
});

// Style Dictionary v4 resolves `format` by registered name; inline functions are rejected.
sd.registerFormat({ name: "kovil/rn-theme-js", format: () => themeJs(rnDictionary) });
sd.registerFormat({ name: "kovil/rn-theme-dts", format: () => themeDts(rnDictionary) });

await sd.buildAllPlatforms();
appendFileSync(new URL("./dist/tokens.css", import.meta.url), cssAliasBlock(rnDictionary));
