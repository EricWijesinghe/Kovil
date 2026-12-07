// Shared flat ESLint preset. Workspaces re-export this and add their own ignores.
import js from "@eslint/js";
import tseslint from "typescript-eslint";

export default tseslint.config(
  { ignores: ["**/dist/**", "**/node_modules/**", "**/.turbo/**", "backend/**", "infra/**"] },
  js.configs.recommended,
  tseslint.configs.recommended,
  { rules: { "no-console": "warn", "@typescript-eslint/no-unused-vars": ["error", { argsIgnorePattern: "^_" }] } },
);
