import base from "@kovil/config/eslint";

// Build/check scripts run under Node; give them the Node globals the shared preset omits.
export default [
  ...base,
  { files: ["scripts/**/*.mjs"], languageOptions: { globals: { process: "readonly", console: "readonly", URL: "readonly" } } },
];
