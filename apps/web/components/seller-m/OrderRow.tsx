import { formatKrw } from "@/lib/price";
import type { SellerOrder } from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";

const formatShipBy = (iso: string, locale: string): string =>
  new Intl.DateTimeFormat(locale === "ko" ? "ko-KR" : "en-US", {
    month: "short",
    day: "numeric",
    weekday: "short",
    timeZone: "Asia/Seoul",
  }).format(new Date(iso));

/** Dense 56px row for lists (phase2 3, density rule). */
export function OrderRow({ locale, order }: { locale: string; order: SellerOrder }) {
  const first = order.items[0];
  const title = first?.productTitle ?? order.id.slice(0, 8);
  const shipBy = order.shipment === null && order.dueAt ? formatShipBy(order.dueAt, locale) : null;
  return (
    <li className="k-seller-row">
      <span className="k-seller-row-body">
        <strong>{title}</strong>
        <small>
          {order.items.length > 1 ? `+${order.items.length - 1} · ` : ""}
          {sellerT(locale, `seller.orders.status.${order.status}`)}
        </small>
        {shipBy ? <small className="k-seller-ship-by">{sellerT(locale, "seller.orders.shipBy", { date: shipBy })}</small> : null}
      </span>
      <span className="k-seller-row-amount">{formatKrw(order.subtotalKrw, locale)}</span>
    </li>
  );
}
