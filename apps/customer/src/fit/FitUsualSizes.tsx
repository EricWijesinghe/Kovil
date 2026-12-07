import { Button, Field, space } from "@kovil/ui";
import { View } from "react-native";
import type { UsualSizeRow } from "./fitProfile";

/** Editable rows of category slug and usual size. Blank rows are ignored on save. */
export function FitUsualSizes({
  rows,
  onChange,
  labels,
}: {
  rows: UsualSizeRow[];
  onChange: (rows: UsualSizeRow[]) => void;
  labels: { category: string; size: string; add: string; remove: string };
}) {
  const update = (i: number, patch: Partial<UsualSizeRow>) =>
    onChange(rows.map((r, j) => (j === i ? { ...r, ...patch } : r)));
  return (
    <View style={{ gap: space.sm }}>
      {rows.map((row, i) => (
        <View key={i} style={{ flexDirection: "row", gap: space.sm, alignItems: "flex-end" }}>
          <View style={{ flex: 1 }}>
            <Field label={labels.category} value={row.category} onChangeText={(v) => update(i, { category: v })} autoCapitalize="none" />
          </View>
          <View style={{ width: 100 }}>
            <Field label={labels.size} value={row.size} onChangeText={(v) => update(i, { size: v })} autoCapitalize="characters" />
          </View>
          <Button kind="glass" label={labels.remove} onPress={() => onChange(rows.filter((_, j) => j !== i))} />
        </View>
      ))}
      <Button kind="glass" label={labels.add} onPress={() => onChange([...rows, { category: "", size: "" }])} />
    </View>
  );
}
