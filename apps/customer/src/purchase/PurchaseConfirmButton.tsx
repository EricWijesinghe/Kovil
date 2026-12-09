import { Button, GlassSheet, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";
import { confirmMyPurchase } from "./api";
import { CONFIRM_REWARDS } from "./rewards";

/** 구매확정 for one order. Final, so a sheet states that returns end and shows the review points it unlocks. */
export function PurchaseConfirmButton({ token, orderId, onConfirmed }: { token: string | undefined; orderId: string; onConfirmed: () => void }) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const run = async () => {
    if (!token) return;
    setBusy(true);
    setFailed(false);
    try {
      await confirmMyPurchase(token, orderId);
      setOpen(false);
      onConfirmed();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <Button label={t("purchase.confirm")} kind="primary" onPress={() => setOpen(true)} />
      {failed ? <Txt variant="caption" tone={color.urgency.text} accessibilityLiveRegion="polite">{t("purchase.confirmError")}</Txt> : null}
      <GlassSheet visible={open} onClose={() => setOpen(false)}>
        <Txt variant="title">{t("purchase.confirmTitle")}</Txt>
        <Txt variant="caption" dim>{t("purchase.confirmBody")}</Txt>
        <Txt variant="caption" dim>{t("purchase.noReturnNote")}</Txt>
        <Txt variant="bodyLg">{t("purchase.rewardsTitle")}</Txt>
        {CONFIRM_REWARDS.map((r) => (
          <View key={r.key} style={{ flexDirection: "row", justifyContent: "space-between", paddingVertical: space.sm }}>
            <Txt>{t(`purchase.reward.${r.key}`)}</Txt>
            <Txt>{t("purchase.rewardPoints", { points: r.points.toLocaleString() })}</Txt>
          </View>
        ))}
        <Button label={t("purchase.notYet")} kind="glass" disabled={busy} onPress={() => setOpen(false)} />
        <Button label={t("purchase.confirmAction")} kind="primary" busy={busy} onPress={() => void run()} />
      </GlassSheet>
    </>
  );
}
