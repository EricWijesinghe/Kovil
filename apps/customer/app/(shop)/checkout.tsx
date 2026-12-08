import { Button, Glass, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { useEffect, useRef, useState } from "react";
import { Platform, View } from "react-native";
import { createCheckout, newIdempotencyKey } from "../../src/api/commerce";
import { listMyCoupons, previewCheckout, type CheckoutPreview, type WalletCoupon } from "../../src/api/coupons";
import { useCart } from "../../src/cart/CartProvider";
import { shippingFee } from "../../src/cart/math";
import { CouponApplyPanel } from "../../src/coupons/CouponApplyPanel";
import { discountLines, pickBestCombo, usableCoupons } from "../../src/coupons/couponMath";
import { useT } from "../../src/i18n";
import { requestTossPayment } from "../../src/payment/toss";
import { paymentNotice, toSelection, type PayMethodCode } from "../../src/payment/methods";
import { PaymentMethodPicker } from "../../src/components/PaymentMethodPicker";
import { PaymentNotice } from "../../src/components/PaymentNotice";
import { listPaymentMethods, rememberPaymentMethod, type CheckoutMethodList } from "../../src/api/paymentMethods";
import { SellerIdentityBlocks } from "../../src/checkout/SellerIdentityBlocks";
import { AddressPicker } from "../../src/components/AddressPicker";
import { useSession } from "../../src/session/SessionProvider";

/** Checkout: pays for the server-priced cart shipped to the selected address-book entry. */
export default function CheckoutScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { lines, sellers, total } = useCart();
  const [addressId, setAddressId] = useState<string | undefined>(undefined);
  const [busy, setBusy] = useState(false);
  const [methodList, setMethodList] = useState<CheckoutMethodList | null>(null);
  const [selection, setSelection] = useState<PayMethodCode | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [wallet, setWallet] = useState<WalletCoupon[]>([]);
  const [couponIds, setCouponIds] = useState<string[]>([]);
  const [preview, setPreview] = useState<CheckoutPreview | null>(null);
  // One key per checkout attempt: a double tap or retry reuses it. Changing coupons starts a new attempt.
  const idemKey = useRef(newIdempotencyKey());
  const shipping = shippingFee(total);
  const notice = paymentNotice(selection);
  const discount = preview?.discountKrw ?? 0;

  useEffect(() => {
    if (token) void listMyCoupons(token).then(setWallet).catch(() => setWallet([]));
    if (token)
      void listPaymentMethods(token)
        .then((list) => {
          setMethodList(list);
          setSelection(list.preselected);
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
    ? discountLines({ sellerKrw: preview.sellerDiscountKrw, platformKrw: preview.platformDiscountKrw, pointsKrw: 0 })
    : discount > 0 ? [{ key: "total", krw: discount }] : [];

  useEffect(() => {
    if (!token || lines.length === 0) return;
    previewCheckout(token, couponIds)
      .then(setPreview)
      .catch(() => setPreview(null));
  }, [token, couponIds, lines.length]);

  const changeCoupons = (next: string[]) => {
    idemKey.current = newIdempotencyKey();
    setCouponIds(next);
  };

  const pay = async () => {
    if (!token || !addressId || lines.length === 0 || !selection) return;
    setBusy(true);
    setError(null);
    try {
      const checkout = await createCheckout(token, addressId, idemKey.current, couponIds);
      await rememberPaymentMethod(token, selection);
      await requestTossPayment(checkout.toss, Platform.OS, toSelection(selection));
    } catch (e) {
      setError(e instanceof Error && e.message === "NATIVE_UNSUPPORTED" ? t("order.nativePaymentPending") : t("order.checkoutError"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen calm>
      <Txt variant="title">{t("order.checkout")}</Txt>
      <Txt variant="bodyLg">{t("order.address")}</Txt>
      {token ? <AddressPicker token={token} selectedId={addressId} onSelect={(a) => setAddressId(a.id)} /> : null}
      <SellerIdentityBlocks sellers={sellers} />
      <CouponApplyPanel coupons={usable} selected={couponIds} onChange={changeCoupons} />
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
        <Row label={t("shop.subtotal")} value={formatKrw(total)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} tone={shipping === 0 ? color.savings.text : undefined} />
        {rows.map((r) => (
          <Row key={r.key} label={t(DISCOUNT_LABEL[r.key])} value={`-${formatKrw(r.krw)}`} tone={color.savings.text} />
        ))}
        {bestApplied ? <Txt variant="caption" dim>{t("promo.checkout.bestCombo")}</Txt> : null}
        <Row label={t("shop.total")} value={formatKrw(total + shipping - discount)} strong />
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
        disabled={!addressId || lines.length === 0 || !selection}
        onPress={() => void pay()}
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
