// Builds dist/tokens.css (web CSS vars), dist/tokens.js and dist/tokens.d.ts (RN theme) from tokens.json (ADR-030).
// packages/ui/src/tokens.ts re-exports dist, so no hand-mirrored copy exists; scripts/check-tokens.mjs gates drift.
import StyleDictionary from "style-dictionary";
import { themeDts, themeJs } from "./scripts/rn-theme.mjs";

const sd = new StyleDictionary({
  source: ["tokens.json"],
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
        { destination: "tokens.js", format: ({ dictionary }) => themeJs(dictionary) },
        { destination: "tokens.d.ts", format: ({ dictionary }) => themeDts(dictionary) },
      ],
    },
  },
});

await sd.buildAllPlatforms();
