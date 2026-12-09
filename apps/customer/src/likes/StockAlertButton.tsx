import { Icon, Press, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { LoginSheet } from "../auth/LoginSheet";
import { useT } from "../i18n";
import { getStockAlert, setStockAlert } from "./likesApi";

/**
 * Back-in-stock toggle for a sold-out product. Guests get the sign-in sheet. Optimistic toggle,
 * reverts on failure. The server sends the alert once and clears the subscription.
 */
export function StockAlertButton({ productId, token }: { productId: string; token: string | undefined }) {
  const { t } = useT();
  const [subscribed, setSubscribed] = useState<boolean | null>(null);
  const [busy, setBusy] = useState(false);
  const [loginOpen, setLoginOpen] = useState(false);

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

  if (!token) {
    return (
      <>
        <Press
          onPress={() => setLoginOpen(true)}
          accessibilityRole="button"
          accessibilityLabel={t("likes.stockAlert.on")}
          style={styles.row}
        >
          <Icon name="bell" size={18} color={color.text} />
          <Txt variant="caption">{t("likes.stockAlert.on")}</Txt>
        </Press>
        <LoginSheet visible={loginOpen} onClose={() => setLoginOpen(false)} />
      </>
    );
  }
  if (subscribed === null) return null;

  const toggle = async () => {
    if (busy) return;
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
