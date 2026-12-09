import { Button, color, Failed, Field, GlassCard, listEntering, ListSkeleton, Price, Screen, Txt } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import {
  cancelPeriodDiscount,
  createPeriodDiscount,
  listPeriodDiscounts,
  type PeriodDiscount,
} from "../../../api/periodDiscount";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { discountedPriceKrw, parsePercent, parsePrePrice, parseWindow } from "./discountRules";

/** Seller time-limited discount: rate and window. The pre-discount price is the current selling price. */
export default function SellerDiscount() {
  const { t } = useT();
  const { token } = useSession();
  const { id, price } = useLocalSearchParams<{ id: string; price: string }>();
  const reduced = useReducedMotion() ?? false;
  const prePrice = parsePrePrice(price);
  const [discounts, setDiscounts] = useState<PeriodDiscount[]>([]);
  const [percentText, setPercentText] = useState("");
  const [startsAt, setStartsAt] = useState("");
  const [endsAt, setEndsAt] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [loaded, setLoaded] = useState(false);
  const [loadFailed, setLoadFailed] = useState(false);

  const percent = parsePercent(percentText);
  const preview = percent === null || prePrice === null ? null : discountedPriceKrw(prePrice, percent);

  const reload = useCallback(() => {
    setLoadFailed(false);
    return listPeriodDiscounts(token, id).then(
      (list) => {
        setDiscounts(list);
        setLoaded(true);
      },
      () => setLoadFailed(true),
    );
  }, [token, id]);
  useEffect(() => {
    void reload();
  }, [reload]);

  const start = async () => {
    const range = parseWindow(startsAt, endsAt, new Date());
    if (percent === null || range === null) {
      setError(t("sellerDiscount.invalid"));
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await createPeriodDiscount(token, id, { percent, ...range });
      await reload();
    } catch {
      setError(t("sellerDiscount.saveFailed"));
    } finally {
      setBusy(false);
    }
  };

  const end = async (discountId: string) => {
    setError(null);
    try {
      await cancelPeriodDiscount(token, id, discountId);
      await reload();
    } catch {
      setError(t("sellerDiscount.saveFailed"));
    }
  };

  return (
    <Screen>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerDiscount.title")}</Txt>
        <Txt variant="caption" dim>{t("sellerDiscount.preDiscountNote")}</Txt>
        {prePrice !== null ? <Price krw={prePrice} /> : null}
        <Field label={t("sellerDiscount.percent")} value={percentText} onChangeText={setPercentText} keyboardType="number-pad" />
        <Field label={t("sellerDiscount.startsAt")} value={startsAt} onChangeText={setStartsAt} placeholder="2026-12-09T00:00:00Z" />
        <Field label={t("sellerDiscount.endsAt")} value={endsAt} onChangeText={setEndsAt} placeholder="2026-12-14T23:59:00Z" />
        {preview !== null ? (
          <>
            <Txt variant="caption" dim>{t("sellerDiscount.discountedPrice")}</Txt>
            <Price krw={preview} />
          </>
        ) : null}
        {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
        <Button label={t("sellerDiscount.start")} kind="primary" busy={busy} disabled={busy} onPress={start} />
      </GlassCard>
      {loadFailed ? <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={() => void reload()} /> : null}
      {!loaded && !loadFailed ? <ListSkeleton rows={2} /> : null}
      {discounts.map((d, i) => (
        <Animated.View key={d.id} entering={listEntering(i, reduced)}>
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerDiscount.rate", { percent: d.percent })}</Txt>
            <Txt variant="caption" dim>{t(`sellerDiscount.status.${d.status}`)} · {d.startsAt} – {d.endsAt}</Txt>
            {d.status === "SCHEDULED" || d.status === "ACTIVE" ? (
              <Button label={t("sellerDiscount.endNow")} kind="glass" onPress={() => end(d.id)} />
            ) : null}
          </GlassCard>
        </Animated.View>
      ))}
    </Screen>
  );
}
