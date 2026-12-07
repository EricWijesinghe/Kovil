import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";
import { SORTS, type SearchQuery } from "@/lib/search";

const SORT_KEYS = {
  RELEVANCE: "w.search.sort.relevance",
  NEWEST: "w.search.sort.newest",
  PRICE_ASC: "w.search.sort.priceAsc",
  PRICE_DESC: "w.search.sort.priceDesc",
  POPULAR: "w.search.sort.popular",
} as const;

/** Plain GET form: works without JavaScript and keeps every query state in the URL. */
export function SearchForm({ locale, query }: { locale: Locale; query: SearchQuery }) {
  return (
    <form method="get" action={`/${locale}/search`} role="search">
      <label>
        <span className="k-sr-only">{t(locale, "w.search.label")}</span>
        <input type="search" name="q" defaultValue={query.q ?? ""} placeholder={t(locale, "w.search.placeholder")} maxLength={100} />
      </label>
      <label>
        {t(locale, "w.search.sortLabel")}
        <select name="sort" defaultValue={query.sort ?? ""}>
          <option value="">{t(locale, "w.search.sort.relevance")}</option>
          {SORTS.map((s) => (
            <option key={s} value={s}>{t(locale, SORT_KEYS[s])}</option>
          ))}
        </select>
      </label>
      <label>
        {t(locale, "w.search.filter.size")}
        <input name="size" defaultValue={query.size ?? ""} maxLength={16} />
      </label>
      <label>
        {t(locale, "w.search.filter.color")}
        <input name="color" defaultValue={query.color ?? ""} maxLength={32} />
      </label>
      <label>
        {t(locale, "w.search.filter.fit")}
        <select name="fit" defaultValue={query.fit ?? ""}>
          <option value="">-</option>
          {["slim", "regular", "relaxed", "oversized"].map((f) => (
            <option key={f} value={f}>{f}</option>
          ))}
        </select>
      </label>
      <label>
        {t(locale, "w.search.filter.minPrice")}
        <input type="number" inputMode="numeric" name="minPriceKrw" min={0} defaultValue={query.minPriceKrw ?? ""} />
      </label>
      <label>
        {t(locale, "w.search.filter.maxPrice")}
        <input type="number" inputMode="numeric" name="maxPriceKrw" min={0} defaultValue={query.maxPriceKrw ?? ""} />
      </label>
      <label>
        <input type="checkbox" name="freeShipping" value="true" defaultChecked={query.freeShipping === true} />
        {t(locale, "w.search.filter.freeShipping")}
      </label>
      <button type="submit">{t(locale, "w.search.submit")}</button>
    </form>
  );
}
