import { color, Icon, Press, radius, space, Txt } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "./index";
import { LOCALES, type Locale } from "./resolve";

/** All 21 locales as a radio list, shared by first-run onboarding and the profile language sheet (ADR-029). */
export function LanguageRows({ selected, onSelect }: { selected: Locale; onSelect: (l: Locale) => void }) {
  const { t } = useT();
  return (
    <View style={styles.list}>
      {LOCALES.map((l) => {
        const on = l === selected;
        const name = t(`shop.localeName.${l}`);
        return (
          <Press key={l} onPress={() => onSelect(l)} accessibilityRole="radio" accessibilityLabel={name} accessibilityState={{ selected: on }}>
            <View style={[styles.row, on ? styles.on : styles.off]}>
              <Txt variant="bodyLg" style={styles.name}>{name}</Txt>
              {on ? <Icon name="check" size={20} color={color.brand.onBg} /> : null}
            </View>
          </Press>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  list: { gap: space.sm },
  row: { flexDirection: "row", alignItems: "center", paddingVertical: space.sm, paddingHorizontal: space.md, borderRadius: radius.pill, borderWidth: 1 },
  on: { backgroundColor: color.brand.bg, borderColor: color.brand.bg },
  off: { backgroundColor: color.solidGlass, borderColor: color.solidGlassBorder },
  name: { flex: 1 },
});
