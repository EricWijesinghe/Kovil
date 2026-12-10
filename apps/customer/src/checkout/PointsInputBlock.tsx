import { Button, Field, Glass, Txt, radius, space } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import { MIN_USE_POINTS, maxRedeemable, parsePoints, redeemError, type RedeemError } from "./pointsMath";

const ERROR_KEY: Record<RedeemError, string> = {
  BELOW_MIN: "points.redeem.minError",
  ABOVE_CAP: "points.redeem.capError",
  INSUFFICIENT: "points.redeem.balanceError",
};

/** Checkout points block: type or "use all" in whole points, then Apply commits the amount under the server's floor and cap. */
export function PointsInputBlock({ balance, payableKrw, value, onChange }: {
  balance: number;
  /** Order amount the points come off (items less coupons, plus shipping). */
  payableKrw: number;
  /** Applied amount; only changes through Apply, so checkout never sends an unapplied draft. */
  value: number;
  onChange: (points: number) => void;
}) {
  const { t } = useT();
  const [draft, setDraft] = useState(value);
  const max = maxRedeemable(balance, payableKrw);
  const error = redeemError(draft, balance, payableKrw);
  const fmt = (n: number) => n.toLocaleString();
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <Txt variant="bodyLg">{t("points.redeem.title")}</Txt>
      <Txt variant="caption" dim>{t("points.redeem.balance", { points: fmt(balance) })}</Txt>
      <Field
        label={t("points.redeem.inputLabel")}
        value={draft === 0 ? "" : String(draft)}
        onChangeText={(text) => setDraft(parsePoints(text))}
        keyboardType="number-pad"
        error={error ? t(ERROR_KEY[error], { min: fmt(MIN_USE_POINTS), balance: fmt(balance) }) : undefined}
      />
      <Button
        label={draft > 0 && draft === max ? t("points.redeem.usedAll") : t("points.redeem.useAll")}
        kind="glass"
        disabled={max < MIN_USE_POINTS}
        onPress={() => setDraft(max)}
      />
      <Button label={t("points.redeem.apply")} kind="primary" disabled={error !== null} onPress={() => onChange(draft)} />
      {error === null && value > 0 && draft === value ? (
        <Txt variant="caption" dim>{t("points.redeem.applied", { points: fmt(value), left: fmt(balance - value) })}</Txt>
      ) : null}
    </Glass>
  );
}
