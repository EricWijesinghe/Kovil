import type { MetadataRoute } from "next";
import { SITE_NAME } from "@/lib/site";

// Installable shell (C-01): standalone window at the storefront root. Colours are the ink and white neutrals (ADR-030).
export default function manifest(): MetadataRoute.Manifest {
  return {
    name: SITE_NAME,
    short_name: SITE_NAME,
    description: "Shop Korean fashion from home, with translated product pages and chat.",
    start_url: "/",
    scope: "/",
    display: "standalone",
    background_color: "#FFFFFF",
    theme_color: "#111111",
    icons: [{ src: "/icon.svg", sizes: "any", type: "image/svg+xml" }],
  };
}
