import { Button, Empty, Failed, Field, GlassCard, Loading, Screen, Txt, color, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { getMyOrder } from "../../../src/api/commerce";
import type { Order, OrderItem } from "../../../src/api/commerceTypes";
import { getProduct } from "../../../src/api/catalog";
import type { Product } from "../../../src/api/types";
import { ApiError } from "../../../src/api/client";
import { getReturnQuote, listMyOrderShipments, requestReturn, type RefundAccountDraft, type ReturnQuote, type ShipmentView } from "../../../src/api/returns";
import { ExchangeSizePicker } from "../../../src/components/ExchangeSizePicker";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { canSubmitReturn, isRefundAccountValid, isWithinReturnWindow, lastDeliveredAt, returnErrorKey } from "../../../src/returns/policy";
import { ReturnOptions, type ReturnDraft } from "../../../src/returns/ReturnOptions";

type Loaded = { order: Order; shipments: ShipmentView[] };
type State = { status: "loading" } | { status: "error" } | { status: "ready"; data: Loaded };

const INITIAL: ReturnDraft = { lineId: undefined, kind: "RETURN", reason: "CHANGED_MIND", qty: 1, exchangeSkuId: undefined };
const NO_ACCOUNT: RefundAccountDraft = { bankCode: "", accountNumber: "", holderName: "" };

/** Return or exchange request for one order line; gated to the 7-day window after delivery. */
export default function NewReturnScreen() {
  const { t } = useT();
  const { orderId } = useLocalSearchParams<{ orderId: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [draft, setDraft] = useState<ReturnDraft>(INITIAL);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [account, setAccount] = useState<RefundAccountDraft>(NO_ACCOUNT);

  const load = () => {
    if (!token || !orderId) return;
    setState({ status: "loading" });
    Promise.all([getMyOrder(token, orderId), listMyOrderShipments(token, orderId)])
      .then(([order, shipments]) => setState({ status: "ready", data: { order, shipments } }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, orderId]);

  const selectedItems = state.status === "ready" ? state.data.order.sellers.flatMap((s) => s.items) : [];
  const selectedProductId = (selectedItems.find((i) => i.id === draft.lineId) ?? selectedItems[0])?.productId;
  const [product, setProduct] = useState<Product | undefined>(undefined);
  useEffect(() => {
    if (!selectedProductId) return;
    let live = true;
    getProduct(selectedProductId).then((p) => { if (live) setProduct(p); }).catch(() => { if (live) setProduct(undefined); });
    return () => { live = false; };
  }, [selectedProductId]);

  const quoteLine = selectedItems.find((i) => i.id === draft.lineId) ?? selectedItems[0];
  const quoteLineId = quoteLine?.id;
  const quoteLineQty = quoteLine?.qty ?? 0;
  const [quote, setQuote] = useState<ReturnQuote | null>(null);
  useEffect(() => {
    if (!token || !orderId || !quoteLineId || draft.kind !== "RETURN") {
      setQuote(null);
      return;
    }
    let live = true;
    getReturnQuote(token, orderId, quoteLineId, Math.min(draft.qty, quoteLineQty))
      .then((q) => { if (live) setQuote(q); })
      .catch(() => { if (live) setQuote(null); });
    return () => { live = false; };
  }, [token, orderId, quoteLineId, quoteLineQty, draft.qty, draft.kind]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("returns.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const { order, shipments } = state.data;
  const items = order.sellers.flatMap((s) => s.items);
  const line: OrderItem | undefined = items.find((i) => i.id === draft.lineId) ?? items[0];
  if (!isWithinReturnWindow(lastDeliveredAt(shipments), Date.now()) || !line) {
    return <Screen><Empty text={t("returns.windowClosed")} /></Screen>;
  }

  const change = (patch: Partial<ReturnDraft>) =>
    setDraft((d) => ({ ...d, ...patch, exchangeSkuId: patch.kind ? undefined : d.exchangeSkuId }));

  const refundAccountNeeded = quote?.refundAccountRequired === true;
  const trimmedAccount: RefundAccountDraft = {
    bankCode: account.bankCode.trim(),
    accountNumber: account.accountNumber.trim(),
    holderName: account.holderName.trim(),
  };

  const submit = async () => {
    if (!token || !orderId) return;
    setBusy(true);
    setError(null);
    try {
      const created = await requestReturn(token, orderId, {
        orderLineId: line.id,
        kind: draft.kind,
        reasonCode: draft.reason,
        qty: Math.min(draft.qty, line.qty),
        exchangeSkuId: draft.kind === "EXCHANGE" ? draft.exchangeSkuId : undefined,
        refundAccount: refundAccountNeeded ? trimmedAccount : undefined,
      });
      router.replace({ pathname: "/(shop)/returns/[id]", params: { id: created.id } });
    } catch (e) {
      setError(t(returnErrorKey(e instanceof ApiError ? e.code : "UNKNOWN")));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("returns.requestTitle")}</Txt>
      <GlassCard>
        <ReturnOptions items={items} line={line} draft={draft} onChange={change} />
      </GlassCard>
      {quote ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("returns.quoteTitle")}</Txt>
          <Txt>{t("returns.quoteGross")} · {formatKrw(quote.grossKrw)}</Txt>
          {quote.couponRecoveryKrw > 0 ? <Txt>{t("returns.quoteRecovery")} · -{formatKrw(quote.couponRecoveryKrw)}</Txt> : null}
          {quote.couponBenefitAdjustedKrw > 0 ? <Txt variant="caption" dim>{t("returns.quoteAdjusted")}</Txt> : null}
          {quote.coupons.some((c) => c.withdrawn) ? <Txt variant="caption" dim>{t("returns.quoteWithdrawn")}</Txt> : null}
          {quote.points.earnClawbackKrw > 0 ? <Txt>{t("returns.quotePointsClawback")} · {formatKrw(quote.points.earnClawbackKrw)}</Txt> : null}
          {quote.points.spendRestoreKrw > 0 ? <Txt>{t("returns.quotePointsRestore")} · {formatKrw(quote.points.spendRestoreKrw)}</Txt> : null}
          <Txt variant="title">{t("returns.quoteRefund")} · {formatKrw(quote.refundKrw)}</Txt>
        </GlassCard>
      ) : null}
      {refundAccountNeeded ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("returns.refundAccountTitle")}</Txt>
          <Txt variant="caption" dim>{t("returns.refundAccountHint")}</Txt>
          <Field label={t("returns.refundBank")} value={account.bankCode} keyboardType="number-pad" maxLength={3}
            onChangeText={(v) => setAccount((a) => ({ ...a, bankCode: v }))} />
          <Field label={t("returns.refundAccountNo")} value={account.accountNumber} keyboardType="number-pad" maxLength={20}
            onChangeText={(v) => setAccount((a) => ({ ...a, accountNumber: v }))} />
          <Field label={t("returns.refundHolder")} value={account.holderName} maxLength={20}
            onChangeText={(v) => setAccount((a) => ({ ...a, holderName: v }))} />
        </GlassCard>
      ) : null}
      {draft.kind === "EXCHANGE" ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("returns.exchangeSize")}</Txt>
          <ExchangeSizePicker product={product} onPick={(skuId) => change({ exchangeSkuId: skuId })} />
        </GlassCard>
      ) : null}
      {/* shortcut: openapi v0.2.0 has no upload presign, so photoKeys are not sent; enable when the upload flow lands. */}
      <Button label={t("returns.photos")} kind="glass" disabled />
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      <Button
        label={t("returns.submit")}
        busy={busy}
        disabled={!canSubmitReturn(draft.kind, draft.exchangeSkuId) || (refundAccountNeeded && !isRefundAccountValid(trimmedAccount))}
        onPress={() => void submit()}
      />
    </Screen>
  );
}
