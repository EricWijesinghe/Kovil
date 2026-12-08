import type { ReactNode } from "react";
import { SellerTabBar } from "@/components/seller-m/SellerTabBar";
import { localeOrNotFound } from "@/lib/route";
import { sellerT } from "@/lib/seller/mobile/i18n";
import "./seller-mobile.css";

type Props = { children: ReactNode; params: Promise<{ locale: string }> };

/** Seller mobile shell: header with the gray Seller chip, content, bottom tabs (phase2 3). Sits inside the locale layout's main. */
export default async function SellerMobileLayout({ children, params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return (
    <div className="k-seller-m">
      <header className="k-seller-m-header">
        <span className="k-seller-wordmark">kovil STYLE</span>
        <span className="k-seller-chip">{sellerT(locale, "seller.chip")}</span>
      </header>
      <div className="k-seller-m-main">{children}</div>
      <SellerTabBar locale={locale} />
    </div>
  );
}
