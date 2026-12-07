// Builds dist/tokens.css (CSS custom properties for web) and dist/tokens.js (RN theme object) from tokens.json.
import StyleDictionary from "style-dictionary";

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
      files: [{ destination: "tokens.js", format: "javascript/es6" }],
    },
  },
});

await sd.buildAllPlatforms();
