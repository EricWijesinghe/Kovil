import { Press, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";

/** Section title with an optional "See all" link (prototype .sec). */
export function SectionHeader({ title, seeAll, onSeeAll }: { title: string; seeAll?: string; onSeeAll?: () => void }) {
  return (
    <View style={styles.row}>
      <Txt variant="bodyLg" accessibilityRole="header" style={styles.title}>{title}</Txt>
      {seeAll && onSeeAll ? (
        <Press onPress={onSeeAll} accessibilityRole="link">
          <Txt variant="caption" dim>{seeAll}</Txt>
        </Press>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", paddingTop: space.sm },
  title: { fontWeight: "700" },
});
