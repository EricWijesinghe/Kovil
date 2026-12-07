import type { Metadata } from "next";
import Link from "next/link";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { organizationLd, webSiteLd } from "@/lib/jsonld";
import { SITE_NAME, SITE_URL } from "@/lib/site";
import { JsonLd } from "@/components/JsonLd";

type Props = { params: Promise<{ locale: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({ locale, path: "", title: t(locale, "w.home.title"), description: t(locale, "w.home.tagline") });
}

export default async function HomePage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  return (
    <>
      <JsonLd data={organizationLd(SITE_NAME, SITE_URL)} />
      <JsonLd data={webSiteLd(SITE_NAME, SITE_URL, `${SITE_URL}/${locale}/search?q={search_term_string}`)} />
      <section className="k-glass k-panel">
        <h1>{t(locale, "w.home.title")}</h1>
        <p>{t(locale, "w.home.tagline")}</p>
        <Link href={`/${locale}/categories/clothing`} className="k-cta k-primary">
          {t(locale, "w.home.shopClothing")}
        </Link>
      </section>
      <div className="k-grid">
        <section className="k-glass k-panel">
          <h2>{t(locale, "w.home.customerTitle")}</h2>
          <p>{t(locale, "w.home.customerBody")}</p>
        </section>
        <section className="k-glass k-panel">
          <h2>{t(locale, "w.home.sellerTitle")}</h2>
          <p>{t(locale, "w.home.sellerBody")}</p>
          <Link href={`/${locale}/sell`} className="k-cta">
            {t(locale, "w.home.sellCta")}
          </Link>
        </section>
      </div>
    </>
  );
}
