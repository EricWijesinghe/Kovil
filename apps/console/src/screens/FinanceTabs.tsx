import { useQuery } from "@tanstack/react-query";
import { env } from "../api/instance";
import { createApiClient } from "../api/client";
import { t } from "../i18n/useT";
import { createClaimApi } from "../claims/claimApi";
import { TabBar } from "../ui/primitives";

export type FinanceTab = "refunds" | "discretionary" | "settlement";

export const claimApi = createClaimApi(createApiClient(env, navigator.language));

/** Shared 환불·정산 tab strip. onSelect decides whether the tab is in-page or a route change. */
export function FinanceTabs({ active, onSelect }: { active: FinanceTab; onSelect: (tab: FinanceTab) => void }) {
  const pending = useQuery({ queryKey: ["claims", "pending-refunds"], queryFn: () => claimApi.pendingRefunds() });
  const count = pending.data?.length ?? 0;
  const items: { key: FinanceTab; text: string }[] = [
    { key: "refunds", text: t("finance.tab.refunds") },
    { key: "discretionary", text: count > 0 ? `${t("finance.tab.discretionary")} ${count}` : t("finance.tab.discretionary") },
    { key: "settlement", text: t("finance.tab.settlement") },
  ];
  return <TabBar label={t("finance.pageTitle")} items={items} value={active} onChange={onSelect} />;
}
