import { Press, Txt, color, space } from "@kovil/ui";
import { ScrollView, StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import type { PdpTab } from "./pdpModel";

/** Details / Size / Reviews / OOTD / Q&A (c-product ptabs); cosmetics show Ingredients in place of Size. */
export function PdpTabBar({ tabs, active, onChange }: { tabs: PdpTab[]; active: PdpTab; onChange: (t: PdpTab) => void }) {
  const { t } = useT();
  return (
    <View style={styles.wrap} accessibilityRole="tablist">
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.row}>
        {tabs.map((tab) => {
          const on = tab === active;
          return (
            <Press key={tab} onPress={() => onChange(tab)} accessibilityRole="tab" accessibilityState={{ selected: on }} style={[styles.tab, on && styles.on]}>
              <Txt variant="body" tone={on ? color.text : color.textDim} style={on ? styles.onText : undefined}>{t(`pdpx.tabs.${tab}`)}</Txt>
            </Press>
          );
        })}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { borderBottomWidth: 1, borderBottomColor: color.line, backgroundColor: color.light.bg },
  row: { paddingHorizontal: space.lg, gap: space.lg },
  tab: { paddingVertical: space.md, borderBottomWidth: 2, borderBottomColor: "transparent" },
  on: { borderBottomColor: color.text },
  onText: { fontWeight: "700" },
});
