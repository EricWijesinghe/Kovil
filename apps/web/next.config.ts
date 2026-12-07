import type { NextConfig } from "next";
import { contentSecurityPolicy, securityHeaders } from "./config/security";
import { isProduction } from "./lib/seo";

const env = {
  api: process.env.NEXT_PUBLIC_API_BASE_URL ?? "",
  ads: process.env.NEXT_PUBLIC_ADS_ORIGIN ?? "",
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
    ];
  },
};

export default nextConfig;
