import type { Metadata } from "next";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";

type Props = { params: Promise<{ locale: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({ locale, path: "/sell", title: t(locale, "w.sell.title"), description: t(locale, "w.sell.body") });
}

const SECTIONS = [
  ["w.sell.feeTitle", "w.sell.feeBody"],
  ["w.sell.payoutTitle", "w.sell.payoutBody"],
] as const;

export default async function SellPage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return (
    <>
      <h1>{t(locale, "w.sell.title")}</h1>
      <p>{t(locale, "w.sell.body")}</p>
      {SECTIONS.map(([title, body]) => (
        <section key={title} className="k-glass k-panel">
          <h2>{t(locale, title)}</h2>
          <p>{t(locale, body)}</p>
        </section>
      ))}
      <div id="apply">
        <a className="k-cta k-primary" href={`/${locale}/sell#apply`}>
          {t(locale, "w.sell.applyCta")}
        </a>
      </div>
    </>
  );
}
