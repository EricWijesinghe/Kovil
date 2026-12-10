import { Tabs } from "./Tabs";
import { useT } from "../i18n";

/** Prototype `.ptb` tabs of the 주문·배송 group. The 배송준비 tab is the invoice screen. */
export function OrderTabs({ active }: { readonly active: string }) {
  const { t } = useT();
  const items = (["paid", "invoice", "shipped", "delivered", "cancels"] as const).map((key) => ({
    key,
    label: t(`orders.tabs.${key}`),
    to: `/orders/${key}`,
  }));
  return <Tabs items={items} active={active} />;
}
