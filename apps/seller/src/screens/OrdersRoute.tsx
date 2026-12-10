import { useParams } from "@tanstack/react-router";
import { CancelRequestsScreen } from "./CancelRequests";
import { InvoiceScreen } from "./Invoice";
import { OrderListScreen } from "./OrderList";

/** /orders/$tab: one route for the 주문·배송 group so the sidebar stays active on every tab. */
export function OrdersRoute() {
  const { tab } = useParams({ from: "/shell/orders/$tab" });
  if (tab === "invoice") return <InvoiceScreen />;
  if (tab === "cancels") return <CancelRequestsScreen />;
  return <OrderListScreen tab={tab} />;
}
