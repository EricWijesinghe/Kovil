import { color, Txt } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { View } from "react-native";
import { useT } from "../i18n";
import { passwordRules } from "./validate";

function Rule({ ok, label }: { ok: boolean; label: string }) {
  return (
    <View style={{ flexDirection: "row", alignItems: "center", gap: 6 }}>
      <Ionicons name={ok ? "checkmark-circle" : "ellipse-outline"} size={16} color={ok ? color.success : color.textDim} />
      <Txt variant="caption" tone={ok ? color.success : color.textDim}>{label}</Txt>
    </View>
  );
}

/** Live checklist: ticks as the user types (C-09, prototype c-email-signup). Gate lives in `isPassword`. */
export function PasswordRules({ password }: { password: string }) {
  const { t } = useT();
  const rules = passwordRules(password);
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 12 }}>
      <Rule ok={rules.minLength} label={t("auth.rules.minLength")} />
      <Rule ok={rules.lettersAndNumbers} label={t("auth.rules.lettersAndNumbers")} />
    </View>
  );
}
