import { space, Txt } from "@kovil/ui";
import { useState, type ReactNode } from "react";
import { View } from "react-native";
import { errorKey } from "../api/errors";
import { useT } from "../i18n";
import { REASON_MAX, validReason } from "../rules/forms";
import { Input } from "./Input";
import { AButton } from "./Kit";
import { admin } from "./palette";
import { Radios, Sheet } from "./Sheet";

export interface ConfirmInput<K extends string> {
  choice: K | "";
  text: string;
}

/**
 * Prototype danger modal on mobile: optional coded choices, a reason field (required unless `textOptional`),
 * red confirm for destructive actions. Errors stay in the sheet; success closes it.
 */
export function ConfirmSheet<K extends string>({
  visible,
  title,
  danger,
  confirmLabel,
  onClose,
  onConfirm,
  options,
  textLabel,
  textOptional,
  maxReason = REASON_MAX,
  warn,
  children,
  valid,
  testID,
}: {
  visible: boolean;
  title: string;
  danger?: boolean;
  confirmLabel: string;
  onClose: () => void;
  onConfirm: (input: ConfirmInput<K>) => Promise<unknown>;
  options?: { key: K; label: string }[];
  textLabel?: string;
  textOptional?: boolean;
  /** Server-side cap of the reason field (points adjustments allow 200). */
  maxReason?: number;
  warn?: string;
  children?: ReactNode;
  /** Extra validity (e.g. an amount field in `children`). */
  valid?: (input: ConfirmInput<K>) => boolean;
  testID?: string;
}) {
  const { t } = useT();
  const [choice, setChoice] = useState<K | "">("");
  const [text, setText] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<unknown>(null);
  const input = { choice, text };
  const ok =
    (!options || choice !== "") &&
    (textOptional ? text.length <= maxReason : validReason(text, maxReason)) &&
    (valid ? valid(input) : true);

  const close = () => {
    setChoice("");
    setText("");
    setError(null);
    onClose();
  };
  const submit = async () => {
    setBusy(true);
    setError(null);
    try {
      await onConfirm(input);
      close();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Sheet visible={visible} title={title} danger={!!danger} onClose={close}>
      {options ? <Radios options={options} value={choice} onChange={setChoice} /> : null}
      {children}
      {textLabel !== undefined || !textOptional ? (
        <Input
          label={textLabel ?? t("c.reasonRequired")}
          placeholder={t("c.reasonHint")}
          value={text}
          onChangeText={setText}
          multiline
          maxLength={maxReason}
        />
      ) : null}
      {warn ? (
        <Txt variant="caption" tone={admin.amberFigure}>
          {warn}
        </Txt>
      ) : null}
      {error ? (
        <Txt variant="caption" tone={admin.red} accessibilityRole="alert">
          {t(errorKey(error))}
        </Txt>
      ) : null}
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <View style={{ flex: 1 }}>
          <AButton kind="o" label={t("c.cancel")} onPress={close} />
        </View>
        <View style={{ flex: 1 }}>
          <AButton
            testID={testID}
            kind={danger ? "red" : "k"}
            label={confirmLabel}
            busy={busy}
            disabled={!ok}
            onPress={() => void submit()}
          />
        </View>
      </View>
    </Sheet>
  );
}
