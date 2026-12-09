import { Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { Pressable, View } from "react-native";
import { useT } from "../i18n";
import { TRANSFER_BANKS } from "../payment/banks";

/** Bank choice for account transfer (ADR-051). The chosen code goes into the Toss request. */
export function BankPicker({ value, onChange }: { value: string | null; onChange: (code: string) => void }) {
  const { t } = useT();
  return (
    <View style={{ gap: 4 }} accessibilityRole="radiogroup">
      <Txt variant="bodyLg">{t("payment.bank.choose")}</Txt>
      {TRANSFER_BANKS.map((bank) => {
        const selected = value === bank.code;
        return (
          <Pressable
            key={bank.code}
            accessibilityRole="radio"
            accessibilityState={{ checked: selected }}
            onPress={() => onChange(bank.code)}
            style={{ flexDirection: "row", alignItems: "center", gap: 10, paddingVertical: 8 }}
          >
            <Ionicons name={selected ? "radio-button-on" : "radio-button-off"} size={20} color={selected ? color.brand.onBg : color.text} />
            <Txt variant="body">{bank.name}</Txt>
          </Pressable>
        );
      })}
      <Txt dim variant="caption">{t("payment.bank.hint")}</Txt>
    </View>
  );
}
