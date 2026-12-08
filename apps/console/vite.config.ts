import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";
import { VitePWA } from "vite-plugin-pwa";
import { defineConfig } from "vitest/config";

// Demo mode (VITE_DEMO=1) serves fixtures with no API. It is allowed only in non-production modes, so
// `vite build --mode demo` works and a plain production build fails loudly instead of shipping mock data.
export default defineConfig(({ mode, command }) => {
  const demo = process.env.VITE_DEMO === "1";
  if (demo && command === "build" && mode === "production") {
    throw new Error("VITE_DEMO=1 is not allowed in production builds; use `vite build --mode demo`.");
  }
  // Demo Pages build serves under /Kovil/console/ (KOVIL_DEMO_BASE); unset keeps the root base.
  const base = process.env.KOVIL_DEMO_BASE ?? "/";
  return {
    base,
    define: { __DEMO__: JSON.stringify(demo) },
    plugins: [
      react(),
      tailwindcss(),
      // PWA (ADR-012 console is installable). API responses are never cached: only the app shell is.
      VitePWA({
        registerType: "autoUpdate",
        manifest: {
          name: "KOVIL Console",
          short_name: "KOVIL",
          // Relative to base so the installed app and icon resolve under /Kovil/console/ too.
          start_url: base,
          scope: base,
          display: "standalone",
          background_color: "#FFFFFF",
          theme_color: "#FFFFFF",
          icons: [{ src: `${base}icon.svg`, sizes: "any", type: "image/svg+xml", purpose: "any maskable" }],
        },
        workbox: { navigateFallback: "index.html", globPatterns: ["**/*.{js,css,html,svg}"] },
      }),
    ],
    test: {
      environment: "jsdom",
      globals: true,
      setupFiles: ["./src/test-setup.ts"],
    },
  };
});
