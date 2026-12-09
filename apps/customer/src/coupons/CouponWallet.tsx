import { Button, Chip, Field, GlassCard, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { claimCoupon, listMyCoupons, type WalletCoupon } from "../api/coupons";
import { useT } from "../i18n";
import { EXPIRING_WINDOW_DAYS, expiringSoon, expiryChipDays, filterWallet, type WalletTab } from "./couponMath";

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

function CouponRow({ coupon: c, now }: { coupon: WalletCoupon; now: Date }) {
  const { t } = useT();
  const days = expiryChipDays(c.endsAt, now);
  return (
    <GlassCard>
      <Txt variant="caption" dim>{c.funding === "PLATFORM" ? t("promo.wallet.issuerKovil") : (c.issuerName ?? t("promo.wallet.issuerStore"))}</Txt>
      <Txt variant="bodyLg">{c.name}</Txt>
      <Txt variant="caption" dim>
        {c.kind === "FIXED" ? t("promo.wallet.off", { amount: formatKrw(c.valueKrw ?? 0) }) : t("promo.wallet.percentOff", { percent: c.percent ?? 0 })}
        {c.minSpendKrw > 0 ? ` · ${t("promo.wallet.minSpend", { amount: formatKrw(c.minSpendKrw) })}` : ""}
      </Txt>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
        <Txt variant="caption" dim>{t("promo.wallet.expires", { date: new Date(c.endsAt).toLocaleDateString() })}</Txt>
        {days !== null ? <ExpiryChip days={days} /> : null}
      </View>
    </GlassCard>
  );
}

/** Buyer coupon wallet: All / Kovil / Store tabs, an expiring-soon group first, then the rest, plus a code field to add more. */
export function CouponWallet({ token }: { token: string }) {
  const { t } = useT();
  const [coupons, setCoupons] = useState<WalletCoupon[]>([]);
  const [tab, setTab] = useState<WalletTab>("ALL");
  const [code, setCode] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = () => listMyCoupons(token).then(setCoupons).catch(() => setMessage(t("promo.errors.COUPON_INVALID")));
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
    } catch {
      setMessage(t("promo.errors.COUPON_INVALID"));
    } finally {
      setBusy(false);
    }
  };

  const now = new Date();
  const expiring = filterWallet(expiringSoon(coupons, now), tab);
  const expiringIds = new Set(expiring.map((c) => c.id));
  const shown = filterWallet(coupons, tab).filter((c) => !expiringIds.has(c.id));

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title">{t("promo.wallet.title")}</Txt>
      <View accessibilityRole="tablist" style={{ flexDirection: "row", gap: space.sm }}>
        {TABS.map((key) => (
          <Chip key={key} label={t(`promo.wallet.tabs.${key.toLowerCase()}`)} selected={tab === key} onPress={() => setTab(key)} />
        ))}
      </View>
      <Field label={t("promo.wallet.claimLabel")} value={code} onChangeText={setCode} autoCapitalize="characters" />
      <Button label={t("promo.wallet.claimButton")} kind="glass" busy={busy} disabled={code.trim().length < 4} onPress={() => void claim()} />
      {message ? <Txt accessibilityRole="alert">{message}</Txt> : null}
      {expiring.length > 0 ? (
        <View style={{ gap: space.sm }}>
          <Txt variant="bodyLg">{t("promo.wallet.expiringTitle")}</Txt>
          <Txt variant="caption" dim accessibilityRole="alert">{t("promo.wallet.expiringSoon", { days: EXPIRING_WINDOW_DAYS, count: expiring.length })}</Txt>
          {expiring.map((c) => <CouponRow key={c.id} coupon={c} now={now} />)}
        </View>
      ) : null}
      {shown.length === 0 && expiring.length === 0 ? <Txt dim>{t("promo.wallet.empty")}</Txt> : null}
      {shown.map((c) => <CouponRow key={c.id} coupon={c} now={now} />)}
    </View>
  );
}
