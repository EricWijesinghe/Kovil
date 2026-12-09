import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { getProduct, inStock } from "@/lib/api";
import { getReviewSummary } from "@/lib/reviews";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { copy } from "@/lib/copy";
import { pageMetadata } from "@/lib/metadata";
import { breadcrumbLd, productLd } from "@/lib/jsonld";
import { formatKrw } from "@/lib/price";
import { SITE_URL } from "@/lib/site";
import { JsonLd } from "@/components/JsonLd";
import { ProductGallery } from "@/components/ProductGallery";
import { SizeChart } from "@/components/SizeChart";
import { ReviewSummary } from "@/components/ReviewSummary";
import { OpenAppBanner } from "@/components/OpenAppBanner";
import { ReferralCapture } from "@/components/ReferralCapture";
import { productView } from "@/lib/productView";

export const revalidate = 300;

type Props = { params: Promise<{ locale: string; id: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, id } = await params;
  const locale = localeOrNotFound(raw);
  const product = await getProduct(id);
  if (!product) notFound();
  return pageMetadata({
    locale,
    path: `/products/${id}`,
    title: product.title,
    description: `${product.brand} · ${product.title}`.slice(0, 160),
  });
}

type PageProps = Props & { searchParams: Promise<{ ref?: string; view?: string }> };

export default async function ProductPage({ params, searchParams }: PageProps) {
  const { locale: raw, id } = await params;
  const locale = localeOrNotFound(raw);
  const [product, reviews, { ref, view }] = await Promise.all([getProduct(id), getReviewSummary(id), searchParams]);
  if (!product) notFound();
  const shown = productView(product, view);
  const toggleHref = `?${new URLSearchParams({ ...(ref ? { ref } : {}), ...(shown.showOriginal ? {} : { view: "original" }) })}`;
  const url = `${SITE_URL}/${locale}/products/${id}`;
  const seller = product.seller;
  const image = shown.images[0];
  const available = inStock(product);
  const off = product.compareAtKrw && product.compareAtKrw > product.priceKrw
    ? Math.round((1 - product.priceKrw / product.compareAtKrw) * 100)
    : 0;
  const crumbs = [
    { name: t(locale, "w.seo.home"), url: `${SITE_URL}/${locale}` },
    { name: product.category, url: `${SITE_URL}/${locale}/categories/${encodeURIComponent(product.category)}` },
    { name: product.title, url },
  ];
  return (
    <article className="k-detail">
      <ReferralCapture code={ref} />
      <OpenAppBanner
        productId={id}
        labels={{
          title: t(locale, "pwa.openApp.title"),
          body: t(locale, "pwa.openApp.body"),
          open: t(locale, "pwa.openApp.open"),
          close: t(locale, "pwa.openApp.close"),
        }}
      />
      <JsonLd data={productLd(product, url, reviews ?? undefined)} />
      <JsonLd data={breadcrumbLd(crumbs)} />
      {image ? <ProductGallery images={shown.images} alt={shown.title} thumbLabel={t(locale, "w.product.gallery")} productId={product.id} /> : null}
      <div className="k-detail-info">
        <span className="k-card-brand">{product.brand}</span>
        <h1>{shown.title}</h1>
        {shown.showChip ? (
          <a className="k-chip" href={toggleHref}>
            {t(locale, shown.showOriginal ? "pdp.chip.original" : "pdp.chip.translated")}
          </a>
        ) : null}
        <div className="k-buy">
          <p className="k-detail-price">
            <span className="k-price">{formatKrw(product.priceKrw, locale)}</span>
            {off > 0 && product.compareAtKrw ? (
              <>
                <s className="k-was">{formatKrw(product.compareAtKrw, locale)}</s>
                <span className="k-save">{copy(locale, "priceOff", { percent: off })}</span>
              </>
            ) : null}
          </p>
          <p className="k-note">{available ? t(locale, "w.product.inStock") : t(locale, "w.product.outOfStock")}</p>
          {product.variants.length > 0 && (
            <section aria-labelledby="variants-title">
              <h2 id="variants-title" className="k-filter-label">{t(locale, "w.product.variants")}</h2>
              <ul className="k-variants">
                {product.variants.map((v) => (
                  <li key={v.id}>
                    <span className="k-variant" data-soldout={v.stock > 0 ? "false" : "true"}>
                      {v.size}
                      <small>{v.stock > 0 ? t(locale, "w.product.inStock") : t(locale, "w.product.outOfStock")}</small>
                    </span>
                  </li>
                ))}
              </ul>
            </section>
          )}
          <p className="k-cta k-primary">{t(locale, "w.product.getApp")}</p>
        </div>
        <section className="k-glass k-panel" aria-labelledby="specs-title">
          <h2 id="specs-title">{copy(locale, "productSpecs")}</h2>
          <p className="k-note">
            {t(locale, "w.product.fit")}: {product.fit}
          </p>
          {product.sizeChart.length > 0 && (
            <div className="k-size-chart-wrap">
              <SizeChart rows={product.sizeChart} caption={t(locale, "w.product.sizeChart")} locale={locale} />
            </div>
          )}
        </section>
        <section className="k-glass k-panel" aria-labelledby="seller-title">
          <h2 id="seller-title">{t(locale, "w.product.sellerIdentity")}</h2>
          <dl className="k-dl">
            <dt>{t(locale, "w.product.businessName")}</dt>
            <dd>{seller.name}</dd>
            <dt>{t(locale, "w.product.representative")}</dt>
            <dd>{seller.representative}</dd>
            <dt>{t(locale, "w.product.mailOrderNumber")}</dt>
            <dd>{seller.mailOrderNo}</dd>
            <dt>{t(locale, "w.product.businessRegNumber")}</dt>
            <dd>{seller.businessNo}</dd>
            <dt>{t(locale, "w.product.contact")}</dt>
            <dd>{seller.contact}</dd>
          </dl>
        </section>
        {reviews && <ReviewSummary summary={reviews} locale={locale} />}
      </div>
    </article>
  );
}
