import { Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";

/** Details section: the text for the current view (translated or original), set by the screen. */
export function ProductDetails({ text }: { text: string }) {
  const { t } = useT();
  if (!text) return null;
  return (
    <View style={styles.section}>
      <Txt variant="caption" faint>{t("pdp.details")}</Txt>
      <Txt variant="body">{text}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  section: { gap: space.md, paddingHorizontal: space.xl },
});
