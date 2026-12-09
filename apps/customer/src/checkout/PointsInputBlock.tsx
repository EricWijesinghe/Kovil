import { Button, Field, Glass, Txt, radius, space } from "@kovil/ui";
import { useT } from "../i18n";
import { MIN_USE_POINTS, maxRedeemable, parsePoints, redeemError, type RedeemError } from "./pointsMath";

const ERROR_KEY: Record<RedeemError, string> = {
  BELOW_MIN: "points.redeem.minError",
  ABOVE_CAP: "points.redeem.capError",
  INSUFFICIENT: "points.redeem.balanceError",
};

/** Checkout points block: type or "use all" in whole points, under the server's floor and cap. */
export function PointsInputBlock({ balance, itemsKrw, value, onChange }: {
  balance: number;
  itemsKrw: number;
  value: number;
  onChange: (points: number) => void;
}) {
  const { t } = useT();
  const max = maxRedeemable(balance, itemsKrw);
  const error = redeemError(value, balance, itemsKrw);
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <Txt variant="bodyLg">{t("points.redeem.title")}</Txt>
      <Txt variant="caption" dim>{t("points.redeem.balance", { points: balance.toLocaleString() })}</Txt>
      <Field
        label={t("points.redeem.inputLabel")}
        value={value === 0 ? "" : String(value)}
        onChangeText={(text) => onChange(parsePoints(text))}
        keyboardType="number-pad"
        error={error ? t(ERROR_KEY[error], { min: MIN_USE_POINTS.toLocaleString() }) : undefined}
      />
      {error === null && value > 0 ? (
        <Txt variant="caption" dim>{t("points.redeem.left", { points: value.toLocaleString(), left: (balance - value).toLocaleString() })}</Txt>
      ) : null}
      <Button
        label={t(value > 0 && value === max ? "points.redeem.usedAll" : "points.redeem.useAll")}
        kind="glass"
        disabled={max < MIN_USE_POINTS}
        onPress={() => onChange(max)}
      />
    </Glass>
  );
}
