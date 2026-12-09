import type { Metadata } from "next";
import Link from "next/link";
import { copy, type CopyKey } from "@/lib/copy";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";

type Props = { params: Promise<{ locale: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({ locale, path: "/sell", title: t(locale, "w.sell.title"), description: t(locale, "w.sell.body") });
}

const BENEFITS: readonly (readonly [CopyKey, CopyKey])[] = [
  ["sellBenefitReachTitle", "sellBenefitReachBody"],
  ["sellBenefitTrustTitle", "sellBenefitTrustBody"],
  ["sellBenefitPayTitle", "sellBenefitPayBody"],
];

const FEE_KEYS = [
  ["w.sell.feeTitle", "w.sell.feeBody"],
  ["w.sell.payoutTitle", "w.sell.payoutBody"],
] as const;

export default async function SellPage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return (
    <>
      <section className="k-glass k-hero" aria-labelledby="sell-title">
        <div className="k-hero-copy">
          <span className="k-eyebrow">KOVIL · Sell</span>
          <h1 id="sell-title">{t(locale, "w.sell.title")}</h1>
          <p className="k-lead">{t(locale, "w.sell.body")}</p>
          <div className="k-hero-actions">
            <a className="k-cta k-primary" href="#apply">
              {t(locale, "w.sell.applyCta")}
            </a>
          </div>
        </div>
      </section>

      <section className="k-section" aria-label={t(locale, "w.sell.title")}>
        <ul className="k-trust">
          {BENEFITS.map(([title, body]) => (
            <li key={title} className="k-glass k-trust-item">
              <div>
                <strong>{copy(locale, title)}</strong>
                <span>{copy(locale, body)}</span>
              </div>
            </li>
          ))}
        </ul>
      </section>

      <section className="k-section k-grid k-grid-even" aria-label={t(locale, "w.sell.feeTitle")}>
        {FEE_KEYS.map(([title, body]) => (
          <article key={title} className="k-glass k-panel">
            <h2>{t(locale, title)}</h2>
            <p className="k-note">{t(locale, body)}</p>
          </article>
        ))}
      </section>

      <section id="apply" className="k-section k-glass k-seller" aria-labelledby="apply-title">
        <div>
          <h2 id="apply-title">{copy(locale, "sellerTitle")}</h2>
          <p>{copy(locale, "sellerBody")}</p>
        </div>
        <Link href={`/${locale}/sell#apply`} className="k-cta k-primary">
          {t(locale, "w.sell.applyCta")}
        </Link>
        <Link href={`/${locale}/seller`} className="k-cta">
          {t(locale, "seller.home.openCenter")}
        </Link>
      </section>
    </>
  );
}
