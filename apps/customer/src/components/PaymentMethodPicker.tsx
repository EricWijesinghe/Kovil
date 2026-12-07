import { Chip, Txt } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import { PAY_SELECTIONS, sameSelection, type PaySelection } from "../payment/methods";

const LABEL_KEY: Record<string, string> = {
  CARD: "payment.method.card",
  VIRTUAL_ACCOUNT: "payment.method.virtualAccount",
  TOSSPAY: "payment.method.tossPay",
  KAKAOPAY: "payment.method.kakaoPay",
  NAVERPAY: "payment.method.naverPay",
};

/** Method choice for checkout. Foreign cards pay through the CARD option. */
export function PaymentMethodPicker({ value, onChange }: { value: PaySelection; onChange: (s: PaySelection) => void }) {
  const { t } = useT();
  return (
    <View style={{ gap: 8 }} accessibilityRole="radiogroup">
      <Txt variant="bodyLg">{t("payment.methodTitle")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
        {PAY_SELECTIONS.map((s) => (
          <Chip
            key={s.method === "EASY_PAY" ? s.provider : s.method}
            label={t(LABEL_KEY[s.method === "EASY_PAY" ? s.provider : s.method] ?? "payment.method.card")}
            selected={sameSelection(value, s)}
            onPress={() => onChange(s)}
          />
        ))}
      </View>
    </View>
  );
}
