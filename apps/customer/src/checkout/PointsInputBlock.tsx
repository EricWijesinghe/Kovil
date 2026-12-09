import { Button, Field, Glass, Txt, radius, space } from "@kovil/ui";
import { useT } from "../i18n";
import { MIN_USE_POINTS, maxRedeemable, parsePoints, redeemError, type RedeemError } from "./pointsMath";

const ERROR_KEY: Record<RedeemError, string> = {
  BELOW_MIN: "points.redeem.minError",
  ABOVE_CAP: "points.redeem.capError",
  INSUFFICIENT: "points.redeem.balanceError",
};

/** Checkout points block: type or "use all" in whole points, under the server's floor and cap. */
export function PointsInputBlock({ balance, payableKrw, value, onChange }: {
  balance: number;
  /** Order amount the points come off (items less coupons, plus shipping). */
  payableKrw: number;
  value: number;
  onChange: (points: number) => void;
}) {
  const { t } = useT();
  const max = maxRedeemable(balance, payableKrw);
  const error = redeemError(value, balance, payableKrw);
  const fmt = (n: number) => n.toLocaleString();
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <Txt variant="bodyLg">{t("points.redeem.title")}</Txt>
      <Txt variant="caption" dim>{t("points.redeem.balance", { points: fmt(balance) })}</Txt>
      <Field
        label={t("points.redeem.inputLabel")}
        value={value === 0 ? "" : String(value)}
        onChangeText={(text) => onChange(parsePoints(text))}
        keyboardType="number-pad"
        error={error ? t(ERROR_KEY[error], { min: fmt(MIN_USE_POINTS), balance: fmt(balance) }) : undefined}
      />
      {error === null && value > 0 ? (
        <Txt variant="caption" dim>{t("points.redeem.applied", { points: fmt(value), left: fmt(balance - value) })}</Txt>
      ) : null}
      <Button
        label={value > 0 && value === max ? t("points.redeem.usedAll") : t("points.redeem.useAll")}
        kind="glass"
        disabled={max < MIN_USE_POINTS}
        onPress={() => onChange(max)}
      />
    </Glass>
  );
}
