import type { Metadata } from "next";
import { notFound } from "next/navigation";
import Image from "next/image";
import { getProduct, inStock } from "@/lib/api";
import { getReviewSummary } from "@/lib/reviews";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { breadcrumbLd, productLd } from "@/lib/jsonld";
import { formatKrw } from "@/lib/price";
import { SITE_URL } from "@/lib/site";
import { JsonLd } from "@/components/JsonLd";
import { SizeChart } from "@/components/SizeChart";
import { ReviewSummary } from "@/components/ReviewSummary";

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

export default async function ProductPage({ params }: Props) {
  const { locale: raw, id } = await params;
  const locale = localeOrNotFound(raw);
  const [product, reviews] = await Promise.all([getProduct(id), getReviewSummary(id)]);
  if (!product) notFound();
  const url = `${SITE_URL}/${locale}/products/${id}`;
  const seller = product.seller;
  const image = product.images[0];
  const crumbs = [
    { name: t(locale, "w.seo.home"), url: `${SITE_URL}/${locale}` },
    { name: product.category, url: `${SITE_URL}/${locale}/categories/${encodeURIComponent(product.category)}` },
    { name: product.title, url },
  ];
  return (
    <article>
      <JsonLd data={productLd(product, url, reviews ?? undefined)} />
      <JsonLd data={breadcrumbLd(crumbs)} />
      {image ? (
        <div className="k-glass k-panel">
          <Image src={image} alt={product.title} width={960} height={1200} sizes="(max-width: 720px) 100vw, 480px" priority />
        </div>
      ) : null}
      <h1>{product.title}</h1>
      <p className="k-price">{formatKrw(product.priceKrw, locale)}</p>
      <p>{inStock(product) ? t(locale, "w.product.inStock") : t(locale, "w.product.outOfStock")}</p>
      <section className="k-glass k-panel" aria-labelledby="seller-title">
        <h2 id="seller-title">{t(locale, "w.product.sellerIdentity")}</h2>
        <dl>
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
      {product.variants.length > 0 && (
        <section className="k-glass k-panel">
          <h2>{t(locale, "w.product.variants")}</h2>
          <ul>
            {product.variants.map((v) => (
              <li key={v.id}>
                {v.size} · {v.color} ·{" "}
                {v.stock > 0 ? t(locale, "w.product.inStock") : t(locale, "w.product.outOfStock")}
              </li>
            ))}
          </ul>
        </section>
      )}
      {product.sizeChart.length > 0 && (
        <section className="k-glass k-panel">
          <SizeChart rows={product.sizeChart} caption={t(locale, "w.product.sizeChart")} locale={locale} />
          <p>
            {t(locale, "w.product.fit")}: {product.fit}
          </p>
        </section>
      )}
      {reviews && <ReviewSummary summary={reviews} locale={locale} />}
      <p>{t(locale, "w.product.getApp")}</p>
    </article>
  );
}
