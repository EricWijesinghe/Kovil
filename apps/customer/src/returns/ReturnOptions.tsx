import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { OrderItem } from "../api/commerceTypes";
import type { ReturnKind, ReturnReason } from "../api/returns";
import { useT } from "../i18n";
import { RETURN_REASONS, returnQtyOptions } from "./policy";

export interface ReturnDraft {
  lineId: string | undefined;
  kind: ReturnKind;
  reason: ReturnReason;
  qty: number;
  exchangeSkuId: string | undefined;
}

/** Line, kind, reason and qty pickers for a return or exchange request. */
export function ReturnOptions({ items, line, draft, onChange }: {
  items: OrderItem[]; line: OrderItem; draft: ReturnDraft; onChange: (patch: Partial<ReturnDraft>) => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.wrap}>
      <ChipGroup
        label={t("returns.line")}
        options={items}
        value={line}
        text={(i) => `${i.productTitle} · ${i.size}/${i.color}`}
        onPick={(i) => onChange({ lineId: i.id, qty: 1 })}
      />
      <ChipGroup
        label={t("returns.kindLabel")}
        options={["RETURN", "EXCHANGE"] as const}
        value={draft.kind}
        text={(k) => t(`returns.kind.${k}`)}
        onPick={(kind) => onChange({ kind })}
      />
      <ChipGroup
        label={t("returns.reasonLabel")}
        options={RETURN_REASONS}
        value={draft.reason}
        text={(r) => t(`returns.reason.${r}`)}
        onPick={(reason) => onChange({ reason })}
      />
      <ChipGroup
        label={t("returns.qty")}
        options={returnQtyOptions(line.qty)}
        value={draft.qty}
        text={(q) => String(q)}
        onPick={(qty) => onChange({ qty })}
      />
    </View>
  );
}

function ChipGroup<T extends string | number | OrderItem>({ label, options, value, text, onPick }: {
  label: string; options: readonly T[]; value: T; text: (o: T) => string; onPick: (o: T) => void;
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
