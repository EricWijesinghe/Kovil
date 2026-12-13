import { Button, Glass, GlassCard, Press, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { useEffect, useRef, useState } from "react";
import { Platform, StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useLocalSearchParams } from "expo-router";
import { createCheckout, newIdempotencyKey } from "../../src/api/commerce";
import type { TossClientParams } from "../../src/api/commerceTypes";
import { listMyCoupons, previewCheckout, type CheckoutPreview, type WalletCoupon } from "../../src/api/coupons";
import { getPointsBalance, type PointsBalance } from "../../src/api/points";
import { useCart } from "../../src/cart/CartProvider";
import { CouponSheet } from "../../src/coupons/CouponSheet";
import { pickBestCombo, usableCoupons } from "../../src/coupons/couponMath";
import { useT } from "../../src/i18n";
import { requestTossPayment } from "../../src/payment/toss";
import { checkoutErrorKey } from "../../src/payment/checkoutError";
import { mvpPreselect, paymentNotice, toSelection, type PayMethodCode } from "../../src/payment/methods";
import { PaymentMethodPicker } from "../../src/components/PaymentMethodPicker";
import { PaymentNotice } from "../../src/components/PaymentNotice";
import { BankPicker } from "../../src/components/BankPicker";
import { isTransferBank } from "../../src/payment/banks";
import { KoreanPayGuide } from "../../src/checkout/KoreanPayGuide";
import { needsKrGuide } from "../../src/checkout/krGuide";
import { withPgOverlay } from "../../src/payment/pgOverlay";
import { pgOverlayFor } from "../../src/payment/pgOverlaySpec";
import { reviewRewardMax } from "../../src/points/reviewReward";
import { listPaymentMethods, rememberPaymentMethod, type CheckoutMethodList } from "../../src/api/paymentMethods";
import { checkoutDiscountRows, type SummaryDiscountKey, checkoutShipping, payableBeforePoints, summaryTotal } from "../../src/checkout/checkoutMath";
import { SellerCheckoutBlock } from "../../src/checkout/SellerCheckoutBlock";
import { PointsInputBlock } from "../../src/checkout/PointsInputBlock";
import { redeemError } from "../../src/checkout/pointsMath";
import { AddressPicker } from "../../src/components/AddressPicker";
import { DeliveryMemoBlock } from "../../src/checkout/DeliveryMemoBlock";
import { toDeliveryNote, type MemoChip } from "../../src/checkout/deliveryMemo";
import { hasLatin } from "../../src/address/validate";
import { useSession } from "../../src/session/SessionProvider";
import { parseBuyNow } from "../../src/checkout/buyNow";

/** Checkout: pays for the server-priced cart, or for one PDP item in buy-now mode, shipped to the selected address. */
export default function CheckoutScreen() {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  const { token } = useSession();
  const { lines, sellers, total: cartTotal } = useCart();
  const params = useLocalSearchParams<{ buyNowSku?: string; buyNowQty?: string; method?: string }>();
  // Buy now checks out only the PDP item; the cart is neither read nor changed (server side too).
  const buyNowItems = parseBuyNow(params.buyNowSku, params.buyNowQty);
  const buyNow = buyNowItems !== null;
  const hasItems = buyNow || lines.length > 0;
  const sellerList = buyNow ? [] : sellers;
  const [addressId, setAddressId] = useState<string | undefined>(undefined);
  const [detailHasLetters, setDetailHasLetters] = useState(false);
  const [memo, setMemo] = useState<{ codes: MemoChip[]; entrance: string }>({ codes: [], entrance: "" });
  const [busy, setBusy] = useState(false);
  const [methodList, setMethodList] = useState<CheckoutMethodList | null>(null);
  const [selection, setSelection] = useState<PayMethodCode | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [wallet, setWallet] = useState<WalletCoupon[]>([]);
  // null: the buyer has not picked coupons, so the server applies its largest-discount combination.
  const [manualIds, setManualIds] = useState<string[] | null>(null);
  const [couponSheetOpen, setCouponSheetOpen] = useState(false);
  const [preview, setPreview] = useState<CheckoutPreview | null>(null);
  const [balance, setBalance] = useState<PointsBalance | null>(null);
  const [points, setPoints] = useState(0);
  const [bank, setBank] = useState<string | null>(null);
  // Korean card / bank transfer: the English guide (c-kr-guide) shows before the PG window opens.
  const [guide, setGuide] = useState<TossClientParams | null>(null);
  // One key per checkout attempt: a double tap or retry reuses it. Changing coupons starts a new attempt.
  const idemKey = useRef(newIdempotencyKey());
  // Server preview is what gets charged; the cart's per-seller quotes cover the moment before it loads.
  const total = buyNow ? (preview?.itemsKrw ?? 0) : cartTotal;
  const shipping = preview?.shippingKrw ?? checkoutShipping(sellerList);
  const notice = paymentNotice(selection);
  // Bank transfer needs a bank before Pay (c-checkout-bank).
  const bankMissing = selection === "BANK_TRANSFER" && !isTransferBank(bank);
  const discount = preview?.discountKrw ?? 0;
  const pointsApplied = preview?.pointsKrw ?? 0;
  // Points cover the order after coupons and shipping, the same base the server caps against.
  const beforePoints = payableBeforePoints(total, discount, shipping);
  const finalTotal = summaryTotal(preview, beforePoints - pointsApplied);
  // Invalid typed amounts (under 1,000P, over balance or cap) are never sent to the server.
  const validPoints = balance && redeemError(points, balance.balance, beforePoints) === null ? points : 0;

  useEffect(() => {
    if (token) void listMyCoupons(token).then(setWallet).catch(() => setWallet([]));
    if (token) void getPointsBalance(token).then(setBalance).catch(() => setBalance(null));
    if (token)
      void listPaymentMethods(token)
        .then((list) => {
          setMethodList(list);
          // The failed-payment screen asks for a method (c-pay-fail alternatives); otherwise the server preselection.
          const asked = list.methods.find((m) => m.method === params.method)?.method ?? null;
          setSelection(mvpPreselect(list.methods, asked ?? list.preselected));
        })
        .catch(() => setMethodList(null));
  }, [token, params.method]);

  // Coupons in effect are the ones the server quoted, so what the buyer sees is what gets charged.
  const couponIds = manualIds ?? preview?.couponIds ?? [];
  const usable = usableCoupons(wallet, new Date());
  const bestIds = pickBestCombo(usable, total);
  const bestApplied =
    manualIds === null || (bestIds.length > 0 && bestIds.length === couponIds.length && bestIds.every((id) => couponIds.includes(id)));
  // Split rows need the server split; without it, one unsplit coupon row plus points.
  const rows = checkoutDiscountRows(preview);

  const buyNowKey = buyNowItems ? `${buyNowItems[0]?.skuId}:${buyNowItems[0]?.qty}` : "";
  useEffect(() => {
    if (!token || !hasItems) return;
    previewCheckout(token, manualIds, validPoints, buyNowItems ?? [])
      .then(setPreview)
      .catch(() => setPreview(null));
    // buyNowItems is derived from buyNowKey; the key is the dependency.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token, manualIds, validPoints, hasItems, buyNowKey]);

  const changeCoupons = (next: string[]) => {
    idemKey.current = newIdempotencyKey();
    setManualIds(next);
  };

  const changePoints = (next: number) => {
    idemKey.current = newIdempotencyKey();
    setPoints(next);
  };

  // Opens the PG with KOVIL guidance floating above it (c-pay-3ds, c-kr-pg).
  const openPg = async (toss: TossClientParams, code: PayMethodCode) => {
    const run = () => requestTossPayment(toss, Platform.OS, toSelection(code, bank));
    const overlay = pgOverlayFor(code, formatKrw(toss.amount), t);
    await (overlay ? withPgOverlay(overlay, run) : run());
  };

  const pay = async () => {
    if (!token || !addressId || !hasItems || !selection || bankMissing || detailHasLetters) return;
    setBusy(true);
    setError(null);
    try {
      const checkout = await createCheckout(token, addressId, idemKey.current, couponIds, validPoints, toDeliveryNote(memo.codes, memo.entrance), buyNowItems ?? []);
      await rememberPaymentMethod(token, selection);
      if (needsKrGuide(selection)) {
        setGuide(checkout.toss);
        return;
      }
      await openPg(checkout.toss, selection);
    } catch (e) {
      setError(t(checkoutErrorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  const continueGuide = async () => {
    if (!guide || !selection) return;
    setBusy(true);
    setError(null);
    try {
      await openPg(guide, selection);
    } catch (e) {
      setError(t(checkoutErrorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  if (guide) {
    return (
      <Screen>
        <KoreanPayGuide busy={busy} onContinue={() => void continueGuide()} />
        {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      </Screen>
    );
  }

  return (
    <View style={styles.root}>
    <Screen bottomInset={PAY_BAR_CLEARANCE}>
      <Txt variant="title" accessibilityRole="header">{t("order.checkout")}</Txt>
      <Txt variant="bodyLg">{t("order.address")}</Txt>
      {token ? <AddressPicker token={token} selectedId={addressId} onSelect={(a) => { setAddressId(a.id); setDetailHasLetters(hasLatin(a.detail)); }} /> : null}
      {detailHasLetters ? <Txt tone={color.danger} accessibilityRole="alert">{t("order.memo.detailWarning")}</Txt> : null}
      {sellerList.map((seller) => (
        <SellerCheckoutBlock key={seller.sellerId} seller={seller} />
      ))}
      <DeliveryMemoBlock codes={memo.codes} entrance={memo.entrance} onChange={(next) => { idemKey.current = newIdempotencyKey(); setMemo(next); }} />
      <Press onPress={() => setCouponSheetOpen(true)} accessibilityRole="button" accessibilityLabel={t("promo.checkout.applyTitle")}>
        <GlassCard>
          <Row
            label={t("promo.checkout.open", { count: usable.length })}
            value={couponIds.length > 0 ? `-${formatKrw(discount)}` : t("promo.checkout.none")}
            tone={couponIds.length > 0 ? color.savings.text : undefined}
          />
        </GlassCard>
      </Press>
      <CouponSheet
        visible={couponSheetOpen}
        onClose={() => setCouponSheetOpen(false)}
        coupons={usable}
        selected={couponIds}
        itemsKrw={total}
        onChange={changeCoupons}
      />
      {balance && balance.balance > 0 ? (
        <PointsInputBlock balance={balance.balance} payableKrw={beforePoints} value={points} onChange={changePoints} />
      ) : null}
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
        <Row label={t("shop.subtotal")} value={formatKrw(total)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} tone={shipping === 0 ? color.savings.text : undefined} />
        {rows.map((r) => (
          <Row key={r.key} label={t(DISCOUNT_LABEL[r.key])} value={`-${formatKrw(r.krw)}`} tone={color.savings.text} />
        ))}
        {bestApplied ? <Txt variant="caption" dim>{t("promo.checkout.bestCombo")}</Txt> : null}
        <Row label={t("shop.total")} value={formatKrw(finalTotal)} strong />
      </Glass>
      {methodList ? (
        <PaymentMethodPicker
          methods={methodList.methods}
          value={selection}
          lastUsed={methodList.lastUsed}
          onChange={setSelection}
        />
      ) : null}
      {selection === "BANK_TRANSFER" ? <BankPicker value={bank} onChange={setBank} /> : null}
      {notice ? <PaymentNotice kind={notice} /> : null}
      {preview?.hasCosmetics ? <Txt variant="caption" tone={color.danger}>{t("order.cosmeticNoReturn")}</Txt> : null}
      {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      <Txt variant="caption" dim>{t("order.mailOrderIntermediary")}</Txt>
      <Txt variant="caption" dim>{t("order.bankAppNotice")}</Txt>
    </Screen>
    {/* Prototype v1.3 payBar: pink Pay on a white dock, always reachable above the safe area. */}
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]}>
      {finalTotal > 0 ? (
        <Txt variant="caption" dim style={{ textAlign: "center", marginBottom: space.xs }}>
          {t("order.earnUpTo", { points: reviewRewardMax(finalTotal).toLocaleString("en-US") })}
        </Txt>
      ) : null}
      <Button
        label={busy ? t("order.paying") : t("order.payAmount", { amount: formatKrw(finalTotal) })}
        kind="pay"
        busy={busy}
        disabled={!addressId || !hasItems || !selection || validPoints !== points || bankMissing || detailHasLetters}
        onPress={() => void pay()}
      />
    </View>
    </View>
  );
}

/** Discount row labels in fixed order: store coupon, Kovil coupon, points; `total` is the unsplit fallback. */
const DISCOUNT_LABEL: Record<SummaryDiscountKey, string> = {
  seller: "promo.checkout.storeCoupon",
  platform: "promo.checkout.kovilCoupon",
  points: "promo.checkout.points",
  total: "promo.checkout.couponLine",
};

function Row({ label, value, strong, tone }: { label: string; value: string; strong?: boolean; tone?: string | undefined }) {
  return (
    <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
      <Txt dim={!strong} variant={strong ? "bodyLg" : "body"}>{label}</Txt>
      <Txt variant={strong ? "bodyLg" : "body"} tone={tone}>{value}</Txt>
    </View>
  );
}

// Room for the pay dock: its button plus padding and safe area, so the last row is never hidden.
const PAY_BAR_CLEARANCE = 120;

const styles = StyleSheet.create({
  root: { flex: 1 },
  dock: {
    position: "absolute",
    start: 0,
    end: 0,
    bottom: 0,
    paddingHorizontal: space.lg,
    paddingTop: space.sm,
    backgroundColor: color.light.bg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: color.line,
  },
});
