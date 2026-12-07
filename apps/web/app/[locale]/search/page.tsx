import type { Metadata } from "next";
import { localeOrNotFound } from "@/lib/route";
import { t } from "@/lib/messages";
import { pageMetadata } from "@/lib/metadata";
import { parseSearchParams, searchHref, searchProducts, type SearchQuery } from "@/lib/search";
import { ProductCard } from "@/components/ProductCard";
import { SearchForm } from "@/components/SearchForm";
import { SearchFacetList } from "@/components/SearchFacets";

type Props = {
  params: Promise<{ locale: string }>;
  searchParams: Promise<Record<string, string | string[] | undefined>>;
};

// Query pages are never indexed; the route exists so WebSite SearchAction resolves.
export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  const meta = pageMetadata({ locale, path: "/search", title: t(locale, "w.search.label"), description: t(locale, "w.search.label") });
  return { ...meta, robots: { index: false, follow: true } };
}

export default async function SearchPage({ params, searchParams }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const query = parseSearchParams(await searchParams);
  const page = query.q ? await searchProducts({ ...query, facets: !query.cursor }) : null;
  const next: SearchQuery | null = page?.nextCursor ? { ...query, cursor: page.nextCursor } : null;
  return (
    <>
      <h1>{query.q ? t(locale, "w.search.heading", { query: query.q }) : t(locale, "w.search.label")}</h1>
      <SearchForm locale={locale} query={query} />
      {!query.q ? <p>{t(locale, "w.search.idle")}</p> : null}
      {query.q && (!page || page.items.length === 0) ? <p>{t(locale, "w.search.empty", { query: query.q })}</p> : null}
      {page && page.items.length > 0 ? (
        <>
          {page.facets ? (
            <SearchFacetList facets={page.facets} labels={{ size: t(locale, "w.search.filter.size"), color: t(locale, "w.search.filter.color"), fit: t(locale, "w.search.filter.fit") }} />
          ) : null}
          <ul className="k-grid">
            {page.items.map((p) => (
              <ProductCard key={p.id} product={p} locale={locale} />
            ))}
          </ul>
          {next ? <a href={searchHref(locale, next)} rel="nofollow">{t(locale, "w.search.loadMore")}</a> : null}
        </>
      ) : null}
    </>
  );
}
