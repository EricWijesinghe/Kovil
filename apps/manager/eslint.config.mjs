import base from "@kovil/config/eslint";
import logicalStyles from "@kovil/config/eslint-logical-styles";

// Node-side config files (babel, metro, app.config) need CommonJS/Node globals; app code is TS.
const nodeGlobals = {
  process: "readonly",
  require: "readonly",
  module: "writable",
  __dirname: "readonly",
  console: "readonly",
};

export default [
  ...base,
  ...logicalStyles,
  { ignores: [".expo/**", "dist/**", "web-build/**", "ios/**", "android/**"] },
  { files: ["**/*.{js,cjs,mjs}"], languageOptions: { globals: nodeGlobals } },
  { files: ["**/*.{js,cjs}"], rules: { "@typescript-eslint/no-require-imports": "off" } },
];
