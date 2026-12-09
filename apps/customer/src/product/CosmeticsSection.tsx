import { Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { cosmeticsView, type CosmeticsBlock } from "./cosmetics";

/** Cosmetics full ingredients (translated, Korean original kept), expiry date and manufacturer (C-27). */
export function CosmeticsSection({ block }: { block: CosmeticsBlock }) {
  const { t } = useT();
  const view = cosmeticsView(block);
  return (
    <View style={styles.section}>
      <Txt variant="caption" faint>{t("pdp.cosmetics.title")}</Txt>
      <Txt variant="body">{view.ingredients}</Txt>
      {view.original ? (
        <View style={{ gap: space.xs }}>
          <Txt variant="caption" dim>{t("pdp.cosmetics.original")}</Txt>
          <Txt variant="caption">{view.original}</Txt>
        </View>
      ) : null}
      {view.expiryDate ? <Txt variant="caption" dim>{t("pdp.cosmetics.expiry")}: {view.expiryDate}</Txt> : null}
      {view.manufacturer ? <Txt variant="caption" dim>{t("pdp.cosmetics.manufacturer")}: {view.manufacturer}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  section: { gap: space.md, paddingHorizontal: space.xl },
});
