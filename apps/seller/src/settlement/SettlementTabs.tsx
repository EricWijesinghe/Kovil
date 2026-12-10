import { useT } from "../i18n";
import { Tabs } from "../ui/Tabs";

/** Shared underline tabs for the 매출·정산 section (매출 / 정산). */
export function SettlementTabs({ active }: { readonly active: "sales" | "settle" }) {
  const { t } = useT();
  return (
    <Tabs
      active={active}
      items={[
        { key: "sales", label: t("settlement.tabSales"), to: "/sales" },
        { key: "settle", label: t("settlement.tabSettle"), to: "/settle" },
      ]}
    />
  );
}
