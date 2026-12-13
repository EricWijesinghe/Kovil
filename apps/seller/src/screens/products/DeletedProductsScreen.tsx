import { useInfiniteQuery } from "@tanstack/react-query";
import { useAuth } from "../../auth";
import { listSellerProducts, type SellerProduct } from "../../productApi";
import { useT } from "../../i18n";
import { shortDate, takedownReasonKey } from "../../productRules";
import { Button } from "../../ui/Button";
import { PageFrame } from "../../ui/PageFrame";

/** Prototype s-deleted: products an admin took down, with the coded reason and the admin memo. */
export function DeletedProductsScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const deleted = useInfiniteQuery({
    queryKey: ["seller", "products", session?.me.id, "TAKEN_DOWN"],
    queryFn: ({ pageParam }) => listSellerProducts(session!, "TAKEN_DOWN", pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    enabled: session !== null,
  });

  const rows: readonly SellerProduct[] = deleted.data?.pages.flatMap((p) => p.items) ?? [];

  return (
    <PageFrame title={t("deleted.title")}>
      <p className="mb-3.5 text-[13px] text-dim">{t("deleted.subtitle")}</p>
      <div className="rounded-xl border border-rule bg-canvas p-4">
        {deleted.isError && (
          <div role="alert" className="mb-3 flex items-center gap-3 text-sm text-red-600">
            {t("deleted.loadError")}
            <Button variant="outline" size="sm" onClick={() => void deleted.refetch()}>
              {t("common.retry")}
            </Button>
          </div>
        )}
        {deleted.isPending && session !== null && <p className="text-sm text-dim">{t("common.loading")}</p>}
        {!deleted.isPending && !deleted.isError && rows.length === 0 && <p className="text-sm text-dim">{t("deleted.empty")}</p>}
        {rows.length > 0 && (
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="text-xs text-[#666666]">
                <th className="px-3 py-2 font-semibold">{t("deleted.colProduct")}</th>
                <th className="px-3 py-2 font-semibold">{t("deleted.colDate")}</th>
                <th className="px-3 py-2 font-semibold">{t("deleted.colReason")}</th>
                <th className="px-3 py-2 text-right font-semibold">{t("deleted.colOpenOrders")}</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => (
                <tr key={p.id} className="border-t border-rule align-top">
                  <td className="px-3 py-3 font-semibold">{p.title}</td>
                  <td className="px-3 py-3 whitespace-nowrap">{p.takenDownAt === null ? "—" : shortDate(p.takenDownAt)}</td>
                  <td className="px-3 py-3">
                    <div className="font-semibold">{t(`deleted.reason.${takedownReasonKey(p.takedownReason)}`)}</div>
                    {p.reviewNote !== null && p.reviewNote !== "" && <small className="text-xs text-[#666666]">{p.reviewNote}</small>}
                  </td>
                  <td className="px-3 py-3 text-right tabular-nums">{p.openOrderCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {deleted.hasNextPage && (
          <div className="mt-3">
            <Button variant="outline" size="sm" onClick={() => void deleted.fetchNextPage()} disabled={deleted.isFetchingNextPage}>
              {t("common.more")}
            </Button>
          </div>
        )}
      </div>
    </PageFrame>
  );
}
