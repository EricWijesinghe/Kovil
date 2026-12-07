import type { MetadataRoute } from "next";
import { isProduction } from "@/lib/seo";
import { SITE_URL } from "@/lib/site";

export default function robots(): MetadataRoute.Robots {
  if (!isProduction()) return { rules: [{ userAgent: "*", disallow: "/" }] };
  return {
    rules: [{ userAgent: "*", allow: "/", disallow: ["/cart", "/checkout", "/search"] }],
    sitemap: `${SITE_URL}/sitemap.xml`,
  };
}
