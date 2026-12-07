import { Button, Field, GlassCard, Txt, formatKrw, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { claimCoupon, listMyCoupons, type WalletCoupon } from "../api/coupons";
import { useT } from "../i18n";

/** Buyer coupon wallet: owned coupons plus a code field to add more. */
export function CouponWallet({ token }: { token: string }) {
  const { t } = useT();
  const [coupons, setCoupons] = useState<WalletCoupon[]>([]);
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

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title">{t("promo.wallet.title")}</Txt>
      <Field label={t("promo.wallet.claimLabel")} value={code} onChangeText={setCode} autoCapitalize="characters" />
      <Button label={t("promo.wallet.claimButton")} kind="glass" busy={busy} disabled={code.trim().length < 4} onPress={() => void claim()} />
      {message ? <Txt accessibilityRole="alert">{message}</Txt> : null}
      {coupons.length === 0 ? <Txt dim>{t("promo.wallet.empty")}</Txt> : null}
      {coupons.map((c) => (
        <GlassCard key={c.id}>
          <Txt variant="bodyLg">{c.name}</Txt>
          <Txt variant="caption" dim>
            {c.kind === "FIXED" ? t("promo.wallet.off", { amount: formatKrw(c.valueKrw ?? 0) }) : t("promo.wallet.percentOff", { percent: c.percent ?? 0 })}
            {c.minSpendKrw > 0 ? ` · ${t("promo.wallet.minSpend", { amount: formatKrw(c.minSpendKrw) })}` : ""}
          </Txt>
          <Txt variant="caption" dim>{t("promo.wallet.expires", { date: new Date(c.endsAt).toLocaleDateString() })}</Txt>
        </GlassCard>
      ))}
    </View>
  );
}
