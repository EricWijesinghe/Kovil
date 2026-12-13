import { Button, GlassSheet, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";
import { EARN_RATES } from "../points/pointsModel";
import { reviewRuleParams } from "../points/reviewPointsRule";
import { confirmMyPurchase } from "./api";

/**
 * 구매확정 for one order (c-confirm-sheet). Final: returns and exchanges end here, and the seller payout
 * is released. On success the buyer is taken to the review screen (C-60 points).
 */
export function PurchaseConfirmButton({
  token,
  orderId,
  productId,
  onConfirmed,
}: {
  token: string | undefined;
  orderId: string;
  productId: string | undefined;
  onConfirmed: () => void;
}) {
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
      if (productId) router.push({ pathname: "/(shop)/review/[productId]", params: { productId } });
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <Button label={t("purchase.confirm")} kind="primary" onPress={() => setOpen(true)} />
      {failed ? (
        <Txt variant="caption" tone={color.urgency.text} accessibilityLiveRegion="polite">
          {t("purchase.confirmError")}
        </Txt>
      ) : null}
      <GlassSheet visible={open} onClose={() => setOpen(false)}>
        <Txt variant="title">{t("purchase.confirmTitle")}</Txt>
        <Txt variant="caption" dim>
          {t("purchase.confirmBody")}
        </Txt>
        <Txt variant="bodyLg">{t("purchase.sheetWarn")}</Txt>
        <View style={{ gap: space.xs }}>
          <View style={{ flexDirection: "row", justifyContent: "space-between", gap: space.md }}>
            <Txt variant="body">{t("points.earnTable.review")}</Txt>
            <Txt variant="bodyLg" style={{ flexShrink: 1 }}>{t("pointsRule.reviewShort", reviewRuleParams())}</Txt>
          </View>
          <View style={{ flexDirection: "row", justifyContent: "space-between", gap: space.md }}>
            <Txt variant="body">{t("points.earnTable.ootd")}</Txt>
            <Txt variant="bodyLg">{t("points.earnTable.amount", { points: EARN_RATES.ootd.toLocaleString("en-US") })}</Txt>
          </View>
        </View>
        <View style={{ gap: space.sm }}>
          <Button label={t("purchase.notYet")} kind="glass" onPress={() => setOpen(false)} />
          <Button label={t("purchase.confirmAction")} kind="primary" busy={busy} onPress={() => void run()} />
        </View>
      </GlassSheet>
    </>
  );
}
