import { Txt, color } from "@kovil/ui";
import { StyleSheet, Switch, View } from "react-native";
import type { KindPreference } from "../api/commerceTypes";
import { useT } from "../i18n";
import { KIND_GROUPS, type KindGroup, groupEnabled } from "./kinds";

/** One switch per kind group. Turning a group off stops new items of those kinds; existing items stay. */
export function KindRows({ items, disabled, onToggle }: {
  items: KindPreference[]; disabled?: boolean; onToggle: (group: KindGroup, enabled: boolean) => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.col}>
      {KIND_GROUPS.map((group) => {
        const title = t(`notify.kind.${group.id}.title`);
        return (
          <View key={group.id} style={styles.row}>
            <View style={styles.grow}>
              <Txt faint={disabled}>{title}</Txt>
              <Txt variant="caption" dim>{t(`notify.kind.${group.id}.explain`)}</Txt>
            </View>
            <Switch
              value={groupEnabled(items, group)}
              disabled={disabled}
              onValueChange={(on) => onToggle(group, on)}
              accessibilityLabel={title}
              trackColor={{ false: color.glass, true: color.saffron }}
              thumbColor={color.text}
            />
          </View>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  col: { gap: 8 },
  row: { flexDirection: "row", alignItems: "center", minHeight: 44 },
  grow: { flex: 1 },
});
