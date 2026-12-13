import { isLocale } from "@/lib/locales";
import { bridgeHeaders, bridgeHtml } from "@/lib/turnstileBridge";

// Native-app bot check (see lib/turnstileBridge). A route handler, so no site layout, consent banner or analytics.
export const dynamic = "force-dynamic";

const apiBase = (): string => process.env.NEXT_PUBLIC_API_BASE_URL ?? "";

export async function GET(_request: Request, { params }: { params: Promise<{ locale: string }> }): Promise<Response> {
  const { locale } = await params;
  if (!isLocale(locale)) return new Response("Not found", { status: 404, headers: { "Cache-Control": "no-store" } });
  return new Response(bridgeHtml(apiBase(), locale), { status: 200, headers: bridgeHeaders(apiBase()) });
}
