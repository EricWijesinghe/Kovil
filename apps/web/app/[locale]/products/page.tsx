import type { Metadata } from "next";
import Link from "next/link";
import { getCategoryProducts, getProductList, type ProductSummary } from "@/lib/api";
import { CATEGORY_LABEL, CATEGORY_SLUGS, isCategorySlug, type CategorySlug } from "@/lib/categories";
import { copy, type CopyKey } from "@/lib/copy";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";
import { localeOrNotFound } from "@/lib/route";
import { pageMetadata } from "@/lib/metadata";
import { ProductCard } from "@/components/ProductCard";

type Props = {
  params: Promise<{ locale: string }>;
  searchParams: Promise<Record<string, string | string[] | undefined>>;
};

const SORTS = ["new", "price-asc", "price-desc"] as const;
type Sort = (typeof SORTS)[number];
const SORT_LABEL: Record<Sort, CopyKey> = { new: "sortNew", "price-asc": "sortPriceUp", "price-desc": "sortPriceDown" };

const PRICE_CAPS = ["", "10000", "30000"] as const;
type PriceCap = (typeof PRICE_CAPS)[number];
const PRICE_LABEL: Record<PriceCap, CopyKey> = { "": "priceAny", "10000": "railUnder", "30000": "priceUnder30k" };

type Filters = { cat: CategorySlug | "all"; sort: Sort; max: PriceCap };
const DEFAULT_FILTERS: Filters = { cat: "all", sort: "new", max: "" };

/** Validates untrusted query params; anything unknown falls back to the default. */
function parseFilters(raw: Record<string, string | string[] | undefined>): Filters {
  const first = (key: string): string => {
    const value = raw[key];
    return (Array.isArray(value) ? value[0] : value) ?? "";
  };
  const cat = first("cat");
  const sort = first("sort");
  const max = first("max");
  return {
    cat: isCategorySlug(cat) ? cat : "all",
    sort: (SORTS as readonly string[]).includes(sort) ? (sort as Sort) : DEFAULT_FILTERS.sort,
    max: (PRICE_CAPS as readonly string[]).includes(max) ? (max as PriceCap) : "",
  };
}

const filtersHref = (locale: Locale, next: Filters): string => {
  const params = new URLSearchParams();
  if (next.cat !== "all") params.set("cat", next.cat);
  if (next.sort !== DEFAULT_FILTERS.sort) params.set("sort", next.sort);
  if (next.max) params.set("max", next.max);
  const query = params.toString();
  return `/${locale}/products${query ? `?${query}` : ""}`;
};

/** Pure: applies the price cap and sort to one page of results. */
function applyFilters(items: ProductSummary[], filters: Filters): ProductSummary[] {
  const cap = filters.max === "" ? Number.POSITIVE_INFINITY : Number(filters.max);
  const capped = items.filter((p) => p.priceKrw <= cap);
  if (filters.sort === "new") return capped;
  const direction = filters.sort === "price-asc" ? 1 : -1;
  return [...capped].sort((a, b) => direction * (a.priceKrw - b.priceKrw));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({
    locale,
    path: "/products",
    title: copy(locale, "productsTitle"),
    description: copy(locale, "productsTitle"),
  });
}

function FilterChips<T extends string>({
  label,
  options,
  active,
  hrefFor,
  textFor,
}: {
  label: string;
  options: readonly T[];
  active: T;
  hrefFor: (value: T) => string;
  textFor: (value: T) => string;
}) {
  return (
    <nav aria-label={label} className="k-filter-group">
      <span className="k-filter-label" aria-hidden="true">{label}</span>
      <ul className="k-chips">
        {options.map((value) => (
          <li key={value}>
            <Link href={hrefFor(value)} className="k-chip" aria-current={value === active ? "page" : undefined}>
              {textFor(value)}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}

export default async function ProductsPage({ params, searchParams }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const filters = parseFilters(await searchParams);
  const page = filters.cat === "all" ? await getProductList() : await getCategoryProducts(filters.cat);
  // shortcut: filters run over the first API page (48 items), move price and sort into API query params before the catalogue grows
  const items = applyFilters(page?.items ?? [], filters);
  const categoryOptions: ("all" | CategorySlug)[] = ["all", ...CATEGORY_SLUGS];
  return (
    <>
      <h1>{copy(locale, "productsTitle")}</h1>
      <p className="k-lead">{copy(locale, "productsCount", { count: items.length })}</p>

      <div className="k-glass k-panel">
        <FilterChips
          label={copy(locale, "filterCategory")}
          options={categoryOptions}
          active={filters.cat}
          hrefFor={(cat) => filtersHref(locale, { ...filters, cat })}
          textFor={(cat) => (cat === "all" ? copy(locale, "catAll") : copy(locale, CATEGORY_LABEL[cat]))}
        />
        <FilterChips
          label={copy(locale, "filterPrice")}
          options={PRICE_CAPS}
          active={filters.max}
          hrefFor={(max) => filtersHref(locale, { ...filters, max })}
          textFor={(max) => copy(locale, PRICE_LABEL[max])}
        />
        <FilterChips
          label={t(locale, "w.search.sortLabel")}
          options={SORTS}
          active={filters.sort}
          hrefFor={(sort) => filtersHref(locale, { ...filters, sort })}
          textFor={(sort) => copy(locale, SORT_LABEL[sort])}
        />
      </div>

      {items.length === 0 ? (
        <div className="k-glass k-panel">
          <p>{copy(locale, "productsEmpty")}</p>
          <Link href={filtersHref(locale, DEFAULT_FILTERS)} className="k-link">
            {copy(locale, "productsReset")}
          </Link>
        </div>
      ) : (
        <ul className="k-grid">
          {items.map((p, i) => (
            <ProductCard key={p.id} product={p} locale={locale} priority={i < 2} />
          ))}
        </ul>
      )}
    </>
  );
}
