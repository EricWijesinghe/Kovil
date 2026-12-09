import { color, GlassCard, Press, Txt, space } from "@kovil/ui";
import { useEffect } from "react";
import { StyleSheet } from "react-native";
import { useT } from "../i18n";
import { useCart } from "./CartProvider";

/** How long the "guest cart merged" toast stays up (C-04). */
export const MERGE_NOTICE_MS = 3000;

/** Toast shown after sign-in when guest cart lines were merged into the account cart. */
export function CartMergeNotice() {
  const { t } = useT();
  const { mergedCount, dismissMerged } = useCart();
  useEffect(() => {
    if (mergedCount === 0) return;
    const id = setTimeout(dismissMerged, MERGE_NOTICE_MS);
    return () => clearTimeout(id);
  }, [mergedCount, dismissMerged]);
  if (mergedCount === 0) return null;
  return (
    <Press onPress={dismissMerged} accessibilityRole="alert" style={styles.wrap}>
      <GlassCard strong style={{ padding: space.md }}>
        <Txt variant="caption" tone={color.brand.text}>{t("cart.guestMerged")}</Txt>
      </GlassCard>
    </Press>
  );
}

const styles = StyleSheet.create({
  wrap: { position: "absolute", start: space.lg, end: space.lg, bottom: space.xxl, zIndex: 10 },
});
