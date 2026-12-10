import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { listSellerProducts, sellerProductStatusCounts } from "../../productApi";
import { useAuth } from "../../auth";
import { useT } from "../../i18n";
import { PRODUCT_TABS, tabCount, type ProductTab } from "../../productRules";
import { Button } from "../../ui/Button";
import { PageFrame } from "../../ui/PageFrame";
import { ProductRow } from "./ProductRow";

/** Seller product list (prototype s-products). Tabs filter by a real status; the deleted tab links to its own screen. */
export function ProductListScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const [tabKey, setTabKey] = useState<ProductTab["key"]>("ALL");
  const tab = PRODUCT_TABS.find((x) => x.key === tabKey) ?? PRODUCT_TABS[0]!;
  const userId = session?.me.id;

  const products = useInfiniteQuery({
    queryKey: ["seller", "products", userId, tab.key],
    queryFn: ({ pageParam }) => listSellerProducts(session!, tab.status, pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    enabled: session !== null,
  });

  const counts = useQuery({
    queryKey: ["seller", "products", userId, "counts"],
    queryFn: () => sellerProductStatusCounts(session!),
    enabled: session !== null,
  });

  const rows = products.data?.pages.flatMap((p) => p.items) ?? [];

  return (
    <PageFrame title={t("products.title")}>
      <nav className="mb-3.5 flex gap-1 border-b border-[#e5e5e5]" aria-label={t("products.tabsLabel")}>
        {PRODUCT_TABS.map((item) => {
          const label = `${t(`products.tab.${item.key}`)} ${counts.data ? tabCount(item, counts.data) : ""}`.trim();
          if (item.key === "TAKEN_DOWN") {
            return (
              <Link key={item.key} to="/products/deleted" className="px-3.5 py-2.5 text-sm text-[#777777]">
                {label}
              </Link>
            );
          }
          const active = item.key === tab.key;
          return (
            <button
              key={item.key}
              type="button"
              aria-pressed={active}
              onClick={() => setTabKey(item.key)}
              className={`px-3.5 py-2.5 text-sm ${active ? "font-bold text-ink shadow-[inset_0_-2px_#111]" : "text-[#777777]"}`}
            >
              {label}
            </button>
          );
        })}
      </nav>

      <div className="rounded-xl border border-rule bg-canvas p-4">
        {products.isError && (
          <div role="alert" className="mb-3 flex items-center gap-3 text-sm text-red-600">
            {t("products.loadError")}
            <Button variant="outline" size="sm" onClick={() => void products.refetch()}>
              {t("common.retry")}
            </Button>
          </div>
        )}
        {products.isPending && session !== null && <p className="text-sm text-dim">{t("common.loading")}</p>}
        {!products.isPending && !products.isError && rows.length === 0 && <p className="text-sm text-dim">{t("products.empty")}</p>}
        {rows.length > 0 && (
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="text-xs text-[#666666]">
                <th className="px-3 py-2 font-semibold">{t("products.colProduct")}</th>
                <th className="px-3 py-2 text-right font-semibold">{t("products.colPrice")}</th>
                <th className="px-3 py-2 font-semibold">{t("products.colDiscount")}</th>
                <th className="px-3 py-2 text-right font-semibold">{t("products.colStock")}</th>
                <th className="px-3 py-2 font-semibold">{t("products.colStatus")}</th>
                <th className="px-3 py-2" />
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => (
                <ProductRow key={p.id} product={p} />
              ))}
            </tbody>
          </table>
        )}
        {products.hasNextPage && (
          <div className="mt-3">
            <Button variant="outline" size="sm" onClick={() => void products.fetchNextPage()} disabled={products.isFetchingNextPage}>
              {t("common.more")}
            </Button>
          </div>
        )}
      </div>
    </PageFrame>
  );
}
