import { formatKrw } from "@/lib/price";
import type { SellerOrder } from "@/lib/seller/mobile/api";
import { formatDeadline } from "@/lib/seller/mobile/orders";
import { t } from "@/lib/messages";
import type { Locale } from "@/lib/locales";

/** Dense 56px row for lists (phase2 3, density rule). */
export function OrderRow({ locale, order }: { locale: Locale; order: SellerOrder }) {
  const first = order.items[0];
  const title = first?.productTitle ?? order.orderNo;
  return (
    <li className="k-seller-row">
      <span className="k-seller-row-body">
        <strong>{title}</strong>
        <small>
          {order.items.length > 1 ? `+${order.items.length - 1} · ` : ""}
          {t(locale, `seller.orders.status.${order.status}`)}
        </small>
        {order.shipDeadlineAt !== null ? (
          <small>{t(locale, "seller.home.deadline", { deadline: formatDeadline(order.shipDeadlineAt, locale) })}</small>
        ) : null}
      </span>
      <span className="k-seller-row-amount">{formatKrw(order.subtotalKrw, locale)}</span>
    </li>
  );
}
