import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { View } from "react-native";
import type { AdminOrderDetail } from "../api/ops";
import { useT } from "../i18n";
import { groupDigits } from "../i18n/translate";
import { qk } from "../queryKeys";
import { kstStamp } from "../rules/time";
import { csApi, opsApi } from "../services";
import { AButton, Divider, Panel, SectionTitle } from "../ui/Kit";
import { Empty, QueryView } from "../ui/States";
import { ChatLog } from "./ChatLog";

/** A-17 order detail: totals, per-seller shipping, payments, status history and the order's chat (read only). */
export function OrderDetailById({ id }: { id: string }) {
  const q = useQuery({ queryKey: qk.order(id), queryFn: () => opsApi.orderDetail(id) });
  return <QueryView q={q}>{(o) => <OrderDetailView o={o} />}</QueryView>;
}

/** Tracking-monitor rows carry the order number only: resolve it through the order search first. */
export function OrderDetailByNumber({ orderNo }: { orderNo: string }) {
  const q = useQuery({ queryKey: qk.orderByNo(orderNo), queryFn: () => opsApi.orders({ orderNo }) });
  return (
    <QueryView q={q}>
      {(page) => {
        const hit = page.items.find((o) => o.orderNo === orderNo);
        return hit ? <OrderDetailById id={hit.id} /> : <Empty />;
      }}
    </QueryView>
  );
}

function Line({ label, value }: { label: string; value: string }) {
  return (
    <View style={{ flexDirection: "row", justifyContent: "space-between", gap: space.md }}>
      <Txt variant="caption" dim>
        {label}
      </Txt>
      <Txt variant="caption" style={{ flexShrink: 1, textAlign: "auto" }}>
        {value}
      </Txt>
    </View>
  );
}

function OrderDetailView({ o }: { o: AdminOrderDetail }) {
  const { t, code, locale } = useT();
  const [chat, setChat] = useState(false);
  const krw = (n: number) => t("c.krw", { amount: groupDigits(n) });
  return (
    <>
      <Panel>
        <Txt variant="title">{o.orderNo}</Txt>
        <Txt
          variant="caption"
          dim
        >{`${code("order.status.", o.status)} · ${kstStamp(o.createdAt)}${o.buyerId ? ` · ${o.buyerId}` : ""}`}</Txt>
        <Divider />
        <Line label={t("order.items")} value={krw(o.itemsKrw)} />
        <Line label={t("order.discount")} value={`-${krw(o.discountKrw)}`} />
        <Line label={t("order.shipping")} value={krw(o.shippingKrw)} />
        <Line label={t("order.total")} value={krw(o.totalKrw)} />
      </Panel>
      <SectionTitle>{t("order.payments")}</SectionTitle>
      {o.payments.map((p) => (
        <Panel key={p.paymentId}>
          <Line label={p.method} value={krw(p.amountKrw)} />
          <Txt variant="caption" dim>
            {[p.cardBrand, p.cardLast4 ? `•• ${p.cardLast4}` : null, p.status, kstStamp(p.approvedAt)]
              .filter(Boolean)
              .join(" · ")}
          </Txt>
        </Panel>
      ))}
      <SectionTitle>{t("order.sellers")}</SectionTitle>
      {o.sellers.map((s) => (
        <Panel key={s.id}>
          <Line label={`#${s.sellerId}`} value={code("order.status.", s.status)} />
          <Txt variant="caption" dim>
            {s.trackingNo
              ? `${s.carrierCode ?? ""} ${s.trackingNo} · ${kstStamp(s.shippedAt)}`
              : t("order.noTracking")}
          </Txt>
        </Panel>
      ))}
      <SectionTitle>{t("order.history")}</SectionTitle>
      <Panel>
        {o.history.map((h, i) => (
          <Line key={i} label={kstStamp(h.at)} value={code("order.status.", h.status)} />
        ))}
      </Panel>
      {chat ? (
        <OrderChat orderId={o.id} lang={locale} />
      ) : (
        <AButton kind="o" label={t("order.chat")} onPress={() => setChat(true)} />
      )}
    </>
  );
}

function OrderChat({ orderId, lang }: { orderId: string; lang: string }) {
  const q = useQuery({
    queryKey: qk.orderChat(orderId, lang),
    queryFn: () => csApi.orderMessages(orderId, lang),
  });
  return <QueryView q={q}>{(messages) => <ChatLog messages={messages} />}</QueryView>;
}
