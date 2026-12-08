import { formatKrw } from "@/lib/price";
import type { SellerOrder } from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";

/** Dense 56px row for lists (phase2 3, density rule). */
export function OrderRow({ locale, order }: { locale: string; order: SellerOrder }) {
  const first = order.items[0];
  const title = first?.productTitle ?? order.id.slice(0, 8);
  return (
    <li className="k-seller-row">
      <span className="k-seller-row-body">
        <strong>{title}</strong>
        <small>
          {order.items.length > 1 ? `+${order.items.length - 1} · ` : ""}
          {sellerT(locale, `seller.orders.status.${order.status}`)}
        </small>
      </span>
      <span className="k-seller-row-amount">{formatKrw(order.subtotalKrw, locale)}</span>
    </li>
  );
}
