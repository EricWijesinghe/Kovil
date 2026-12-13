import { space, Txt } from "@kovil/ui";
import { useState, useSyncExternalStore } from "react";
import { View } from "react-native";
import { useT } from "../i18n";
import { Input } from "../ui/Input";
import { AButton } from "../ui/Kit";
import { admin } from "../ui/palette";
import { Sheet } from "../ui/Sheet";
import { stepUpPrompts, type PendingPrompt } from "./stepUpPrompt";

const CODE = /^\d{6}$/;

/** Mount once: asks for a TOTP code whenever a call answers 412 STEP_UP_REQUIRED. */
export function StepUpHost() {
  const pending = useSyncExternalStore(stepUpPrompts.subscribe, stepUpPrompts.get);
  return pending ? <StepUpSheet key={pending.id} pending={pending} /> : null;
}

function StepUpSheet({ pending }: { pending: PendingPrompt }) {
  const { t } = useT();
  const [code, setCode] = useState("");
  return (
    <Sheet visible title={t("stepUp.title")} onClose={() => pending.cancel()}>
      <Txt dim>{t("stepUp.hint")}</Txt>
      <Input
        testID="step-up-code"
        label={t("auth.totp")}
        value={code}
        onChangeText={setCode}
        keyboardType="number-pad"
        textContentType="oneTimeCode"
        autoComplete="one-time-code"
        maxLength={6}
        autoFocus
      />
      {pending.invalid ? (
        <Txt variant="caption" tone={admin.red} accessibilityRole="alert">
          {t("auth.invalidCode")}
        </Txt>
      ) : null}
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <View style={{ flex: 1 }}>
          <AButton kind="o" label={t("c.cancel")} onPress={() => pending.cancel()} />
        </View>
        <View style={{ flex: 1 }}>
          <AButton
            label={t("auth.verify")}
            disabled={!CODE.test(code.trim())}
            onPress={() => pending.submit(code)}
          />
        </View>
      </View>
    </Sheet>
  );
}
