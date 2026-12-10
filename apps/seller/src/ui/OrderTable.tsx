import type { SellerOrder } from "../api";
import { useT } from "../i18n";
import { shortId, totalQty } from "../orderRules";
import { statusKey } from "../todayRules";
import { StatusDot } from "./StatusDot";

const won = (krw: number): string => krw.toLocaleString("ko-KR");

/** Prototype order table. Checkbox only on rows whose status allows the bulk action in `selectableFor`. */
export function OrderTable({
  rows,
  selected,
  selectableFor,
  onToggle,
}: {
  readonly rows: readonly SellerOrder[];
  readonly selected: ReadonlySet<string>;
  readonly selectableFor: (order: SellerOrder) => boolean;
  readonly onToggle: (id: string) => void;
}) {
  const { t } = useT();
  return (
    <table className="w-full border-collapse text-left text-sm">
      <thead>
        <tr className="border-b border-rule text-[13px] text-[#666666]">
          <th className="w-8 py-2" aria-label={t("orders.colSelect")} />
          <th className="py-2 font-semibold">{t("orders.colOrderNo")}</th>
          <th className="font-semibold">{t("orders.colItems")}</th>
          <th className="font-semibold">{t("orders.colQty")}</th>
          <th className="text-right font-semibold">{t("orders.colAmount")}</th>
          <th className="font-semibold">{t("orders.colStatus")}</th>
          <th className="font-semibold">{t("orders.colTracking")}</th>
        </tr>
      </thead>
      <tbody>
        {rows.map((order) => (
          <tr key={order.id} className="border-b border-[#f4f4f5] align-top">
            <td className="py-3">
              {selectableFor(order) && (
                <input
                  type="checkbox"
                  aria-label={t("orders.selectRow", { id: shortId(order.id) })}
                  checked={selected.has(order.id)}
                  onChange={() => onToggle(order.id)}
                />
              )}
            </td>
            <td className="py-3 font-mono text-xs tabular-nums" title={order.id}>
              {shortId(order.id)}
            </td>
            <td>
              {order.items.map((item, i) => (
                <div key={i}>
                  {item.productTitle}
                  <small className="block text-xs text-[#888888]">{`${item.color} / ${item.size}`}</small>
                </div>
              ))}
            </td>
            <td className="tabular-nums">{totalQty(order)}</td>
            <td className="text-right tabular-nums">{won(order.subtotalKrw)}</td>
            <td>
              <StatusDot>{t(`status.${statusKey(order.status)}`)}</StatusDot>
            </td>
            <td className="text-xs">
              {order.shipment ? `${order.shipment.carrierCode} ${order.shipment.trackingNo}` : t("orders.noTracking")}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
