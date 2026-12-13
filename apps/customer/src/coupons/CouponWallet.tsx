import { Button, Chip, Field, Press, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { ApiError } from "../api/client";
import { claimCoupon, listMyCoupons, type WalletCoupon } from "../api/coupons";
import { useT } from "../i18n";
import {
  EXPIRING_WINDOW_DAYS, WALLET_STATES, claimErrorKey, expiringSoon, expiryChipDays, filterByState, type WalletState,
} from "./couponMath";

/** Pink D-n chip for coupons expiring within three days. */
export function ExpiryChip({ days }: { days: number }) {
  const { t } = useT();
  return (
    <View style={{ alignSelf: "flex-start", borderRadius: radius.pill, backgroundColor: color.savings.bg, paddingHorizontal: space.sm, paddingVertical: 2 }}>
      <Txt variant="caption" tone={color.savings.onBg} style={{ fontWeight: "700" }}>{t("promo.wallet.dDay", { days })}</Txt>
    </View>
  );
}

/** One wallet row (prototype c-coupons): value, issuer and condition, expiry with D-n chip, and Use. */
function CouponRowCard({ coupon, now, showUse }: { coupon: WalletCoupon; now: Date; showUse: boolean }) {
  const { t } = useT();
  const days = expiryChipDays(coupon.endsAt, now);
  const issuer = coupon.funding === "PLATFORM" ? t("promo.wallet.issuerKovil") : (coupon.issuerName ?? t("promo.wallet.issuerStore"));
  return (
    <View style={styles.card}>
      <View style={{ flex: 1, gap: 2 }}>
        <Txt variant="bodyLg">
          {coupon.kind === "FIXED" ? t("promo.wallet.off", { amount: formatKrw(coupon.valueKrw ?? 0) }) : t("promo.wallet.percentOff", { percent: coupon.percent ?? 0 })}
        </Txt>
        <Txt variant="caption" dim>
          {`${issuer} · ${coupon.name}`}
          {coupon.minSpendKrw > 0 ? ` · ${t("promo.wallet.minSpend", { amount: formatKrw(coupon.minSpendKrw) })}` : ""}
        </Txt>
        <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
          <Txt variant="caption" dim>{t("promo.wallet.expires", { date: new Date(coupon.endsAt).toLocaleDateString() })}</Txt>
          {days !== null ? <ExpiryChip days={days} /> : null}
        </View>
      </View>
      {showUse ? (
        <Press accessibilityRole="button" accessibilityLabel={t("promo.wallet.use")} onPress={() => router.push("/(shop)/(tabs)")}>
          <Txt variant="body" style={{ textDecorationLine: "underline", fontWeight: "600" }}>{t("promo.wallet.use")}</Txt>
        </Press>
      ) : null}
    </View>
  );
}

/** c-coupons (C-69): Available n / Used / Expired chips, coupon rows with Use, then the code field. */
export function CouponWallet({ token }: { token: string }) {
  const { t } = useT();
  const [coupons, setCoupons] = useState<WalletCoupon[]>([]);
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
  const available = filterByState(coupons, "AVAILABLE", now).length;
  const shown = filterByState(coupons, state, now);

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="bodyLg" accessibilityRole="header" style={{ textAlign: "center", fontSize: 17, fontWeight: "700" }}>{t("promo.wallet.title")}</Txt>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} accessibilityRole="tablist" contentContainerStyle={{ gap: space.sm }}>
        {WALLET_STATES.map((key) => (
          <Chip
            key={key}
            label={key === "AVAILABLE" ? t("promo.wallet.stateTabs.availableCount", { count: available }) : t(`promo.wallet.stateTabs.${key.toLowerCase()}`)}
            selected={state === key}
            onPress={() => setState(key)}
          />
        ))}
      </ScrollView>
      {state === "AVAILABLE" && expiring.length > 0 ? (
        <Txt variant="caption" tone={color.savings.onBg} accessibilityRole="alert">{t("promo.wallet.expiringSoon", { days: EXPIRING_WINDOW_DAYS, count: expiring.length })}</Txt>
      ) : null}
      {shown.length === 0 ? <Txt dim>{t("promo.wallet.empty")}</Txt> : null}
      {shown.map((c) => <CouponRowCard key={c.id} coupon={c} now={now} showUse={state === "AVAILABLE"} />)}
      <View style={{ flexDirection: "row", alignItems: "flex-end", gap: space.sm }}>
        <View style={{ flex: 1 }}>
          <Field label={t("promo.wallet.claimLabel")} value={code} onChangeText={setCode} autoCapitalize="characters" />
        </View>
        <Button label={t("promo.wallet.claimButton")} kind="glass" busy={busy} disabled={code.trim().length < 4} onPress={() => void claim()} />
      </View>
      {message ? <Txt accessibilityRole="alert">{message}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.md,
    padding: space.md,
    borderRadius: radius.lg,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: color.line,
    backgroundColor: color.light.bg,
  },
});
