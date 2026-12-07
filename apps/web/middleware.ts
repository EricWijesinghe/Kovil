import { NextResponse, type NextRequest } from "next/server";
import { isLocale, negotiateLocale } from "./lib/locales";

export function middleware(req: NextRequest): NextResponse {
  const { pathname } = req.nextUrl;
  const first = pathname.split("/")[1] ?? "";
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
