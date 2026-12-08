import base from "@kovil/config/eslint";
import logicalStyles from "@kovil/config/eslint-logical-styles";

// Build/check scripts run under Node; give them the Node globals the shared preset omits.
export default [
  ...base,
  ...logicalStyles,
  { files: ["**/*.mjs"], languageOptions: { globals: { process: "readonly", console: "readonly", URL: "readonly" } } },
];
