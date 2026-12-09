import { Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { ENTRANCE_PATTERN, MEMO_CHIPS, type MemoChip } from "./deliveryMemo";

/** Courier memo: English chips and the entrance code. The server renders them in Korean on the waybill. */
export function DeliveryMemoBlock({ codes, entrance, onChange }: {
  codes: MemoChip[];
  entrance: string;
  onChange: (next: { codes: MemoChip[]; entrance: string }) => void;
}) {
  const { t } = useT();
  const toggle = (chip: MemoChip) =>
    onChange({ codes: codes.includes(chip) ? codes.filter((c) => c !== chip) : [...codes, chip], entrance });
  const entranceOk = ENTRANCE_PATTERN.test(entrance);
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("order.memo.title")}</Txt>
      <Txt variant="caption" dim>{t("order.memo.note")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.xs }}>
        {MEMO_CHIPS.map((chip) => (
          <Chip key={chip} label={t(`order.memo.${chip}`)} selected={codes.includes(chip)} onPress={() => toggle(chip)} />
        ))}
      </View>
      <Field
        label={t("order.memo.entrance")}
        value={entrance}
        autoCapitalize="none"
        maxLength={20}
        error={entranceOk ? undefined : t("order.memo.entranceInvalid")}
        onChangeText={(v) => onChange({ codes, entrance: v })}
      />
    </GlassCard>
  );
}
