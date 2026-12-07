import type { FacetCount, SearchFacets as Facets } from "@/lib/search";

const line = (label: string, rows: FacetCount[]) =>
  rows.length === 0 ? null : (
    <li>
      <strong>{label}</strong> {rows.map((r) => `${r.value} (${r.count})`).join(", ")}
    </li>
  );

/** Facet counts for the current result set; rendered as text so crawlers and screen readers see them. */
export function SearchFacetList({ facets, labels }: { facets: Facets; labels: { size: string; color: string; fit: string } }) {
  return (
    <ul className="k-facets">
      {line(labels.size, facets.sizes)}
      {line(labels.color, facets.colors)}
      {line(labels.fit, facets.fits)}
    </ul>
  );
}
