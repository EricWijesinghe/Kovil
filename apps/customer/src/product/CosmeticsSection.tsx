import { Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { TranslationChip } from "../components/TranslationChip";
import { useT } from "../i18n";
import { cosmeticsView, type CosmeticsBlock } from "./cosmetics";

/** Cosmetics full ingredients (translated by default, Korean original on the chip), expiry after opening and manufacturer (C-27). */
export function CosmeticsSection({ block }: { block: CosmeticsBlock }) {
  const { t } = useT();
  const [showOriginal, setShowOriginal] = useState(false);
  const view = cosmeticsView(block);
  return (
    <View style={styles.section}>
      <Txt variant="caption" faint>{t("pdp.cosmetics.title")}</Txt>
      <Txt variant="body">{showOriginal && view.original ? view.original : view.ingredients}</Txt>
      {view.original ? <TranslationChip showOriginal={showOriginal} onToggle={() => setShowOriginal((v) => !v)} /> : null}
      {view.expiryPeriod ? <Txt variant="caption" dim>{t("pdpx.cos.useBy")}: {view.expiryPeriod}</Txt> : null}
      {view.manufacturer ? <Txt variant="caption" dim>{t("pdpx.cos.madeBy")}: {view.manufacturer}</Txt> : null}
      {/* 고-15: opened cosmetics cannot be returned (hygiene exception). */}
      <Txt variant="caption" tone={color.text}>{t("pdpx.cos.noReturn")}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  section: { gap: space.md, paddingHorizontal: space.xl },
});
