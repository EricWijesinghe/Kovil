import { Button, Glass, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { useEffect, useRef, useState } from "react";
import { Platform, View } from "react-native";
import { useLocalSearchParams } from "expo-router";
import { createCheckout, newIdempotencyKey } from "../../src/api/commerce";
import { listMyCoupons, previewCheckout, type CheckoutPreview, type WalletCoupon } from "../../src/api/coupons";
import { getPointsBalance, type PointsBalance } from "../../src/api/points";
import { useCart } from "../../src/cart/CartProvider";
import { CouponApplyPanel } from "../../src/coupons/CouponApplyPanel";
import { discountLines, pickBestCombo, usableCoupons } from "../../src/coupons/couponMath";
import { useT } from "../../src/i18n";
import { requestTossPayment } from "../../src/payment/toss";
import { checkoutErrorKey } from "../../src/payment/checkoutError";
import { needsKoreanIdGuide, paymentNotice, parseMethodParam, toSelection, type PayMethodCode } from "../../src/payment/methods";
import { PaymentMethodPicker } from "../../src/components/PaymentMethodPicker";
import { PaymentNotice } from "../../src/components/PaymentNotice";
import { listPaymentMethods, rememberPaymentMethod, type CheckoutMethodList } from "../../src/api/paymentMethods";
import { checkoutShipping } from "../../src/checkout/checkoutMath";
import { SellerCheckoutBlock } from "../../src/checkout/SellerCheckoutBlock";
import { KoreanPaymentGuide } from "../../src/checkout/KoreanPaymentGuide";
import { PointsInputBlock } from "../../src/checkout/PointsInputBlock";
import { redeemError } from "../../src/checkout/pointsMath";
import { AddressPicker } from "../../src/components/AddressPicker";
import { useSession } from "../../src/session/SessionProvider";

/** Checkout: pays for the server-priced cart shipped to the selected address-book entry. */
export default function CheckoutScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { lines, sellers, total } = useCart();
  // Deep link from the fail screen ("Use a Korean card"); read once, the buyer's own picks win afterwards.
  const { method: methodParam } = useLocalSearchParams<{ method?: string }>();
  const requestedMethod = useRef(parseMethodParam(methodParam));
  const [guideOpen, setGuideOpen] = useState(false);
  const [addressId, setAddressId] = useState<string | undefined>(undefined);
  const [busy, setBusy] = useState(false);
  const [methodList, setMethodList] = useState<CheckoutMethodList | null>(null);
  const [selection, setSelection] = useState<PayMethodCode | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [wallet, setWallet] = useState<WalletCoupon[]>([]);
  const [couponIds, setCouponIds] = useState<string[]>([]);
  const [preview, setPreview] = useState<CheckoutPreview | null>(null);
  const [balance, setBalance] = useState<PointsBalance | null>(null);
  const [points, setPoints] = useState(0);
  // One key per checkout attempt: a double tap or retry reuses it. Changing coupons starts a new attempt.
  const idemKey = useRef(newIdempotencyKey());
  const shipping = checkoutShipping(sellers);
  const notice = paymentNotice(selection);
  const discount = preview?.discountKrw ?? 0;
  const pointsApplied = preview?.pointsKrw ?? 0;
  // Invalid typed amounts (under 1,000P, over balance or cap) are never sent to the server.
  const validPoints = balance && redeemError(points, balance.balance, total) === null ? points : 0;

  useEffect(() => {
    if (token) void listMyCoupons(token).then(setWallet).catch(() => setWallet([]));
    if (token) void getPointsBalance(token).then(setBalance).catch(() => setBalance(null));
    if (token)
      void listPaymentMethods(token)
        .then((list) => {
          setMethodList(list);
          const requested = requestedMethod.current;
          setSelection(requested && list.methods.some((m) => m.method === requested) ? requested : list.preselected);
        })
        .catch(() => setMethodList(null));
  }, [token]);

  // Best combo is applied once when the wallet loads; the buyer can change the selection afterwards.
  const autoApplied = useRef(false);
  useEffect(() => {
    if (autoApplied.current || wallet.length === 0) return;
    autoApplied.current = true;
    setCouponIds(pickBestCombo(usableCoupons(wallet, new Date()), total));
  }, [wallet, total]);

  const usable = usableCoupons(wallet, new Date());
  const bestIds = pickBestCombo(usable, total);
  const bestApplied = bestIds.length > 0 && bestIds.length === couponIds.length && bestIds.every((id) => couponIds.includes(id));
  // Split rows need the server split; without it, show one unsplit coupon discount row.
  const rows: { key: keyof typeof DISCOUNT_LABEL; krw: number }[] = preview && preview.sellerDiscountKrw !== undefined && preview.platformDiscountKrw !== undefined
    ? discountLines({ sellerKrw: preview.sellerDiscountKrw, platformKrw: preview.platformDiscountKrw, pointsKrw: pointsApplied })
    : [
        ...(discount > 0 ? [{ key: "total" as const, krw: discount }] : []),
        ...(pointsApplied > 0 ? [{ key: "points" as const, krw: pointsApplied }] : []),
      ];

  useEffect(() => {
    if (!token || lines.length === 0) return;
    previewCheckout(token, couponIds, validPoints)
      .then(setPreview)
      .catch(() => setPreview(null));
  }, [token, couponIds, validPoints, lines.length]);

  const changeCoupons = (next: string[]) => {
    idemKey.current = newIdempotencyKey();
    setCouponIds(next);
  };

  const changePoints = (next: number) => {
    idemKey.current = newIdempotencyKey();
    setPoints(next);
  };

  const pay = async () => {
    if (!token || !addressId || lines.length === 0 || !selection) return;
    setBusy(true);
    setError(null);
    try {
      const checkout = await createCheckout(token, addressId, idemKey.current, couponIds, validPoints);
      await rememberPaymentMethod(token, selection);
      await requestTossPayment(checkout.toss, Platform.OS, toSelection(selection));
    } catch (e) {
      setError(t(checkoutErrorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  // Korean-identity methods show the English guide first; "continue" on the guide is the pay tap.
  const payOrGuide = () => {
    if (needsKoreanIdGuide(selection)) setGuideOpen(true);
    else void pay();
  };

  if (guideOpen) {
    return (
      <Screen calm>
        <KoreanPaymentGuide
          onContinue={() => {
            setGuideOpen(false);
            void pay();
          }}
          onBack={() => setGuideOpen(false)}
        />
      </Screen>
    );
  }

  return (
    <Screen calm>
      <Txt variant="title">{t("order.checkout")}</Txt>
      <Txt variant="bodyLg">{t("order.address")}</Txt>
      {token ? <AddressPicker token={token} selectedId={addressId} onSelect={(a) => setAddressId(a.id)} /> : null}
      {sellers.map((seller) => (
        <SellerCheckoutBlock key={seller.sellerId} seller={seller} />
      ))}
      <CouponApplyPanel coupons={usable} selected={couponIds} onChange={changeCoupons} />
      {balance && balance.balance > 0 ? (
        <PointsInputBlock balance={balance.balance} itemsKrw={total} value={points} onChange={changePoints} />
      ) : null}
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
        <Row label={t("shop.subtotal")} value={formatKrw(total)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} tone={shipping === 0 ? color.savings.text : undefined} />
        {rows.map((r) => (
          <Row key={r.key} label={t(DISCOUNT_LABEL[r.key])} value={`-${formatKrw(r.krw)}`} tone={color.savings.text} />
        ))}
        {bestApplied ? <Txt variant="caption" dim>{t("promo.checkout.bestCombo")}</Txt> : null}
        <Row label={t("shop.total")} value={formatKrw(total + shipping - discount - pointsApplied)} strong />
      </Glass>
      {methodList ? (
        <PaymentMethodPicker
          methods={methodList.methods}
          value={selection}
          lastUsed={methodList.lastUsed}
          onChange={setSelection}
        />
      ) : null}
      {notice ? <PaymentNotice kind={notice} /> : null}
      {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      <Button
        label={busy ? t("order.paying") : t("order.payNow")}
        kind="pay"
        busy={busy}
        disabled={!addressId || lines.length === 0 || !selection || validPoints !== points}
        onPress={payOrGuide}
      />
    </Screen>
  );
}

/** Discount row labels in fixed order: store coupon, Kovil coupon, points; `total` is the unsplit fallback. */
const DISCOUNT_LABEL = {
  seller: "promo.checkout.storeCoupon",
  platform: "promo.checkout.kovilCoupon",
  points: "promo.checkout.points",
  total: "promo.checkout.discount",
} as const;

function Row({ label, value, strong, tone }: { label: string; value: string; strong?: boolean; tone?: string | undefined }) {
  return (
    <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
      <Txt dim={!strong} variant={strong ? "bodyLg" : "body"}>{label}</Txt>
      <Txt variant={strong ? "bodyLg" : "body"} tone={tone}>{value}</Txt>
    </View>
  );
}
