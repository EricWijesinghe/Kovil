import { Button, Chip, Field, GlassCard, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import { claimCoupon, listMyCoupons, type WalletCoupon } from "../api/coupons";
import { useT } from "../i18n";
import {
  EXPIRING_WINDOW_DAYS, WALLET_STATES, claimErrorKey, expiringSoon, expiryChipDays, filterByState, filterWallet,
  type WalletState, type WalletTab,
} from "./couponMath";

const TABS: WalletTab[] = ["ALL", "KOVIL", "STORE"];

/** Pink D-n chip for coupons expiring within three days. */
export function ExpiryChip({ days }: { days: number }) {
  const { t } = useT();
  return (
    <View style={{ alignSelf: "flex-start", borderRadius: radius.pill, backgroundColor: color.savings.bg, paddingHorizontal: space.sm, paddingVertical: 2 }}>
      <Txt variant="caption" tone={color.savings.onBg} style={{ fontWeight: "700" }}>{t("promo.wallet.dDay", { days })}</Txt>
    </View>
  );
}

/** One wallet row: issuer, name, value, expiry and D-n chip. Use sends the buyer to shop. */
function CouponRowCard({ coupon, now, showUse }: { coupon: WalletCoupon; now: Date; showUse: boolean }) {
  const { t } = useT();
  const days = expiryChipDays(coupon.endsAt, now);
  return (
    <GlassCard>
      <Txt variant="caption" dim>{coupon.funding === "PLATFORM" ? t("promo.wallet.issuerKovil") : (coupon.issuerName ?? t("promo.wallet.issuerStore"))}</Txt>
      <Txt variant="bodyLg">{coupon.name}</Txt>
      <Txt variant="caption" dim>
        {coupon.kind === "FIXED" ? t("promo.wallet.off", { amount: formatKrw(coupon.valueKrw ?? 0) }) : t("promo.wallet.percentOff", { percent: coupon.percent ?? 0 })}
        {coupon.minSpendKrw > 0 ? ` · ${t("promo.wallet.minSpend", { amount: formatKrw(coupon.minSpendKrw) })}` : ""}
      </Txt>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
        <Txt variant="caption" dim>{t("promo.wallet.expires", { date: new Date(coupon.endsAt).toLocaleDateString() })}</Txt>
        {days !== null ? <ExpiryChip days={days} /> : null}
      </View>
      {showUse ? <Button label={t("promo.wallet.use")} kind="glass" onPress={() => router.push("/(shop)/(tabs)")} /> : null}
    </GlassCard>
  );
}

/**
 * Buyer coupon wallet: funding tabs (All / Kovil / Store), state chips (Available / Used / Expired),
 * an expiring-soon group with Use buttons, and a code field to add more.
 */
export function CouponWallet({ token }: { token: string }) {
  const { t } = useT();
  const [coupons, setCoupons] = useState<WalletCoupon[]>([]);
  const [tab, setTab] = useState<WalletTab>("ALL");
  const [state, setState] = useState<WalletState>("AVAILABLE");
  const [code, setCode] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = () => listMyCoupons(token).then(setCoupons).catch(() => setMessage(t("promo.errors.GENERIC")));
  useEffect(() => {
    void load();
    // load is recreated each render; it only depends on the token.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  const claim = async () => {
    setBusy(true);
    setMessage(null);
    try {
      await claimCoupon(token, code.trim());
      setCode("");
      setMessage(t("promo.wallet.claimed"));
      await load();
    } catch (error) {
      setMessage(t(claimErrorKey(error instanceof ApiError ? error.code : undefined)));
    } finally {
      setBusy(false);
    }
  };

  const now = new Date();
  const expiring = expiringSoon(coupons, now);
  const shown = filterWallet(filterByState(coupons, state, now), tab);

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title">{t("promo.wallet.title")}</Txt>
      <View accessibilityRole="tablist" style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {WALLET_STATES.map((key) => (
          <Chip key={key} label={t(`promo.wallet.stateTabs.${key.toLowerCase()}`)} selected={state === key} onPress={() => setState(key)} />
        ))}
      </View>
      <View accessibilityRole="tablist" style={{ flexDirection: "row", gap: space.sm }}>
        {TABS.map((key) => (
          <Chip key={key} label={t(`promo.wallet.tabs.${key.toLowerCase()}`)} selected={tab === key} onPress={() => setTab(key)} />
        ))}
      </View>
      <Field label={t("promo.wallet.claimLabel")} value={code} onChangeText={setCode} autoCapitalize="characters" />
      <Button label={t("promo.wallet.claimButton")} kind="glass" busy={busy} disabled={code.trim().length < 4} onPress={() => void claim()} />
      {message ? <Txt accessibilityRole="alert">{message}</Txt> : null}
      {state === "AVAILABLE" && expiring.length > 0 ? (
        <GlassCard strong>
          <Txt accessibilityRole="alert">{t("promo.wallet.expiringSoon", { days: EXPIRING_WINDOW_DAYS, count: expiring.length })}</Txt>
          {expiring.map((c) => <CouponRowCard key={`soon-${c.id}`} coupon={c} now={now} showUse />)}
        </GlassCard>
      ) : null}
      {shown.length === 0 ? <Txt dim>{t("promo.wallet.empty")}</Txt> : null}
      {shown.map((c) => <CouponRowCard key={c.id} coupon={c} now={now} showUse={state === "AVAILABLE"} />)}
    </View>
  );
}
