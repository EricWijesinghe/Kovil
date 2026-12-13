import { NextResponse, type NextRequest } from "next/server";
import { appHandoffUrl } from "./lib/appHandoff";
import { isLocale, negotiateLocale } from "./lib/locales";
import { APP_URL } from "./lib/site";

export function middleware(req: NextRequest): NextResponse {
  const { pathname } = req.nextUrl;
  const first = pathname.split("/")[1] ?? "";
  // Shared product links: people continue in the app PWA (buy, cart, sign-up); preview bots get this page's OG tags.
  const handoff = appHandoffUrl(APP_URL, pathname, req.nextUrl.search, req.headers.get("user-agent"));
  if (handoff) {
    const res = NextResponse.redirect(handoff, 302);
    res.headers.set("Vary", "User-Agent");
    res.headers.set("Cache-Control", "private, no-store");
    return res;
  }
  if (isLocale(first)) return NextResponse.next();

  const locale = negotiateLocale(req.headers.get("accept-language"));
  const url = req.nextUrl.clone();
  url.pathname = pathname === "/" ? `/${locale}` : `/${locale}${pathname}`;
  const res = NextResponse.redirect(url, 307);
  res.headers.set("Vary", "Accept-Language");
  return res;
}

export const config = {
  matcher: ["/((?!_next/|\.well-known/|sitemap|robots\.txt|favicon\.ico|.*\..*).*)"],
};
