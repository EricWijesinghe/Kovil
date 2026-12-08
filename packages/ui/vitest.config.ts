import { defineConfig } from "vitest/config";

export default defineConfig({
  // Automatic JSX runtime: render tests import component modules with no React import in scope.
  esbuild: { jsx: "automatic" },
  test: { include: ["src/**/*.test.ts"], environment: "node" },
});
