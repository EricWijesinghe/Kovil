import { Button, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { useLoginGate } from "../auth/LoginGate";
import { useT } from "../i18n";
import { getStockAlert, setStockAlert } from "./likesApi";

/**
 * Back-in-stock toggle for a sold-out product. Guests get the sign-in sheet. Optimistic toggle,
 * reverts on failure. The server sends the alert once and clears the subscription.
 */
export function StockAlertButton({ productId, token, bar = false }: {
  productId: string; token: string | undefined;
  /** Bottom-bar form (c-product-soldout): black "Sold out · Notify me when restocked" action. */
  bar?: boolean;
}) {
  const { t } = useT();
  const [subscribed, setSubscribed] = useState<boolean | null>(null);
  const [busy, setBusy] = useState(false);
  const { openLoginSheet } = useLoginGate();

  useEffect(() => {
    if (!token) return;
    let alive = true;
    getStockAlert(token, productId)
      .then((s) => alive && setSubscribed(s.subscribed))
      .catch(() => undefined);
    return () => {
      alive = false;
    };
  }, [token, productId]);

  const toggle = async () => {
    if (busy || !token || subscribed === null) return;
    const next = !subscribed;
    setSubscribed(next);
    setBusy(true);
    try {
      await setStockAlert(token, productId, next);
    } catch {
      setSubscribed(!next);
    } finally {
      setBusy(false);
    }
  };

  if (bar) {
    const on = !!token && subscribed === true;
    const press = token ? () => void toggle() : () => openLoginSheet(`/(shop)/product/${productId}`);
    return <Button label={on ? t("pdpx.soldOutNotified") : t("pdpx.soldOutNotify")} onPress={press} disabled={busy || (!!token && subscribed === null)} />;
  }
  if (!token) {
    return (
      <>
        <Press
          onPress={() => openLoginSheet(`/(shop)/product/${productId}`)}
          accessibilityRole="button"
          accessibilityLabel={t("likes.stockAlert.on")}
          style={styles.row}
        >
          <Icon name="bell" size={18} color={color.text} />
          <Txt variant="caption">{t("likes.stockAlert.on")}</Txt>
        </Press>
      </>
    );
  }
  if (subscribed === null) return null;


  return (
    <Press
      onPress={() => void toggle()}
      accessibilityLabel={subscribed ? t("likes.stockAlert.off") : t("likes.stockAlert.on")}
      accessibilityState={{ checked: subscribed, busy, disabled: busy }}
      disabled={busy}
      style={styles.row}
    >
      <Icon name="bell" size={18} color={color.text} />
      <Txt variant="caption">{subscribed ? t("likes.stockAlert.done") : t("likes.stockAlert.on")}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: space.xs, paddingVertical: space.sm },
});
