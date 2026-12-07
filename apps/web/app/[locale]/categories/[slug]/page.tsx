import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { getCategoryProducts } from "@/lib/api";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { breadcrumbLd } from "@/lib/jsonld";
import { SITE_URL } from "@/lib/site";
import { JsonLd } from "@/components/JsonLd";
import { ProductCard } from "@/components/ProductCard";

export const revalidate = 300;

type Props = { params: Promise<{ locale: string; slug: string }> };

const titleFor = (slug: string): string => slug.charAt(0).toUpperCase() + slug.slice(1);

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  return pageMetadata({ locale, path: `/categories/${slug}`, title: titleFor(slug), description: titleFor(slug) });
}

export default async function CategoryPage({ params }: Props) {
  const { locale: raw, slug } = await params;
  const locale = localeOrNotFound(raw);
  const page = await getCategoryProducts(slug);
  if (!page) notFound();
  const url = `${SITE_URL}/${locale}/categories/${slug}`;
  return (
    <>
      <JsonLd data={breadcrumbLd([{ name: titleFor(slug), url }])} />
      <h1>{t(locale, "w.category.heading", { name: titleFor(slug) })}</h1>
      {page.items.length === 0 ? (
        <p>{t(locale, "w.category.empty")}</p>
      ) : (
        <ul className="k-grid">
          {page.items.map((p) => (
            <ProductCard key={p.id} product={p} locale={locale} />
          ))}
        </ul>
      )}
    </>
  );
}
