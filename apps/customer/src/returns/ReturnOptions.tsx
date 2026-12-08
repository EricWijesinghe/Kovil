import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";

/** Labelled row of chips; one option is selected. Used by the claim questionnaire steps. */
export function ChipGroup<T extends string | number | object>({ label, options, value, text, onPick }: {
  label: string; options: readonly T[]; value: T | undefined; text: (o: T) => string; onPick: (o: T) => void;
}) {
  return (
    <View style={styles.wrap}>
      <Txt variant="caption" dim>{label}</Txt>
      <View style={styles.row}>
        {options.map((o, idx) => (
          <Chip key={typeof o === "object" ? idx : String(o)} label={text(o)} selected={o === value} onPress={() => onPick(o)} />
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
