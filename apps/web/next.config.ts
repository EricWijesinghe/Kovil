import type { NextConfig } from "next";
import { contentSecurityPolicy, securityHeaders } from "./config/security";

const env = {
  api: process.env.NEXT_PUBLIC_API_BASE_URL ?? "",
  ads: process.env.NEXT_PUBLIC_ADS_ORIGIN ?? "",
  media: process.env.NEXT_PUBLIC_MEDIA_ORIGIN ?? "",
};

const mediaHost = env.media ? new URL(env.media).hostname : null;

const nextConfig: NextConfig = {
  poweredByHeader: false,
  images: {
    formats: ["image/avif", "image/webp"],
    remotePatterns: mediaHost ? [{ protocol: "https", hostname: mediaHost }] : [],
  },
  async headers() {
    const csp = contentSecurityPolicy(env, process.env.NODE_ENV === "development");
    return [
      { source: "/:path*", headers: securityHeaders(csp) },
      {
        source: "/.well-known/apple-app-site-association",
        headers: [{ key: "Content-Type", value: "application/json" }],
      },
    ];
  },
};

export default nextConfig;
