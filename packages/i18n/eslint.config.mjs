import base from "@kovil/config/eslint";

// scripts/ run under Node, so process and console are real globals here.
export default [
  ...base,
  { files: ["**/*.mjs"], languageOptions: { globals: { process: "readonly", console: "readonly" } } },
];
