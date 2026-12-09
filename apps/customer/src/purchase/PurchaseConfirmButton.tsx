import { Button, Txt, color } from "@kovil/ui";
import { Alert } from "react-native";
import { useState } from "react";
import { useT } from "../i18n";
import { confirmMyPurchase } from "./api";
import { OOTD_POINTS, REVIEW_MIN_CHARS, REVIEW_PHOTO_POINTS, REVIEW_TEXT_POINTS } from "../reviews/points";

/** 구매확정 for one order. Asks first because it is final and starts the settlement release. */
export function PurchaseConfirmButton({ token, orderId, onConfirmed }: { token: string | undefined; orderId: string; onConfirmed: () => void }) {
  const { t } = useT();
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const run = async () => {
    if (!token) return;
    setBusy(true);
    setFailed(false);
    try {
      await confirmMyPurchase(token, orderId);
      onConfirmed();
      Alert.alert(
        t("purchase.confirmedTitle"),
        t("purchase.confirmedPoints", { text: REVIEW_TEXT_POINTS, photo: REVIEW_PHOTO_POINTS, min: REVIEW_MIN_CHARS, ootd: OOTD_POINTS }),
      );
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const ask = () =>
    Alert.alert(t("purchase.confirmTitle"), `${t("purchase.confirmBody")}\n\n${t("purchase.confirmClaimNotice")}`, [
      { text: t("c.cancel"), style: "cancel" },
      { text: t("purchase.confirm"), onPress: () => void run() },
    ]);

  return (
    <>
      <Button label={t("purchase.confirm")} kind="primary" busy={busy} onPress={ask} />
      {failed ? <Txt variant="caption" tone={color.urgency.text} accessibilityLiveRegion="polite">{t("purchase.confirmError")}</Txt> : null}
    </>
  );
}
