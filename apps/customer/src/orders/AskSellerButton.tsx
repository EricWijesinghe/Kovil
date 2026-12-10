import { Button, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { openChatThread } from "../api/sellerChat";
import { useT } from "../i18n";

/** Opens (or reuses) the buyer's chat thread with the seller of this order split, then goes to it. */
export function AskSellerButton({ token, sellerId }: { token: string | undefined; sellerId: string | number }) {
  const { t } = useT();
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const ask = () => {
    if (!token || busy) return;
    setBusy(true);
    setFailed(false);
    openChatThread(token, Number(sellerId))
      .then((thread) => router.push(`/(shop)/chat/${thread.id}` as never))
      .catch(() => setFailed(true))
      .finally(() => setBusy(false));
  };

  return (
    <>
      <Button label={t("order.askSeller")} kind="glass" busy={busy} onPress={ask} />
      {failed ? <Txt variant="caption" dim>{t("order.askSellerFailed")}</Txt> : null}
    </>
  );
}
