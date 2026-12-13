import { Tabs } from "./Tabs";
import { useT } from "../i18n";
import { tabCount } from "../orderListRules";
import { useSellerOrderCounts } from "../useSellerOrders";

/** Prototype `.ptb` tabs of the 주문·배송 group with count badges. The 배송준비 tab is the invoice screen. */
export function OrderTabs({ active }: { readonly active: string }) {
  const { t } = useT();
  const counts = useSellerOrderCounts();
  const items = (["paid", "invoice", "shipped", "delivered", "cancels"] as const).map((key) => {
    const count = tabCount(counts.data, key);
    return {
      key,
      label: count === null ? t(`orders.tabs.${key}`) : `${t(`orders.tabs.${key}`)} ${count}`,
      to: `/orders/${key}`,
    };
  });
  return <Tabs items={items} active={active} />;
}
