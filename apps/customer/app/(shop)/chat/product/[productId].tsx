import { Failed, ListSkeleton, Screen } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { useLoginGate } from "../../../../src/auth/LoginGate";
import { openProductInquiry } from "../../../../src/chat/productInquiry";
import { useT } from "../../../../src/i18n";
import { useSession } from "../../../../src/session/SessionProvider";

/** Product "Ask" (C-31, FLOW-10): opens the thread with the product's seller, then shows the room with the product pinned. */
export default function ProductInquiryScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { openLoginSheet } = useLoginGate();
  const { productId = "" } = useLocalSearchParams<{ productId: string }>();
  const [failed, setFailed] = useState(false);

  const open = useCallback(() => {
    if (!token) {
      openLoginSheet(`/(shop)/chat/product/${productId}`);
      return;
    }
    setFailed(false);
    openProductInquiry(token, productId)
      .then((thread) => router.replace(`/(shop)/chat/${thread.id}` as never))
      .catch(() => setFailed(true));
  }, [token, productId, openLoginSheet]);
  useEffect(open, [open]);

  if (failed) return <Screen><Failed text={t("chatx.openFailed")} retryLabel={t("c.retry")} onRetry={open} /></Screen>;
  return <Screen><ListSkeleton /></Screen>;
}
