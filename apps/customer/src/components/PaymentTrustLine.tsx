import { Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { View } from "react-native";
import { useT } from "../i18n";

/** Checkout trust line under the payment method picker (Toss processes the card and bank data). */
export function PaymentTrustLine() {
  const { t } = useT();
  return (
    <View style={{ flexDirection: "row", alignItems: "center", gap: 6 }}>
      <Ionicons name="lock-closed" size={14} color={color.trust.text} />
      <Txt variant="caption" tone={color.trust.text}>{t("payment.trust.line")}</Txt>
    </View>
  );
}
