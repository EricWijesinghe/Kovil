import type { Metadata } from "next";
import { notFound } from "next/navigation";
import Image from "next/image";
import { getProduct } from "@/lib/api";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { breadcrumbLd, productLd } from "@/lib/jsonld";
import { formatKrw } from "@/lib/price";
import { SITE_URL } from "@/lib/site";
import { JsonLd } from "@/components/JsonLd";
import { SizeChart } from "@/components/SizeChart";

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
    title: product.name,
    description: product.description.slice(0, 160),
  });
}

export default async function ProductPage({ params }: Props) {
  const { locale: raw, id } = await params;
  const locale = localeOrNotFound(raw);
  const product = await getProduct(id);
  if (!product) notFound();
  const url = `${SITE_URL}/${locale}/products/${id}`;
  const seller = product.seller;
  return (
    <article>
      <JsonLd data={productLd(product, url)} />
      <JsonLd data={breadcrumbLd([{ name: product.name, url }])} />
      <div className="k-glass k-panel">
        <Image src={product.imageUrl} alt={product.name} width={960} height={1200} sizes="(max-width: 720px) 100vw, 480px" priority />
      </div>
      <h1>{product.name}</h1>
      <p className="k-price">{formatKrw(product.priceKrw, locale)}</p>
      <p>{product.inStock ? t(locale, "w.product.inStock") : t(locale, "w.product.outOfStock")}</p>
      <section className="k-glass k-panel" aria-labelledby="seller-title">
        <h2 id="seller-title">{t(locale, "w.product.sellerIdentity")}</h2>
        <dl>
          <dt>{t(locale, "w.product.businessName")}</dt>
          <dd>{seller.businessName}</dd>
          <dt>{t(locale, "w.product.representative")}</dt>
          <dd>{seller.representative}</dd>
          <dt>{t(locale, "w.product.mailOrderNumber")}</dt>
          <dd>{seller.mailOrderNumber}</dd>
          <dt>{t(locale, "w.product.businessRegNumber")}</dt>
          <dd>{seller.businessRegNumber}</dd>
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
                {v.label} · {formatKrw(v.priceKrw, locale)} ·{" "}
                {v.inStock ? t(locale, "w.product.inStock") : t(locale, "w.product.outOfStock")}
              </li>
            ))}
          </ul>
        </section>
      )}
      {product.sizeChart && (
        <section className="k-glass k-panel">
          <SizeChart chart={product.sizeChart} caption={t(locale, "w.product.sizeChart")} />
          {product.fit && (
            <p>
              {t(locale, "w.product.fit")}: {product.fit}
            </p>
          )}
        </section>
      )}
      <p>{t(locale, "w.product.getApp")}</p>
    </article>
  );
}
