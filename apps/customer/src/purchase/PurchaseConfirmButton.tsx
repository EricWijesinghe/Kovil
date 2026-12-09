import { Button, Txt, color } from "@kovil/ui";
import { Alert } from "react-native";
import { useState } from "react";
import { useT } from "../i18n";
import { confirmMyPurchase } from "./api";

const REVIEW_TEXT_POINTS = 100;
const REVIEW_PHOTO_POINTS = 500;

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
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  // shortcut: point amounts mirror LoyaltyPointsProperties defaults (reviewTextPoints, reviewPhotoPoints); update both together.
  const notice = t("purchase.confirmNotice", { textPoints: REVIEW_TEXT_POINTS, photoPoints: REVIEW_PHOTO_POINTS });
  const ask = () =>
    Alert.alert(t("purchase.confirmTitle"), `${t("purchase.confirmBody")}

${notice}`, [
      { text: t("purchase.cancel"), style: "cancel" },
      { text: t("purchase.confirm"), onPress: () => void run() },
    ]);

  return (
    <>
      <Button label={t("purchase.confirm")} kind="primary" busy={busy} onPress={ask} />
      {failed ? <Txt variant="caption" tone={color.urgency.text} accessibilityLiveRegion="polite">{t("purchase.confirmError")}</Txt> : null}
    </>
  );
}
