import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";
import { VitePWA } from "vite-plugin-pwa";
import { defineConfig } from "vitest/config";
import { SERVICE_WORKER } from "./src/pwa/serviceWorker";

export default defineConfig(() => {
  const base = "/";
  return {
    base,
    plugins: [
      react(),
      tailwindcss(),
      // PWA (ADR-012 console is installable). API responses are never cached: only the app shell is.
      VitePWA({
        ...SERVICE_WORKER,
        manifest: {
          name: "KOVIL Console",
          short_name: "KOVIL",
          start_url: base,
          scope: base,
          display: "standalone",
          background_color: "#FFFFFF",
          theme_color: "#FFFFFF",
          icons: [{ src: `${base}icon.svg`, sizes: "any", type: "image/svg+xml", purpose: "any maskable" }],
        },
      }),
    ],
    test: {
      environment: "jsdom",
      globals: true,
      setupFiles: ["./src/test-setup.ts"],
    },
  };
});
