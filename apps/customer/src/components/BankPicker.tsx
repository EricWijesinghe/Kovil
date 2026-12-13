import { Chip, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { TRANSFER_BANKS } from "../payment/banks";

/** Bank chips for account transfer (c-checkout-bank). The buyer then confirms in that bank's app; no virtual account. */
export function BankPicker({ value, onChange }: { value: string | null; onChange: (code: string) => void }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.sm }} accessibilityRole="radiogroup" accessibilityLabel={t("payment.bank.choose")}>
      <Txt variant="body">{t("payment.bank.choose")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {TRANSFER_BANKS.map((bank) => (
          <Chip key={bank.code} label={bank.label} selected={value === bank.code} onPress={() => onChange(bank.code)} />
        ))}
      </View>
    </View>
  );
}
