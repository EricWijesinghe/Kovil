import { color, Txt } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { View } from "react-native";
import { useT } from "../i18n";
import { passwordRules } from "./validate";

/** Live checklist: ticks as the user types (C-09). Gate lives in `isPassword`. */
export function PasswordRules({ password }: { password: string }) {
  const { t } = useT();
  const ok = passwordRules(password).minLength;
  return (
    <View style={{ flexDirection: "row", alignItems: "center", gap: 6 }}>
      <Ionicons name={ok ? "checkmark-circle" : "ellipse-outline"} size={16} color={ok ? color.success : color.textDim} />
      <Txt variant="caption" tone={ok ? color.success : color.textDim}>{t("auth.rules.minLength")}</Txt>
    </View>
  );
}
