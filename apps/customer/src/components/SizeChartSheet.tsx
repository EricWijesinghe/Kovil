import { Button, GlassSheet, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import type { SizeReference, SizeRow } from "../api/types";
import { useT } from "../i18n";
import { SizeChart } from "./SizeChart";

/** Size-chart trigger that opens the measurements in a bottom sheet, keeping the product page short. */
export function SizeChartSheet({ rows, references }: { rows: readonly SizeRow[]; references: readonly SizeReference[] }) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  if (rows.length === 0) return null;
  return (
    <View>
      <Button kind="glass" icon="shirt-outline" label={t("shop.sizeChart")} onPress={() => setOpen(true)} />
      <GlassSheet visible={open} onClose={() => setOpen(false)}>
        <Txt variant="title">{t("shop.sizeChart")}</Txt>
        <View style={{ gap: space.md }}>
          <SizeChart rows={rows} references={references} />
        </View>
        <Button kind="glass" label={t("shop.done")} onPress={() => setOpen(false)} />
      </GlassSheet>
    </View>
  );
}
