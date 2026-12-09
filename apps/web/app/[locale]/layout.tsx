import type { ReactNode } from "react";
import type { Metadata, Viewport } from "next";
import { LOCALES, textDirection } from "@/lib/locales";
import { localeOrNotFound } from "@/lib/route";
import { tokenCss } from "@/lib/tokens";
import { t } from "@/lib/messages";
import { verificationMeta } from "@/lib/seo";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";
import { SiteHeader } from "@/components/SiteHeader";
import { ConsentBanner } from "@/components/ConsentBanner";
import { BusinessFooter } from "@/components/BusinessFooter";
import { Motion } from "@/components/Motion";
import { AquaBackdrop, WaterFilter } from "@/components/AquaBackdrop";
import { PwaRegister } from "@/components/PwaRegister";
import { AddToHomePrompt } from "@/components/AddToHomePrompt";
import "../globals.css";

// Search-engine verification tokens (Google, Naver, Daum) come from env; absent tokens render nothing.
export const metadata: Metadata = {
  verification: verificationMeta(),
  authors: [{ name: "Eric Wijesinghe <EricWijesinghe@hotmail.com>" }],
  other: { copyright: COPYRIGHT_NOTICE },
};
// Always light (ADR-030 rev.7): white browser chrome and colour-scheme, no dark variant.
export const viewport: Viewport = { themeColor: "#FFFFFF", colorScheme: "light" };

export function generateStaticParams() {
  return LOCALES.map((locale) => ({ locale }));
}

export default async function LocaleLayout({
  children,
  params,
}: {
  children: ReactNode;
  params: Promise<{ locale: string }>;
}) {
  const locale = localeOrNotFound((await params).locale);
  return (
    <html lang={locale} dir={textDirection(locale)}>
      <head>
        {/* Latin is the only font chunk preloaded; Hangul chunks load via unicode-range on demand. */}
        <link rel="preload" href="/fonts/pretendard-latin.woff2" as="font" type="font/woff2" crossOrigin="anonymous" />
        <style dangerouslySetInnerHTML={{ __html: tokenCss }} />
      </head>
      <body>
        <a href="#main" className="k-skip">
          {t(locale, "w.skip")}
        </a>
        <AquaBackdrop />
        <WaterFilter />
        <SiteHeader locale={locale} />
        <ConsentBanner locale={locale} />
        <main id="main">{children}</main>
        <BusinessFooter locale={locale} />
        <Motion />
        <PwaRegister />
        <AddToHomePrompt
          labels={{
            title: t(locale, "pwa.install.title"),
            body: t(locale, "pwa.install.body"),
            close: t(locale, "pwa.openApp.close"),
            install: t(locale, "pwa.install.button"),
            more: t(locale, "pwa.install.more"),
            moreHref: `/${locale}/add-to-home`,
            steps: [t(locale, "pwa.install.step1"), t(locale, "pwa.install.step2"), t(locale, "pwa.install.step3")],
          }}
        />
      </body>
    </html>
  );
}
