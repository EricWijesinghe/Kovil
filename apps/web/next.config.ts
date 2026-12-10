import type { NextConfig } from "next";
import { contentSecurityPolicy, securityHeaders } from "./config/security";
import { isProduction } from "./lib/seo";
import { bridgeCsp } from "./lib/turnstileBridge";

const env = {
  api: process.env.NEXT_PUBLIC_API_BASE_URL ?? "",
  media: process.env.NEXT_PUBLIC_MEDIA_ORIGIN ?? "",
};

const mediaHost = env.media ? new URL(env.media).hostname : null;

// Performance budget: a fixed size ladder caps the image variants the optimiser can generate per product.
const nextConfig: NextConfig = {
  poweredByHeader: false,
  images: {
    formats: ["image/avif", "image/webp"],
    deviceSizes: [360, 480, 640, 750, 828, 1080, 1200],
    imageSizes: [96, 128, 256, 384],
    minimumCacheTTL: 86400,
    remotePatterns: mediaHost ? [{ protocol: "https", hostname: mediaHost }] : [],
  },
  async headers() {
    const csp = contentSecurityPolicy(env, process.env.NODE_ENV === "development");
    const nonProd = isProduction() ? [] : [{ source: "/:path*", headers: [{ key: "X-Robots-Tag", value: "noindex, nofollow" }] }];
    return [
      { source: "/:path*", headers: securityHeaders(csp) },
      { source: "/_next/static/:path*", headers: [{ key: "Cache-Control", value: "public, max-age=31536000, immutable" }] },
      ...["/.well-known/apple-app-site-association", "/.well-known/assetlinks.json"].map((source) => ({
        source,
        headers: [{ key: "Content-Type", value: "application/json" }],
      })),
      ...nonProd,
      // Last rule wins: the native-app Turnstile bridge needs Cloudflare script and frame, and is never cached.
      {
        source: "/:locale/turnstile",
        headers: [
          { key: "Content-Security-Policy", value: bridgeCsp(env.api) },
          { key: "Cache-Control", value: "no-store" },
        ],
      },
    ];
  },
};

export default nextConfig;
