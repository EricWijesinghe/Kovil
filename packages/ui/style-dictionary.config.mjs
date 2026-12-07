// Builds dist/tokens.css (web CSS vars), dist/tokens.js and dist/tokens.d.ts (RN theme) from tokens.json (ADR-030).
// packages/ui/src/tokens.ts re-exports dist, so no hand-mirrored copy exists; scripts/check-tokens.mjs gates drift.
import { readFileSync } from "node:fs";
import StyleDictionary from "style-dictionary";
import { flattenDtcg, themeDts, themeJs } from "./scripts/rn-theme.mjs";

const rnDictionary = flattenDtcg(JSON.parse(readFileSync(new URL("./tokens.json", import.meta.url), "utf8")));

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
