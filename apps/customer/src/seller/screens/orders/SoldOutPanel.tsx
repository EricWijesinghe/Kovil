import { Button, Chip, GlassCard, Txt, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import { getSellerSoldOutRate, sellerSoldOut, type SoldOutRate, type SoldOutReasonCode } from "../../../api/sellerCancel";
import { USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { SOLD_OUT_REASONS, isSoldOutOverLimit, soldOutReasonKey, validateSoldOutReason } from "../../soldOutCancel";

/** S-23: pick a reason, the buyer is refunded in full at once; the rate notice shows the cost. */
export function SoldOutPanel({ orderId, onDone }: { orderId: string; onDone: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [rate, setRate] = useState<SoldOutRate | null>(null);
  const [reason, setReason] = useState<SoldOutReasonCode | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (!token || USE_MOCK) return;
    getSellerSoldOutRate(token).then(setRate).catch(() => setRate(null));
  }, [token]);

  const confirm = async () => {
    const problem = validateSoldOutReason(reason);
    setError(problem);
    if (problem || !token || reason === null) return;
    setBusy(true);
    setFailed(false);
    try {
      await sellerSoldOut(token, orderId, reason);
      onDone();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard>
      <Txt variant="title">{t("sellerOps.soldOut.title")}</Txt>
      <Txt variant="caption">{t("sellerOps.soldOut.refundNotice")}</Txt>
      <Txt>{t("sellerOps.soldOut.pickReason")}</Txt>
      {SOLD_OUT_REASONS.map((code) => (
        <Chip key={code} label={t(soldOutReasonKey(code))} selected={reason === code} onPress={() => setReason(code)} />
      ))}
      {error ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t(error)}</Txt> : null}
      {rate ? (
        <Txt variant="caption" tone={isSoldOutOverLimit(rate) ? color.danger : undefined}>
          {t("sellerOps.soldOut.rateNotice", { limit: rate.warningPercent, percent: rate.percent.toFixed(1) })}
        </Txt>
      ) : null}
      <Button label={t("sellerOps.soldOut.confirm")} busy={busy} onPress={() => void confirm()} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </GlassCard>
  );
}
