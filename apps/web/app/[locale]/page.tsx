import type { CSSProperties } from "react";
import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { getProductList } from "@/lib/api";
import { CategoryArt, type CategoryGlyph } from "@/components/CategoryArt";
import { CATEGORY_LABEL, CATEGORY_SLUGS, type CategorySlug } from "@/lib/categories";

// Glyph per category; knitwear and dresses reuse the tops glyph, sportswear the bottoms glyph.
const CATEGORY_GLYPH: Record<CategorySlug, CategoryGlyph> = {
  tops: "tops",
  bottoms: "bottoms",
  outerwear: "outer",
  dresses: "tops",
  knitwear: "tops",
  sportswear: "bottoms",
};
import { copy } from "@/lib/copy";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { organizationLd, webSiteLd } from "@/lib/jsonld";
import { SITE_NAME, SITE_URL } from "@/lib/site";
import { JsonLd } from "@/components/JsonLd";
import { ProductCard } from "@/components/ProductCard";
import { HeroArt } from "@/components/HeroArt";

type Props = { params: Promise<{ locale: string }> };

const RAIL_SIZE = 8;

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({ locale, path: "", title: t(locale, "w.home.title"), description: t(locale, "w.home.tagline") });
}

export default async function HomePage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const items = (await getProductList())?.items ?? [];
  const newArrivals = items.slice(0, RAIL_SIZE);
  const under10k = items.filter((p) => p.priceKrw < 10000).slice(0, RAIL_SIZE);
  const trending = items.slice(RAIL_SIZE, RAIL_SIZE * 2);
  const collage = items.slice(0, 3);
  const rails = [
    { key: "new", title: copy(locale, "railNew"), href: `/${locale}/products`, list: newArrivals },
    { key: "under", title: copy(locale, "railUnder"), href: `/${locale}/products?max=10000`, list: under10k },
    { key: "trending", title: copy(locale, "railTrending"), href: `/${locale}/products`, list: trending },
  ].filter((r) => r.list.length > 0);
  // Line check, not a dingbat glyph: UI symbols follow the 1.8 px line-icon spec.
  const checkMark = (
    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" focusable="false">
      <path d="M5 12.5l4.2 4.2L19 7" />
    </svg>
  );
  const trust = [
    { mark: checkMark, title: copy(locale, "trustSeller"), body: copy(locale, "trustSellerBody") },
    { mark: "₩", title: copy(locale, "trustPay"), body: copy(locale, "trustPayBody") },
    { mark: "↺", title: copy(locale, "trustReturns"), body: copy(locale, "trustReturnsBody") },
  ];
  return (
    <>
      <JsonLd data={organizationLd(SITE_NAME, SITE_URL)} />
      <JsonLd data={webSiteLd(SITE_NAME, SITE_URL, `${SITE_URL}/${locale}/search?q={search_term_string}`)} />

      <section className="k-glass k-hero" aria-labelledby="home-title">
        <div className="k-hero-copy">
          <span className="k-eyebrow k-sparkle">{copy(locale, "heroEyebrow")}</span>
          <h1 id="home-title">{copy(locale, "heroTitle")}</h1>
          <p className="k-lead">{copy(locale, "heroBody")}</p>
          <div className="k-hero-actions">
            <Link href={`/${locale}/products`} className="k-cta k-primary">
              {copy(locale, "heroPrimary")}
            </Link>
            <Link href={`/${locale}/sell`} className="k-cta">
              {copy(locale, "heroSecondary")}
            </Link>
          </div>
        </div>
        <div className="k-hero-collage" aria-hidden="true" data-parallax="0.12">
          <HeroArt />
          {collage.length === 3
            ? collage.map((p, i) => (
                <Image key={p.id} src={p.thumbnailUrl} alt="" width={400} height={500} sizes="(max-width: 860px) 46vw, 260px" priority={i === 0} />
              ))
            : null}
        </div>
      </section>

      <section className="k-section" aria-labelledby="home-categories" data-reveal>
        <div className="k-section-head">
          <h2 id="home-categories">{copy(locale, "categoriesTitle")}</h2>
        </div>
        <ul className="k-tiles">
          {CATEGORY_SLUGS.map((slug) => (
            <li key={slug} style={{ "--k-i": CATEGORY_SLUGS.indexOf(slug) } as CSSProperties}>
              <Link href={`/${locale}/categories/${slug}`} className="k-glass k-tile">
                <span className="k-tile-visual"><CategoryArt id={slug} glyph={CATEGORY_GLYPH[slug]} /></span>
                <span>{copy(locale, CATEGORY_LABEL[slug])}</span>
                <span aria-hidden="true" className="k-tile-arrow">→</span>
              </Link>
            </li>
          ))}
        </ul>
      </section>

      {rails.map((rail) => (
        <section key={rail.key} className="k-section" aria-labelledby={`rail-${rail.key}`} data-reveal>
          <div className="k-section-head">
            <h2 id={`rail-${rail.key}`}>{rail.title}</h2>
            <Link href={rail.href} className="k-link">
              {copy(locale, "seeAll")} <span aria-hidden="true" className="k-tile-arrow">→</span>
            </Link>
          </div>
          <ul className="k-rail">
            {rail.list.map((p) => (
              <ProductCard key={p.id} product={p} locale={locale} />
            ))}
          </ul>
        </section>
      ))}

      <section className="k-section k-glass k-seller" aria-labelledby="home-seller" data-reveal>
        <div>
          <h2 id="home-seller">{copy(locale, "sellerTitle")}</h2>
          <p>{copy(locale, "sellerBody")}</p>
        </div>
        <Link href={`/${locale}/sell`} className="k-cta k-primary">
          {copy(locale, "sellerCta")}
        </Link>
      </section>

      <section className="k-section" aria-label={t(locale, "w.home.title")} data-reveal>
        <ul className="k-trust">
          {trust.map((item) => (
            <li key={item.title} className="k-glass k-trust-item" style={{ "--k-i": trust.indexOf(item) } as CSSProperties}>
              <span className="k-trust-mark" aria-hidden="true">{item.mark}</span>
              <div>
                <strong>{item.title}</strong>
                <span>{item.body}</span>
              </div>
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
